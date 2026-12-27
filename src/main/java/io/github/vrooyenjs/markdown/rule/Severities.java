package io.github.vrooyenjs.markdown.rule;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * What a break of each rule does to the build, as set in the POM.
 *
 * @param byRule the severity of each rule
 */
public record Severities(Map<Rule, Severity> byRule) {

    /**
     * Holds the severities.
     *
     * @param byRule the severity of each rule
     */
    public Severities {
        byRule = Map.copyOf(byRule);
    }

    /**
     * Reads the settings.
     *
     * @param words the word of each rule: {@code fail}, {@code warn} or {@code off}, in any case
     * @return the severities
     * @throws IllegalArgumentException if a word is another one
     */
    public static Severities parse(Map<Rule, String> words) {
        Map<Rule, Severity> byRule = new EnumMap<>(Rule.class);
        words.forEach((rule, word) -> byRule.put(rule, parse(rule, word)));
        return new Severities(byRule);
    }

    /**
     * Reads one setting.
     *
     * @param rule the rule
     * @param word its word
     * @return the severity
     * @throws IllegalArgumentException if the word is a wrong one
     */
    private static Severity parse(Rule rule, String word) {
        return switch (word.strip().toLowerCase(Locale.ROOT)) {
            case "fail" -> Severity.FAIL;
            case "warn" -> Severity.WARN;
            case "off" -> Severity.OFF;
            default ->
                    throw new IllegalArgumentException(
                            rule.setting() + " must be fail, warn or off, but is " + word + ".");
        };
    }

    /**
     * What a break does to the build. A soft break never fails it.
     *
     * @param finding the break
     * @return the severity
     */
    public Severity of(Finding finding) {
        Severity severity = byRule.get(finding.rule());
        return severity == Severity.FAIL && finding.soft() ? Severity.WARN : severity;
    }
}
