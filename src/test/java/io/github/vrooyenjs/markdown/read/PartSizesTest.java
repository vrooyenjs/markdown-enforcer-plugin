package io.github.vrooyenjs.markdown.read;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Covers the size and the line of each kind of part. */
class PartSizesTest {

    /**
     * Measures the parts of one kind.
     *
     * @param part the kind
     * @param text the Markdown
     * @return the sizes, in order
     */
    private static List<PartSize> sizes(Part part, String text) {
        return Markdown.parse(text).sizes().stream().filter(size -> size.part() == part).toList();
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            textBlock =
                    """
                    One two three                   | 3
                    One - two & 3                   | 3
                    don't re-use a.b                | 3
                    [One two](a.md) `three four`    | 4
                    ![not this](a.png) one          | 1
                    **One** <b>two</b>              | 2
                    """)
    void theWordsAReaderSeesAreCounted(String text, int words) {
        assertThat(sizes(Part.PARAGRAPH, text))
                .containsExactly(new PartSize(Part.PARAGRAPH, 1, words));
    }

    @Test
    void aParagraphHasItsLineAndCountsOverLines() {
        assertThat(sizes(Part.PARAGRAPH, "# A\n\nOne\ntwo  \nthree\n\n> Four\n"))
                .containsExactly(
                        new PartSize(Part.PARAGRAPH, 3, 3), new PartSize(Part.PARAGRAPH, 7, 1));
    }

    @Test
    void anItemAndAListLeaveOutTheListsInThem() {
        String text = "- One two\n\n  three\n  - Four\n  - Five six\n- Seven\n- Eight\n";

        assertThat(sizes(Part.ITEM, text))
                .containsExactly(
                        new PartSize(Part.ITEM, 1, 3),
                        new PartSize(Part.ITEM, 4, 1),
                        new PartSize(Part.ITEM, 5, 2),
                        new PartSize(Part.ITEM, 6, 1),
                        new PartSize(Part.ITEM, 7, 1));
        assertThat(sizes(Part.LIST, text))
                .containsExactly(new PartSize(Part.LIST, 1, 3), new PartSize(Part.LIST, 4, 2));
        assertThat(sizes(Part.PARAGRAPH, text)).isEmpty();
    }

    @Test
    void aTableHasRowsColumnsAndCells() {
        String text = "Text\n\n| A | B |\n|---|---|\n| one two | `x` |\n| one | |\n";

        assertThat(sizes(Part.ROWS, text)).containsExactly(new PartSize(Part.ROWS, 3, 2));
        assertThat(sizes(Part.COLUMNS, text)).containsExactly(new PartSize(Part.COLUMNS, 3, 2));
        assertThat(sizes(Part.CELL, text))
                .contains(new PartSize(Part.CELL, 5, 2), new PartSize(Part.CELL, 6, 0));
    }

    @Test
    void aSectionHasTheTextAndListsUpToTheNextHeading() {
        String text =
                """
                Before

                # One
                Two words

                - Three more words

                | Not |
                |-----|
                | this |

                ```
                nor this
                ```

                <h2>HTML</h2>

                > Quote
                ## Last
                """;

        assertThat(sizes(Part.SECTION, text))
                .containsExactly(
                        new PartSize(Part.SECTION, 1, 1),
                        new PartSize(Part.SECTION, 3, 5),
                        new PartSize(Part.SECTION, 16, 1),
                        new PartSize(Part.SECTION, 19, 0));
    }
}
