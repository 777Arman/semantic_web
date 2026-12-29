package semweb.map;

import org.apache.jena.datatypes.RDFDatatype;
import org.apache.jena.datatypes.xsd.XSDDatatype;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;
import org.apache.jena.vocabulary.XSD;
import semweb.Kg;
import semweb.wiki.Template;
import semweb.wiki.Wiki;
import semweb.wiki.WikiPage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Transforme les pages d'un wiki en triplets RDF.
public class KgBuilder {

    private static final Pattern PIPED_LINK = Pattern.compile("\\[\\[([^\\[\\]|]+)\\|([^\\[\\]]+)]]");
    private static final Pattern IMAGE_FILE = Pattern.compile("(?i).+\\.(png|jpe?g|gif|webp|svg)$");
    private static final Pattern DISAMBIGUATOR =
            Pattern.compile("\\s*\\((song|album|single|band|film|movie|tour)\\)$", Pattern.CASE_INSENSITIVE);

    private final Wiki wiki;
    private final WikiMapping mapping;
    private final Map<String, WikiPage> pages = new LinkedHashMap<>();
    private final Map<String, String> redirects;
    private final Map<String, String> imageUrls;
    private final Map<String, List<Template>> templates = new LinkedHashMap<>();
    private final EntityResolver resolver;
    private final Model model = ModelFactory.createDefaultModel();
    private final Set<String> unmapped = new TreeSet<>();

    public KgBuilder(Wiki wiki, WikiMapping mapping, List<WikiPage> wikiPages, Map<String, String> redirects,
                     Map<String, String> imageUrls) {
        this.wiki = wiki;
        this.mapping = mapping;
        this.redirects = redirects;
        this.imageUrls = imageUrls;
        wikiPages.forEach(page -> {
            pages.put(page.title(), page);
            templates.put(page.title(), Template.parseAll(page.parseTree()));
        });
        this.resolver = new EntityResolver(wiki.prefix(), pages.keySet(), redirects, mapping.synonyms(),
                this::accepts);
        model.setNsPrefix("schema", Kg.SCHEMA);
        model.setNsPrefix("sw", Kg.ONTOLOGY);
        model.setNsPrefix("res", Kg.BASE + "resource/");
        model.setNsPrefix("page", Kg.BASE + "page/");
        model.setNsPrefix("rdfs", RDFS.uri);
        model.setNsPrefix("xsd", XSD.NS);
    }

    public Model build() {
        collectAliases();
        pages.values().forEach(this::describe);
        redirects.forEach((from, to) -> {
            if (pages.containsKey(to) && !label(from).equals(label(to))) {
                add(resource(to), Kg.SCHEMA + "alternateName", model.createLiteral(label(from), "en"));
            }
        });
        return model;
    }

    // Parametres d'infobox rencontres mais absents de la correspondance
    public Set<String> unmappedParameters() {
        return unmapped;
    }

    // Noms d'image cites par les infobox, a resoudre en URL avant la construction 
    public static List<String> infoboxImages(WikiMapping mapping, List<WikiPage> wikiPages) {
        Set<String> names = new LinkedHashSet<>();
        for (WikiPage page : wikiPages) {
            for (Template template : Template.parseAll(page.parseTree())) {
                WikiMapping.Infobox infobox = mapping.templates().get(template.name());
                if (infobox == null) {
                    continue;
                }
                template.params().forEach((param, value) -> {
                    WikiMapping.Field field = infobox.fields().get(param);
                    if (field != null && field.type() == WikiMapping.ValueType.IMAGE) {
                        names.addAll(fileNames(value));
                    }
                });
            }
        }
        return new ArrayList<>(names);
    }

    private static List<String> fileNames(String value) {
        return value.lines()
                .map(line -> line.replaceAll("^\\s*\\[*\\s*(?i:File:)?", "").replaceAll("[|\\]].*$", "").strip())
                .filter(name -> IMAGE_FILE.matcher(name).matches())
                .map(name -> name.replace(' ', '_'))
                .toList();
    }

    private void collectAliases() {
        for (WikiPage page : pages.values()) {
            for (Template template : templates.get(page.title())) {
                if ((template.name().equals("artist") || template.name().equals("band"))
                        && template.params().containsKey("name")) {
                    String name = Values.plain(template.params().get("name"));
                    resolver.addAlias(name, page.title());
                    String[] words = name.split(" ");
                    if (words.length > 2) {
                        resolver.addAlias(words[0] + " " + words[words.length - 1], page.title());
                    }
                }
            }
        }
        // [[Mutt Lange|Robert John "Mutt" Lange]] revele un autre nom de la personne.
        for (WikiPage page : pages.values()) {
            Matcher link = PIPED_LINK.matcher(page.parseTree());
            while (link.find()) {
                String target = link.group(1).strip();
                String text = Values.plain(link.group(2).replace("&quot;", "\""));
                WikiPage targetPage = pages.get(redirects.getOrDefault(target, target));
                if (targetPage != null && isPersonOrGroup(targetPage) && looksLikeName(text)) {
                    resolver.addAlias(text, targetPage.title());
                }
            }
        }
    }

    private boolean isPersonOrGroup(WikiPage page) {
        return types(page).stream().anyMatch(type ->
                type.equals(Kg.SCHEMA + "Person") || type.equals(Kg.SCHEMA + "MusicGroup"));
    }

    // Une chanson ne peut pas servir d'album, de lieu ou de maison de disques.
    private boolean accepts(String title, Kind kind) {
        Set<String> types = types(pages.get(title));
        if (types.contains(Kg.SCHEMA + "Thing")) {
            return true;
        }
        return switch (kind) {
            case PERSON, GROUP -> isPersonOrGroup(pages.get(title));
            case SONG -> types.contains(Kg.SCHEMA + "MusicRecording") || types.contains(Kg.ONTOLOGY + "Single");
            case ALBUM -> types.stream().anyMatch(type -> type.endsWith("Album"));
            case ORGANIZATION -> types.contains(Kg.SCHEMA + "Organization")
                    || types.contains(Kg.SCHEMA + "MusicGroup");
            case PLACE, STUDIO, GENRE -> types.contains(Kg.SCHEMA + "Place");
        };
    }

    private static boolean looksLikeName(String text) {
        return text.contains(" ") && Character.isUpperCase(text.charAt(0)) && !text.matches(".*('s\\b|\\d).*");
    }

    private Set<String> types(WikiPage page) {
        Set<String> types = new LinkedHashSet<>();
        for (Template template : templates.get(page.title())) {
            WikiMapping.Infobox infobox = mapping.templates().get(template.name());
            if (infobox != null) {
                types.add(infobox.type());
            }
        }
        Optional<String> fromCategory = mapping.categoryTypes().stream()
                .filter(c -> page.categories().contains(c.category()))
                .map(WikiMapping.CategoryType::type)
                .findFirst();
        fromCategory.ifPresent(type -> {
            // La categorie precise le template : single, ou compilation utilisant "Studio album".
            if (types.isEmpty()) {
                types.add(type);
            } else if (type.equals(Kg.ONTOLOGY + "CompilationAlbum")) {
                types.remove(Kg.ONTOLOGY + "StudioAlbum");
                types.add(type);
            } else if (type.equals(Kg.ONTOLOGY + "Single")) {
                types.remove(Kg.SCHEMA + "MusicRecording");
                types.add(type);
            }
        });
        if (types.isEmpty()) {
            types.add(Kg.SCHEMA + "Thing");
        }
        return types;
    }

    private void describe(WikiPage page) {
        Resource entity = resource(page.title());
        Resource document = model.createResource(Kg.page(wiki.prefix() + page.title()));
        Resource source = model.createResource(wiki.baseUrl() + "/wiki/" + Kg.encode(page.title()));
        String label = label(page.title());

        entity.addProperty(RDFS.label, label, "en");
        Set<String> types = types(page);
        types.forEach(type -> entity.addProperty(RDF.type, model.createResource(type)));
        add(entity, Kg.SCHEMA + "mainEntityOfPage", document);
        add(entity, Kg.SCHEMA + "sameAs", source);

        document.addProperty(RDF.type, model.createResource(Kg.SCHEMA + "WebPage"));
        document.addProperty(RDFS.label, page.title(), "en");
        add(document, Kg.SCHEMA + "about", entity);
        add(document, Kg.SCHEMA + "isBasedOn", source);
        page.externalLinks().stream()
                .map(url -> url.startsWith("//") ? "https:" + url : url)
                .filter(url -> url.matches("https?://[^\\s<>\"{}|\\\\^`]+"))
                .forEach(url -> add(document, Kg.SCHEMA + "relatedLink", model.createResource(url)));

        String description = description(page);
        if (!description.isEmpty()) {
            add(entity, Kg.SCHEMA + "description", model.createLiteral(description, "en"));
        }
        page.categories().forEach(category ->
                add(entity, Kg.SCHEMA + "keywords", model.createLiteral(category, "en")));
        for (String link : page.links()) {
            String target = redirects.getOrDefault(link, link);
            if (pages.containsKey(target) && !target.equals(page.title())) {
                add(entity, Kg.SCHEMA + "mentions", resource(target));
            }
        }

        for (Template template : templates.get(page.title())) {
            WikiMapping.Infobox infobox = mapping.templates().get(template.name());
            if (infobox != null) {
                template.params().forEach((param, value) -> map(page, entity, infobox, template.name(), param, value));
            }
        }
        for (String image : page.images()) {
            String url = imageUrls.get(image);
            if (url != null && !entity.hasProperty(property(Kg.SCHEMA + "image"), model.createResource(url))) {
                add(entity, Kg.ONTOLOGY + "pageImage", model.createResource(url));
            }
        }
        addArtist(page, entity, types);
    }

    private void map(WikiPage page, Resource entity, WikiMapping.Infobox infobox, String template, String param,
                     String raw) {
        WikiMapping.Field field = infobox.fields().get(param);
        if (field == null) {
            unmapped.add(template + " / " + param);
            return;
        }
        String value = raw.replace("{{PAGENAME}}", page.title());
        switch (field.type()) {
            case IGNORE -> {
            }
            case IMAGE -> fileNames(value).stream()
                    .map(imageUrls::get)
                    .filter(url -> url != null)
                    .forEach(url -> add(entity, field.property(), model.createResource(url)));
            case ENTITY -> Values.split(value).forEach(item -> {
                Values.Mention mention = Values.mention(item);
                // Ecartes : une precision entre parentheses, ou une date egaree (champ "songwriters").
                if (!mention.label().isEmpty() && (mention.target() != null
                        || !mention.label().matches("\\([^()]*\\)") && Values.date(item).isEmpty())) {
                    add(entity, field.property(), resolver.resource(model, mention, field.kind()));
                }
            });
            case TEXT -> Values.split(value).forEach(item -> {
                String text = Values.plain(item);
                if (!(param.equals("name") || param.equals("title1")) || !text.equalsIgnoreCase(label(page.title()))) {
                    add(entity, field.property(), model.createLiteral(text, "en"));
                }
            });
            case DATE -> Values.split(value).forEach(item -> add(entity, field.property(), Values.date(item)
                    .map(date -> typed(date.lexical(), date.yearOnly() ? XSDDatatype.XSDgYear : XSDDatatype.XSDdate))
                    // Valeur mal ecrite conservee telle quelle : SHACL la signalera.
                    .orElseGet(() -> model.createLiteral(Values.plain(item)))));
            case DURATION -> Values.split(value).forEach(item -> Values.durations(item)
                    .forEach(duration -> add(entity, field.property(), typed(duration, XSDDatatype.XSDduration))));
            case INTEGER -> {
                String text = Values.plain(value);
                add(entity, field.property(), text.matches("\\d{1,9}")
                        ? typed(text, XSDDatatype.XSDinteger)
                        : model.createLiteral(text));
            }
        }
    }

    /**
     * Les infobox ne donnent pas l'artiste principal. On prend le premier artiste cite dans la
     * premiere phrase ("a song by Anne-Marie featuring Shania Twain"), sinon l'artiste du wiki.
     */
    private void addArtist(WikiPage page, Resource entity, Set<String> types) {
        boolean tour = types.contains(Kg.ONTOLOGY + "ConcertTour");
        boolean music = types.stream().anyMatch(type -> type.endsWith("MusicRecording") || type.endsWith("Single")
                || type.endsWith("Album"));
        if (!tour && !music) {
            return;
        }
        String intro = description(page);
        String artist = mapping.defaultArtist();
        int first = intro.indexOf(artist);
        for (WikiPage other : pages.values()) {
            if (isPersonOrGroup(other)) {
                int position = intro.indexOf(other.title());
                int sentenceEnd = intro.indexOf(". ");
                if (position >= 0 && (first < 0 || position < first)
                        && (sentenceEnd < 0 || position < sentenceEnd)
                        && intro.substring(0, position).matches("(?s).*\\bby\\b.*")) {
                    first = position;
                    artist = other.title();
                }
            }
        }
        Resource performer = resolver.resource(model, new Values.Mention(null, artist), Kind.PERSON);
        add(entity, Kg.SCHEMA + (tour ? "performer" : "byArtist"), performer);
        if (!artist.equals(mapping.defaultArtist()) && intro.contains("featuring")) {
            add(entity, Kg.ONTOLOGY + "featuredArtist",
                    resolver.resource(model, new Values.Mention(null, mapping.defaultArtist()), Kind.PERSON));
        }
    }

    /** Premier paragraphe de l'article, en texte brut. */
    static String description(WikiPage page) {
        String intro = Template.introduction(page.parseTree())
                .replaceAll("(?s)\\{\\|.*?\\|}", "")
                .replaceAll("(?i)\\[\\[(File|Image|Category):(?:[^\\[\\]]|\\[\\[[^\\[\\]]*]])*]]", "");
        return intro.lines()
                .map(String::strip)
                .filter(line -> !line.matches("^[|{}!*#:;=_].*"))
                .map(Values::plain)
                .filter(line -> line.length() > 30)
                .findFirst()
                .orElse("");
    }

    static String label(String title) {
        return DISAMBIGUATOR.matcher(title).replaceAll("");
    }

    private Resource resource(String title) {
        return model.createResource(Kg.resource(wiki.prefix() + title));
    }

    private Property property(String uri) {
        return model.createProperty(uri);
    }

    private org.apache.jena.rdf.model.Literal typed(String lexical, RDFDatatype type) {
        return model.createTypedLiteral(lexical, type);
    }

    private void add(Resource subject, String property, org.apache.jena.rdf.model.RDFNode object) {
        subject.addProperty(property(property), object);
    }
}
