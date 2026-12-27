package io.github.vrooyenjs.markdown.rule;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.vrooyenjs.markdown.read.MarkdownLink;
import io.github.vrooyenjs.markdown.read.ProjectPaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers which links break the rule, and what the break says. */
class MissingFileTest {

    @TempDir private Path root;

    @Test
    void onlyALinkToAMissingFileBreaksTheRule() throws IOException {
        Files.writeString(root.resolve("a.md"), "");
        List<MarkdownLink> links =
                List.of(
                        new MarkdownLink(1, "a.md#top"),
                        new MarkdownLink(2, "b.md#top"),
                        new MarkdownLink(3, "https://example.org/b.md"),
                        new MarkdownLink(4, "../b.md"),
                        new MarkdownLink(5, "A.md"));

        assertThat(MissingFile.check("README.md", links, ProjectPaths.of(root)))
                .containsExactly(
                        new Finding(Rule.MISSING_FILE, 2, "links to b.md, which does not exist."),
                        new Finding(Rule.MISSING_FILE, 5, "links to A.md, which does not exist."));
    }

    @Test
    void aLinkIntoItsOwnFileIsRight() throws IOException {
        List<MarkdownLink> links = List.of(new MarkdownLink(1, "#top"));

        assertThat(MissingFile.check("README.md", links, ProjectPaths.of(root))).isEmpty();
    }
}
