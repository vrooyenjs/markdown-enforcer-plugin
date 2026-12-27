package io.github.vrooyenjs.markdown.read;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** The headings of the Markdown files of a project. It reads a file once, when a link needs it. */
public final class ProjectHeadings {

    /** The project's folder. */
    private final Path root;

    /** The names in each file read so far, by its path. */
    private final Map<String, Set<String>> byFile = new HashMap<>();

    /**
     * Starts with no file read.
     *
     * @param root the project's folder
     */
    public ProjectHeadings(Path root) {
        this.root = root;
    }

    /**
     * Whether a file has a heading. A symbolic link is not read, so each heading counts as there.
     *
     * @param path the path of the file from the root, with {@code /}
     * @param name the name of the heading, for example {@code getting-started}
     * @return true if it is there, or if the path is not a file
     * @throws IOException if the file cannot be read
     */
    public boolean has(String path, String name) throws IOException {
        Path file = root.resolve(path);
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            return true;
        }
        Set<String> names = byFile.get(path);
        if (names == null) {
            names = Markdown.read(file).names();
            byFile.put(path, names);
        }
        return names.contains(name);
    }
}
