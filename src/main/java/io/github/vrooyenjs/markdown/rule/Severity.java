package io.github.vrooyenjs.markdown.rule;

/** What a break of a rule does to the build. */
public enum Severity {
    /** Nothing: the rule is off. */
    OFF,
    /** Logs a warning; the build goes on. */
    WARN,
    /** Fails the build. */
    FAIL
}
