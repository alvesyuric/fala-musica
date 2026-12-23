import br.com.falamusica.Regras;

public class RegrasTest {
    static void igual(Object esperado, Object obtido) {
        if (esperado == null ? obtido != null : !esperado.equals(obtido))
            throw new AssertionError("esperado " + esperado + ", obtido " + obtido);
    }
    public static void main(String[] args) {
        Regras r = new Regras();
        igual(null, r.anunciar("", "X", false));
        igual("Aquarela, de Toquinho", r.anunciar("Aquarela", "Toquinho", false));
        igual(null, r.anunciar("Aquarela ", "Toquinho", false));
        igual("Djavan. Oceano", r.anunciar("Oceano", "Djavan", true));
        igual("Aquarela, de Toquinho", r.anunciar("Aquarela", "Toquinho", false));
        igual("Sem artista", r.anunciar("Sem artista", null, false));
        r.esquecer();
        igual("Sem artista", r.anunciar("Sem artista", null, false));
        igual(true, Regras.appDeMusica("com.spotify.music"));
        igual(false, Regras.appDeMusica("com.google.android.youtube"));
        System.out.println("testes OK");
    }
}
