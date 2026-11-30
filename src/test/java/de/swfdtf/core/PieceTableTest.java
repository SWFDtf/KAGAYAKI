package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 23 ({@code #1224}): Piece-Table-Textpuffer mit Zeilenstart-Index und transaktionaler Undo-Reduktion.
 */
class PieceTableTest {

    private static final int LINES = 250_000;

    @Test
    void editsOn250kLineFileStayBelowHalfMillisecondP99AndUndoIsByteExact() {
        StringBuilder sb = new StringBuilder(LINES * 32);
        for (int i = 0; i < LINES; i++) {
            sb.append("    \"Zeile ").append(i).append(" — Ümläut ✓\"\n");
        }
        String original = sb.toString();
        byte[] originalBytes = original.getBytes(StandardCharsets.UTF_8);
        PieceTableEditor editor = new PieceTableEditor(PieceTable.of(original));
        assertEquals(LINES + 1, editor.current().lineCount());

        SplittableRandom rnd = new SplittableRandom(1224);
        runEdits(editor, rnd, 3_000, null);
        int measured = 5_000;
        long[] nanos = new long[measured];
        runEdits(editor, rnd, measured, nanos);
        Arrays.sort(nanos);
        long p99 = nanos[(int) Math.ceil(measured * 0.99) - 1];
        System.out.println("#1224 p99 Insert/Delete (250k Zeilen): " + p99 + " ns");
        assertTrue(p99 < 500_000L, "p99 Insert/Delete = " + p99 + " ns (Grenze 0,5 ms)");

        PieceTable edited = editor.current();
        String naive = edited.text();
        assertEquals(naive.length(), edited.length());
        int[] starts = naiveLineStarts(naive);
        assertEquals(starts.length, edited.lineCount());
        for (int probe = 0; probe < 200; probe++) {
            int line = rnd.nextInt(edited.lineCount());
            int start = starts[line];
            assertEquals(start, edited.lineStart(line), "lineStart(" + line + ")");
            assertEquals(line, edited.lineOfOffset(start));
            int end = naive.indexOf('\n', start);
            assertEquals(naive.substring(start, end < 0 ? naive.length() : end), edited.line(line));
        }

        int steps = 0;
        while (editor.undo()) {
            steps++;
        }
        assertEquals(measured + 3_000, steps);
        assertArrayEquals(originalBytes, editor.current().text().getBytes(StandardCharsets.UTF_8),
                "Undo muss bytegenau wiederherstellen");
        while (editor.redo()) {
            steps--;
        }
        assertEquals(0, steps);
        assertEquals(naive, editor.current().text(), "Redo muss die bearbeitete Version wiederherstellen");
    }

    @Test
    void typingAndBackspaceAreReducedAndTransactionsGroupEdits() {
        PieceTableEditor editor = new PieceTableEditor(PieceTable.of("label start:\n"));
        PieceTable initial = editor.current();
        String word = "    \"Hallo\"";
        for (int i = 0; i < word.length(); i++) {
            editor.insert(13 + i, String.valueOf(word.charAt(i)));
        }
        assertEquals(1, editor.undoDepth(), "zusammenhängendes Tippen = ein Undo-Schritt");
        editor.insert(editor.current().length(), "\n");
        editor.insert(editor.current().length(), "x");
        assertEquals(2, editor.undoDepth(), "Zeilenumbruch beendet die Reduktion");
        editor.delete(editor.current().length() - 1, 1);
        editor.delete(editor.current().length() - 1, 1);
        assertEquals(3, editor.undoDepth(), "Richtungswechsel beginnt neuen Schritt, Backspace wird reduziert");

        editor.beginTransaction("rename");
        editor.replace(0, 5, "LABEL");
        editor.insert(0, "# ");
        editor.commitTransaction();
        assertEquals(4, editor.undoDepth());
        assertEquals("# LABEL start:\n    \"Hallo\"", editor.current().text());

        editor.beginTransaction("verworfen");
        editor.insert(0, "xyz");
        editor.rollbackTransaction();
        assertEquals("# LABEL start:\n    \"Hallo\"", editor.current().text());

        assertTrue(editor.undo());
        assertEquals("label start:\n    \"Hallo\"", editor.current().text());
        while (editor.undo()) {
            assertFalse(editor.current().text().isEmpty());
        }
        assertSame(initial, editor.current(), "Undo liefert die identische Ursprungsversion");
    }

    @Test
    void immutableVersionsShareStructureAndIndexLines() {
        PieceTable a = PieceTable.of("eins\nzwei\ndrei");
        PieceTable b = a.insert(5, "neu\n");
        PieceTable c = b.delete(0, 5);
        assertEquals("eins\nzwei\ndrei", a.text());
        assertEquals("eins\nneu\nzwei\ndrei", b.text());
        assertEquals("neu\nzwei\ndrei", c.text());
        assertEquals(4, b.lineCount());
        assertEquals(9, b.lineStart(2));
        assertEquals("neu", b.line(1));
        assertEquals(3, b.lineOfOffset(b.length()));
        assertEquals('z', c.charAt(4));
        assertEquals("", PieceTable.of("").text());
        assertEquals(2, PieceTable.of("").insert(0, "a\n").lineCount());
    }

    private static void runEdits(PieceTableEditor editor, SplittableRandom rnd, int count, long[] nanos) {
        for (int i = 0; i < count; i++) {
            PieceTable cur = editor.current();
            boolean insert = rnd.nextBoolean() || cur.length() < 100;
            int offset = rnd.nextInt(cur.length() + 1);
            long t0 = System.nanoTime();
            if (insert) {
                editor.insert(offset, (i % 7 == 0) ? "jump kapitel_" + i + "\n" : "x");
            } else {
                editor.delete(Math.min(offset, cur.length() - 40), 1 + rnd.nextInt(40));
            }
            editor.seal();
            long dt = System.nanoTime() - t0;
            if (nanos != null) {
                nanos[i] = dt;
            }
        }
    }

    private static int[] naiveLineStarts(String text) {
        int[] starts = new int[(int) text.chars().filter(c -> c == '\n').count() + 1];
        int k = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                starts[k++] = i + 1;
            }
        }
        return starts;
    }
}
