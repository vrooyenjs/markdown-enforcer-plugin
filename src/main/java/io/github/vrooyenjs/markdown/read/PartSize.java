package io.github.vrooyenjs.markdown.read;

/**
 * The size of one part of a file.
 *
 * @param part the kind of part
 * @param line the line it starts on, from 1
 * @param size how many words, items, rows or columns it has
 */
public record PartSize(Part part, int line, int size) {}
