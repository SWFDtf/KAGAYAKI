package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #2635}: visuelle Caret-Navigation, Split-Caret und lückenlose Auswahl in
 * {@code "Hello مرحبا 123"}.
 */
class StudioTextFieldBidiTest {

    private static final String MIXED = "Hello مرحبا 123";
    private static final float EPS = 0.0001f;

    /** Bewusst ungleiche Breiten, damit Sprünge in X sichtbar würden. */
    private static float width(char ch) {
        if (Character.isDigit(ch)) {
            return 8.0f;
        }
        if (ch == ' ') {
            return 5.0f;
        }
        return ch >= 0x0600 ? 12.0f : 10.0f;
    }

    private static StudioTextField field() {
        StudioTextField f = new StudioTextField();
        f.setAdvance(StudioTextFieldBidiTest::width);
        f.setText(MIXED);
        f.setFocused(true);
        return f;
    }

    private static void press(StudioTextField f, int key, int mods) {
        assertTrue(f.dispatchKeyPressed(key, mods));
    }

    @Test
    void displayOrderFollowsUnicodeBidi() {
        StudioTextField f = field();
        assertEquals(15, MIXED.length());
        assertEquals("Hello 123 ابحرم", f.model().visualText());
        assertFalse(f.model().isBaseRtl());
    }

    @Test
    void arrowKeysWalkTheDisplayWithoutJumpsInBothDirections() {
        StudioTextField f = field();
        f.setCaretSlot(0, false);
        String shown = f.model().visualText();
        List<Integer> offsets = new ArrayList<>();
        float lastX = f.caretView().primaryX();
        assertEquals(0.0f, lastX, EPS);
        for (int step = 1; step <= 15; step++) {
            press(f, GLFW.GLFW_KEY_RIGHT, 0);
            assertEquals(step, f.getCaretSlot(), "genau ein Anzeigezeichen je Tastendruck");
            float x = f.caretView().primaryX();
            assertEquals(width(shown.charAt(step - 1)), x - lastX, EPS, "Schritt " + step);
            lastX = x;
            offsets.add(f.getCaretOffset());
        }
        // Am Ende bleibt der Caret stehen.
        press(f, GLFW.GLFW_KEY_RIGHT, 0);
        assertEquals(15, f.getCaretSlot());
        // Das Ziel ist logisch NICHT monoton: bei reiner Logik-Navigation gäbe es keine Rücksprünge.
        boolean logicalJump = false;
        for (int i = 1; i < offsets.size(); i++) {
            logicalJump |= Math.abs(offsets.get(i) - offsets.get(i - 1)) > 1;
        }
        assertTrue(logicalJump, "Offsets: " + offsets);

        for (int step = 14; step >= 0; step--) {
            press(f, GLFW.GLFW_KEY_LEFT, 0);
            assertEquals(step, f.getCaretSlot());
            float x = f.caretView().primaryX();
            assertEquals(width(shown.charAt(step)), lastX - x, EPS);
            lastX = x;
        }
        press(f, GLFW.GLFW_KEY_LEFT, 0);
        assertEquals(0, f.getCaretSlot());
        press(f, GLFW.GLFW_KEY_END, 0);
        assertEquals(15, f.getCaretSlot());
        press(f, GLFW.GLFW_KEY_HOME, 0);
        assertEquals(0, f.getCaretSlot());
    }

    @Test
    void splitCaretAppearsExactlyAtDirectionChanges() {
        StudioTextField f = field();
        List<Integer> splitSlots = new ArrayList<>();
        for (int slot = 0; slot <= 15; slot++) {
            f.setCaretSlot(slot, false);
            StudioTextField.CaretView view = f.caretView();
            assertEquals(f.model().slotX(slot), view.primaryX(), EPS);
            if (view.isSplit()) {
                splitSlots.add(slot);
                assertTrue(Math.abs(view.secondaryX() - view.primaryX()) > EPS);
            }
        }
        // "Hello " | "123 ابحرم": Wechsel LTR->RTL-Lauf bei Platz 6 und sein logisches Gegenstück am Laufende.
        assertTrue(splitSlots.contains(6), "Split bei Platz 6: " + splitSlots);
        assertTrue(splitSlots.contains(15), "Split am Laufende: " + splitSlots);
        for (int interior : new int[]{1, 2, 3, 4, 10, 12}) {
            f.setCaretSlot(interior, false);
            assertFalse(f.caretView().isSplit(), "Platz " + interior);
        }
        // Beide Carets eines Offsets zeigen auf dieselbe logische Stelle.
        f.setCaretSlot(6, false);
        int offset = f.getCaretOffset();
        int[] slots = f.model().slotsOfOffset(offset);
        assertEquals(2, slots.length);
        assertEquals(f.model().slotX(slots[0]), Math.min(f.caretView().primaryX(), f.caretView().secondaryX()), EPS);
        assertEquals(f.model().slotX(slots[1]), Math.max(f.caretView().primaryX(), f.caretView().secondaryX()), EPS);
    }

    @Test
    void shiftArrowsSelectGaplessVisualRangesInBothDirections() {
        StudioTextField f = field();
        f.setCaretSlot(0, false);
        for (int k = 1; k <= 15; k++) {
            press(f, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_MOD_SHIFT);
            assertSelectionCoversExactlyTheSelectedCells(f, 0, k);
        }
        f.setCaretSlot(9, false);
        for (int k = 1; k <= 9; k++) {
            press(f, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_MOD_SHIFT);
            assertSelectionCoversExactlyTheSelectedCells(f, 9, 9 - k);
        }
        // Auswahl über den Richtungswechsel: logisch zerrissen, visuell ein Stück.
        f.setCaretSlot(4, false);
        for (int i = 0; i < 4; i++) {
            press(f, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_MOD_SHIFT);
        }
        assertEquals(1, f.selectionRects(20.0f).size());
        assertEquals("o 12", f.getSelectedText().replace("3", ""));
    }

    private static void assertSelectionCoversExactlyTheSelectedCells(StudioTextField f, int anchor, int caret) {
        BidiTextModel m = f.model();
        int lo = Math.min(anchor, caret);
        int hi = Math.max(anchor, caret);
        List<Rect2f> rects = f.selectionRects(20.0f);
        assertEquals(1, rects.size(), "ein zusammenhängendes Rechteck");
        Rect2f r = rects.get(0);
        assertEquals(m.slotX(lo), r.x(), EPS);
        assertEquals(m.slotX(hi), r.right(), EPS);
        float covered = 0.0f;
        String shown = m.visualText();
        for (int v = 0; v < shown.length(); v++) {
            float cellL = m.slotX(v);
            float cellR = m.slotX(v + 1);
            boolean selected = v >= lo && v < hi;
            boolean inside = cellL >= r.x() - EPS && cellR <= r.right() + EPS;
            assertEquals(selected, inside, "Zelle " + v);
            if (selected) {
                covered += cellR - cellL;
            }
        }
        assertEquals(r.width(), covered, EPS, "keine Lücken: Summe der Zellbreiten == Rechteckbreite");
    }

    @Test
    void typingBackspaceAndSelectionDeleteEditTheLogicalText() {
        StudioTextField f = field();
        List<String> changes = new ArrayList<>();
        f.setOnChanged(changes::add);
        f.setCaretSlot(5, false);
        assertTrue(f.dispatchCharTyped('X'));
        assertEquals("HelloX مرحبا 123", f.getText());
        press(f, GLFW.GLFW_KEY_BACKSPACE, 0);
        assertEquals(MIXED, f.getText());
        // Auswahl "123" (Anzeigeplätze 6..9) löschen.
        f.setCaretSlot(6, false);
        for (int i = 0; i < 3; i++) {
            press(f, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_MOD_SHIFT);
        }
        assertEquals("123", f.getSelectedText());
        press(f, GLFW.GLFW_KEY_DELETE, 0);
        assertEquals("Hello مرحبا ", f.getText());
        assertFalse(f.hasSelection());
        assertTrue(changes.size() >= 3);
        f.setCaretSlot(0, false);
        press(f, GLFW.GLFW_KEY_A, GLFW.GLFW_MOD_CONTROL);
        assertEquals(f.getText().length(), f.getSelectedText().length());
    }

    @Test
    void mouseClickPlacesCaretOnNearestVisualSlot() {
        StudioTextField f = field();
        f.layout(new Rect2f(0.0f, 0.0f, 340.0f, 44.0f));
        float originX = f.getContentBounds().x();
        float targetX = originX + f.model().slotX(7) + 1.0f;
        assertTrue(f.dispatchMouseDown(targetX, 20.0f, 0));
        assertEquals(7, f.getCaretSlot());
        f.dispatchMouseUp(targetX, 20.0f, 0);
    }
}
