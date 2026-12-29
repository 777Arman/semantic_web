package semweb.map;

import semweb.Kg;
import semweb.map.WikiMapping.CategoryType;
import semweb.map.WikiMapping.Field;
import semweb.map.WikiMapping.Infobox;
import semweb.map.WikiMapping.ValueType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Correspondance entre les infobox de Shaniapedia et l'ontologie. */
public final class ShaniapediaMapping {

    private ShaniapediaMapping() {
    }

    public static WikiMapping create() {
        Map<String, Field> recording = fields(Map.ofEntries(
                Map.entry("album", entity(schema("inAlbum"), Kind.ALBUM)),
                Map.entry("album link", entity(schema("inAlbum"), Kind.ALBUM)),
                Map.entry("released", date(schema("datePublished"))),
                Map.entry("recorded", date(ont("recordingDate"))),
                Map.entry("studio", entity(schema("locationCreated"), Kind.STUDIO)),
                Map.entry("genre", entity(schema("genre"), Kind.GENRE)),
                Map.entry("length", duration()),
                Map.entry("labels", entity(schema("recordLabel"), Kind.ORGANIZATION)),
                Map.entry("songwriters", entity(ont("songwriter"), Kind.PERSON)),
                Map.entry("writer", entity(ont("songwriter"), Kind.PERSON)),
                Map.entry("producers", entity(schema("producer"), Kind.PERSON)),
                Map.entry("a-side", entity(ont("aSide"), Kind.SONG)),
                Map.entry("b-side", entity(ont("bSide"), Kind.SONG)),
                Map.entry("featured", entity(ont("featuredArtist"), Kind.PERSON)),
                Map.entry("cover", image()),
                Map.entry("image1", image()),
                Map.entry("title1", text(schema("alternateName"))),
                Map.entry("name", text(schema("alternateName")))));

        Map<String, Field> album = new HashMap<>(recording);
        album.remove("album");
        album.put("image2", image());
        album.put("producer", entity(schema("producer"), Kind.PERSON));
        album.put("director", entity(schema("director"), Kind.PERSON));
        album.put("venue", entity(schema("locationCreated"), Kind.PLACE));

        Map<String, Field> person = fields(Map.ofEntries(
                Map.entry("name", text(schema("alternateName"))),
                Map.entry("title1", text(schema("alternateName"))),
                Map.entry("image1", image()),
                Map.entry("signature", new Field(ont("signatureImage"), ValueType.IMAGE, null)),
                Map.entry("born", date(schema("birthDate"))),
                Map.entry("birthplace", entity(schema("birthPlace"), Kind.PLACE)),
                Map.entry("died", date(schema("deathDate"))),
                Map.entry("place_of_death", entity(schema("deathPlace"), Kind.PLACE)),
                Map.entry("gender", text(schema("gender"))),
                Map.entry("occupations", text(schema("jobTitle"))),
                Map.entry("years_active", text(ont("yearsActive"))),
                Map.entry("genres", entity(schema("genre"), Kind.GENRE)),
                Map.entry("labels", entity(schema("recordLabel"), Kind.ORGANIZATION)),
                Map.entry("instruments", text(ont("instrument"))),
                Map.entry("hair_color", text(ont("hairColor"))),
                Map.entry("eye_color", text(ont("eyeColor"))),
                Map.entry("height", text(schema("height"))),
                Map.entry("spouse", entity(schema("spouse"), Kind.PERSON)),
                Map.entry("children", integer(ont("numberOfChildren"))),
                Map.entry("alma_mater", text(schema("alumniOf"))),
                // Faute de frappe presente dans le wiki.
                Map.entry("alma_master", text(schema("alumniOf"))),
                Map.entry("member_of", entity(schema("memberOf"), Kind.GROUP)),
                Map.entry("formerly_of", entity(ont("formerMemberOf"), Kind.GROUP)),
                Map.entry("works", text(ont("works")))));

        Map<String, Field> band = fields(Map.of(
                "image1", image(),
                "members", entity(schema("member"), Kind.PERSON),
                "origin", entity(schema("foundingLocation"), Kind.PLACE),
                "genres", entity(schema("genre"), Kind.GENRE),
                "years_active", text(ont("yearsActive")),
                "labels", entity(schema("recordLabel"), Kind.ORGANIZATION),
                "works", text(ont("works"))));

        Map<String, Field> movie = fields(Map.ofEntries(
                Map.entry("image1", image()),
                Map.entry("directed_by", entity(schema("director"), Kind.PERSON)),
                Map.entry("produced_by", entity(schema("producer"), Kind.PERSON)),
                Map.entry("written_by", entity(schema("author"), Kind.PERSON)),
                Map.entry("starring", entity(schema("actor"), Kind.PERSON)),
                Map.entry("music_by", entity(schema("musicBy"), Kind.PERSON)),
                Map.entry("cinematography", entity(ont("cinematographer"), Kind.PERSON)),
                Map.entry("edited_by", entity(schema("editor"), Kind.PERSON)),
                Map.entry("production_companies", entity(schema("productionCompany"), Kind.ORGANIZATION)),
                Map.entry("distributed_by", entity(ont("distributor"), Kind.ORGANIZATION)),
                Map.entry("released", date(schema("datePublished"))),
                Map.entry("length", duration()),
                Map.entry("country", entity(schema("countryOfOrigin"), Kind.PLACE)),
                Map.entry("language", text(schema("inLanguage"))),
                Map.entry("box_office", text(ont("boxOffice")))));

        Map<String, Field> series = fields(Map.ofEntries(
                Map.entry("image1", image()),
                Map.entry("genre", entity(schema("genre"), Kind.GENRE)),
                Map.entry("starring", entity(schema("actor"), Kind.PERSON)),
                Map.entry("country_of_origin", entity(schema("countryOfOrigin"), Kind.PLACE)),
                Map.entry("original_language", text(schema("inLanguage"))),
                Map.entry("no._of_seasons", integer(schema("numberOfSeasons"))),
                Map.entry("no._of_episodes", integer(schema("numberOfEpisodes"))),
                Map.entry("executive_producers", entity(schema("producer"), Kind.PERSON)),
                Map.entry("running_time", duration()),
                Map.entry("production_company", entity(schema("productionCompany"), Kind.ORGANIZATION)),
                Map.entry("network", entity(ont("network"), Kind.ORGANIZATION)),
                Map.entry("release", date(schema("datePublished")))));

        Map<String, Field> tour = fields(Map.ofEntries(
                Map.entry("title1", text(schema("alternateName"))),
                Map.entry("image1", image()),
                Map.entry("start_date", date(schema("startDate"))),
                Map.entry("end_date", date(schema("endDate"))),
                Map.entry("legs", integer(ont("numberOfLegs"))),
                Map.entry("no._of_shows", text(ont("numberOfShows"))),
                Map.entry("box_office", text(ont("boxOffice"))),
                Map.entry("attendance", text(ont("attendance"))),
                Map.entry("location", entity(schema("location"), Kind.PLACE)),
                Map.entry("venue", entity(schema("location"), Kind.PLACE)),
                Map.entry("associated_album", entity(ont("associatedAlbum"), Kind.ALBUM))));

        Map<String, Field> channel = fields(Map.of(
                "name", text(schema("alternateName")),
                "title1", text(schema("alternateName")),
                "image1", image(),
                "handle", text(ont("handle")),
                "date_joined", date(schema("dateCreated")),
                "number_of_videos", integer(ont("numberOfVideos")),
                // Widget HTML et titres de videos : rien d'exploitable.
                "subscribers", ignore(),
                "image2", ignore(),
                "image3", ignore()));

        String recordingType = schema("MusicRecording");
        Map<String, Infobox> templates = Map.ofEntries(
                Map.entry("song", new Infobox(recordingType, recording)),
                Map.entry("song/single", new Infobox(recordingType, recording)),
                Map.entry("single", new Infobox(ont("Single"), recording)),
                Map.entry("studio album", new Infobox(ont("StudioAlbum"), album)),
                Map.entry("live album", new Infobox(ont("LiveAlbum"), album)),
                Map.entry("demo album", new Infobox(ont("DemoAlbum"), album)),
                Map.entry("video album", new Infobox(ont("VideoAlbum"), album)),
                Map.entry("artist", new Infobox(schema("Person"), person)),
                Map.entry("band", new Infobox(schema("MusicGroup"), band)),
                Map.entry("movie", new Infobox(schema("Movie"), movie)),
                Map.entry("tv series", new Infobox(schema("TVSeries"), series)),
                Map.entry("world tour", new Infobox(ont("ConcertTour"), tour)),
                Map.entry("youtube channel", new Infobox(ont("YouTubeChannel"), channel)));

        List<CategoryType> categories = List.of(
                new CategoryType("Disambiguations", ont("Disambiguation")),
                new CategoryType("Compilation albums", ont("CompilationAlbum")),
                new CategoryType("Bands", schema("MusicGroup")),
                new CategoryType("Singles", ont("Single")),
                new CategoryType("Songs", recordingType),
                new CategoryType("Albums", schema("MusicAlbum")),
                new CategoryType("Artists", schema("Person")),
                new CategoryType("People", schema("Person")),
                new CategoryType("Movies", schema("Movie")),
                new CategoryType("World Tours", ont("ConcertTour")));

        Map<String, String> synonyms = Map.ofEntries(
                Map.entry("Twain", "Shania Twain"),
                Map.entry("Eilleen Twain", "Shania Twain"),
                Map.entry("Robert John \"Mutt\" Lane", "Mutt Lange"),
                Map.entry("Robert John \"Mutt Lange\"", "Mutt Lange"),
                Map.entry("If You're Not In It Fot Love", "(If You're Not In It for Love) I'm Outta Here!"),
                Map.entry("Polygram", "PolyGram"),
                Map.entry("Ron Aneillo", "Ron Aniello"),
                Map.entry("Zachary Dowes", "Zachary Dawes"),
                Map.entry("Beth McCarthy Miller", "Beth McCarthy-Miller"),
                Map.entry("Compass Point", "Compass Point Studios"),
                Map.entry("Windmill Lane", "Windmill Lane Studios"),
                Map.entry("Windmill Lane-Studios", "Windmill Lane Studios"),
                Map.entry("Mercury", "Mercury Records"),
                Map.entry("Republic", "Republic Records"),
                Map.entry("Reprise", "Reprise Records"),
                Map.entry("143", "143 Records"));

        return new WikiMapping(templates, categories, "Shania Twain", synonyms);
    }

    private static Map<String, Field> fields(Map<String, Field> fields) {
        return new HashMap<>(fields);
    }

    private static String schema(String term) {
        return Kg.SCHEMA + term;
    }

    private static String ont(String term) {
        return Kg.ONTOLOGY + term;
    }

    private static Field entity(String property, Kind kind) {
        return new Field(property, ValueType.ENTITY, kind);
    }

    private static Field text(String property) {
        return new Field(property, ValueType.TEXT, null);
    }

    private static Field date(String property) {
        return new Field(property, ValueType.DATE, null);
    }

    private static Field duration() {
        return new Field(schema("duration"), ValueType.DURATION, null);
    }

    private static Field integer(String property) {
        return new Field(property, ValueType.INTEGER, null);
    }

    private static Field image() {
        return new Field(schema("image"), ValueType.IMAGE, null);
    }

    private static Field ignore() {
        return new Field(null, ValueType.IGNORE, null);
    }
}
