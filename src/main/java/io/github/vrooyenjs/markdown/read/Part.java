package io.github.vrooyenjs.markdown.read;

import java.util.Locale;

/** The parts of a file that have a size. */
public enum Part {
    /** A paragraph that is not in a list. */
    PARAGRAPH("paragraphWords", "a paragraph of %d words"),
    /** An item of a list, without the lists in it. */
    ITEM("itemWords", "a list item of %d words"),
    /** A list, without the lists in it. */
    LIST("listItems", "a list of %d items"),
    /** The rows of a table, without its header. */
    ROWS("tableRows", "a table of %d rows"),
    /** The columns of a table. */
    COLUMNS("tableColumns", "a table of %d columns"),
    /** A cell of a table. */
    CELL("cellWords", "a table cell of %d words"),
    /** The paragraphs and lists from one heading to the next. */
    SECTION("sectionWords", "a section of %d words");

    /** The setting that limits it. */
    private final String limitedBy;

    /** What a message calls it, with {@code %d} for its size. */
    private final String phrase;

    /**
     * Makes a part.
     *
     * @param limitedBy the setting that limits it
     * @param phrase what a message calls it, with {@code %d} for its size
     */
    Part(String limitedBy, String phrase) {
        this.limitedBy = limitedBy;
        this.phrase = phrase;
    }

    /**
     * The setting that limits the part.
     *
     * @return for example {@code paragraphWords}
     */
    public String setting() {
        return limitedBy;
    }

    /**
     * Describes a part of some size.
     *
     * @param size the size
     * @return for example {@code a paragraph of 140 words}
     */
    public String describe(int size) {
        return String.format(Locale.ROOT, phrase, size);
    }
}
