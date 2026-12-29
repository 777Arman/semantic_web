package semweb.map;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Nettoyage des valeurs en wikitexte. */
public final class Values {

    /** @param target cible du lien wiki, ou null si la valeur n'est pas un lien */
    public record Mention(String target, String label) {
    }

    public record Date(String lexical, boolean yearOnly) {
    }

    // Couvre aussi les fautes presentes dans le wiki : "<br<", ">br>", "<r>" et "<" isole.
    private static final Pattern LINE_BREAK =
            Pattern.compile("(?i)<\\s*/?\\s*br\\s*/?\\s*>?|<\\s*r\\s*>|>\\s*br\\s*>|<(?![^<>]*>)|\\n");
    // "}" tolere a la place de "|" : autre faute de frappe du wiki.
    private static final Pattern LINK = Pattern.compile("\\[\\[([^\\[\\]|}]+)(?:[|}]([^\\[\\]]*))?]]");
    private static final Pattern INVISIBLE = Pattern.compile("[\u00AD\u200B-\u200F\u2060\uFEFF]");
    private static final Pattern FOOTNOTE = Pattern.compile("(?<!\\[)\\[\\d+](?!])");
    private static final Pattern QUOTED = Pattern.compile("[\"\u201C](.+)[\"\u201D]");
    private static final Pattern EXTERNAL_LINK = Pattern.compile("\\[https?://[^\\s\\]]+\\s*([^\\]]*)]");
    private static final Pattern TEMPLATE = Pattern.compile("\\{\\{[^{}]*}}");
    private static final Pattern TAG = Pattern.compile("</?[a-zA-Z][^>]*>");

    private static final List<String> MONTHS = List.of("january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december");
    private static final String MONTH = "(" + String.join("|", MONTHS) + ")";
    private static final Pattern MONTH_DAY_YEAR =
            Pattern.compile("(?i)\\b" + MONTH + "\\s+(\\d{1,2}),?\\s+(\\d{4})\\b");
    private static final Pattern DAY_MONTH_YEAR =
            Pattern.compile("(?i)\\b(\\d{1,2})\\s+" + MONTH + ",?\\s+(\\d{4})\\b");
    private static final Pattern YEAR = Pattern.compile("(19|20)\\d{2}");
    private static final Pattern CLOCK = Pattern.compile("(?<![\\d:])(?:(\\d{1,2}):)?(\\d{1,3}):([0-5]\\d)(?![\\d:])");
    private static final Pattern MINUTES = Pattern.compile("(?i)\\b(\\d+)\\s*min(ute)?s?\\b");

    private Values() {
    }

    /** Decoupe une valeur sur les retours a la ligne, sans encore retirer les liens. */
    public static List<String> split(String raw) {
        return Arrays.stream(LINE_BREAK.split(raw))
                .map(item -> item.replaceAll("^[\\s*•<>]+|[\\s,;<>\\[]+$", ""))
                .filter(item -> !plain(item).isEmpty())
                .toList();
    }

    /** Texte lisible : sans liens, templates, balises ni mise en forme. */
    public static String plain(String wikitext) {
        String text = removeTemplates(wikitext.replaceAll("(?s)<!--.*?-->", ""));
        text = FOOTNOTE.matcher(INVISIBLE.matcher(text).replaceAll("")).replaceAll("").replace('\u00A0', ' ');
        text = LINK.matcher(text).replaceAll(m -> Matcher.quoteReplacement(
                m.group(2) == null ? m.group(1) : m.group(2)));
        text = EXTERNAL_LINK.matcher(text).replaceAll("$1");
        text = TAG.matcher(text).replaceAll("");
        return text.replaceAll("'{2,}", "").replace("&nbsp;", " ").replaceAll("\\s+", " ").strip();
    }

    public static Mention mention(String item) {
        Matcher link = LINK.matcher(removeTemplates(item));
        String target = link.find()
                ? INVISIBLE.matcher(link.group(1)).replaceAll("").replace('_', ' ').replaceAll("#.*", "").strip()
                : null;
        String label = plain(item);
        Matcher quoted = QUOTED.matcher(label);
        return new Mention(target, quoted.matches() ? quoted.group(1).strip() : label);
    }

    /** Premiere date de l'element ; vide si elle est absente ou mal ecrite. */
    public static Optional<Date> date(String item) {
        String text = plain(item);
        Matcher m = MONTH_DAY_YEAR.matcher(text);
        if (m.find()) {
            return day(m.group(3), m.group(1), m.group(2));
        }
        m = DAY_MONTH_YEAR.matcher(text);
        if (m.find()) {
            return day(m.group(3), m.group(2), m.group(1));
        }
        return YEAR.matcher(text).matches() ? Optional.of(new Date(text, true)) : Optional.empty();
    }

    private static Optional<Date> day(String year, String month, String day) {
        try {
            LocalDate date = LocalDate.of(Integer.parseInt(year), MONTHS.indexOf(month.toLowerCase()) + 1,
                    Integer.parseInt(day));
            return Optional.of(new Date(date.toString(), false));
        } catch (DateTimeException e) {
            return Optional.empty();
        }
    }

    /** Durees au format xsd:duration, depuis "h:mm:ss", "mm:ss" ou "90 minutes". */
    public static List<String> durations(String item) {
        String text = plain(item);
        List<String> durations = new ArrayList<>();
        Matcher clock = CLOCK.matcher(text);
        while (clock.find()) {
            String hours = clock.group(1) == null ? "" : Integer.parseInt(clock.group(1)) + "H";
            durations.add("PT" + hours + Integer.parseInt(clock.group(2)) + "M"
                    + Integer.parseInt(clock.group(3)) + "S");
        }
        Matcher minutes = MINUTES.matcher(text);
        while (durations.isEmpty() && minutes.find()) {
            durations.add("PT" + Integer.parseInt(minutes.group(1)) + "M");
        }
        return durations;
    }

    private static String removeTemplates(String text) {
        String previous;
        do {
            previous = text;
            text = TEMPLATE.matcher(text).replaceAll("");
        } while (!text.equals(previous));
        return text;
    }
}
