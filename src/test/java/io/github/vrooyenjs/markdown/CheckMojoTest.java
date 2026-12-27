package io.github.vrooyenjs.markdown;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugin.logging.SystemStreamLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers how the check goal runs: what it logs, and when it stops the build. */
class CheckMojoTest {

    /** The name of the file of most tests. */
    private static final String README = "README.md";

    /** A log that keeps its lines, each with its level. */
    private static final class KeptLog extends SystemStreamLog {

        /** The lines, in order. */
        private final List<String> lines = new ArrayList<>();

        @Override
        public void info(CharSequence content) {
            lines.add("INFO " + content);
        }

        @Override
        public void warn(CharSequence content) {
            lines.add("WARN " + content);
        }

        @Override
        public void error(CharSequence content) {
            lines.add("ERROR " + content);
        }
    }

    @TempDir private Path root;

    /** The log of the goal. */
    private final KeptLog log = new KeptLog();

    /** The goal, set to check the root. */
    private final CheckMojo mojo = new CheckMojo();

    /** Points the goal at the root and the log. */
    @BeforeEach
    void setUp() {
        mojo.setLog(log);
        mojo.root = root.toFile();
    }

    /**
     * Writes a file under the root.
     *
     * @param name its name
     * @param text its text
     * @throws IOException if it cannot be written
     */
    private void write(String name, String text) throws IOException {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    @Test
    void aSkippedCheckSaysSo() throws Exception {
        mojo.skip = true;

        mojo.execute();

        assertThat(log.lines).containsExactly("INFO Markdown check skipped.");
    }

    @Test
    void onlyMarkdownFilesAreCounted() throws Exception {
        write(README, "");
        write("docs/guide.markdown", "");
        write("notes.txt", "");

        mojo.execute();

        assertThat(log.lines)
                .containsExactly("INFO Checked Markdown files: 2. Soft breaks: 0. Hard breaks: 0.");
    }

    @Test
    void anExcludedFileIsNotChecked() throws Exception {
        write(README, "");
        write("docs/guide.md", "");
        mojo.excludes = Arrays.asList(null, "docs/");

        mojo.execute();

        assertThat(log.lines)
                .containsExactly("INFO Checked Markdown files: 1. Soft breaks: 0. Hard breaks: 0.");
    }

    @Test
    void aRootThatDoesNotExistStopsTheBuild() {
        mojo.root = root.resolve("none").toFile();

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessageStartingWith("The Markdown check cannot run: ");
    }

    @Test
    void eachBreakIsListedBeforeTheBuildFails() throws IOException {
        write("about.md", "# Title\n\n[a](a.md)\n![b](b.png)\n");
        write("docs/guide.md", "# Guide\n[start](../about.md) and [c](c.md)\n");

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoFailureException.class)
                .hasMessage("Hard breaks in Markdown files: 3. Each is listed above.");
        assertThat(log.lines)
                .containsExactly(
                        "ERROR about.md:3 links to a.md, which does not exist.",
                        "ERROR about.md:4 links to b.png, which does not exist.",
                        "ERROR docs/guide.md:2 links to c.md, which does not exist.",
                        "INFO Checked Markdown files: 2. Soft breaks: 0. Hard breaks: 3.");
    }

    @Test
    void withoutFailOnViolationABreakIsAWarning() throws Exception {
        write(README, "# Title\n[a](a.md)\n");
        mojo.failOnViolation = false;

        mojo.execute();

        assertThat(log.lines)
                .containsExactly(
                        "WARN README.md:2 links to a.md, which does not exist.",
                        "INFO Checked Markdown files: 1. Soft breaks: 0. Hard breaks: 1.");
    }

    @Test
    void aLinkToAnExcludedFileIsRight() throws Exception {
        write(README, "# Title\n[guide](docs/guide.md)\n");
        write("docs/guide.md", "[a](a.md)\n");
        mojo.excludes = List.of("docs/");

        mojo.execute();

        assertThat(log.lines)
                .containsExactly("INFO Checked Markdown files: 1. Soft breaks: 0. Hard breaks: 0.");
    }

    @Test
    void theBreaksOfAFileComeInTheOrderOfItsLines() throws IOException {
        write(README, "# Title\n\n[a](#none)\n[b](b.md)\n[c](#title)\n");

        assertThatThrownBy(mojo::execute).isInstanceOf(MojoFailureException.class);
        assertThat(log.lines)
                .containsExactly(
                        "ERROR README.md:3 links to #none, but this file has no such heading.",
                        "ERROR README.md:4 links to b.md, which does not exist.",
                        "INFO Checked Markdown files: 1. Soft breaks: 0. Hard breaks: 2.");
    }

    @Test
    void aSoftBreakOnlyWarns() throws Exception {
        write(README, "# Title\n\n### Skipped\n");

        mojo.execute();

        assertThat(log.lines)
                .containsExactly(
                        "WARN README.md:3 goes from heading level 1 to level 3.",
                        "INFO Checked Markdown files: 1. Soft breaks: 1. Hard breaks: 0.");
    }

    @Test
    void aPartOverItsSoftLimitWarnsAndOverItsHardLimitFails() throws IOException {
        write(README, "# Title\n\n" + "word ".repeat(110) + "\n\n" + "word ".repeat(111) + "\n");

        assertThatThrownBy(mojo::execute).isInstanceOf(MojoFailureException.class);

        assertThat(log.lines)
                .containsExactly(
                        "WARN README.md:3 has a paragraph of 110 words; the soft limit is 100.",
                        "ERROR README.md:5 has a paragraph of 111 words; the hard limit is 110.",
                        "INFO Checked Markdown files: 1. Soft breaks: 1. Hard breaks: 1.");
    }

    @Test
    void aNegativeLimitStopsTheBuild() {
        mojo.itemWords = -1;

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessage(
                        "The Markdown check cannot run: itemWords must be 0 or more, but is -1.");
    }

    @Test
    void eachRuleCanFailWarnOrBeOff() throws IOException {
        write(README, "Text\n\n# Title\n\n### Skipped\n\n[a](a.md)\n");
        mojo.sectionHeading = "off";
        mojo.headingLevel = "fail";
        mojo.missingFile = "warn";

        assertThatThrownBy(mojo::execute).isInstanceOf(MojoFailureException.class);
        assertThat(log.lines)
                .containsExactly(
                        "ERROR README.md:5 goes from heading level 1 to level 3.",
                        "WARN README.md:7 links to a.md, which does not exist.",
                        "INFO Checked Markdown files: 1. Soft breaks: 1. Hard breaks: 1.");
    }

    @Test
    void aWrongWordStopsTheBuild() {
        mojo.tableCells = "error";

        assertThatThrownBy(mojo::execute)
                .isInstanceOf(MojoExecutionException.class)
                .hasMessage(
                        "The Markdown check cannot run: "
                                + "tableCells must be fail, warn or off, but is error.");
    }
}
