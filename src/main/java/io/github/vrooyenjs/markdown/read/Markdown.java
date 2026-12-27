package io.github.vrooyenjs.markdown.read;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.commonmark.ext.footnotes.FootnotesExtension;
import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.ext.gfm.tables.TableHead;
import org.commonmark.ext.gfm.tables.TableRow;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.Heading;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SourceSpan;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;

/** A Markdown file, with the tables and footnotes of GitHub. Each part knows its line. */
public final class Markdown {

    /** The parser. It holds no state, so all files share it. */
    private static final Parser PARSER =
            Parser.builder()
                    .extensions(List.of(TablesExtension.create(), FootnotesExtension.create()))
                    .includeSourceSpans(IncludeSourceSpans.BLOCKS_AND_INLINES)
                    .build();

    /** A bar that splits two cells: one with no backslash before it. */
    private static final Pattern BAR = Pattern.compile("(?<!\\\\)\\|");

    /** The line before and after front matter. */
    private static final String FRONT_MATTER = "---";

    /** The text, with no front matter. */
    private final String text;

    /** The parts of the text, as a tree. */
    private final Node document;

    /**
     * Reads a text.
     *
     * @param text the text, with no front matter
     */
    private Markdown(String text) {
        this.text = text;
        this.document = PARSER.parse(text);
    }

    /**
     * Reads a file.
     *
     * @param file the file
     * @return what is in it
     * @throws IOException if it cannot be read
     */
    public static Markdown read(Path file) throws IOException {
        return parse(TextFile.read(file));
    }

    /**
     * Reads a text.
     *
     * @param text the text
     * @return what is in it
     */
    static Markdown parse(String text) {
        return new Markdown(withoutFrontMatter(text));
    }

    /**
     * Makes each line of the front matter empty, so that the other lines keep their numbers.
     *
     * @param text the text
     * @return the text, with no front matter
     */
    private static String withoutFrontMatter(String text) {
        List<String> lines = text.lines().toList();
        if (lines.isEmpty() || !isFrontMatterLine(lines.get(0))) {
            return text;
        }
        for (int at = 1; at < lines.size(); at++) {
            if (isFrontMatterLine(lines.get(at))) {
                int next = at + 1;
                return "\n".repeat(next) + String.join("\n", lines.subList(next, lines.size()));
            }
        }
        return text;
    }

    /**
     * Whether a line starts or ends front matter.
     *
     * @param line the line
     * @return true for {@code ---}, with or without spaces after it
     */
    private static boolean isFrontMatterLine(String line) {
        return FRONT_MATTER.equals(line.stripTrailing());
    }

    /**
     * Finds the links and images. One in code or in an HTML comment is not a link.
     *
     * @return the links and images, in order
     */
    public List<MarkdownLink> links() {
        List<MarkdownLink> links = new ArrayList<>();
        for (Node node = document; node != null; node = after(node)) {
            if (node instanceof Link link) {
                links.add(new MarkdownLink(lineOf(link), link.getDestination()));
            } else if (node instanceof Image image) {
                links.add(new MarkdownLink(lineOf(image), image.getDestination()));
            }
        }
        return links;
    }

    /**
     * Finds the fenced code blocks that are never closed.
     *
     * @return the line of the fence of each one, in order
     */
    public List<Integer> unclosedCode() {
        List<Integer> lines = new ArrayList<>();
        for (Node node = document; node != null; node = after(node)) {
            if (node instanceof FencedCodeBlock code && code.getClosingFenceLength() == null) {
                lines.add(lineOf(code));
            }
        }
        return lines;
    }

    /**
     * Finds the headings. One written in HTML is left out.
     *
     * @return the headings, in order
     */
    public List<HeadingLine> headings() {
        List<HeadingLine> headings = new ArrayList<>();
        for (Node node = document; node != null; node = after(node)) {
            if (node instanceof Heading heading) {
                headings.add(new HeadingLine(lineOf(heading), heading.getLevel()));
            }
        }
        return headings;
    }

    /**
     * Finds the rows of the tables, but not their headers.
     *
     * @return the rows, in order
     */
    public List<RowCells> rows() {
        List<RowCells> rows = new ArrayList<>();
        int headerCells = 0;
        for (Node node = document; node != null; node = after(node)) {
            if (node instanceof TableRow row) {
                int cells = cellsOf(row);
                if (row.getParent() instanceof TableHead) {
                    headerCells = cells;
                } else {
                    rows.add(new RowCells(lineOf(row), cells, headerCells));
                }
            }
        }
        return rows;
    }

    /**
     * Counts the cells of a row in the text, since the parser fills up or cuts a row to fit its
     * header.
     *
     * @param row the row
     * @return the count of cells
     */
    private int cellsOf(TableRow row) {
        SourceSpan span = row.getSourceSpans().get(0);
        int from = span.getInputIndex();
        String line = text.substring(from, from + span.getLength()).strip();
        Matcher bar = BAR.matcher(line);
        int cells = 1;
        while (bar.find()) {
            cells += bar.start() > 0 && bar.end() < line.length() ? 1 : 0;
        }
        return cells;
    }

    /**
     * Measures each part: the paragraphs, lists, tables and sections.
     *
     * @return the sizes
     */
    public List<PartSize> sizes() {
        return PartSizes.of(document);
    }

    /**
     * Finds text or a table with no heading above it.
     *
     * @return the line of the first one, or empty if there is none
     */
    public OptionalInt textWithNoHeading() {
        for (Node node = document; node != null; node = after(node)) {
            if (HeadingNames.isHeading(node)) {
                return OptionalInt.empty();
            }
            boolean text = node instanceof Paragraph && PlainText.words(node) > 0;
            if (text || node instanceof TableBlock) {
                return OptionalInt.of(lineOf(node));
            }
        }
        return OptionalInt.empty();
    }

    /**
     * Finds the names that a link can point to.
     *
     * @return the names, for example {@code getting-started}
     */
    Set<String> names() {
        return HeadingNames.of(document);
    }

    /**
     * The parts, for the tests of the parser.
     *
     * @return the parts, as a tree
     */
    Node tree() {
        return document;
    }

    /**
     * The part that comes after another one in the tree: its first child, or else the next part.
     *
     * @param node the part
     * @return the next part, or null after the last one
     */
    static Node after(Node node) {
        if (node.getFirstChild() != null) {
            return node.getFirstChild();
        }
        Node up = node;
        while (up != null && up.getNext() == null) {
            up = up.getParent();
        }
        return up == null ? null : up.getNext();
    }

    /**
     * The line that a part starts on.
     *
     * @param node the part
     * @return the line, from 1; 0 if the parser does not know it
     */
    static int lineOf(Node node) {
        List<SourceSpan> spans = node.getSourceSpans();
        return spans.isEmpty() ? 0 : spans.get(0).getLineIndex() + 1;
    }
}
