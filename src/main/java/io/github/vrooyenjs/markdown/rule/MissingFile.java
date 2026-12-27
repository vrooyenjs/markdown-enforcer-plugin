package io.github.vrooyenjs.markdown.rule;

import io.github.vrooyenjs.markdown.read.MarkdownLink;
import io.github.vrooyenjs.markdown.read.ProjectPaths;
import java.util.ArrayList;
import java.util.List;

/** The rule that a link or image points to a file or folder that exists. */
public final class MissingFile {

    /** Holds nothing: the class has only static methods. */
    private MissingFile() {}

    /**
     * Checks the links of a file.
     *
     * @param file the path of the file from the root, with {@code /}
     * @param links its links and images
     * @param paths the files and folders of the project
     * @return the breaks, in the order of the links
     */
    public static List<Finding> check(String file, List<MarkdownLink> links, ProjectPaths paths) {
        List<Finding> findings = new ArrayList<>();
        for (MarkdownLink link : links) {
            LinkTarget.of(file, link.destination())
                    .filter(target -> !target.written().isEmpty() && !paths.has(target.path()))
                    .map(target -> "links to " + target.written() + ", which does not exist.")
                    .ifPresent(
                            why -> findings.add(new Finding(Rule.MISSING_FILE, link.line(), why)));
        }
        return findings;
    }
}
