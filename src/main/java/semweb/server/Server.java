package semweb.server;

import io.javalin.Javalin;
import io.javalin.http.Context;
import org.apache.jena.query.ParameterizedSparqlString;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.rdfconnection.RDFConnection;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFWriter;
import org.apache.jena.vocabulary.RDFS;
import semweb.Kg;
import semweb.semantic.Load;

import java.net.URI;
import java.util.Comparator;

/**
 * Prototype minimal de l'interface Linked Data : Turtle ou HTML selon l'en-tete Accept.
 * A completer a l'etape 6 (303 vers /page et /data, /ontology, illustration, libelles des liens).
 */
public class Server {

    public static void main(String[] args) {
        Javalin.create(config -> config.routes.get("/resource/<path>", Server::resource))
                .start("localhost", 8080);
    }

    private static void resource(Context context) {
        // Le chemin est reencode pour que "%21" et "!" designent la meme entite.
        String path = URI.create(context.path()).getPath().substring("/resource/".length());
        String uri = Kg.resource(path);
        Model description = describe(uri);
        if (description.isEmpty()) {
            context.status(404).result("Entite inconnue : " + uri);
            return;
        }
        context.header("Vary", "Accept");
        String accept = context.header("Accept");
        if (accept != null && accept.contains("text/turtle")) {
            context.contentType("text/turtle; charset=utf-8")
                    .result(RDFWriter.source(description).lang(Lang.TURTLE).asString());
        } else {
            context.html(html(uri, description));
        }
    }

    private static Model describe(String uri) {
        ParameterizedSparqlString query = new ParameterizedSparqlString("""
                CONSTRUCT { ?entity ?p ?o . ?s ?q ?entity }
                WHERE { { ?entity ?p ?o } UNION { ?s ?q ?entity } }""");
        query.setIri("entity", uri);
        try (RDFConnection connection = RDFConnection.connect(Load.SERVICE)) {
            Model model = connection.queryConstruct(query.toString());
            model.clearNsPrefixMap();
            model.setNsPrefix("schema", Kg.SCHEMA);
            model.setNsPrefix("sw", Kg.ONTOLOGY);
            model.setNsPrefix("res", Kg.BASE + "resource/");
            model.setNsPrefix("rdfs", RDFS.uri);
            return model;
        }
    }

    private static String html(String uri, Model description) {
        var label = description.createResource(uri).getProperty(RDFS.label);
        String title = escape(label == null ? uri : label.getString());
        StringBuilder rows = new StringBuilder();
        description.listStatements().toList().stream()
                .sorted(Comparator.comparing((Statement s) -> s.getPredicate().getURI())
                        .thenComparing(s -> s.getObject().toString()))
                .forEach(s -> {
                    boolean outgoing = s.getSubject().getURI().equals(uri);
                    String other = outgoing ? cell(s.getObject().toString(), s.getObject().isURIResource())
                            : cell(s.getSubject().getURI(), true);
                    String property = cell(s.getPredicate().getURI(), true);
                    rows.append("<tr><td>").append(outgoing ? property : "est " + property + " de")
                            .append("</td><td>").append(other).append("</td></tr>\n");
                });
        return """
                <!DOCTYPE html>
                <html><head><meta charset="utf-8"><title>%s</title></head>
                <body><h1>%s</h1><p><code>%s</code></p>
                <table border="1">
                %s</table></body></html>
                """.formatted(title, title, escape(uri), rows);
    }

    private static String cell(String value, boolean link) {
        return link ? "<a href=\"" + escape(value) + "\">" + escape(value) + "</a>" : escape(value);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
