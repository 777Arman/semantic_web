package semweb.semantic;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdfconnection.RDFConnection;

/** Remplace le contenu du jeu de donnees Fuseki par les fichiers du KG. */
public class Load {

    public static final String SERVICE = "http://localhost:3030/kg";

    public static void main(String[] args) throws Exception {
        Model model = DataFiles.read(DataFiles.all());
        try (RDFConnection connection = RDFConnection.connect(SERVICE)) {
            connection.put(model);
        }
        System.out.println(model.size() + " triplets charges dans " + SERVICE);
    }
}
