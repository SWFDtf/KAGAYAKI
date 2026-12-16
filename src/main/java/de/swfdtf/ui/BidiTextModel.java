package de.swfdtf.ui;

import java.text.Bidi;
import java.util.Objects;

/**
 * Anzeigereihenfolge und Caret-Geometrie gemischter LTR-/RTL-Texte ({@code #2635}).
 *
 * <p>Die Reihenfolge stammt aus dem Unicode-Bidi-Algorithmus ({@link Bidi}, Absatzrichtung = erste starke
 * Richtung, sonst LTR). Der Caret lebt auf <em>visuellen Plätzen</em> {@code 0..n} (Platz {@code v} liegt links
 * vom {@code v}-ten angezeigten Zeichen); Pfeiltasten verschieben ihn deshalb immer um genau ein angezeigtes
 * Zeichen, unabhängig von der Textrichtung. Jeder Platz gehört zu einem logischen Einfügeoffset
 * ({@link #logicalOffsetAtSlot(int)}); an Richtungswechseln gehört ein logischer Offset zu <em>zwei</em> Plätzen
 * ({@link #slotsOfOffset(int)}), dort wird ein geteilter Caret gezeichnet. Die Auswahl ist ein visuelles
 * Intervall und damit lückenlos.</p>
 *
 * <p>Zeichen sind UTF-16-Einheiten; Arabisch-Verbindungsformen (Shaping) übernimmt der Schriftrenderer nicht.</p>
 */
public final class BidiTextModel {

    /** Vorschubbreite eines Zeichens in Layoutpixeln. */
    @FunctionalInterface
    public interface Advance {
        /**
         * Liefert den Vorschub.
         *
         * @param ch Zeichen
         * @return Breite in Pixeln ({@code >= 0})
         */
        float of(char ch);
    }

    private final String text;
    private final int[] levels;
    private final int[] visualToLogical;
    private final int[] logicalToVisual;
    private final float[] slotX;
    private final boolean baseRtl;

    /**
     * Analysiert {@code text}.
     *
     * @param text    Text ({@code null} wie leer)
     * @param advance Vorschubfunktion
     */
    public BidiTextModel(String text, Advance advance) {
        this.text = text == null ? "" : text;
        Objects.requireNonNull(advance, "advance");
        int n = this.text.length();
        levels = new int[n];
        visualToLogical = new int[n];
        logicalToVisual = new int[n];
        slotX = new float[n + 1];
        if (n == 0) {
            baseRtl = false;
            return;
        }
        Bidi bidi = new Bidi(this.text, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT);
        baseRtl = bidi.getBaseLevel() == 1;
        Integer[] order = new Integer[n];
        byte[] lv = new byte[n];
        for (int i = 0; i < n; i++) {
            levels[i] = bidi.getLevelAt(i);
            lv[i] = (byte) levels[i];
            order[i] = i;
        }
        Bidi.reorderVisually(lv, 0, order, 0, n);
        for (int v = 0; v < n; v++) {
            visualToLogical[v] = order[v];
            logicalToVisual[order[v]] = v;
        }
        for (int v = 0; v < n; v++) {
            slotX[v + 1] = slotX[v] + Math.max(0.0f, advance.of(this.text.charAt(visualToLogical[v])));
        }
    }

    /**
     * Liefert den analysierten Text.
     *
     * @return logischer Text
     */
    public String text() {
        return text;
    }

    /**
     * Liefert die Zeichenanzahl.
     *
     * @return Länge
     */
    public int length() {
        return text.length();
    }

    /**
     * Liefert, ob die Absatzrichtung rechts-nach-links ist.
     *
     * @return {@code true} bei RTL-Absatz
     */
    public boolean isBaseRtl() {
        return baseRtl;
    }

    /**
     * Liefert, ob ein Zeichen in einem RTL-Lauf liegt (ungerade Ebene).
     *
     * @param logicalIndex logischer Index
     * @return {@code true} bei RTL
     */
    public boolean isRtl(int logicalIndex) {
        return (levels[logicalIndex] & 1) == 1;
    }

    /**
     * Liefert den Anzeigeplatz eines logischen Zeichens.
     *
     * @param logicalIndex logischer Index
     * @return visueller Index ({@code 0..n-1})
     */
    public int visualIndexOf(int logicalIndex) {
        return logicalToVisual[logicalIndex];
    }

    /**
     * Liefert das logische Zeichen an einer Anzeigeposition.
     *
     * @param visualIndex visueller Index
     * @return logischer Index
     */
    public int logicalIndexAt(int visualIndex) {
        return visualToLogical[visualIndex];
    }

    /**
     * Liefert den Text in Anzeigereihenfolge (von links nach rechts).
     *
     * @return Anzeigetext
     */
    public String visualText() {
        StringBuilder sb = new StringBuilder(text.length());
        for (int v = 0; v < text.length(); v++) {
            sb.append(text.charAt(visualToLogical[v]));
        }
        return sb.toString();
    }

    /**
     * Liefert die Anzahl der Caret-Plätze.
     *
     * @return {@code n + 1}
     */
    public int slotCount() {
        return text.length() + 1;
    }

    /**
     * Liefert die X-Koordinate eines Caret-Platzes relativ zum linken Textrand.
     *
     * @param slot Platz {@code 0..n}
     * @return X in Pixeln
     */
    public float slotX(int slot) {
        return slotX[slot];
    }

    /**
     * Liefert die Gesamtbreite.
     *
     * @return Breite in Pixeln
     */
    public float width() {
        return slotX[text.length()];
    }

    /**
     * Liefert den Platz mit dem geringsten Abstand zu {@code x}.
     *
     * @param x X relativ zum linken Textrand
     * @return Platz {@code 0..n}
     */
    public int slotAtX(float x) {
        int best = 0;
        float bestDist = Float.MAX_VALUE;
        for (int s = 0; s <= text.length(); s++) {
            float d = Math.abs(slotX[s] - x);
            if (d < bestDist) {
                bestDist = d;
                best = s;
            }
        }
        return best;
    }

    /**
     * Liefert den logischen Einfügeoffset eines Platzes. Unterscheiden sich die Offsets des linken und rechten
     * Nachbarn (Richtungswechsel), gilt der Nachbar, dessen Ebenenparität der Absatzrichtung entspricht; sonst der
     * linke.
     *
     * @param slot Platz {@code 0..n}
     * @return Offset {@code 0..n}
     */
    public int logicalOffsetAtSlot(int slot) {
        int n = text.length();
        if (n == 0) {
            return 0;
        }
        boolean hasLeft = slot > 0;
        boolean hasRight = slot < n;
        int fromLeft = -1;
        int fromRight = -1;
        int leftLogical = -1;
        int rightLogical = -1;
        if (hasLeft) {
            leftLogical = visualToLogical[slot - 1];
            fromLeft = isRtl(leftLogical) ? leftLogical : leftLogical + 1;
        }
        if (hasRight) {
            rightLogical = visualToLogical[slot];
            fromRight = isRtl(rightLogical) ? rightLogical + 1 : rightLogical;
        }
        if (!hasLeft) {
            return fromRight;
        }
        if (!hasRight || fromLeft == fromRight) {
            return fromLeft;
        }
        int baseParity = baseRtl ? 1 : 0;
        boolean leftMatches = (levels[leftLogical] & 1) == baseParity;
        boolean rightMatches = (levels[rightLogical] & 1) == baseParity;
        return !leftMatches && rightMatches ? fromRight : fromLeft;
    }

    /**
     * Liefert alle Plätze eines logischen Offsets: einen im Inneren eines Laufs, zwei an Richtungswechseln.
     *
     * @param offset Offset {@code 0..n}
     * @return aufsteigend sortierte Plätze (Länge 1 oder 2)
     */
    public int[] slotsOfOffset(int offset) {
        int n = text.length();
        if (n == 0) {
            return new int[]{0};
        }
        int fromPrev = -1;
        int fromNext = -1;
        if (offset > 0) {
            int c = offset - 1;
            fromPrev = logicalToVisual[c] + (isRtl(c) ? 0 : 1);
        }
        if (offset < n) {
            fromNext = logicalToVisual[offset] + (isRtl(offset) ? 1 : 0);
        }
        if (fromPrev < 0) {
            return new int[]{fromNext};
        }
        if (fromNext < 0 || fromPrev == fromNext) {
            return new int[]{fromPrev};
        }
        return new int[]{Math.min(fromPrev, fromNext), Math.max(fromPrev, fromNext)};
    }

    /**
     * Liefert den Text eines visuellen Intervalls in logischer Reihenfolge.
     *
     * @param fromSlot erster Platz (einschließlich)
     * @param toSlot   letzter Platz (ausschließlich)
     * @return Zeichen der Anzeigezellen {@code [fromSlot, toSlot)}
     */
    public String textInSlots(int fromSlot, int toSlot) {
        StringBuilder sb = new StringBuilder();
        boolean[] in = selectedMask(fromSlot, toSlot);
        for (int i = 0; i < in.length; i++) {
            if (in[i]) {
                sb.append(text.charAt(i));
            }
        }
        return sb.toString();
    }

    /**
     * Entfernt die Zeichen eines visuellen Intervalls.
     *
     * @param fromSlot erster Platz (einschließlich)
     * @param toSlot   letzter Platz (ausschließlich)
     * @return Text ohne diese Zeichen
     */
    public String withoutSlots(int fromSlot, int toSlot) {
        StringBuilder sb = new StringBuilder();
        boolean[] in = selectedMask(fromSlot, toSlot);
        for (int i = 0; i < in.length; i++) {
            if (!in[i]) {
                sb.append(text.charAt(i));
            }
        }
        return sb.toString();
    }

    private boolean[] selectedMask(int fromSlot, int toSlot) {
        boolean[] in = new boolean[text.length()];
        int lo = Math.max(0, Math.min(fromSlot, toSlot));
        int hi = Math.min(text.length(), Math.max(fromSlot, toSlot));
        for (int v = lo; v < hi; v++) {
            in[visualToLogical[v]] = true;
        }
        return in;
    }
}
