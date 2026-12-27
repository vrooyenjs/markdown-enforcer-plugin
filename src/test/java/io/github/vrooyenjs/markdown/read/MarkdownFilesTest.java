package io.github.vrooyenjs.markdown.read;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Covers which files of a project are Markdown files to check. */
class MarkdownFilesTest {

    @TempDir private Path root;

    @ParameterizedTest
    @CsvSource({
        "a.md, true",
        "README.MD, true",
        "docs/a.markdown, true",
        "a.md.txt, false",
        "md, false",
        "a.mdx, false"
    })
    void theEndOfTheNameDecides(String name, boolean markdown) {
        assertThat(MarkdownFiles.isMarkdown(name)).isEqualTo(markdown);
    }

    @Test
    void ignoredAndExcludedFilesAreLeftOut() throws IOException {
        Files.writeString(root.resolve(".gitignore"), "ignored.md\n");
        for (String name : List.of("a.md", "excluded.md", "ignored.md", "a.txt")) {
            Files.writeString(root.resolve(name), "");
        }

        assertThat(MarkdownFiles.list(root, List.of("excluded.md")))
                .containsExactly(root.resolve("a.md"));
    }
}
