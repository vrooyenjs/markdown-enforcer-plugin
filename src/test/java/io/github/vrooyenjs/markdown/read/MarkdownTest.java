package io.github.vrooyenjs.markdown.read;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.commonmark.ext.gfm.tables.TableRow;
import org.commonmark.node.Document;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.Heading;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Covers what the parser tells the rules: the line of each part, and if a code block is closed. */
class MarkdownTest {

    /**
     * Finds the parts of one type.
     *
     * @param <T> the type
     * @param node the part to look in
     * @param type the type
     * @return the parts, in order
     */
    private static <T extends Node> List<T> find(Node node, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Node child = node.getFirstChild(); child != null; child = child.getNext()) {
            if (type.isInstance(child)) {
                found.add(type.cast(child));
            }
            found.addAll(find(child, type));
        }
        return found;
    }

    /**
     * Finds the lines of the parts of one type.
     *
     * @param text the Markdown
     * @param type the type
     * @return the lines, in order
     */
    private static List<Integer> lines(String text, Class<? extends Node> type) {
        return find(Markdown.parse(text).tree(), type).stream().map(Markdown::lineOf).toList();
    }

    @Test
    void aLinkHasItsLine() {
        String text =
                """
                Text and
                [one](a.md), then
                [two][ref].

                - A list
                  - with [three](c.md)

                > A quote
                > with [four](d.md)

                | A | B |
                |---|---|
                | x | [five](e.md) |

                [ref]: b.md
                """;

        assertThat(lines(text, Link.class)).containsExactly(2, 3, 6, 9, 13);
        assertThat(find(Markdown.parse(text).tree(), Link.class))
                .extracting(Link::getDestination)
                .containsExactly("a.md", "b.md", "c.md", "d.md", "e.md");
    }

    @Test
    void anImageHasItsLine() {
        assertThat(lines("Text\n![logo](logo.png)\n", Image.class)).containsExactly(2);
    }

    @Test
    void aLinkInCodeOrInACommentIsNotALink() {
        String text = "`[a](a.md)`\n\n```\n[b](b.md)\n```\n\n<!-- [c](c.md) -->\n";

        assertThat(lines(text, Link.class)).isEmpty();
    }

    @Test
    void aHeadingHasItsLine() {
        assertThat(lines("# One\n\nTwo\n---\n\n### Three\n", Heading.class))
                .containsExactly(1, 3, 6);
    }

    @Test
    void aCodeBlockHasItsLineAndSaysIfItIsClosed() {
        String text = "```\na\n```\n\n~~~~\nb\n~~~\n";

        assertThat(lines(text, FencedCodeBlock.class)).containsExactly(1, 5);
        assertThat(find(Markdown.parse(text).tree(), FencedCodeBlock.class))
                .extracting(block -> block.getClosingFenceLength() != null)
                .containsExactly(true, false);
    }

    @Test
    void aTableRowHasItsLineWithAnyCountOfCells() {
        String text = "| A | B |\n|---|---|\n| 1 |\n| 1 | 2 | 3 |\n";

        assertThat(lines(text, TableRow.class)).containsExactly(1, 3, 4);
    }

    @Test
    void aPartThatTheParserDidNotReadHasNoLine() {
        assertThat(Markdown.lineOf(new Document())).isZero();
    }

    @Test
    void aFileIsReadWithoutItsByteOrderMark(@TempDir Path root) throws IOException {
        Path file = root.resolve("a.md");
        Files.writeString(file, "\uFEFF# Title\r\n");

        assertThat(find(Markdown.read(file).tree(), Heading.class)).hasSize(1);
    }

    @Test
    void theLinksAndImagesComeInOrder() {
        String text =
                "# [a](a.md)\n\n[![b](b.png)](b.md)\n\n- [c][ref]\n\n[ref]: c.md\n[no]: d.md\n";

        assertThat(Markdown.parse(text).links())
                .containsExactly(
                        new MarkdownLink(1, "a.md"),
                        new MarkdownLink(3, "b.md"),
                        new MarkdownLink(3, "b.png"),
                        new MarkdownLink(5, "c.md"));
    }

    @Test
    void frontMatterIsSkippedAndTheLinesKeepTheirNumbers() {
        String text = "--- \r\nsee: \"[a](a.md)\"\r\n---\r\n[b](b.md)\r\n";

        assertThat(Markdown.parse(text).links()).containsExactly(new MarkdownLink(4, "b.md"));
    }

    @Test
    void aLineAtTheStartWithNoSecondOneIsNotFrontMatter() {
        assertThat(lines("---\n[a](a.md)\n", Link.class)).containsExactly(2);
        assertThat(lines("[a](a.md)\n\n---\n[b](b.md)\n---\n", Link.class)).containsExactly(1, 4);
        assertThat(lines("", Link.class)).isEmpty();
    }

    @Test
    void onlyACodeBlockWithNoEndIsUnclosed() {
        assertThat(Markdown.parse("```\na\n```\n\n~~~\nb\n~~~~\n\n    c\n").unclosedCode())
                .isEmpty();
        assertThat(Markdown.parse("Text\n\n````\na\n```\n").unclosedCode()).containsExactly(3);
        assertThat(Markdown.parse("```\na\n~~~\n").unclosedCode()).containsExactly(1);
        assertThat(Markdown.parse("- ```\n  a\n\nText\n").unclosedCode()).containsExactly(1);
    }

    @Test
    void theHeadingsHaveTheirLevels() {
        assertThat(Markdown.parse("# One\n\nTwo\n---\n\n<h3>HTML</h3>\n\n> #### Four\n").headings())
                .containsExactly(
                        new HeadingLine(1, 1), new HeadingLine(3, 2), new HeadingLine(8, 4));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = ';',
            quoteCharacter = '"',
            textBlock =
                    """
                    | 1 | 2 | 3 |     ; 3
                    | 1 | 2           ; 2
                    1 | 2 | 3         ; 3
                    | 1 |             ; 1
                    | 1 | 2 | 3 | 4 | ; 4
                    | 1 |  | 3 |      ; 3
                    || 2 | 3 |        ; 3
                    | 1 \\| 1 | 2 |   ; 2
                    | 1 | 2 \\|       ; 2
                    | `1 | 2` |       ; 2
                    """)
    void theCellsOfARowAreCounted(String row, int cells) {
        String table = "| A | B | C |\n|---|---|---|\n" + row + "\n";

        assertThat(Markdown.parse(table).rows()).containsExactly(new RowCells(3, cells, 3));
    }

    @Test
    void aRowIsCountedInAQuoteAndAfterFrontMatter() {
        String text = "---\r\na: b\r\n---\r\n> | A |\r\n> |---|\r\n> | 1 | 2 |\r\n";

        assertThat(Markdown.parse(text).rows()).containsExactly(new RowCells(6, 2, 1));
    }

    @Test
    void aFootnoteIsNotALinkButItsTextCanHoldOne() {
        String text =
                """
                One[^1], two[^n] and [^1](first.md).

                [^1]: Deprecated.
                [^n]: See "the guide"
                [^b]: See [b](second.md).
                """;
        assertThat(Markdown.parse(text).links())
                .containsExactly(new MarkdownLink(1, "first.md"), new MarkdownLink(5, "second.md"));
    }
}
