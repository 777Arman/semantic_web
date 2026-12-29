package semweb.map;

import org.apache.jena.datatypes.xsd.XSDDatatype;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.RDF;
import org.junit.jupiter.api.Test;
import semweb.Kg;
import semweb.wiki.Wiki;
import semweb.wiki.WikiPage;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KgBuilderTest {

    private final Model model = new KgBuilder(Wiki.SHANIAPEDIA, ShaniapediaMapping.create(),
            List.of(page("Unhealthy", """
                            <root><template><title>Song/Single
                            </title><part><name>album </name><equals>=</equals><value>Unhealthy</value></part>\
                            <part><name>released</name><equals>=</equals><value>February 17, 2003</value></part>\
                            <part><name>songwriters</name><equals>=</equals><value>Twain&lt;br&gt;October 23, 2001\
                            </value></part></template></root>"""),
                    page("Shania Twain", """
                            <root><template><title>Artist</title><part><name>name</name><equals>=</equals>\
                            <value>Shania Twain</value></part></template></root>""")),
            Map.of(), Map.of()).build();

    @Test
    void mapsAnInfoboxToTypedTriples() {
        assertTrue(model.contains(resource("Unhealthy"), property("datePublished"),
                model.createTypedLiteral("2003-02-17", XSDDatatype.XSDdate)));
    }

    @Test
    void doesNotUseTheSongAsItsOwnAlbum() {
        assertTrue(model.contains(resource("Unhealthy"), property("inAlbum"), resource("Unhealthy_(album)")));
        assertTrue(model.contains(resource("Unhealthy_(album)"), RDF.type,
                model.createResource(Kg.SCHEMA + "MusicAlbum")));
    }

    @Test
    void resolvesSynonymsAndSkipsStrayDates() {
        var songwriter = model.createProperty(Kg.ONTOLOGY + "songwriter");

        assertTrue(model.contains(resource("Unhealthy"), songwriter, resource("Shania_Twain")));
        assertFalse(model.contains(resource("Unhealthy"), songwriter, resource("October_23,_2001")));
    }

    private Resource resource(String path) {
        return model.createResource(Kg.BASE + "resource/" + path);
    }

    private org.apache.jena.rdf.model.Property property(String term) {
        return model.createProperty(Kg.SCHEMA + term);
    }

    private static WikiPage page(String title, String parseTree) {
        return new WikiPage(title, parseTree, List.of(), List.of(), List.of(), List.of());
    }
}
