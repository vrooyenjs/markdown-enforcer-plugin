package io.github.vrooyenjs.markdown.read;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.node.Code;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Image;
import org.commonmark.node.ListBlock;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.Text;

/** The text of a part, as a reader sees it. */
final class PlainText {

    /** Holds nothing: the class has only static methods. */
    private PlainText() {}

    /**
     * The text of a part. It has the text of a link, but nothing of an image, a tag or a code
     * block, and nothing of a list or table in the part.
     *
     * @param part the part
     * @return its text, with a line end between two lines
     */
    static String of(Node part) {
        StringBuilder text = new StringBuilder();
        Deque<Node> left = new ArrayDeque<>();
        left.push(part);
        while (!left.isEmpty()) {
            Node node = left.pop();
            if (node instanceof Text words) {
                text.append(words.getLiteral());
            } else if (node instanceof Code code) {
                text.append(code.getLiteral());
            } else if (node instanceof SoftLineBreak
                    || node instanceof HardLineBreak
                    || node instanceof Paragraph) {
                text.append('\n');
            }
            boolean skipped =
                    node instanceof Image
                            || node instanceof ListBlock
                            || node instanceof TableBlock;
            for (Node child = skipped ? null : node.getLastChild();
                    child != null;
                    child = child.getPrevious()) {
                left.push(child);
            }
        }
        return text.toString();
    }

    /**
     * Counts the words of a part. A word has a letter or a digit, so a dash alone is not one.
     *
     * @param part the part
     * @return the count
     */
    static int words(Node part) {
        return (int)
                Arrays.stream(of(part).split("\\s+"))
                        .filter(word -> word.codePoints().anyMatch(Character::isLetterOrDigit))
                        .count();
    }
}
