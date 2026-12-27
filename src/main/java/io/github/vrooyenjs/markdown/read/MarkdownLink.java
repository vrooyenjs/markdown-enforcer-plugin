package io.github.vrooyenjs.markdown.read;

/**
 * A link or an image in a Markdown file.
 *
 * @param line the line it starts on, from 1
 * @param destination what it points to, for example {@code setup.md#install}
 */
public record MarkdownLink(int line, String destination) {}
