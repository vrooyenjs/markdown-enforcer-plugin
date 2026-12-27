package io.github.vrooyenjs.markdown.read;

import java.util.ArrayList;
import java.util.List;
import org.commonmark.ext.gfm.tables.TableBody;
import org.commonmark.ext.gfm.tables.TableCell;
import org.commonmark.ext.gfm.tables.TableHead;
import org.commonmark.ext.gfm.tables.TableRow;
import org.commonmark.node.ListBlock;
import org.commonmark.node.ListItem;
import org.commonmark.node.Node;
import org.commonmark.node.Paragraph;

/** Measures the parts of a file. */
final class PartSizes {

    /** The sizes, so far. */
    private final List<PartSize> sizes = new ArrayList<>();

    /** The line that the open section starts on; 0 if it has no heading and no text yet. */
    private int sectionLine;

    /** How many words the open section has. */
    private int sectionWords;

    /** Starts with no sizes. */
    private PartSizes() {}

    /**
     * Measures each part of a file.
     *
     * @param document the parts, as a tree
     * @return the sizes
     */
    static List<PartSize> of(Node document) {
        PartSizes found = new PartSizes();
        for (Node node = document; node != null; node = Markdown.after(node)) {
            found.measure(node);
        }
        found.endSection();
        return List.copyOf(found.sizes);
    }

    /**
     * Measures one part.
     *
     * @param node the part
     */
    private void measure(Node node) {
        if (HeadingNames.isHeading(node)) {
            endSection();
            sectionLine = Markdown.lineOf(node);
        } else if (node instanceof Paragraph) {
            int words = PlainText.words(node);
            sectionLine = sectionLine == 0 ? Markdown.lineOf(node) : sectionLine;
            sectionWords += words;
            if (!(node.getParent() instanceof ListItem)) {
                add(Part.PARAGRAPH, node, words);
            }
        } else if (node instanceof ListItem) {
            add(Part.ITEM, node, PlainText.words(node));
        } else if (node instanceof ListBlock) {
            add(Part.LIST, node, childrenOf(node));
        } else if (node instanceof TableBody) {
            add(Part.ROWS, node.getParent(), childrenOf(node));
        } else if (node instanceof TableRow && node.getParent() instanceof TableHead) {
            add(Part.COLUMNS, node, childrenOf(node));
        } else if (node instanceof TableCell) {
            add(Part.CELL, node.getParent(), PlainText.words(node));
        }
    }

    /**
     * Adds a size.
     *
     * @param part the kind of part
     * @param node the part, for its line
     * @param size its size
     */
    private void add(Part part, Node node, int size) {
        sizes.add(new PartSize(part, Markdown.lineOf(node), size));
    }

    /** Adds the size of the open section, and starts one with no words. */
    private void endSection() {
        sizes.add(new PartSize(Part.SECTION, sectionLine, sectionWords));
        sectionWords = 0;
    }

    /**
     * Counts the parts right below a part.
     *
     * @param node the part
     * @return the count
     */
    private static int childrenOf(Node node) {
        int count = 0;
        for (Node child = node.getFirstChild(); child != null; child = child.getNext()) {
            count++;
        }
        return count;
    }
}
