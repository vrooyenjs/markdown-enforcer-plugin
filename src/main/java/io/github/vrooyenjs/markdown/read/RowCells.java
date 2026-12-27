package io.github.vrooyenjs.markdown.read;

/**
 * A row of a table, below its header.
 *
 * @param line the line it is on, from 1
 * @param cells how many cells it has
 * @param headerCells how many cells the header has
 */
public record RowCells(int line, int cells, int headerCells) {}
