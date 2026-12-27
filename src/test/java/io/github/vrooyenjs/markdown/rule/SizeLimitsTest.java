package io.github.vrooyenjs.markdown.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.vrooyenjs.markdown.read.Part;
import io.github.vrooyenjs.markdown.read.PartSize;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Covers when a part is too long, and what the break says. */
class SizeLimitsTest {

    /**
     * Checks one table.
     *
     * @param soft the soft limit on its rows
     * @param variance the variance
     * @param rows how many rows it has
     * @return the breaks
     */
    private static List<Finding> check(int soft, int variance, int rows) {
        return new SizeLimits(Map.of(Part.ROWS, soft), variance)
                .check(List.of(new PartSize(Part.ROWS, 9, rows)));
    }

    @Test
    void aPartAtItsSoftLimitIsRight() {
        assertThat(check(20, 10, 20)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"20, 10, 21", "20, 10, 22", "7, 10, 8", "1, 50, 2", "2000000000, 100, 2147483647"})
    void aPartUpToItsHardLimitIsASoftBreak(int soft, int variance, int rows) {
        assertThat(check(soft, variance, rows))
                .containsExactly(
                        new Finding(
                                Rule.TEXT_SIZE,
                                true,
                                9,
                                "has a table of "
                                        + rows
                                        + " rows; the soft limit is "
                                        + soft
                                        + "."));
    }

    @ParameterizedTest
    @CsvSource({"20, 10, 23, 22", "7, 10, 9, 8", "20, 0, 21, 20", "100, 7, 108, 107"})
    void aPartOverItsHardLimitIsAHardBreak(int soft, int variance, int rows, int hard) {
        assertThat(check(soft, variance, rows))
                .containsExactly(
                        new Finding(
                                Rule.TEXT_SIZE,
                                false,
                                9,
                                "has a table of "
                                        + rows
                                        + " rows; the hard limit is "
                                        + hard
                                        + "."));
    }

    @Test
    void aPartWithNoLimitIsRight() {
        assertThat(check(0, 10, 500)).isEmpty();
        assertThat(new SizeLimits(Map.of(), 10).check(List.of(new PartSize(Part.LIST, 1, 500))))
                .isEmpty();
    }

    @Test
    void eachPartHasItsOwnWords() {
        assertThat(Part.values())
                .extracting(part -> part.describe(2))
                .containsExactly(
                        "a paragraph of 2 words",
                        "a list item of 2 words",
                        "a list of 2 items",
                        "a table of 2 rows",
                        "a table of 2 columns",
                        "a table cell of 2 words",
                        "a section of 2 words");
    }

    @Test
    void aNegativeValueIsWrong() {
        assertThatThrownBy(() -> check(-1, 10, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("tableRows must be 0 or more, but is -1.");
        assertThatThrownBy(() -> check(1, -5, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("variance must be 0 or more, but is -5.");
    }
}
