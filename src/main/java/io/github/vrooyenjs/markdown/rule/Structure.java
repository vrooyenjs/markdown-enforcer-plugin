package io.github.vrooyenjs.markdown.rule;

import io.github.vrooyenjs.markdown.read.HeadingLine;
import io.github.vrooyenjs.markdown.read.Markdown;
import io.github.vrooyenjs.markdown.read.RowCells;
import java.util.ArrayList;
import java.util.List;

/** The rules on code blocks, tables and headings. */
public final class Structure {

    /** Holds nothing: the class has only static methods. */
    private Structure() {}

    /**
     * Checks a file.
     *
     * @param markdown the file
     * @return the breaks, by rule
     */
    public static List<Finding> check(Markdown markdown) {
        List<Finding> findings = new ArrayList<>();
        for (int line : markdown.unclosedCode()) {
            findings.add(
                    new Finding(
                            Rule.UNCLOSED_CODE, line, "opens a code block that is never closed."));
        }
        for (RowCells row : markdown.rows()) {
            if (row.cells() != row.headerCells()) {
                String cells = row.cells() + (row.cells() == 1 ? " cell" : " cells");
                String why = "has " + cells + "; the table header has " + row.headerCells() + ".";
                findings.add(new Finding(Rule.TABLE_CELLS, row.line(), why));
            }
        }
        findings.addAll(checkLevels(markdown.headings()));
        markdown.textWithNoHeading()
                .ifPresent(line ->
                        findings.add(
                                new Finding(
                                        Rule.SECTION_HEADING,
                                        line,
                                        "has text with no heading above it.")));
        return findings;
    }

    /**
     * Checks that no heading skips a level. The first one can have any level.
     *
     * @param headings the headings
     * @return the breaks, in order
     */
    private static List<Finding> checkLevels(List<HeadingLine> headings) {
        List<Finding> findings = new ArrayList<>();
        for (int at = 1; at < headings.size(); at++) {
            int before = headings.get(at - 1).level();
            HeadingLine heading = headings.get(at);
            if (heading.level() > before + 1) {
                String why =
                        "goes from heading level " + before + " to level " + heading.level() + ".";
                findings.add(new Finding(Rule.HEADING_LEVEL, heading.line(), why));
            }
        }
        return findings;
    }
}
