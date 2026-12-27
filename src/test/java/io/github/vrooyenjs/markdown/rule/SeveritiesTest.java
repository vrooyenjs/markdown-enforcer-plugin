package io.github.vrooyenjs.markdown.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Covers the words of the settings, and what they do to a break. */
class SeveritiesTest {

    @ParameterizedTest
    @CsvSource({
        "fail, FAIL, WARN",
        "warn, WARN, WARN",
        "off, OFF, OFF",
        "Fail, FAIL, WARN",
        "' OFF ', OFF, OFF"
    })
    void aWordSaysWhatABreakDoes(String word, Severity hard, Severity soft) {
        Severities severities = Severities.parse(Map.of(Rule.TEXT_SIZE, word));

        assertThat(severities.of(new Finding(Rule.TEXT_SIZE, 1, ""))).isEqualTo(hard);
        assertThat(severities.of(new Finding(Rule.TEXT_SIZE, true, 1, ""))).isEqualTo(soft);
    }

    @ParameterizedTest
    @ValueSource(strings = {"error", "true", ""})
    void anotherWordIsWrongAndTheMessageNamesTheSetting(String word) {
        Map<Rule, String> words = Map.of(Rule.TABLE_CELLS, word);

        assertThatThrownBy(() -> Severities.parse(words))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("tableCells must be fail, warn or off, but is " + word + ".");
    }

    @Test
    void eachRuleHasItsOwnSetting() {
        assertThat(Rule.values())
                .extracting(Rule::setting)
                .containsExactly(
                        "missingFile",
                        "missingHeading",
                        "unclosedCode",
                        "tableCells",
                        "headingLevel",
                        "sectionHeading",
                        "textSize");
    }
}
