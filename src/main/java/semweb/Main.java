package semweb;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFFormat;
import semweb.map.KgBuilder;
import semweb.map.ShaniapediaMapping;
import semweb.map.WikiMapping;
import semweb.semantic.Materializer;
import semweb.wiki.Wiki;
import semweb.wiki.WikiClient;
import semweb.wiki.WikiPage;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Construit le KG : extraction des wikis puis materialisation des faits implicites. */
public class Main {

    private static final Path OUTPUT = Path.of("output");

    public static void main(String[] args) throws Exception {
        Files.createDirectories(OUTPUT);
        extract(Wiki.SHANIAPEDIA, ShaniapediaMapping.create());
        Model inferred = Materializer.materialize();
        write(inferred, OUTPUT.resolve(Materializer.INFERRED_FILE));
        System.out.println("Faits implicites : " + inferred.size() + " triplets");
    }

    private static void extract(Wiki wiki, WikiMapping mapping) throws IOException, InterruptedException {
        WikiClient client = new WikiClient(wiki, Path.of("data", "cache"));
        List<WikiPage> pages = new ArrayList<>();
        for (String title : client.listPages()) {
            pages.add(client.parsePage(title));
        }
        Set<String> images = new LinkedHashSet<>(KgBuilder.infoboxImages(mapping, pages));
        pages.forEach(page -> page.images().stream()
                .filter(name -> name.matches("(?i).+\\.(png|jpe?g|gif|webp|svg)$"))
                .forEach(images::add));

        KgBuilder builder = new KgBuilder(wiki, mapping, pages, client.listRedirects(),
                client.imageUrls(new ArrayList<>(images)));
        Model model = builder.build();
        write(model, OUTPUT.resolve(wiki.id() + ".ttl"));

        System.out.println(wiki.id() + " : " + pages.size() + " pages, " + model.size() + " triplets");
        if (!builder.unmappedParameters().isEmpty()) {
            System.out.println("Parametres non traduits : " + builder.unmappedParameters());
        }
    }

    private static void write(Model model, Path file) throws IOException {
        try (OutputStream out = Files.newOutputStream(file)) {
            RDFDataMgr.write(out, model, RDFFormat.TURTLE_BLOCKS);
        }
    }
}
