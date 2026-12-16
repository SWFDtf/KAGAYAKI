package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #1844} am echten Widget-Verhalten: Umbruch, Zeilennummern, Selektion, Undo/Redo, Spans und das
 * Cursor-Rechteck für die IME (CJK und Akzente) auf den Pixel genau.
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class RichCodeTextAreaTest {

    private static final float GUTTER = 3 * RichCodeTextArea.CELL_WIDTH + 14.0f;

    private static RichCodeTextArea area(float x, float y, float width, float height) {
        RichCodeTextArea area = new RichCodeTextArea();
        area.layout(new Rect2f(x, y, width, height));
        area.setFocused(true);
        return area;
    }

    /** Breite, bei der genau {@code cells} Zellen je Zeile passen. */
    private static float widthForCells(int cells) {
        return GUTTER + 4.0f + cells * RichCodeTextArea.CELL_WIDTH;
    }

    private static void type(RichCodeTextArea area, String text) {
        for (char ch : text.toCharArray()) {
            assertTrue(area.dispatchCharTyped(ch));
        }
    }

    private static void key(RichCodeTextArea area, int key, int mods) {
        area.dispatchKeyPressed(key, mods);
    }

    @Test
    void wrapsAtWordBoundariesAndKeepsLineNumbersPerLogicalLine() {
        RichCodeTextArea area = area(0, 0, widthForCells(20), 400);
        area.setText("aaaa bbbb cccc dddd eeee ffff\nkurz");
        assertEquals(3, area.rowCount());
        assertEquals("aaaa bbbb cccc dddd ", area.rowText(0));
        assertEquals("eeee ffff", area.rowText(1));
        assertEquals("kurz", area.rowText(2));
        assertEquals(0, area.logicalLineOfRow(0));
        assertEquals(0, area.logicalLineOfRow(1));
        assertEquals(1, area.logicalLineOfRow(2));

        area.setWordWrap(false);
        area.layout(new Rect2f(0, 0, widthForCells(20), 400));
        assertEquals(2, area.rowCount(), "ohne Umbruch eine Anzeigezeile je Textzeile");
    }

    @Test
    void wideCharactersTakeTwoCellsAndMayWrapAnywhere() {
        RichCodeTextArea area = area(0, 0, widthForCells(5), 400);
        area.setText("日本語テキスト");
        assertEquals(4, area.rowCount(), "5 Zellen = 2 breite Zeichen je Zeile");
        assertEquals("日本", area.rowText(0));
        assertEquals("語テ", area.rowText(1));
        assertEquals(2, RichCodeTextArea.cellWidth('日'));
        assertEquals(0, RichCodeTextArea.cellWidth('́'));
        assertEquals(1, RichCodeTextArea.cellWidth('é'));
        assertEquals(RichCodeTextArea.TAB_CELLS, RichCodeTextArea.cellWidth('\t'));
    }

    @Test
    void selectionDeletionAndReplacementWorkWithKeysAndTyping() {
        RichCodeTextArea area = area(0, 0, 600, 200);
        area.setText("hello world");
        key(area, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_MOD_CONTROL);
        assertEquals(6, area.caret(), "wortweise rechts");
        key(area, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_MOD_SHIFT | GLFW.GLFW_MOD_CONTROL);
        assertEquals("world", area.selectedText());
        type(area, "Welt");
        assertEquals("hello Welt", area.getText());
        key(area, GLFW.GLFW_KEY_A, GLFW.GLFW_MOD_CONTROL);
        assertEquals("hello Welt", area.selectedText());
        key(area, GLFW.GLFW_KEY_BACKSPACE, 0);
        assertEquals("", area.getText());
        assertFalse(area.hasSelection());
    }

    @Test
    void undoRedoCommandStackCoalescesTypingAndRestoresSelection() {
        AtomicLong now = new AtomicLong(1_000_000_000L);
        RichCodeTextArea area = area(0, 0, 600, 200);
        area.setClock(now::get);
        area.setText("");
        type(area, "abc");
        now.addAndGet(2_000_000_000L);
        type(area, "def");
        assertEquals(2, area.undoDepth(), "schnell Getipptes wird zusammengefasst, Pause trennt");
        key(area, GLFW.GLFW_KEY_ENTER, 0);
        type(area, "x");
        assertEquals("abcdef\nx", area.getText());

        area.undo();
        assertEquals("abcdef\n", area.getText());
        area.undo();
        assertEquals("abcdef", area.getText());
        area.undo();
        assertEquals("abc", area.getText());
        assertEquals(3, area.caret());
        key(area, GLFW.GLFW_KEY_Z, GLFW.GLFW_MOD_CONTROL);
        assertEquals("", area.getText());
        assertFalse(area.undo(), "nichts mehr rückgängig");
        assertEquals(4, area.redoDepth());

        key(area, GLFW.GLFW_KEY_Z, GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SHIFT);
        key(area, GLFW.GLFW_KEY_Y, GLFW.GLFW_MOD_CONTROL);
        assertEquals("abcdef", area.getText());

        // Löschen einer Auswahl ist ein eigener Befehl; Undo stellt Text und Auswahl wieder her.
        area.setSelection(1, 4);
        area.deleteBackward();
        assertEquals("aef", area.getText());
        area.undo();
        assertEquals("abcdef", area.getText());
        assertEquals("bcd", area.selectedText());

        // Eine neue Änderung verwirft den Redo-Zweig.
        area.insert("!");
        assertEquals(0, area.redoDepth());
    }

    @Test
    void undoHistoryIsBounded() {
        RichCodeTextArea area = area(0, 0, 600, 200);
        for (int i = 0; i < 1500; i++) {
            area.insert("x\n");
        }
        assertEquals(1000, area.undoDepth());
    }

    @Test
    void syntaxSpansFollowEditsAndSplitRows() {
        RichCodeTextArea area = area(0, 0, widthForCells(30), 200);
        area.setHighlighter(text -> {
            List<RichCodeTextArea.Span> spans = new ArrayList<>();
            int at = text.indexOf("jump");
            while (at >= 0) {
                spans.add(new RichCodeTextArea.Span(at, at + 4, "#ff7b72"));
                at = text.indexOf("jump", at + 4);
            }
            return spans;
        });
        area.setText("jump a\nx jump b");
        assertEquals(2, area.spans().size());
        assertEquals(1, area.spansOfRow(0).size());
        area.setSelection(0, 4);
        area.insert("");
        assertEquals(1, area.spans().size(), "Highlighter läuft nach jeder Änderung neu");
        assertEquals(new RichCodeTextArea.Span(9 - 4, 13 - 4, "#ff7b72"), area.spans().get(0));
    }

    @Test
    void mouseClickAndDragPlaceCaretAndSelection() {
        RichCodeTextArea area = area(10, 20, 600, 200);
        area.setText("abcdef\nghij");
        float left = 10 + GUTTER;
        area.dispatchMouseDown(left + 3 * 8 + 1, 20 + 5, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(3, area.caret());
        area.dispatchMouseMove(left + 2 * 8, 20 + 18 + 5);
        assertEquals("def\ngh", area.selectedText());
        area.dispatchMouseUp(left, 20, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        area.dispatchMouseMove(left, 20);
        assertEquals("def\ngh", area.selectedText(), "nach dem Loslassen wird nicht mehr gezogen");
    }

    @Test
    void surrogatePairsAndAccentClustersAreSingleSteps() {
        RichCodeTextArea area = area(0, 0, 600, 200);
        area.dispatchCharTyped(Character.highSurrogate(0x1F600));
        area.dispatchCharTyped(Character.lowSurrogate(0x1F600));
        assertEquals(2, area.length());
        key(area, GLFW.GLFW_KEY_BACKSPACE, 0);
        assertEquals(0, area.length());

        area.setText("éx");
        area.setSelection(0, 0);
        key(area, GLFW.GLFW_KEY_RIGHT, 0);
        assertEquals(2, area.caret(), "e + kombinierender Akut = ein Cursor-Schritt");
        key(area, GLFW.GLFW_KEY_BACKSPACE, 0);
        assertEquals("x", area.getText(), "Backspace löscht das ganze Zeichen samt Akzent");
    }

    // ---- IME-Cursor-Rechteck ------------------------------------------------------------------------------------

    @Test
    void imeRectSitsExactlyOnTheCursorBaselineForCjkAndAccents() {
        float x0 = 25.0f;
        float y0 = 40.0f;
        RichCodeTextArea area = area(x0, y0, 700, 300);
        List<Rect2f> reported = new ArrayList<>();
        area.attachIme(reported::add);
        float left = x0 + GUTTER;

        area.setText("ab日本語c\nzweite Zeile");
        area.setSelection(4, 4);
        Rect2f r = area.imeRect();
        assertEquals(left + (2 + 4) * 8.0f, r.x(), 0.0f, "a,b = 2 Zellen, 日本 = 4 Zellen");
        assertEquals(y0, r.y(), 0.0f);
        assertEquals(y0 + RichCodeTextArea.BASELINE, r.bottom(), 0.0f, "Unterkante = Grundlinie");
        assertEquals(r, reported.get(reported.size() - 1), "jede Cursorbewegung wird der IME gemeldet");

        // Komposition in der zweiten Zeile: Preedit 「にほん」, Cursor nach 2 Zeichen.
        area.setSelection(area.getText().indexOf('z') + 3, area.getText().indexOf('z') + 3);
        area.setPreedit("にほん", 2);
        Rect2f composing = area.imeRect();
        assertEquals(left + (3 + 4) * 8.0f, composing.x(), 0.0f, "3 Zeichen davor + 2 breite Preedit-Zeichen");
        assertEquals(y0 + RichCodeTextArea.LINE_HEIGHT + RichCodeTextArea.BASELINE, composing.bottom(), 0.0f);
        assertEquals(composing, reported.get(reported.size() - 1));

        // Akzent-IME: Preedit mit kombinierendem Akzent hat Breite 1.
        area.setPreedit("é", 2);
        assertEquals(left + (3 + 1) * 8.0f, area.imeRect().x(), 0.0f);

        // Komposition endet: Cursor wieder ohne Preedit-Anteil.
        area.setPreedit("", 0);
        assertEquals(left + 3 * 8.0f, area.imeRect().x(), 0.0f);
    }

    @Test
    void imeRectFollowsWrapScrollingAndLayoutChanges() {
        RichCodeTextArea area = area(0, 0, widthForCells(10), 3 * RichCodeTextArea.LINE_HEIGHT);
        area.setText("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa");
        area.setSelection(area.length(), area.length());
        assertTrue(area.rowCount() > 5);
        Rect2f r = area.imeRect();
        assertTrue(r.bottom() <= 3 * RichCodeTextArea.LINE_HEIGHT, "Cursor bleibt im sichtbaren Bereich");
        assertTrue(area.topRow() > 0, "scrollt zum Cursor");
        assertEquals((area.rowOfOffset(area.caret()) - area.topRow()) * RichCodeTextArea.LINE_HEIGHT
                + RichCodeTextArea.BASELINE, r.bottom(), 0.0f);

        List<Rect2f> reported = new ArrayList<>();
        area.attachIme(reported::add);
        area.layout(new Rect2f(50, 60, widthForCells(10), 3 * RichCodeTextArea.LINE_HEIGHT));
        assertTrue(area.imeRect().x() >= 50.0f + GUTTER && area.imeRect().y() >= 60.0f);
        assertEquals(area.imeRect(), reported.get(reported.size() - 1), "Layout-Wechsel wird gemeldet");
    }

    @Test
    void windowRectConversionHandlesRetinaAndLetterboxing() {
        Rect2f logical = new Rect2f(960.0f, 540.0f, 1.0f, 14.0f);
        // Retina: Framebuffer doppelt so groß wie das Fenster, Canvas füllt das Fenster.
        assertArrayEquals(new int[]{960, 540, 1, 14}, GlfwImeBridge.toWindowRect(logical,
                new Rect2f(0, 0, 3840, 2160), 1920, 1080, new int[]{3840, 2160}, new int[]{1920, 1080}));
        // Letterbox: 1000x1000-Fenster, Canvas 1000x562.5 mittig.
        int[] box = GlfwImeBridge.toWindowRect(logical, new Rect2f(0, 218.75f, 1000, 562.5f), 1920, 1080,
                new int[]{1000, 1000}, new int[]{1000, 1000});
        assertEquals(500, box[0]);
        assertEquals(Math.round(218.75f + 540.0f * 562.5f / 1080.0f), box[1]);
        long bottom = Math.round(218.75f + (540.0f + 14.0f) * 562.5f / 1080.0f);
        assertEquals(bottom, box[1] + box[3], "Unterkante bleibt auf der Grundlinie");
        assertTrue(box[2] >= 1 && box[3] >= 1);
    }
}
