package br.com.falamusica;

/** Regras de quando e o que anunciar. Sem dependências do Android, para poder testar. */
public class Regras {
    private static final String[] APPS_DE_MUSICA = {
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        "com.amazon.mp3",
        "deezer.android.app",
        "com.apple.android.music",
        "com.aspiro.tidal",
        "com.soundcloud.android",
        "com.sec.android.app.music",
        "com.miui.player"
    };

    private String ultima = "";

    public static boolean appDeMusica(String pacote) {
        for (String p : APPS_DE_MUSICA) if (p.equals(pacote)) return true;
        return false;
    }

    private static String limpar(String s) {
        return s == null ? "" : s.trim();
    }

    /** Devolve a frase a falar, ou null se não há nada novo. */
    public String anunciar(String titulo, String artista, boolean artistaPrimeiro) {
        String t = limpar(titulo), a = limpar(artista);
        if (t.isEmpty()) return null;
        String chave = t + "\n" + a;
        if (chave.equals(ultima)) return null;
        ultima = chave;
        if (a.isEmpty()) return t;
        return artistaPrimeiro ? a + ". " + t : t + ", de " + a;
    }

    public void esquecer() {
        ultima = "";
    }
}
