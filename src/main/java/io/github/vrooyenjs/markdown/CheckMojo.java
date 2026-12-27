package io.github.vrooyenjs.markdown;

import io.github.vrooyenjs.markdown.read.Markdown;
import io.github.vrooyenjs.markdown.read.MarkdownFiles;
import io.github.vrooyenjs.markdown.read.MarkdownLink;
import io.github.vrooyenjs.markdown.read.Part;
import io.github.vrooyenjs.markdown.read.ProjectHeadings;
import io.github.vrooyenjs.markdown.read.ProjectPaths;
import io.github.vrooyenjs.markdown.rule.Finding;
import io.github.vrooyenjs.markdown.rule.MissingFile;
import io.github.vrooyenjs.markdown.rule.MissingHeading;
import io.github.vrooyenjs.markdown.rule.Rule;
import io.github.vrooyenjs.markdown.rule.Severities;
import io.github.vrooyenjs.markdown.rule.Severity;
import io.github.vrooyenjs.markdown.rule.SizeLimits;
import io.github.vrooyenjs.markdown.rule.Structure;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;

/** Checks each Markdown file of the project. It lists each break before it fails the build. */
@Mojo(name = "check", defaultPhase = LifecyclePhase.VALIDATE, threadSafe = true)
public class CheckMojo extends AbstractMojo {

    /** The word for a rule that fails the build. */
    private static final String FAIL = "fail";

    /** The word for a rule that only warns. */
    private static final String WARN = "warn";

    /** True to skip the check. */
    @Parameter(property = "markdown-enforcer.skip", defaultValue = "false")
    boolean skip;

    /** True to fail the build on a hard break; false to log it as a warning. */
    @Parameter(property = "markdown-enforcer.failOnViolation", defaultValue = "true")
    boolean failOnViolation = true;

    /** The folder to check, which holds the {@code .gitignore} file. */
    @Parameter(defaultValue = "${project.basedir}", required = true)
    File root;

    /** More files to skip, as lines of a {@code .gitignore}: for example {@code docs/api/}. */
    @Parameter List<String> excludes;

    /** What a link or image to a missing file does: {@code fail}, {@code warn} or {@code off}. */
    @Parameter(property = "markdown-enforcer.missingFile", defaultValue = FAIL)
    String missingFile = FAIL;

    /** What a link to a missing heading does: {@code fail}, {@code warn} or {@code off}. */
    @Parameter(property = "markdown-enforcer.missingHeading", defaultValue = FAIL)
    String missingHeading = FAIL;

    /** What a code block that is never closed does: {@code fail}, {@code warn} or {@code off}. */
    @Parameter(property = "markdown-enforcer.unclosedCode", defaultValue = FAIL)
    String unclosedCode = FAIL;

    /**
     * What a table row that does not fit its header does: {@code fail}, {@code warn} or {@code
     * off}.
     */
    @Parameter(property = "markdown-enforcer.tableCells", defaultValue = WARN)
    String tableCells = WARN;

    /** What a heading that skips a level does: {@code fail}, {@code warn} or {@code off}. */
    @Parameter(property = "markdown-enforcer.headingLevel", defaultValue = WARN)
    String headingLevel = WARN;

    /** What text with no heading above it does: {@code fail}, {@code warn} or {@code off}. */
    @Parameter(property = "markdown-enforcer.sectionHeading", defaultValue = WARN)
    String sectionHeading = WARN;

    /** What a part over its hard limit does. Over its soft limit it warns, unless this is off. */
    @Parameter(property = "markdown-enforcer.textSize", defaultValue = FAIL)
    String textSize = FAIL;

    /** How many words a paragraph may have before a warning; 0 for no limit. */
    @Parameter(property = "markdown-enforcer.paragraphWords", defaultValue = "100")
    int paragraphWords = 100;

    /**
     * How many words a list item may have, without the lists in it before a warning; 0 for no
     * limit.
     */
    @Parameter(property = "markdown-enforcer.itemWords", defaultValue = "60")
    int itemWords = 60;

    /** How many items a list may have, without the lists in it before a warning; 0 for no limit. */
    @Parameter(property = "markdown-enforcer.listItems", defaultValue = "20")
    int listItems = 20;

    /** How many rows a table may have, without its header before a warning; 0 for no limit. */
    @Parameter(property = "markdown-enforcer.tableRows", defaultValue = "30")
    int tableRows = 30;

    /** How many columns a table may have before a warning; 0 for no limit. */
    @Parameter(property = "markdown-enforcer.tableColumns", defaultValue = "7")
    int tableColumns = 7;

    /** How many words a table cell may have before a warning; 0 for no limit. */
    @Parameter(property = "markdown-enforcer.cellWords", defaultValue = "30")
    int cellWords = 30;

    /**
     * How many words of text and lists may come between two headings before a warning; 0 for no
     * limit.
     */
    @Parameter(property = "markdown-enforcer.sectionWords", defaultValue = "400")
    int sectionWords = 400;

    /** How many percent each hard limit, which fails the build, is above its soft limit. */
    @Parameter(property = "markdown-enforcer.variance", defaultValue = "10")
    int variance = 10;

    /** Makes the goal; Maven sets its parameters. */
    public CheckMojo() {
        super();
    }

    /**
     * Checks the files, or says that the check is skipped.
     *
     * @throws MojoExecutionException if a setting is wrong or a file cannot be read
     * @throws MojoFailureException if a file breaks a rule
     */
    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Markdown check skipped.");
            return;
        }
        long hardBreaks;
        try {
            hardBreaks = check(root.toPath());
        } catch (IOException | IllegalArgumentException e) {
            throw new MojoExecutionException("The Markdown check cannot run: " + e.getMessage(), e);
        }
        if (hardBreaks > 0 && failOnViolation) {
            throw new MojoFailureException(
                    "Hard breaks in Markdown files: " + hardBreaks + ". Each is listed above.");
        }
    }

    /**
     * Checks the Markdown files of a folder, and logs each break.
     *
     * @param folder the folder
     * @return the count of hard breaks
     * @throws IOException if a file cannot be read
     * @throws IllegalArgumentException if a setting is wrong
     */
    private long check(Path folder) throws IOException {
        Consumer<CharSequence> fail = failOnViolation ? getLog()::error : getLog()::warn;
        Severities severities =
                Severities.parse(
                        Map.of(
                                Rule.MISSING_FILE, missingFile,
                                Rule.MISSING_HEADING, missingHeading,
                                Rule.UNCLOSED_CODE, unclosedCode,
                                Rule.TABLE_CELLS, tableCells,
                                Rule.HEADING_LEVEL, headingLevel,
                                Rule.SECTION_HEADING, sectionHeading,
                                Rule.TEXT_SIZE, textSize));
        SizeLimits limits =
                new SizeLimits(
                        Map.of(
                                Part.PARAGRAPH, paragraphWords,
                                Part.ITEM, itemWords,
                                Part.LIST, listItems,
                                Part.ROWS, tableRows,
                                Part.COLUMNS, tableColumns,
                                Part.CELL, cellWords,
                                Part.SECTION, sectionWords),
                        variance);
        ProjectPaths paths = ProjectPaths.of(folder);
        ProjectHeadings headings = new ProjectHeadings(folder);
        List<Path> files = MarkdownFiles.list(folder, allExcludes());
        long hardBreaks = 0;
        long softBreaks = 0;
        for (Path file : files) {
            String name = folder.relativize(file).toString().replace('\\', '/');
            Markdown markdown = Markdown.read(file);
            List<MarkdownLink> links = markdown.links();
            List<Finding> findings = new ArrayList<>(MissingFile.check(name, links, paths));
            findings.addAll(MissingHeading.check(name, links, paths, headings));
            findings.addAll(Structure.check(markdown));
            findings.addAll(limits.check(markdown.sizes()));
            findings.sort(Comparator.comparingInt(Finding::line));
            for (Finding finding : findings) {
                String line = name + ":" + finding.line() + " " + finding.why();
                Severity severity = severities.of(finding);
                if (severity == Severity.FAIL) {
                    fail.accept(line);
                    hardBreaks++;
                } else if (severity == Severity.WARN) {
                    getLog().warn(line);
                    softBreaks++;
                }
            }
        }
        getLog().info(
                        "Checked Markdown files: "
                                + files.size()
                                + ". Soft breaks: "
                                + softBreaks
                                + ". Hard breaks: "
                                + hardBreaks
                                + ".");
        return hardBreaks;
    }

    /**
     * Reads the excludes. An empty element in the POM is null, so it is left out.
     *
     * @return the lines
     */
    private List<String> allExcludes() {
        return excludes == null ? List.of() : excludes.stream().filter(Objects::nonNull).toList();
    }
}
