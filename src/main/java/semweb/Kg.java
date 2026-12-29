package semweb;

import java.nio.charset.StandardCharsets;

/** Espaces de noms et schema des URI du KG (voir README). */
public final class Kg {

    public static final String BASE = "http://localhost:8080/";
    public static final String SCHEMA = "https://schema.org/";
    public static final String ONTOLOGY = BASE + "ontology/";

    private static final String ALLOWED_IN_PATH = "-._~!$&'()*+,;=:@/";

    private Kg() {
    }

    public static String resource(String path) {
        return BASE + "resource/" + encode(path);
    }

    public static String page(String path) {
        return BASE + "page/" + encode(path);
    }

    /** Convention MediaWiki (espaces remplaces par "_"), puis encodage en pourcent. */
    public static String encode(String title) {
        StringBuilder encoded = new StringBuilder();
        for (byte b : title.replace(' ', '_').getBytes(StandardCharsets.UTF_8)) {
            char c = (char) (b & 0xff);
            if (c < 128 && (Character.isLetterOrDigit(c) || ALLOWED_IN_PATH.indexOf(c) >= 0)) {
                encoded.append(c);
            } else {
                encoded.append(String.format("%%%02X", b & 0xff));
            }
        }
        return encoded.toString();
    }
}
