package io.github.vrooyenjs.markdown.read;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The files and folders that a fresh clone of the project has. The names come from the disk, so the
 * case of a letter counts on each system.
 */
public final class ProjectPaths {

    /** The paths from the root, with {@code /}. The root itself is empty. */
    private final Set<String> paths;

    /**
     * Holds the paths.
     *
     * @param paths the paths from the root, with {@code /}
     */
    private ProjectPaths(Set<String> paths) {
        this.paths = Set.copyOf(paths);
    }

    /**
     * Finds the files that git does not ignore, and the folders that hold them. A symbolic link is
     * there too, but what it points to is not read.
     *
     * @param root the project's folder, which holds its {@code .gitignore}
     * @return the paths
     * @throws IOException if a folder cannot be read
     */
    public static ProjectPaths of(Path root) throws IOException {
        Set<String> paths = new HashSet<>();
        paths.add("");
        for (Path file : GitIgnore.of(root, List.of()).filesAndLinks(root)) {
            String path = GitIgnore.pathOf(root, file);
            while (paths.add(path)) {
                path = path.substring(0, Math.max(path.lastIndexOf('/'), 0));
            }
        }
        return new ProjectPaths(paths);
    }

    /**
     * Whether the project has a file or folder.
     *
     * @param path its path from the root, with {@code /}; empty for the root
     * @return true if it is there, in the same case
     */
    public boolean has(String path) {
        return paths.contains(path);
    }
}
