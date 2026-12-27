package io.github.vrooyenjs.markdown.rule;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.vrooyenjs.markdown.read.MarkdownLink;
import io.github.vrooyenjs.markdown.read.ProjectHeadings;
import io.github.vrooyenjs.markdown.read.ProjectPaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Covers which links to a heading break the rule, and what the break says. */
class MissingHeadingTest {

    @TempDir private Path root;

    /**
     * Makes a project with two Markdown files, a Java file and a folder.
     *
     * @throws IOException if it cannot be written
     */
    @BeforeEach
    void setUp() throws IOException {
        Files.createDirectories(root.resolve("docs"));
        Files.writeString(root.resolve("README.md"), "# Start\n");
        Files.writeString(root.resolve("docs/setup.md"), "# Install\n\n# Café\n");
        Files.writeString(root.resolve("A.java"), "class A {}\n");
    }

    /**
     * Checks one link in the README.
     *
     * @param destination what it points to
     * @return the breaks
     * @throws IOException if a file cannot be read
     */
    private List<Finding> check(String destination) throws IOException {
        List<MarkdownLink> links = List.of(new MarkdownLink(7, destination));
        return MissingHeading.check(
                "README.md", links, ProjectPaths.of(root), new ProjectHeadings(root));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "#start",
                "#",
                "#top",
                "docs/setup.md#Top",
                "docs/setup.md?plain=1#L10",
                "docs/setup.md",
                "docs/setup.md#",
                "docs/setup.md#install",
                "docs/setup.md?a=b#install",
                "docs/setup.md#café",
                "docs/setup.md#caf%C3%A9",
                "A.java#L10",
                "docs/#install",
                "missing.md#install",
                "../other/setup.md#none",
                "https://example.org/setup.md#none"
            })
    void aLinkKeepsToTheRule(String destination) throws IOException {
        assertThat(check(destination)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "#install, this file",
        "#Start, this file",
        "README.md#install, README.md",
        "docs/setup.md#start, docs/setup.md",
        "/docs/setup.md#start, /docs/setup.md"
    })
    void aLinkBreaksTheRule(String destination, String where) throws IOException {
        assertThat(check(destination))
                .containsExactly(
                        new Finding(
                                Rule.MISSING_HEADING,
                                7,
                                "links to "
                                        + destination
                                        + ", but "
                                        + where
                                        + " has no such heading."));
    }

    @Test
    void aSymbolicLinkIsNotRead() throws IOException {
        try {
            Files.createSymbolicLink(root.resolve("AGENTS.md"), Path.of("docs/setup.md"));
        } catch (IOException e) {
            assumeTrue(false, "This system does not allow symbolic links: " + e.getMessage());
        }

        assertThat(check("AGENTS.md#none")).isEmpty();
    }
}
