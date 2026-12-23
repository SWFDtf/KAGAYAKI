package de.swfdtf.parser;

import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.RichCodeTextArea;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #1232}. */
@Timeout(120)
class IncrementalScriptDocumentTest {

    private static String script() {
        StringBuilder sb = new StringBuilder();
        for (int label = 0; label < 1000; label++) {
            sb.append("label kapitel").append(label).append(":\n")
                    .append("    scene park\n")
                    .append("    # Kommentar ").append(label).append('\n');
            for (int line = 0; line < 12; line++) {
                sb.append("    $punkte = punkte + ").append(line).append('\n');
            }
            sb.append("    menu:\n        \"Weiter\":\n            $punkte = 1\n");
            sb.append("    jump kapitel").append((label + 1) % 1000).append("\n\n");
        }
        return sb.toString();
    }

    private static List<VJavaSyntaxTree.SyntaxError> full(String text) {
        return VJavaCstParser.parse(text).errors();
    }

    @Test
    void typingIn20000LineFileUpdatesRunsAndErrorsFast() {
        String text = script();
        assertTrue(text.lines().count() >= 20_000, "Zeilen " + text.lines().count());
        IncrementalScriptDocument doc = new IncrementalScriptDocument(text);
        assertTrue(doc.errors().isEmpty(), doc.errors().toString());
        int at = text.indexOf("punkte + 5", text.indexOf("label kapitel500:")) + "punkte + 5".length();

        // Tippt ein Zeichen, das einen Fehler erzeugt, und löscht es wieder.
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 300; i++) {
            VJavaSyntaxTree.Edit edit = i % 2 == 0 ? new VJavaSyntaxTree.Edit(at, 0, "\"")
                    : new VJavaSyntaxTree.Edit(at, 1, "");
            long t0 = System.nanoTime();
            doc.apply(edit);
            List<IncrementalScriptDocument.SyntaxRun> runs = doc.runs(at - 2000, at + 2000);
            List<VJavaSyntaxTree.SyntaxError> errors = doc.errors();
            best = Math.min(best, System.nanoTime() - t0);
            assertFalse(runs.isEmpty());
            assertEquals(i % 2 == 0, !errors.isEmpty(), "Schritt " + i);
            assertTrue(doc.tree().reparse().incremental());
            assertTrue(doc.recomputedBlocks() <= 3, "neu berechnet " + doc.recomputedBlocks());
            if (i == 0) {
                assertEquals(full(doc.tree().text()), errors, "identisch zum Voll-Parse");
            }
        }
        assertEquals(text, doc.tree().text());
        System.out.println("#1232 Tastendruck best ns=" + best);
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.5) {
            assertTrue(best < 1_500_000, "best ns=" + best);
        }
    }

    @Test
    void keystrokesInEditorWidgetUpdateRunsAndErrors() {
        RichCodeTextArea editor = new RichCodeTextArea();
        editor.layout(new Rect2f(0, 0, 800, 600));
        editor.setText(script());
        IncrementalScriptDocument doc = new IncrementalScriptDocument(editor.getText());
        long[] update = {Long.MAX_VALUE};
        List<IncrementalScriptDocument.SyntaxRun> visible = new ArrayList<>();
        editor.setEditListener((offset, removed, inserted) -> {
            long t0 = System.nanoTime();
            doc.apply(new VJavaSyntaxTree.Edit(offset, removed, inserted));
            visible.clear();
            visible.addAll(doc.runs(offset - 2000, offset + 2000));
            doc.errors();
            update[0] = Math.min(update[0], System.nanoTime() - t0);
        });
        String text = editor.getText();
        int at = text.indexOf("punkte + 5", text.indexOf("label kapitel500:")) + "punkte + 5".length();
        editor.setSelection(at, at);
        editor.setFocused(true);
        long whole = Long.MAX_VALUE;
        for (int i = 0; i < 50; i++) {
            long t0 = System.nanoTime();
            assertTrue(editor.dispatchCharTyped('"'));
            whole = Math.min(whole, System.nanoTime() - t0);
            assertFalse(doc.errors().isEmpty());
            assertFalse(visible.isEmpty());
            assertTrue(editor.dispatchKeyPressed(GLFW.GLFW_KEY_BACKSPACE, 0));
            assertTrue(doc.errors().isEmpty(), doc.errors().toString());
        }
        assertEquals(text, doc.tree().text());
        assertTrue(editor.undo());
        assertEquals(editor.getText(), doc.tree().text());
        assertTrue(editor.redo());
        assertEquals(editor.getText(), doc.tree().text());
        System.out.println("#1232 Widget: Runs+Fehler best ns=" + update[0] + ", ganzer Tastendruck best ns=" + whole);
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.5) {
            assertTrue(update[0] < 1_500_000, "best ns=" + update[0]);
            assertTrue(whole < 1_500_000, "ganzer Tastendruck ns=" + whole);
        }
    }

    @Test
    void editsMatchFullParse() {
        String text = "label a:\n    scene park\n\nlabel b:\n    $x = (1 +\n    jump a\n";
        IncrementalScriptDocument doc = new IncrementalScriptDocument(text);
        int[] positions = {0, 9, 14, text.indexOf("label b"), text.indexOf("$x") + 2, text.length()};
        for (int position : positions) {
            for (String insert : List.of("\"", ")", "\n", "@->{", "x")) {
                doc.apply(new VJavaSyntaxTree.Edit(position, 0, insert));
                assertEquals(full(doc.tree().text()), doc.errors(), position + " " + insert);
                assertEquals(new IncrementalScriptDocument(doc.tree().text()).runs(0, Integer.MAX_VALUE),
                        doc.runs(0, Integer.MAX_VALUE));
                doc.apply(new VJavaSyntaxTree.Edit(position, insert.length(), ""));
                assertEquals(text, doc.tree().text());
            }
        }
    }
}
