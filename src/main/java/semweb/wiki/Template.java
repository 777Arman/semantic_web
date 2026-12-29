package semweb.wiki;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lecture du XML renvoye par {@code prop=parsetree} : MediaWiki a deja decoupe le wikitexte,
 * il reste a parcourir l'arbre.
 *
 * @param name   nom normalise (minuscules, espaces au lieu de "_")
 * @param params parametres non vides ; les valeurs restent en wikitexte
 */
public record Template(String name, Map<String, String> params) {

    /** Tous les appels de templates de la page, y compris imbriques. */
    public static List<Template> parseAll(String parseTree) {
        List<Template> templates = new ArrayList<>();
        var nodes = document(parseTree).getElementsByTagName("template");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element element = (Element) nodes.item(i);
            Map<String, String> params = new LinkedHashMap<>();
            for (Element part : children(element, "part")) {
                Element name = children(part, "name").getFirst();
                String key = name.hasAttribute("index") ? name.getAttribute("index") : wikitext(name);
                String value = wikitext(children(part, "value").getFirst()).strip();
                if (!value.isEmpty()) {
                    params.put(key.strip().toLowerCase(), value);
                }
            }
            String title = wikitext(children(element, "title").getFirst());
            templates.add(new Template(normalizeName(title), params));
        }
        return templates;
    }

    /** Wikitexte situe avant le premier titre de section, sans les templates. */
    public static String introduction(String parseTree) {
        StringBuilder text = new StringBuilder();
        for (Node node = document(parseTree).getDocumentElement().getFirstChild(); node != null;
             node = node.getNextSibling()) {
            if (node.getNodeType() == Node.TEXT_NODE) {
                text.append(node.getTextContent());
            } else if (node.getNodeName().equals("h")) {
                break;
            }
        }
        return text.toString();
    }

    public static String normalizeName(String name) {
        return name.replace('_', ' ').strip().toLowerCase();
    }

    private static String wikitext(Node node) {
        StringBuilder text = new StringBuilder();
        for (Node child = node.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child.getNodeType() == Node.TEXT_NODE) {
                text.append(child.getTextContent());
                continue;
            }
            Element element = (Element) child;
            switch (element.getTagName()) {
                case "template" -> {
                    text.append("{{").append(wikitext(children(element, "title").getFirst()));
                    for (Element part : children(element, "part")) {
                        text.append('|').append(wikitext(children(part, "name").getFirst()));
                        if (!children(part, "equals").isEmpty()) {
                            text.append('=');
                        }
                        text.append(wikitext(children(part, "value").getFirst()));
                    }
                    text.append("}}");
                }
                case "ext" -> {
                    String extension = wikitext(children(element, "name").getFirst()).strip().toLowerCase();
                    if (extension.equals("gallery") || extension.equals("nowiki")) {
                        children(element, "inner").forEach(inner -> text.append('\n').append(wikitext(inner)));
                    }
                }
                case "comment", "ignore", "tplarg" -> {
                }
                default -> text.append(wikitext(element));
            }
        }
        return text.toString();
    }

    private static List<Element> children(Element parent, String tag) {
        List<Element> found = new ArrayList<>();
        for (Node child = parent.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element element && element.getTagName().equals(tag)) {
                found.add(element);
            }
        }
        return found;
    }

    private static Document document(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (Exception e) {
            throw new IllegalArgumentException("Parsetree illisible", e);
        }
    }
}
