package semweb.map;

import semweb.Kg;

/** Nature attendue d'une valeur d'infobox qui designe une entite. */
public enum Kind {
    PERSON(Kg.SCHEMA + "Person", ""),
    GROUP(Kg.SCHEMA + "MusicGroup", ""),
    ORGANIZATION(Kg.SCHEMA + "Organization", ""),
    PLACE(Kg.SCHEMA + "Place", ""),
    STUDIO(Kg.ONTOLOGY + "RecordingStudio", ""),
    GENRE(Kg.SCHEMA + "DefinedTerm", "genre/"),
    SONG(Kg.SCHEMA + "MusicRecording", "", " (song)"),
    ALBUM(Kg.SCHEMA + "MusicAlbum", "", " (album)");

    /** Type donne a une entite citee qui n'a pas de page. */
    final String type;
    final String path;
    /** Suffixe d'homonymie a essayer en priorite : "Up!" designe ici "Up! (album)". */
    final String suffix;

    Kind(String type, String path) {
        this(type, path, null);
    }

    Kind(String type, String path, String suffix) {
        this.type = type;
        this.path = path;
        this.suffix = suffix;
    }
}
