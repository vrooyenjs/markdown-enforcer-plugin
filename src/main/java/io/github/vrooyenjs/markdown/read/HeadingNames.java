package io.github.vrooyenjs.markdown.read;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.commonmark.node.Heading;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Node;

/** Makes the names that a link can point to in a file, as GitHub does. */
final class HeadingNames {

    /** The characters that a name does not keep. */
    private static final Pattern DROPPED =
            Pattern.compile("[^\\p{IsAlphabetic}\\p{M}\\p{Nd}\\p{Pc} -]");

    /** An HTML comment. One with no end goes on to the end of the text. */
    private static final Pattern COMMENT = Pattern.compile("<!--.*?(?:-->|\\z)", Pattern.DOTALL);

    /** An HTML {@code <a>} with its attributes. */
    private static final Pattern ANCHOR =
            Pattern.compile("<a(\\s[^>]*+)>", Pattern.CASE_INSENSITIVE);

    /** An attribute that names an {@code <a>}. Its value is in one of the three groups. */
    private static final Pattern NAME =
            Pattern.compile(
                    "\\s(?:id|name)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"']+))",
                    Pattern.CASE_INSENSITIVE);

    /** A heading written in HTML. */
    private static final Pattern HEADING =
            Pattern.compile(
                    "<h([1-6])(?:\\s[^>]*+)?>(.*?)</h\\1\\s*>",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** The start of a heading written in HTML. */
    private static final Pattern HEADING_START =
            Pattern.compile("<h[1-6][\\s>]", Pattern.CASE_INSENSITIVE);

    /** A tag, or a character such as {@code &amp;}. No name keeps one of these. */
    private static final Pattern MARKUP = Pattern.compile("<[^>]*+>|&#?\\w+;");

    /** The names, so far. */
    private final Set<String> names = new HashSet<>();

    /** How many headings have each name, before a number is added. */
    private final Map<String, Integer> counts = new HashMap<>();

    /** Starts with no names. */
    private HeadingNames() {}

    /**
     * Finds the names in a file: those of its headings, in Markdown and in HTML, and the {@code id}
     * and {@code name} of each HTML {@code <a>}.
     *
     * @param document the parts of the file
     * @return the names
     */
    static Set<String> of(Node document) {
        HeadingNames found = new HeadingNames();
        for (Node node = document; node != null; node = Markdown.after(node)) {
            if (node instanceof Heading heading) {
                found.addHeading(nameOf(PlainText.of(heading)));
            } else if (node instanceof HtmlBlock html) {
                found.addHeadings(html.getLiteral());
                found.addAnchors(html.getLiteral());
            } else if (node instanceof HtmlInline html) {
                found.addAnchors(html.getLiteral());
            }
        }
        return Set.copyOf(found.names);
    }

    /**
     * Whether a part is a heading, in Markdown or in HTML.
     *
     * @param node the part
     * @return true if it is one, or is HTML that has one
     */
    static boolean isHeading(Node node) {
        return node instanceof Heading
                || node instanceof HtmlBlock html
                        && HEADING_START
                                .matcher(COMMENT.matcher(html.getLiteral()).replaceAll(""))
                                .find();
    }

    /**
     * Adds the name of a heading. The second one with the same name ends in {@code -1}.
     *
     * @param name the name, with no number
     */
    private void addHeading(String name) {
        int before = counts.merge(name, 1, Integer::sum) - 1;
        names.add(before == 0 ? name : name + "-" + before);
    }

    /**
     * Adds the name of each HTML heading that is not in a comment.
     *
     * @param html the HTML
     */
    private void addHeadings(String html) {
        Matcher heading = HEADING.matcher(COMMENT.matcher(html).replaceAll(""));
        while (heading.find()) {
            addHeading(nameOf(MARKUP.matcher(heading.group(2)).replaceAll("")));
        }
    }

    /**
     * Adds the names of each {@code <a>} that is not in a comment.
     *
     * @param html the HTML
     */
    private void addAnchors(String html) {
        Matcher anchor = ANCHOR.matcher(COMMENT.matcher(html).replaceAll(""));
        while (anchor.find()) {
            Matcher name = NAME.matcher(anchor.group(1));
            while (name.find()) {
                for (int group : List.of(1, 2, 3)) {
                    if (name.group(group) != null) {
                        names.add(name.group(group));
                    }
                }
            }
        }
    }

    /**
     * Makes the name of a heading.
     *
     * @param text its plain text
     * @return for example {@code whats-new} for {@code What's new?}
     */
    static String nameOf(String text) {
        return DROPPED.matcher(text.toLowerCase(Locale.ROOT)).replaceAll("").replace(' ', '-');
    }
}
