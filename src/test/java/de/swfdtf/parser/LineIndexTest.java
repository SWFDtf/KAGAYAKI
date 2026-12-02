package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Beispieltests für {@code #5248} ({@link LineIndex}); die Bijektion über zufällige Texte belegt
 * {@link LineIndexJqwikPropertyTest}.
 */
class LineIndexTest {

    @Test
    void crlfLfAndLoneCrCountAsOneLineBreakEach() {
        LineIndex idx = new LineIndex("a\r\nb\nc\rd");
        assertEquals(4, idx.lineCount());
        assertEquals(3, idx.lineStart(1));
        assertEquals(5, idx.lineStart(2));
        assertEquals(7, idx.lineStart(3));
        assertEquals(new LineIndex.Position(1, 0), idx.positionAtByte(3));
        assertEquals(new LineIndex.Position(0, 1), idx.positionAtChar(1));
        assertEquals(new LineIndex.Position(0, 2), idx.positionAtChar(2), "zwischen CR und LF");
        assertEquals(2, idx.charOffset(new LineIndex.Position(0, 2)));
    }

    @Test
    void trailingBreakCreatesEmptyLastLine() {
        LineIndex idx = new LineIndex("x\n");
        assertEquals(2, idx.lineCount());
        assertEquals(new LineIndex.Position(1, 0), idx.positionAtByte(2));
        assertEquals(1, new LineIndex("").lineCount());
    }

    @Test
    void surrogatePairsCountTwoUtf16UnitsAndFourBytes() {
        String text = "a𝄞b\n😀z";
        LineIndex idx = new LineIndex(text);
        assertEquals(text.getBytes(StandardCharsets.UTF_8).length, idx.byteLength());
        assertEquals(new LineIndex.Position(0, 3), idx.positionAtByte(5), "hinter dem Notenschlüssel");
        assertEquals(5, idx.byteOffset(new LineIndex.Position(0, 3)));
        assertEquals(new LineIndex.Position(1, 2), idx.positionAtByte(idx.lineStartByte(1) + 4));
        assertEquals(idx.lineStartByte(1) + 4, idx.byteOffset(new LineIndex.Position(1, 2)));
    }

    @Test
    void multiByteCharactersMixWithAsciiOnTheSameLine() {
        String text = "é€x";
        LineIndex idx = new LineIndex(text);
        assertEquals(6, idx.byteLength());
        assertEquals(new LineIndex.Position(0, 2), idx.positionAtByte(5));
        assertEquals(5, idx.charToByte(2));
        assertEquals(2, idx.byteToChar(5));
    }

    @Test
    void offsetsInsideCharactersAreRejected() {
        LineIndex idx = new LineIndex("a𝄞é");
        assertThrows(IllegalArgumentException.class, () -> idx.positionAtByte(2));
        assertThrows(IllegalArgumentException.class, () -> idx.positionAtByte(6));
        assertThrows(IllegalArgumentException.class, () -> idx.positionAtChar(2));
        assertThrows(IllegalArgumentException.class, () -> idx.byteOffset(new LineIndex.Position(0, 2)));
        assertThrows(IllegalArgumentException.class, () -> idx.positionAtByte(-1));
        assertThrows(IllegalArgumentException.class, () -> idx.positionAtByte(idx.byteLength() + 1));
        assertThrows(IllegalArgumentException.class, () -> idx.byteOffset(new LineIndex.Position(1, 0)));
        assertThrows(IllegalArgumentException.class, () -> idx.byteOffset(new LineIndex.Position(0, 99)));
    }

    @Test
    void columnPastTheLineBreakBelongsToTheNextLine() {
        LineIndex idx = new LineIndex("ab\ncd");
        assertThrows(IllegalArgumentException.class, () -> idx.charOffset(new LineIndex.Position(0, 3)));
        assertEquals(3, idx.charOffset(new LineIndex.Position(1, 0)));
    }
}
