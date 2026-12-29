package semweb.map;

import java.util.List;
import java.util.Map;

/**
 * Description declarative des infobox d'un wiki. Pour ajouter un wiki, il suffit d'ecrire
 * une nouvelle instance (voir {@link ShaniapediaMapping}).
 *
 * @param templates     correspondance par nom de template normalise
 * @param categoryTypes type d'une page sans infobox, par categorie, du plus precis au plus general
 * @param defaultArtist artiste suppose des chansons et albums du wiki
 * @param synonyms      variantes d'un nom (fautes, abreviations) vers le nom a retenir
 */
public record WikiMapping(Map<String, Infobox> templates, List<CategoryType> categoryTypes, String defaultArtist,
                          Map<String, String> synonyms) {

    public enum ValueType { ENTITY, TEXT, DATE, DURATION, INTEGER, IMAGE, IGNORE }

    /** @param property URI complete de la propriete ; @param kind seulement pour ENTITY */
    public record Field(String property, ValueType type, Kind kind) {
    }

    public record Infobox(String type, Map<String, Field> fields) {
    }

    public record CategoryType(String category, String type) {
    }
}
