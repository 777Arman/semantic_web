package semweb.semantic;

import org.apache.jena.query.QueryExecution;
import org.apache.jena.query.ResultSetFormatter;
import org.apache.jena.rdf.model.Model;

import java.nio.file.Files;
import java.nio.file.Path;

/** Execute une requete SELECT sur les fichiers du KG, sans Fuseki : pratique pour verifier. */
public class Query {

    public static void main(String[] args) throws Exception {
        Model model = DataFiles.read(DataFiles.all());
        try (QueryExecution execution = QueryExecution.model(model).query(Files.readString(Path.of(args[0]))).build()) {
            System.out.println(ResultSetFormatter.asText(execution.execSelect(), execution.getQuery()));
        }
    }
}
