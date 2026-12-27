package io.github.vrooyenjs.markdown.rule;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.vrooyenjs.markdown.read.Markdown;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Covers the rules on code blocks, tables and heading levels, and what each break says. */
class StructureTest {

    @TempDir private Path root;

    /**
     * Checks a text.
     *
     * @param text the Markdown
     * @return the breaks
     * @throws IOException if its file cannot be written
     */
    private List<Finding> check(String text) throws IOException {
        return Structure.check(Markdown.read(Files.writeString(root.resolve("a.md"), text)));
    }

    @Test
    void anUnclosedCodeBlockBreaksARule() throws IOException {
        assertThat(check("# A\n\n```\ncode\n"))
                .containsExactly(
                        new Finding(
                                Rule.UNCLOSED_CODE, 3, "opens a code block that is never closed."));
    }

    @Test
    void aRowThatDoesNotFitItsHeaderBreaksARule() throws IOException {
        assertThat(check("# A\n| A | B |\n|---|---|\n| 1 |\n| 1 | 2 |\n| 1 | 2 | 3 |\n"))
                .containsExactly(
                        new Finding(Rule.TABLE_CELLS, 4, "has 1 cell; the table header has 2."),
                        new Finding(Rule.TABLE_CELLS, 6, "has 3 cells; the table header has 2."));
    }

    @Test
    void aHeadingThatSkipsALevelBreaksARule() throws IOException {
        assertThat(check("## A\n### B\n# C\n### D\n#### E\n"))
                .containsExactly(
                        new Finding(
                                Rule.HEADING_LEVEL, 4, "goes from heading level 1 to level 3."));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "Text\n\n# A\n",
                "Text\n",
                "- Text\n\n# A\n",
                "> Text\n",
                "| A |\n|---|\n| 1 |\n\n# A\n"
            })
    void textWithNoHeadingAboveItBreaksARule(String text) throws IOException {
        assertThat(check("\n" + text))
                .containsExactly(
                        new Finding(Rule.SECTION_HEADING, 2, "has text with no heading above it."));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "# A\n\nText\n",
                "![logo](a.png) [![badge](b.svg)](b.md)\n\n# A\n\nText\n",
                "<h1 align=\"center\">A</h1>\n\nText\n",
                "<!-- A comment -->\n\n# A\n\nText\n",
                "```\ncode\n```\n"
            })
    void aFileThatStartsWithAHeadingOrAnImageIsRight(String text) throws IOException {
        assertThat(check(text)).isEmpty();
    }
}
