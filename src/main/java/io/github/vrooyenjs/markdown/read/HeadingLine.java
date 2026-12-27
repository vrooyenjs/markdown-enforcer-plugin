package io.github.vrooyenjs.markdown.read;

/**
 * A heading in a Markdown file.
 *
 * @param line the line it starts on, from 1
 * @param level its level, from 1 to 6
 */
public record HeadingLine(int line, int level) {}
