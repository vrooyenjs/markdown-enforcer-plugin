package io.github.vrooyenjs.markdown.read;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Covers which files and folders a fresh clone has. */
class ProjectPathsTest {

    @TempDir private Path root;

    /**
     * Makes a project with a file two folders deep, an ignored file and an empty folder.
     *
     * @throws IOException if it cannot be written
     */
    @BeforeEach
    void setUp() throws IOException {
        Files.writeString(root.resolve(".gitignore"), "*.log\n");
        Files.createDirectories(root.resolve("docs/api"));
        Files.createDirectories(root.resolve("empty"));
        Files.writeString(root.resolve("docs/api/guide.md"), "");
        Files.writeString(root.resolve("build.log"), "");
    }

    @Test
    void aFileAndEachFolderAboveItAreThere() throws IOException {
        ProjectPaths paths = ProjectPaths.of(root);

        assertThat(paths.has("docs/api/guide.md")).isTrue();
        assertThat(paths.has("docs/api")).isTrue();
        assertThat(paths.has("docs")).isTrue();
        assertThat(paths.has("")).isTrue();
    }

    @Test
    void theCaseOfALetterCounts() throws IOException {
        assertThat(ProjectPaths.of(root).has("docs/api/Guide.md")).isFalse();
        assertThat(ProjectPaths.of(root).has("Docs")).isFalse();
    }

    @Test
    void whatGitDoesNotKeepIsNotThere() throws IOException {
        assertThat(ProjectPaths.of(root).has("build.log")).isFalse();
        assertThat(ProjectPaths.of(root).has("empty")).isFalse();
    }

    @Test
    void aSymbolicLinkIsThere() throws IOException {
        try {
            Files.createSymbolicLink(root.resolve("AGENTS.md"), Path.of("docs/api/guide.md"));
        } catch (IOException e) {
            assumeTrue(false, "This system does not allow symbolic links: " + e.getMessage());
        }

        assertThat(ProjectPaths.of(root).has("AGENTS.md")).isTrue();
    }
}
