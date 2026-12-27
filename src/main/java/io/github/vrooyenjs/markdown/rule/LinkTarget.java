package io.github.vrooyenjs.markdown.rule;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The file or folder in the project that a link points to.
 *
 * @param written the path as the link has it; empty if it points into its own file
 * @param path the path from the root, with {@code /}; empty for the root
 * @param heading the name after {@code #}, decoded; empty if there is none, or if the link shows
 *     the source of the file
 */
record LinkTarget(String written, String path, String heading) {

    /** The start of a web link: a scheme such as {@code https:}, or two slashes. */
    private static final Pattern WEB = Pattern.compile("[A-Za-z][A-Za-z0-9+.-]*:|//");

    /** The start of a query or a heading. */
    private static final Pattern PATH_END = Pattern.compile("[?#]");

    /** The name that stands for the folder above. */
    private static final String UP = "..";

    /** A query that makes GitHub show the source of a file, where {@code #L10} is a line. */
    private static final Pattern SOURCE = Pattern.compile("[^#]*?[?&]plain=1(?:[&#].*)?");

    /** Bytes such as {@code %20}. */
    private static final Pattern ENCODED = Pattern.compile("(?:%[0-9A-Fa-f]{2})++");

    /**
     * Finds what a link points to, as GitHub does.
     *
     * @param from the path of the file that has the link, from the root
     * @param destination the destination of the link
     * @return the target, or empty for a web link and for a link that leaves the root
     */
    static Optional<LinkTarget> of(String from, String destination) {
        if (WEB.matcher(destination).lookingAt()) {
            return Optional.empty();
        }
        String written = PATH_END.split(destination, 2)[0];
        int hash = destination.indexOf('#');
        boolean source = SOURCE.matcher(destination).matches();
        String heading = hash < 0 || source ? "" : decode(destination.substring(hash + 1));
        if (written.isEmpty()) {
            return Optional.of(new LinkTarget(written, from, heading));
        }
        String path = decode(written);
        String folder = from.substring(0, from.lastIndexOf('/') + 1);
        return normalize(path.startsWith("/") ? path : folder + path)
                .map(found -> new LinkTarget(written, found, heading));
    }

    /**
     * Decodes bytes such as {@code %20}. A {@code %} with no byte after it stays.
     *
     * @param text the text
     * @return the text, with the characters that the bytes stand for
     */
    private static String decode(String text) {
        return ENCODED.matcher(text)
                .replaceAll(found -> {
                    byte[] bytes = HexFormat.of().parseHex(found.group().replace("%", ""));
                    return Matcher.quoteReplacement(new String(bytes, StandardCharsets.UTF_8));
                });
    }

    /**
     * Works out each {@code .} and {@code ..} in a path.
     *
     * @param path the path from the root
     * @return the path without them, or empty if it leaves the root
     */
    private static Optional<String> normalize(String path) {
        Deque<String> names = new ArrayDeque<>();
        for (String name : path.split("/")) {
            if (UP.equals(name)) {
                if (names.pollLast() == null) {
                    return Optional.empty();
                }
            } else if (!name.isEmpty() && !".".equals(name)) {
                names.addLast(name);
            }
        }
        return Optional.of(String.join("/", names));
    }
}
