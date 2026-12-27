package io.github.vrooyenjs.markdown.read;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Finds the Markdown files of a project. */
public final class MarkdownFiles {

    /** Holds nothing: the class has only static methods. */
    private MarkdownFiles() {}

    /**
     * Lists the Markdown files that git does not ignore and no exclude matches.
     *
     * @param root the project's folder, which holds its {@code .gitignore}
     * @param excludes more lines of a {@code .gitignore}; the last line that matches a file decides
     * @return the files, sorted
     * @throws IOException if a folder cannot be read
     */
    public static List<Path> list(Path root, List<String> excludes) throws IOException {
        return GitIgnore.of(root, excludes).files(root).stream()
                .filter(file -> isMarkdown(file.toString()))
                .toList();
    }

    /**
     * Whether a file is Markdown, by the end of its name in any case.
     *
     * @param file its name or path
     * @return true for {@code .md} and {@code .markdown}
     */
    public static boolean isMarkdown(String file) {
        String name = file.toLowerCase(Locale.ROOT);
        return name.endsWith(".md") || name.endsWith(".markdown");
    }
}
