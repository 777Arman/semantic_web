package semweb.semantic;

import org.apache.jena.rdf.model.InfModel;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.reasoner.rulesys.GenericRuleReasoner;
import org.apache.jena.reasoner.rulesys.Rule;
import semweb.Kg;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Calcule les faits implicites (types herites, super-proprietes, proprietes inverses)
 * pour que les requetes SPARQL les trouvent sans raisonneur.
 * owl:sameAs est traite dans les requetes (voir queries\).
 */
public final class Materializer {

    public static final String INFERRED_FILE = "inferred.ttl";

    private static final String RULES = """
            [type: (?x rdf:type ?c), (?c rdfs:subClassOf ?d) -> (?x rdf:type ?d)]
            [subProperty: (?p rdfs:subPropertyOf ?q), (?x ?p ?y) -> (?x ?q ?y)]
            [inverse1: (?p owl:inverseOf ?q), (?x ?p ?y), notLiteral(?y) -> (?y ?q ?x)]
            [inverse2: (?p owl:inverseOf ?q), (?x ?q ?y), notLiteral(?y) -> (?y ?p ?x)]
            """;

    private Materializer() {
    }

    /** Ne garde que les triplets nouveaux qui portent sur les ressources du KG. */
    public static Model materialize() throws IOException {
        Model asserted = DataFiles.read(DataFiles.all().stream()
                .filter(file -> !file.getFileName().equals(Path.of(INFERRED_FILE)))
                .toList());
        return infer(asserted);
    }

    static Model infer(Model asserted) {
        GenericRuleReasoner reasoner = new GenericRuleReasoner(Rule.parseRules(RULES));
        reasoner.setMode(GenericRuleReasoner.FORWARD_RETE);
        InfModel inference = ModelFactory.createInfModel(reasoner, asserted);
        inference.prepare();

        Model inferred = ModelFactory.createDefaultModel();
        inferred.setNsPrefixes(asserted.getNsPrefixMap());
        for (Statement statement : inference.getDeductionsModel().listStatements().toList()) {
            String subject = statement.getSubject().getURI();
            if (subject != null && subject.startsWith(Kg.BASE) && !subject.startsWith(Kg.ONTOLOGY)
                    && !asserted.contains(statement)) {
                inferred.add(statement);
            }
        }
        return inferred;
    }
}
