package br.com.falamusica;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private TextView status, ultima;
    private TextToSpeech voz;
    private LinearLayout tela;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences(MusicaService.PREFS, MODE_PRIVATE);
        tela = new LinearLayout(this);
        tela.setOrientation(LinearLayout.VERTICAL);
        int m = (int) (20 * getResources().getDisplayMetrics().density);
        tela.setPadding(m, m, m, m);

        status = texto("", 18);
        botao("1. Permitir acesso às notificações", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            }
        });
        botao("2. Testar a voz", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (voz != null) voz.speak("Garota de Ipanema, de Tom Jobim",
                        TextToSpeech.QUEUE_FLUSH, null, "teste");
            }
        });
        opcao("Anunciar as músicas", "ligado", true);
        opcao("Falar o artista antes do título", "artista_primeiro", false);
        opcao("Só com fone ou Bluetooth", "so_fone", false);
        opcao("Incluir outros apps (YouTube, navegador, podcasts)", "todos", false);
        ultima = texto("", 16);

        ScrollView rolagem = new ScrollView(this);
        rolagem.setFitsSystemWindows(true);
        rolagem.addView(tela);
        setContentView(rolagem);

        voz = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int s) {
                if (s == TextToSpeech.SUCCESS) voz.setLanguage(new Locale("pt", "BR"));
            }
        });
    }

    private TextView texto(String s, int tamanho) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(tamanho);
        t.setPadding(0, 16, 0, 16);
        tela.addView(t);
        return t;
    }

    private void botao(String s, View.OnClickListener acao) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setOnClickListener(acao);
        tela.addView(b);
    }

    private void opcao(String s, final String chave, boolean padrao) {
        Switch sw = new Switch(this);
        sw.setText(s);
        sw.setTextSize(16);
        sw.setPadding(0, 24, 0, 24);
        sw.setChecked(prefs.getBoolean(chave, padrao));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton v, boolean marcado) {
                prefs.edit().putBoolean(chave, marcado).apply();
            }
        });
        tela.addView(sw);
    }

    @Override
    protected void onResume() {
        super.onResume();
        String liberados = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        String eu = new ComponentName(this, MusicaService.class).flattenToString();
        boolean ok = liberados != null && liberados.contains(eu);
        status.setText(ok ? "Pronto! Toque uma música no seu app preferido."
                : "Falta permitir o acesso às notificações (botão 1).");
        String f = prefs.getString("ultima_frase", null);
        ultima.setText(f == null ? "" : "Última anunciada: " + f);
    }

    @Override
    protected void onDestroy() {
        if (voz != null) voz.shutdown();
        super.onDestroy();
    }
}
