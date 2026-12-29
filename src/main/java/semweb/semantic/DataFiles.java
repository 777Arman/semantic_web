package semweb.semantic;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.RDFDataMgr;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

// Fichiers RDF qui composent le KG
public final class DataFiles {

    private DataFiles() {
    }

    // Vocabulaires d'ontology puis donnees d'output
    public static List<Path> all() throws IOException {
        try (Stream<Path> vocabularies = Files.list(Path.of("ontology"));
             Stream<Path> data = Files.list(Path.of("output"))) {
            return Stream.concat(vocabularies.sorted(), data.sorted())
                    .filter(file -> file.toString().endsWith(".ttl"))
                    .toList();
        }
    }

    public static Model read(List<Path> files) {
        Model model = ModelFactory.createDefaultModel();
        files.forEach(file -> RDFDataMgr.read(model, file.toString()));
        return model;
    }
}
