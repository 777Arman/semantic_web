package semweb.wiki;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client de l'API MediaWiki : se presente comme un bot, limite son debit et garde
 * les reponses dans un cache disque (supprimer data\cache pour tout re-telecharger).
 */
public class WikiClient {

    private static final String USER_AGENT =
            "ShaniapediaKG-bot/1.0 (https://github.com/777Arman/semantic_web; student project)";
    private static final long DELAY_MS = 400;
    private static final int ATTEMPTS = 4;

    private final Wiki wiki;
    private final Path cacheDir;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    private final ObjectMapper json = new ObjectMapper();
    private long lastRequest;

    public WikiClient(Wiki wiki, Path cacheRoot) {
        this.wiki = wiki;
        this.cacheDir = cacheRoot.resolve(wiki.id());
    }

    /** Titres de tous les articles (espace de noms principal, hors redirections). */
    public List<String> listPages() throws IOException, InterruptedException {
        return allPages("nonredirects");
    }

    /** Redirections : titre source vers titre cible. */
    public Map<String, String> listRedirects() throws IOException, InterruptedException {
        List<String> sources = allPages("redirects");
        Map<String, String> redirects = new LinkedHashMap<>();
        for (int from = 0; from < sources.size(); from += 50) {
            List<String> batch = sources.subList(from, Math.min(from + 50, sources.size()));
            get(params("action", "query", "titles", String.join("|", batch), "redirects", "1"))
                    .path("query").path("redirects")
                    .forEach(r -> redirects.put(r.path("from").asText(), r.path("to").asText()));
        }
        return redirects;
    }

    private List<String> allPages(String redirectFilter) throws IOException, InterruptedException {
        List<String> titles = new ArrayList<>();
        Map<String, String> params = params("action", "query", "list", "allpages", "apnamespace", "0",
                "apfilterredir", redirectFilter, "aplimit", "max");
        while (true) {
            JsonNode response = get(params);
            response.path("query").path("allpages").forEach(p -> titles.add(p.path("title").asText()));
            if (!response.has("continue")) {
                return titles;
            }
            response.path("continue").properties().forEach(e -> params.put(e.getKey(), e.getValue().asText()));
        }
    }

    public WikiPage parsePage(String title) throws IOException, InterruptedException {
        JsonNode parse = get(params("action", "parse", "page", title,
                "prop", "parsetree|links|images|categories|externallinks")).path("parse");
        List<String> links = new ArrayList<>();
        parse.path("links").forEach(l -> {
            if (l.path("ns").asInt() == 0 && l.path("exists").asBoolean()) {
                links.add(l.path("title").asText());
            }
        });
        List<String> images = new ArrayList<>();
        parse.path("images").forEach(i -> images.add(i.asText()));
        List<String> categories = new ArrayList<>();
        parse.path("categories").forEach(c -> {
            if (!c.path("hidden").asBoolean()) {
                categories.add(c.path("category").asText().replace('_', ' '));
            }
        });
        List<String> externalLinks = new ArrayList<>();
        parse.path("externallinks").forEach(l -> externalLinks.add(l.asText()));
        return new WikiPage(title, parse.path("parsetree").asText(), links, images, categories, externalLinks);
    }

    /** URL des fichiers existants, indexees par le nom de fichier demande. */
    public Map<String, String> imageUrls(List<String> fileNames) throws IOException, InterruptedException {
        Map<String, String> urls = new LinkedHashMap<>();
        for (int from = 0; from < fileNames.size(); from += 50) {
            List<String> batch = fileNames.subList(from, Math.min(from + 50, fileNames.size()));
            JsonNode query = get(params("action", "query", "prop", "imageinfo", "iiprop", "url",
                    "titles", "File:" + String.join("|File:", batch))).path("query");
            Map<String, String> normalized = new LinkedHashMap<>();
            query.path("normalized").forEach(n -> normalized.put(n.path("from").asText(), n.path("to").asText()));
            Map<String, String> byTitle = new LinkedHashMap<>();
            query.path("pages").forEach(p -> {
                JsonNode url = p.path("imageinfo").path(0).path("url");
                if (!url.isMissingNode()) {
                    byTitle.put(p.path("title").asText(), url.asText());
                }
            });
            for (String name : batch) {
                String url = byTitle.get(normalized.getOrDefault("File:" + name, "File:" + name));
                if (url != null) {
                    urls.put(name, url);
                }
            }
        }
        return urls;
    }

    private static Map<String, String> params(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    private JsonNode get(Map<String, String> params) throws IOException, InterruptedException {
        StringBuilder url = new StringBuilder(wiki.apiUrl()).append("?format=json&formatversion=2");
        params.forEach((k, v) -> url.append('&').append(k).append('=')
                .append(URLEncoder.encode(v, StandardCharsets.UTF_8)));

        Path cached = cacheDir.resolve(sha1(url.toString()) + ".json");
        if (Files.exists(cached)) {
            return json.readTree(Files.readString(cached));
        }

        String body = download(URI.create(url.toString()));
        JsonNode response = json.readTree(body);
        if (response.has("error")) {
            throw new IOException("Erreur API pour " + url + " : " + response.path("error").path("info").asText());
        }
        Files.createDirectories(cacheDir);
        Path temporary = Files.createTempFile(cacheDir, "download", ".tmp");
        Files.writeString(temporary, body);
        Files.move(temporary, cached, StandardCopyOption.REPLACE_EXISTING);
        return response;
    }

    private String download(URI uri) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("User-Agent", USER_AGENT)
                .timeout(Duration.ofSeconds(60))
                .build();
        IOException failure = null;
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            long wait = lastRequest + DELAY_MS - System.currentTimeMillis();
            if (wait > 0) {
                Thread.sleep(wait);
            }
            try {
                HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
                lastRequest = System.currentTimeMillis();
                int status = response.statusCode();
                if (status == 200) {
                    return response.body();
                }
                failure = new IOException("HTTP " + status + " pour " + uri);
                if (status != 429 && status < 500) {
                    throw failure;
                }
            } catch (java.net.http.HttpTimeoutException | java.net.ConnectException e) {
                failure = e;
            }
            Thread.sleep(2000L * attempt);
        }
        throw failure;
    }

    private static String sha1(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
