package io.github.vrooyenjs.markdown.rule;

/**
 * One break of a rule in a file.
 *
 * @param rule the rule
 * @param soft true if it only breaks a soft limit
 * @param line the line of the break, from 1
 * @param why what is wrong, to read after the name of the file
 */
public record Finding(Rule rule, boolean soft, int line, String why) {

    /**
     * Makes a break of a rule that has no soft limit.
     *
     * @param rule the rule
     * @param line the line of the break, from 1
     * @param why what is wrong, to read after the name of the file
     */
    public Finding(Rule rule, int line, String why) {
        this(rule, false, line, why);
    }
}
