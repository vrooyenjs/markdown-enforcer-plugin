package io.github.vrooyenjs.markdown.rule;

/** The rules, each with the setting that says what a break of it does. */
public enum Rule {
    /** A link or image points to a file or folder that exists. */
    MISSING_FILE("missingFile"),
    /** A link points to a heading that exists. */
    MISSING_HEADING("missingHeading"),
    /** A fenced code block is closed. */
    UNCLOSED_CODE("unclosedCode"),
    /** A table row has as many cells as its header. */
    TABLE_CELLS("tableCells"),
    /** A heading is at most one level below the one before it. */
    HEADING_LEVEL("headingLevel"),
    /** Text has a heading above it. */
    SECTION_HEADING("sectionHeading"),
    /** A paragraph, list, table or section is not too long. */
    TEXT_SIZE("textSize");

    /** The setting. */
    private final String name;

    /**
     * Makes a rule.
     *
     * @param name the setting
     */
    Rule(String name) {
        this.name = name;
    }

    /**
     * The setting that says what a break of the rule does.
     *
     * @return for example {@code missingFile}
     */
    public String setting() {
        return name;
    }
}
