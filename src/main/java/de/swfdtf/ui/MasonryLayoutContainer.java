package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Masonry-Layout ({@code #1854}): Jede sichtbare Karte kommt in die aktuell kürzeste Spalte. Bliebe die Differenz
 * der Spaltenhöhen dabei bei mindestens {@link #BALANCE_LIMIT} mittleren Kartenhöhen, wird stattdessen mit den
 * höchsten Karten zuerst verteilt; innerhalb einer Spalte bleibt die Kind-Reihenfolge erhalten.
 */
public class MasonryLayoutContainer extends UiNode {

    /** Zulässige Spaltendifferenz in mittleren Kartenhöhen. */
    public static final float BALANCE_LIMIT = 1.2f;

    private int columns = 3;
    private float gap = 12.0f;
    private float[] columnHeights = new float[0];

    /** Erzeugt einen leeren Container mit drei Spalten. */
    public MasonryLayoutContainer() {
    }

    /**
     * Setzt Spaltenzahl und Abstand.
     *
     * @param count   Spalten ({@code >= 1})
     * @param spacing Abstand zwischen Karten und Spalten
     * @return {@code this}
     */
    public MasonryLayoutContainer setColumns(int count, float spacing) {
        this.columns = Math.max(1, count);
        this.gap = Math.max(0.0f, spacing);
        return this;
    }

    /**
     * Liefert die Spaltenhöhen des letzten Layouts ohne Innenrand.
     *
     * @return Kopie der Höhen
     */
    public float[] columnHeights() {
        return columnHeights.clone();
    }

    private float columnWidth(float innerWidth) {
        return Math.max(0.0f, (innerWidth - gap * (columns - 1)) / columns);
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float w = getPreferredWidth() > 0.0f ? getPreferredWidth() : availableWidth;
        if (getPreferredHeight() > 0.0f) {
            return new Vec2f(w, getPreferredHeight());
        }
        float inner = Math.max(0.0f, w - getPaddingLeft() - getPaddingRight());
        float max = 0.0f;
        for (float h : distribute(visibleCards(), heights(visibleCards(), columnWidth(inner)), null)) {
            max = Math.max(max, h);
        }
        return new Vec2f(w, max + getPaddingTop() + getPaddingBottom());
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        Rect2f inner = getContentBounds();
        float width = columnWidth(inner.width());
        List<UiNode> cards = visibleCards();
        float[] heights = heights(cards, width);
        int[] target = new int[cards.size()];
        columnHeights = distribute(cards, heights, target);
        float[] cursor = new float[columns];
        for (int i = 0; i < cards.size(); i++) {
            int c = target[i];
            cards.get(i).layout(new Rect2f(inner.x() + c * (width + gap), inner.y() + cursor[c], width, heights[i]));
            cursor[c] += heights[i] + gap;
        }
    }

    private List<UiNode> visibleCards() {
        List<UiNode> cards = new ArrayList<>();
        for (UiNode child : children) {
            if (child.isVisible()) {
                cards.add(child);
            }
        }
        return cards;
    }

    private float[] heights(List<UiNode> cards, float width) {
        float[] out = new float[cards.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = cards.get(i).measure(width, 0.0f).y();
        }
        return out;
    }

    private float[] distribute(List<UiNode> cards, float[] heights, int[] target) {
        int[] chosen = target != null ? target : new int[cards.size()];
        List<Integer> order = new ArrayList<>();
        double sum = 0.0;
        for (int i = 0; i < heights.length; i++) {
            order.add(i);
            sum += heights[i];
        }
        float[] result = fill(order, heights, chosen);
        float low = Float.MAX_VALUE;
        float high = 0.0f;
        for (float h : result) {
            low = Math.min(low, h);
            high = Math.max(high, h);
        }
        if (heights.length > 0 && high - low >= BALANCE_LIMIT * (sum / heights.length)) {
            order.sort(Comparator.comparingDouble((Integer i) -> heights[i]).reversed());
            result = fill(order, heights, chosen);
        }
        return result;
    }

    private float[] fill(List<Integer> order, float[] heights, int[] target) {
        float[] column = new float[columns];
        boolean[] used = new boolean[columns];
        for (int i : order) {
            int best = 0;
            for (int c = 1; c < columns; c++) {
                if (column[c] < column[best]) {
                    best = c;
                }
            }
            column[best] += (used[best] ? gap : 0.0f) + heights[i];
            used[best] = true;
            target[i] = best;
        }
        return column;
    }
}
