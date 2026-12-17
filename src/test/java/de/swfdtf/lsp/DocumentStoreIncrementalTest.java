package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaSyntaxTree;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #5228}: 100 000 zufällige Range-Edits (inkl. CRLF und UTF-16-Ersatzpaaren) über den
 * {@link DocumentStore} führen zu identischem Dokumentinhalt wie die vollständige Synchronisation des Referenztexts.
 */
@Timeout(300)
class DocumentStoreIncrementalTest {

    private static final String URI = "file:///fuzz/main.vjava";
    private static final String[] PIECES = {"a", "b", " ", "\n", "\r\n", "é", "😀", "x", "label", "\t", "\r"};

    @Test
    void hundredThousandRandomRangeEditsMatchFullSync() {
        Random rnd = new Random(5228L);
        DocumentStore store = new DocumentStore();
        store.open(URI, 0, "");
        String reference = "";
        int version = 0;
        for (int i = 0; i < 100_000; i++) {
            int len = reference.length();
            int start = boundary(reference, rnd.nextInt(len + 1));
            int end = boundary(reference, Math.min(len, start + (len > 2000 || rnd.nextInt(3) == 0
                    ? rnd.nextInt(8) : 0)));
            StringBuilder ins = new StringBuilder();
            int pieces = len > 2000 ? 0 : rnd.nextInt(4);
            for (int p = 0; p < pieces; p++) {
                ins.append(PIECES[rnd.nextInt(PIECES.length)]);
            }
            String before = reference;
            reference = reference.substring(0, start) + ins + reference.substring(end);

            int sl = lineOf(before, start);
            int sc = start - lineStart(before, start);
            int el = lineOf(before, end);
            int ec = end - lineStart(before, end);
            List<VJavaSyntaxTree.Edit> edits = store.change(URI, ++version,
                    List.of(DocumentStore.Change.range(sl, sc, el, ec, ins.toString())));

            String viaEdits = before;
            for (VJavaSyntaxTree.Edit e : edits) {
                viaEdits = e.apply(viaEdits);
            }
            assertEquals(reference, viaEdits, "Edits ergeben einen anderen Text bei Schritt " + i);
            assertEquals(reference, store.text(URI), "Dokumentinhalt weicht bei Schritt " + i + " ab");
        }
        assertEquals(version, store.version(URI));
    }

    @Test
    void staleVersionIsRejected() {
        DocumentStore store = new DocumentStore();
        store.open(URI, 3, "abc");
        assertThrows(IllegalArgumentException.class, () -> store.change(URI, 3,
                List.of(DocumentStore.Change.full("x"))));
        assertThrows(IllegalArgumentException.class, () -> store.change(URI, 2,
                List.of(DocumentStore.Change.full("x"))));
        assertEquals("abc", store.text(URI));
    }

    @Test
    void utf16ColumnsCountSurrogatePairsAsTwoUnits() {
        DocumentStore store = new DocumentStore();
        store.open(URI, 0, "😀x\r\nzeile\n");
        store.change(URI, 1, List.of(DocumentStore.Change.range(0, 2, 0, 3, "Y")));
        assertEquals("😀Y\r\nzeile\n", store.text(URI));
        store.change(URI, 2, List.of(DocumentStore.Change.range(1, 0, 1, 99, "")));
        assertEquals("😀Y\r\n\n", store.text(URI));
    }

    /** Verschiebt einen Offset weg von Ersatzpaaren und CRLF-Mitten, damit jede Position eindeutig abbildbar ist. */
    private static int boundary(String s, int x) {
        int r = x;
        if (r > 0 && r < s.length() && Character.isLowSurrogate(s.charAt(r))
                && Character.isHighSurrogate(s.charAt(r - 1))) {
            r--;
        }
        if (r > 0 && r < s.length() && s.charAt(r - 1) == '\r' && s.charAt(r) == '\n') {
            r--;
        }
        return r;
    }

    private static int lineOf(String s, int offset) {
        int line = 0;
        for (int i = 0; i < offset; i++) {
            if (s.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private static int lineStart(String s, int offset) {
        return s.lastIndexOf('\n', offset - 1) + 1;
    }
}
