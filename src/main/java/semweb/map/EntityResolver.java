package semweb.map;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import semweb.Kg;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiPredicate;

// Associe un nom cite dans le wiki a une page, ou cree une entite s'il n'en a pas
public class EntityResolver {

    private final String prefix;
    private final Map<String, String> pages = new HashMap<>();
    private final Map<String, String> aliases = new HashMap<>();
    private final Map<String, String> synonyms = new HashMap<>();
    private final Map<String, String> redirects;
    private final BiPredicate<String, Kind> accepts;

    // @param accepts indique si la page de ce titre peut designer une entite de cette nature
    public EntityResolver(String prefix, Iterable<String> titles, Map<String, String> redirects,
                          Map<String, String> synonyms, BiPredicate<String, Kind> accepts) {
        this.prefix = prefix;
        this.redirects = redirects;
        this.accepts = accepts;
        titles.forEach(title -> pages.put(key(title), title));
        synonyms.forEach((variant, name) -> this.synonyms.put(key(variant), name));
    }

    // Autre nom d'une page (nom complet, libelle de lien), sans ecraser un alias existant
    public void addAlias(String alias, String title) {
        aliases.putIfAbsent(key(alias), title);
    }

    public Optional<String> findPage(String name, Kind kind) {
        String canonical = synonyms.getOrDefault(key(name), name);
        String target = redirects.getOrDefault(canonical, canonical);
        if (kind.suffix != null && pages.containsKey(key(target + kind.suffix))) {
            return Optional.of(pages.get(key(target + kind.suffix)));
        }
        String title = pages.get(key(target));
        if (title == null && (kind == Kind.PERSON || kind == Kind.GROUP)) {
            title = aliases.get(key(target));
        }
        return Optional.ofNullable(title).filter(found -> accepts.test(found, kind));
    }

    public Resource resource(Model model, Values.Mention mention, Kind kind) {
        String name = mention.target() != null ? mention.target() : mention.label();
        Optional<String> page = findPage(name, kind);
        if (page.isEmpty()) {
            // "Compass Point Studios (Nassau, Bahamas)" : la precision ne fait pas partie du nom
            name = name.replaceAll("\\s*\\([^()]*\\)\\s*$", "").strip();
            if (name.isEmpty()) {
                name = mention.label();
            }
            page = findPage(name, kind);
        }
        if (page.isPresent()) {
            return model.createResource(Kg.resource(prefix + page.get()));
        }
        name = synonyms.getOrDefault(key(name), name);
        String label = capitalize(kind == Kind.GENRE ? name.toLowerCase() : name);
        String local = label;
        // Un album sans page qui porte le titre d'une chanson ne doit pas prendre l'URI de celle-ci.
        if (kind != Kind.GENRE && pages.containsKey(key(label))) {
            local += kind.suffix != null ? kind.suffix : " (" + kind.name().toLowerCase() + ")";
        }
        Resource minted = model.createResource(Kg.resource(kind.path + local));
        minted.addProperty(RDF.type, model.createResource(kind.type));
        if (!minted.hasProperty(RDFS.label)) {
            minted.addProperty(RDFS.label, label, "en");
        }
        return minted;
    }

    private static String capitalize(String name) {
        return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    // Cle de comparaison : la casse, les accents et la ponctuation finale varient d'une page a l'autre
    private static String key(String name) {
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replace('_', ' ')
                .replaceAll("[\u201c\u201d]", "\"")
                .replace('\u2019', '\'')
                .replaceAll("\\s+", " ")
                .strip()
                .replaceAll("[!?]+$", "");
    }
}
