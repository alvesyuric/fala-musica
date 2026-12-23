package br.com.falamusica;

import android.content.ComponentName;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * O acesso às notificações é o que o Android exige para um app enxergar as
 * sessões de mídia dos outros. As notificações em si não são lidas.
 */
public class MusicaService extends NotificationListenerService {
    static final String PREFS = "opcoes";
    private static final long ESPERA_MS = 1200;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Regras regras = new Regras();
    private final Map<MediaSession.Token, MediaController> controles = new HashMap<>();
    private final Map<MediaSession.Token, MediaController.Callback> ouvintes = new HashMap<>();
    private final Map<MediaSession.Token, Runnable> pendentes = new HashMap<>();

    private MediaSessionManager sessoes;
    private AudioManager audio;
    private final AudioManager.OnAudioFocusChangeListener foco =
            new AudioManager.OnAudioFocusChangeListener() {
        @Override
        public void onAudioFocusChange(int mudanca) { }
    };
    private TextToSpeech voz;
    private boolean vozPronta;
    private String ultimaFalaId = "";
    private int contador;

    private final MediaSessionManager.OnActiveSessionsChangedListener mudouSessoes =
            new MediaSessionManager.OnActiveSessionsChangedListener() {
        @Override
        public void onActiveSessionsChanged(List<MediaController> lista) {
            atualizar(lista);
        }
    };

    @Override
    public void onListenerConnected() {
        desligar();
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        sessoes = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        AudioAttributes atributos = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build();
        criarVoz(atributos);
        ComponentName eu = new ComponentName(this, MusicaService.class);
        sessoes.addOnActiveSessionsChangedListener(mudouSessoes, eu, handler);
        atualizar(sessoes.getActiveSessions(eu));
    }

    private void criarVoz(final AudioAttributes atributos) {
        voz = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS || voz == null) return;
                voz.setLanguage(new Locale("pt", "BR"));
                voz.setAudioAttributes(atributos);
                voz.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) { }
                    @Override public void onDone(String id) { soltarFoco(id); }
                    @Override public void onError(String id) { soltarFoco(id); }
                    public void onStop(String id, boolean interrompido) { soltarFoco(id); }
                });
                vozPronta = true;
                for (MediaController c : controles.values()) agendar(c);
            }
        });
    }

    private void soltarFoco(final String id) {
        handler.post(new Runnable() {
            @Override
            public void run() {
                // Só devolve o volume se não houver uma fala mais nova em andamento.
                if (id.equals(ultimaFalaId) && audio != null) audio.abandonAudioFocus(foco);
            }
        });
    }

    private void atualizar(List<MediaController> lista) {
        List<MediaSession.Token> atuais = new ArrayList<>();
        if (lista != null) {
            for (final MediaController c : lista) {
                final MediaSession.Token token = c.getSessionToken();
                atuais.add(token);
                if (controles.containsKey(token)) continue;
                MediaController.Callback cb = new MediaController.Callback() {
                    @Override public void onMetadataChanged(MediaMetadata m) { agendar(c); }
                    @Override public void onPlaybackStateChanged(PlaybackState s) { agendar(c); }
                    @Override public void onSessionDestroyed() { remover(token); }
                };
                c.registerCallback(cb, handler);
                controles.put(token, c);
                ouvintes.put(token, cb);
                agendar(c);
            }
        }
        for (MediaSession.Token token : new ArrayList<>(controles.keySet())) {
            if (!atuais.contains(token)) remover(token);
        }
    }

    /** Espera um pouco: alguns apps enviam o título antes do nome do artista. */
    private void agendar(final MediaController c) {
        MediaSession.Token token = c.getSessionToken();
        Runnable anterior = pendentes.remove(token);
        if (anterior != null) handler.removeCallbacks(anterior);
        Runnable r = new Runnable() {
            @Override
            public void run() {
                verificar(c);
            }
        };
        pendentes.put(token, r);
        handler.postDelayed(r, ESPERA_MS);
    }

    private void verificar(MediaController c) {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!vozPronta || !p.getBoolean("ligado", true)) return;
        if (!p.getBoolean("todos", false) && !Regras.appDeMusica(c.getPackageName())) return;
        PlaybackState estado = c.getPlaybackState();
        if (estado == null || estado.getState() != PlaybackState.STATE_PLAYING) return;
        MediaMetadata m = c.getMetadata();
        if (m == null || m.getLong("android.media.metadata.ADVERTISEMENT") != 0) return;
        if (p.getBoolean("so_fone", false) && !temFone()) return;

        String artista = texto(m, MediaMetadata.METADATA_KEY_ARTIST);
        if (artista == null) artista = texto(m, MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
        String frase = regras.anunciar(texto(m, MediaMetadata.METADATA_KEY_TITLE), artista,
                p.getBoolean("artista_primeiro", false));
        if (frase == null) return;

        p.edit().putString("ultima_frase", frase).apply();
        ultimaFalaId = "fala" + (++contador);
        // "MAY_DUCK": a música abaixa enquanto a voz fala e depois volta.
        audio.requestAudioFocus(foco, AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK);
        if (voz.speak(frase, TextToSpeech.QUEUE_FLUSH, null, ultimaFalaId) != TextToSpeech.SUCCESS) {
            audio.abandonAudioFocus(foco);
            regras.esquecer();
        }
    }

    private static String texto(MediaMetadata m, String chave) {
        CharSequence s = m.getText(chave);
        return s == null || s.toString().trim().isEmpty() ? null : s.toString();
    }

    private boolean temFone() {
        for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
            int t = d.getType();
            if (t == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || t == AudioDeviceInfo.TYPE_WIRED_HEADSET
                    || t == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                    || t == 22 /* fone USB */ || t == 26 /* fone BLE */) return true;
        }
        return false;
    }

    private void remover(MediaSession.Token token) {
        Runnable r = pendentes.remove(token);
        if (r != null) handler.removeCallbacks(r);
        MediaController c = controles.remove(token);
        MediaController.Callback cb = ouvintes.remove(token);
        if (c != null && cb != null) c.unregisterCallback(cb);
    }

    private void desligar() {
        if (sessoes != null) sessoes.removeOnActiveSessionsChangedListener(mudouSessoes);
        for (MediaSession.Token token : new ArrayList<>(controles.keySet())) remover(token);
        if (audio != null) audio.abandonAudioFocus(foco);
        if (voz != null) voz.shutdown();
        voz = null;
        vozPronta = false;
    }

    public void onListenerDisconnected() {
        desligar();
    }

    @Override
    public void onDestroy() {
        desligar();
        super.onDestroy();
    }
}
