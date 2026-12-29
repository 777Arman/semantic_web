package semweb.wiki;

import java.util.List;

/**
 * Un article tel que renvoye par {@code action=parse}.
 *
 * @param links titres des articles existants lies depuis la page
 */
public record WikiPage(String title, String parseTree, List<String> links, List<String> images,
                       List<String> categories, List<String> externalLinks) {
}
