package semweb.wiki;

/** Un wiki MediaWiki. {@code prefix} isole ses URI dans le KG (vide pour le wiki principal). */
public record Wiki(String id, String baseUrl, String prefix) {

    public static final Wiki SHANIAPEDIA = new Wiki("shaniapedia", "https://shania-twain.fandom.com", "");
    public static final Wiki BLACKPINK = new Wiki("blackpink", "https://blackpink.fandom.com", "blackpink/");
    public static final Wiki AYA = new Wiki("aya", "https://ayanakamura.fandom.com", "aya/");

    public String apiUrl() {
        return baseUrl + "/api.php";
    }
}
