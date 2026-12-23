package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.List;

/**
 * Layout-Pass für Maßausdrücke ({@code #1855}) und {@code aspect-ratio} ({@code #1856}). {@link Screen#layout} ruft
 * {@link #apply} bis zur Stabilität und danach {@link #finish}.
 */
public final class UiCssSizes {

    private static final float EPSILON = 0.05f;

    /** Merkt, welche Vorzugsmaße aus dem Seitenverhältnis abgeleitet wurden. */
    static final class State {
        private float derivedWidth;
        private float derivedHeight;
    }

    private UiCssSizes() {
    }

    /**
     * Liest ein Seitenverhältnis ({@code 16/9}, {@code 16:9} oder Dezimalzahl).
     *
     * @param value Text
     * @return Breite durch Höhe
     * @throws IllegalArgumentException bei ungültigem Wert
     */
    public static float parseRatio(String value) {
        String[] parts = value.split("[/:]", -1);
        float ratio = parts.length == 2
                ? Float.parseFloat(parts[0].strip()) / Float.parseFloat(parts[1].strip())
                : Float.parseFloat(value.strip());
        if (!(ratio > 0.0f) || Float.isInfinite(ratio)) {
            throw new IllegalArgumentException("aspect-ratio: " + value);
        }
        return ratio;
    }

    /**
     * Schreibt ausgewertete Maße in die Vorzugsgrößen.
     *
     * @param node       Wurzel
     * @param viewWidth  Viewport-Breite
     * @param viewHeight Viewport-Höhe
     * @return {@code true}, wenn sich etwas geändert hat (neues Layout nötig)
     */
    public static boolean apply(UiNode node, float viewWidth, float viewHeight) {
        Rect2f parent = node.getParent() != null ? node.getParent().getContentBounds() : null;
        CssExpression width = node.widthExpression();
        CssExpression height = node.heightExpression();
        boolean changed = false;
        if (width != null) {
            float v = width.evaluate(new CssExpression.Context(
                    parent != null ? parent.width() : viewWidth, viewWidth, viewHeight));
            changed = differs(v, node.getPreferredWidth());
            node.setPreferredWidth(v);
        }
        if (height != null) {
            float v = height.evaluate(new CssExpression.Context(
                    parent != null ? parent.height() : viewHeight, viewWidth, viewHeight));
            changed |= differs(v, node.getPreferredHeight());
            node.setPreferredHeight(v);
        }
        if (node.getAspectRatio() > 0.0f) {
            changed |= applyRatio(node);
        }
        for (UiNode child : List.copyOf(node.getChildren())) {
            changed |= apply(child, viewWidth, viewHeight);
        }
        return changed;
    }

    private static boolean widthGiven(UiNode node) {
        return node.getPreferredWidth() > 0.0f && differs(node.getPreferredWidth(), node.cssSizes().derivedWidth);
    }

    private static boolean heightGiven(UiNode node) {
        return node.getPreferredHeight() > 0.0f && differs(node.getPreferredHeight(), node.cssSizes().derivedHeight);
    }

    private static boolean applyRatio(UiNode node) {
        State state = node.cssSizes();
        boolean w = widthGiven(node);
        boolean h = heightGiven(node);
        if (w && h) {
            return false;
        }
        if (h) {
            float v = node.getPreferredHeight() * node.getAspectRatio();
            boolean changed = differs(v, node.getPreferredWidth());
            node.setPreferredWidth(v);
            state.derivedWidth = v;
            return changed;
        }
        float base = w ? node.getPreferredWidth() : node.getBounds().width();
        float v = base / node.getAspectRatio();
        boolean changed = differs(v, node.getPreferredHeight());
        node.setPreferredHeight(v);
        state.derivedHeight = v;
        return changed;
    }

    /**
     * Erzwingt das Seitenverhältnis auf den aufgelösten Flächen, auch wenn ein Container eine Dimension gestreckt
     * hat.
     *
     * @param node Wurzel
     */
    public static void finish(UiNode node) {
        if (node.getAspectRatio() > 0.0f && !(widthGiven(node) && heightGiven(node))) {
            Rect2f b = node.getBounds();
            float w = heightGiven(node) ? b.height() * node.getAspectRatio() : b.width();
            float h = heightGiven(node) ? b.height() : b.width() / node.getAspectRatio();
            if (differs(w, b.width()) || differs(h, b.height())) {
                node.layout(new Rect2f(b.x(), b.y(), w, h));
            }
        }
        for (UiNode child : List.copyOf(node.getChildren())) {
            finish(child);
        }
    }

    private static boolean differs(float a, float b) {
        return Math.abs(a - b) > EPSILON;
    }
}
