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

    /** The tag that starts a heading in HTML, or the one that ends it, which has a group. */
    private static final Pattern HEADING_TAG =
            Pattern.compile("<(/)?h[1-6](?:\\s[^>]*+)?>", Pattern.CASE_INSENSITIVE);

    /** The start of a heading written in HTML. */
    private static final Pattern HEADING_START =
            Pattern.compile("<h[1-6][\\s>]", Pattern.CASE_INSENSITIVE);

    /** A tag, or a character such as {@code &amp;}. No name keeps one of these. */
    private static final Pattern MARKUP = Pattern.compile("<[^<>]*+>|&#?\\w+;");

    /** The names, so far. */
    private final Set<String> names = new HashSet<>();

    /** The last number added to each name of a heading. It is 0 if the name needs none. */
    private final Map<String, Integer> numbers = new HashMap<>();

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
                        && HEADING_START.matcher(withoutComments(html.getLiteral())).find();
    }

    /**
     * Adds the name of a heading. If another heading has it, the name gets the next free number,
     * such as {@code -1}.
     *
     * @param name the name, with no number
     */
    private void addHeading(String name) {
        String free = name;
        while (numbers.containsKey(free)) {
            free = name + "-" + numbers.merge(name, 1, Integer::sum);
        }
        numbers.put(free, 0);
        names.add(free);
    }

    /**
     * Adds the name of each HTML heading that is not in a comment. The next tag of a heading ends
     * it, as in a browser.
     *
     * @param html the HTML
     */
    private void addHeadings(String html) {
        String text = withoutComments(html);
        Matcher tag = HEADING_TAG.matcher(text);
        int from = -1;
        while (tag.find()) {
            if (from >= 0) {
                String heading = text.substring(from, tag.start());
                addHeading(nameOf(MARKUP.matcher(heading).replaceAll("")));
            }
            from = tag.group(1) == null ? tag.end() : -1;
        }
    }

    /**
     * Leaves out the comments of a text in HTML, and what comes after its last tag. So each search
     * for the end of a tag finds one, and a long text with no end stays fast to read.
     *
     * @param html the HTML
     * @return the rest of it
     */
    private static String withoutComments(String html) {
        String text = COMMENT.matcher(html).replaceAll("");
        return text.substring(0, text.lastIndexOf('>') + 1);
    }

    /**
     * Adds the names of each {@code <a>} that is not in a comment.
     *
     * @param html the HTML
     */
    private void addAnchors(String html) {
        Matcher anchor = ANCHOR.matcher(withoutComments(html));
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
