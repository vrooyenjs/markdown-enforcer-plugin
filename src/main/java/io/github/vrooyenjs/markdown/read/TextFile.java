package io.github.vrooyenjs.markdown.read;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads the text of a file. */
final class TextFile {

    /** The byte order mark, which is not part of the text. */
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    /** Holds nothing: the class has only static methods. */
    private TextFile() {}

    /**
     * Reads a file, as UTF-8 if it is valid UTF-8 and else as ISO-8859-1, which reads any bytes. A
     * byte order mark at its start is left out.
     *
     * @param file the file
     * @return its text
     * @throws IOException if it cannot be read
     */
    static String read(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        try {
            String text =
                    StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            return text.startsWith(BYTE_ORDER_MARK) ? text.substring(1) : text;
        } catch (CharacterCodingException e) {
            return new String(bytes, StandardCharsets.ISO_8859_1);
        }
    }
}
