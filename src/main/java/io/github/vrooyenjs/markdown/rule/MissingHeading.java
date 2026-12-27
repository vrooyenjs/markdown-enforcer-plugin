package io.github.vrooyenjs.markdown.rule;

import io.github.vrooyenjs.markdown.read.MarkdownFiles;
import io.github.vrooyenjs.markdown.read.MarkdownLink;
import io.github.vrooyenjs.markdown.read.ProjectHeadings;
import io.github.vrooyenjs.markdown.read.ProjectPaths;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The rule that a link to a heading of a Markdown file points to one that exists. */
public final class MissingHeading {

    /** The name that a browser takes for the start of a page, in any case. */
    private static final String TOP = "top";

    /** Holds nothing: the class has only static methods. */
    private MissingHeading() {}

    /**
     * Checks the links of a file. A link to a missing file is left to {@link MissingFile}.
     *
     * @param file the path of the file from the root, with {@code /}
     * @param links its links and images
     * @param paths the files and folders of the project
     * @param headings the headings of the project
     * @return the breaks, in the order of the links
     * @throws IOException if a file that a link points to cannot be read
     */
    public static List<Finding> check(
            String file, List<MarkdownLink> links, ProjectPaths paths, ProjectHeadings headings)
            throws IOException {
        List<Finding> findings = new ArrayList<>();
        for (MarkdownLink link : links) {
            Optional<LinkTarget> target =
                    LinkTarget.of(file, link.destination())
                            .filter(to ->
                                    !to.heading().isEmpty() && !TOP.equalsIgnoreCase(to.heading()))
                            .filter(to -> MarkdownFiles.isMarkdown(to.path()))
                            .filter(to -> to.written().isEmpty() || paths.has(to.path()));
            if (target.isPresent() && !headings.has(target.get().path(), target.get().heading())) {
                String written = target.get().written();
                String where = written.isEmpty() ? "this file" : written;
                String why =
                        "links to "
                                + link.destination()
                                + ", but "
                                + where
                                + " has no such heading.";
                findings.add(new Finding(Rule.MISSING_HEADING, link.line(), why));
            }
        }
        return findings;
    }
}
