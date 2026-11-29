package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.Arrays;
import java.util.Objects;

/**
 * Virtualisierte Scroll-Liste bzw. Datentabelle für 100.000+ Zeilen unterschiedlicher Höhe ({@code #1825}).
 *
 * <p>Zeilenhöhen liegen in einem {@link FenwickTree}; die erste sichtbare Zeile wird per Binary Lifting in
 * {@code O(log n)} aus dem Scroll-Offset bestimmt, die Zeilen-Oberkante per Präfixsumme. Nur die Zeilen im
 * sichtbaren Fenster werden gebunden, gelayoutet, gerendert und hit-getestet. Die Zeilen-Widgets stammen aus
 * einem festen Pool, der nur wächst, bis er das größte sichtbare Fenster abdeckt; ein Fenstercache
 * (Slot → Zeile) sorgt dafür, dass beim Scrollen nur neu sichtbar gewordene Zeilen über
 * {@link RowAdapter#bindRow(UiNode, int)} neu gebunden werden. Höhenänderungen einzelner Zeilen kosten
 * {@code O(log n)} ({@link #setRowHeight(int, float)}). Für Tabellen liefert der Adapter z. B. eine {@link HBox}
 * mit Zellen-Widgets je Zeile.</p>
 */
public class VirtualScrollView extends UiNode {

    /** Datenquelle und Widget-Fabrik. */
    public interface RowAdapter {
        /**
         * Liefert die Zeilenanzahl.
         *
         * @return Anzahl
         */
        int rowCount();

        /**
         * Liefert die Höhe einer Zeile.
         *
         * @param row Zeile
         * @return Höhe in logischen Pixeln (≥ 0)
         */
        float rowHeight(int row);

        /**
         * Erzeugt ein neues, wiederverwendbares Zeilen-Widget.
         *
         * @return Widget
         */
        UiNode createRowWidget();

        /**
         * Bindet ein (recyceltes) Widget an eine Zeile.
         *
         * @param widget Widget aus dem Pool
         * @param row    Zeile
         */
        void bindRow(UiNode widget, int row);
    }

    private final RowAdapter adapter;
    private FenwickTree heights;
    private UiNode[] pool = new UiNode[0];
    private int[] slotRow = new int[0];
    private double scrollY;
    private int firstVisibleRow = -1;
    private int lastVisibleRow = -1;
    private long bindCount;
    private int lastRowsVisited;
    private float scrollStep = 60.0f;

    /**
     * Erzeugt die Liste und liest alle Zeilenhöhen einmalig ({@code O(n)}).
     *
     * @param adapter Datenquelle
     */
    public VirtualScrollView(RowAdapter adapter) {
        this.adapter = Objects.requireNonNull(adapter, "adapter");
        rebuildHeights();
    }

    /**
     * Liest nach einer Datenänderung alle Zeilenhöhen neu ein und verwirft den Fenstercache.
     */
    public void notifyDataChanged() {
        rebuildHeights();
        Arrays.fill(slotRow, -1);
        setScrollY(scrollY);
    }

    /**
     * Ändert die Höhe einer Zeile in {@code O(log n)}.
     *
     * @param row    Zeile
     * @param height neue Höhe
     */
    public void setRowHeight(int row, float height) {
        heights.set(row, Math.max(0.0f, height));
    }

    /**
     * Liefert die Gesamthöhe aller Zeilen.
     *
     * @return Inhaltshöhe
     */
    public double getContentHeight() {
        return heights.total();
    }

    /**
     * Liefert die Oberkante einer Zeile im Inhalt.
     *
     * @param row Zeile
     * @return Offset
     */
    public double rowTop(int row) {
        return heights.prefixSum(row);
    }

    /**
     * Liefert den maximalen Scroll-Offset.
     *
     * @return maximaler Offset (≥ 0)
     */
    public double getMaxScrollY() {
        return Math.max(0.0, heights.total() - getContentBounds().height());
    }

    /**
     * Setzt den Scroll-Offset (geklemmt).
     *
     * @param value Offset
     */
    public void setScrollY(double value) {
        this.scrollY = Math.max(0.0, Math.min(value, getMaxScrollY()));
    }

    /**
     * Verschiebt den Scroll-Offset.
     *
     * @param delta Verschiebung in Pixeln
     */
    public void scrollBy(double delta) {
        setScrollY(scrollY + delta);
    }

    /**
     * Scrollt, bis die Zeile oben sichtbar ist.
     *
     * @param row Zeile
     */
    public void scrollToRow(int row) {
        setScrollY(heights.prefixSum(row));
    }

    /**
     * Liefert den Scroll-Offset.
     *
     * @return Offset
     */
    public double getScrollY() {
        return scrollY;
    }

    /**
     * Setzt die Scroll-Schrittweite pro Mausrad-Raste.
     *
     * @param step Pixel pro Raste
     */
    public void setScrollStep(float step) {
        this.scrollStep = Math.max(1.0f, step);
    }

    /**
     * Liefert die erste sichtbare Zeile des letzten Layouts.
     *
     * @return Zeile oder {@code -1}
     */
    public int getFirstVisibleRow() {
        return firstVisibleRow;
    }

    /**
     * Liefert die letzte sichtbare Zeile des letzten Layouts.
     *
     * @return Zeile oder {@code -1}
     */
    public int getLastVisibleRow() {
        return lastVisibleRow;
    }

    /**
     * Liefert die Größe des Widget-Pools.
     *
     * @return Anzahl erzeugter Zeilen-Widgets
     */
    public int getPoolSize() {
        return pool.length;
    }

    /**
     * Liefert die Anzahl der bisherigen {@link RowAdapter#bindRow}-Aufrufe.
     *
     * @return Bind-Aufrufe
     */
    public long getBindCount() {
        return bindCount;
    }

    /**
     * Liefert, wie viele Zeilen das letzte Layout angefasst hat.
     *
     * @return Zeilen im Fenster
     */
    public int getLastRowsVisited() {
        return lastRowsVisited;
    }

    /**
     * Liefert das Widget, das gerade eine Zeile darstellt.
     *
     * @param row Zeile
     * @return Widget oder {@code null}, wenn die Zeile nicht im Fenster liegt
     */
    public UiNode widgetForRow(int row) {
        for (int s = 0; s < pool.length; s++) {
            if (slotRow[s] == row) {
                return pool[s];
            }
        }
        return null;
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float w = getPreferredWidth() > 0.0f ? getPreferredWidth() : availableWidth;
        float h = getPreferredHeight() > 0.0f ? getPreferredHeight() : availableHeight;
        return new Vec2f(w, h);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds != null ? resolvedBounds : new Rect2f(0.0f, 0.0f, 0.0f, 0.0f));
        Rect2f inner = getContentBounds();
        setScrollY(scrollY);
        int rows = heights.size();
        if (rows == 0 || inner.height() <= 0.0f) {
            releaseAll();
            firstVisibleRow = -1;
            lastVisibleRow = -1;
            lastRowsVisited = 0;
            return;
        }
        int first = heights.indexOf(scrollY);
        double viewportEnd = scrollY + inner.height();
        double top = heights.prefixSum(first);
        int last = first;
        double cursor = top;
        while (last < rows) {
            cursor += heights.get(last);
            if (cursor >= viewportEnd || last == rows - 1) {
                break;
            }
            last++;
        }
        int needed = last - first + 1;
        ensurePool(needed);
        for (int s = 0; s < pool.length; s++) {
            if (slotRow[s] < first || slotRow[s] > last) {
                slotRow[s] = -1;
            }
        }
        double rowTop = top;
        for (int row = first; row <= last; row++) {
            int slot = slotOf(row);
            if (slot < 0) {
                slot = freeSlot();
                slotRow[slot] = row;
                adapter.bindRow(pool[slot], row);
                bindCount++;
            }
            float h = (float) heights.get(row);
            UiNode widget = pool[slot];
            widget.setVisible(true);
            widget.layout(new Rect2f(inner.x(), (float) (inner.y() + rowTop - scrollY), inner.width(), h));
            rowTop += h;
        }
        for (int s = 0; s < pool.length; s++) {
            if (slotRow[s] < 0) {
                pool[s].setVisible(false);
            }
        }
        firstVisibleRow = first;
        lastVisibleRow = last;
        lastRowsVisited = needed;
    }

    @Override
    public void render(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (!isVisible() || getAlpha() <= 0.0f) {
            return;
        }
        drawBackgroundBox(pipeline, getAlpha());
        Rect2f inner = getContentBounds();
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, inner);
        try {
            for (UiNode child : children) {
                if (child.isVisible()) {
                    child.render(pipeline, fontManager, textureManager, elapsedSeconds);
                }
            }
        } finally {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollDelta) {
        if (!getBounds().contains(lx, ly) || getMaxScrollY() <= 0.0) {
            return false;
        }
        scrollBy(-scrollDelta * scrollStep);
        return true;
    }

    private void rebuildHeights() {
        int count = Math.max(0, adapter.rowCount());
        double[] values = new double[count];
        for (int i = 0; i < count; i++) {
            values[i] = Math.max(0.0f, adapter.rowHeight(i));
        }
        heights = new FenwickTree(values);
    }

    private void ensurePool(int needed) {
        if (pool.length >= needed) {
            return;
        }
        int old = pool.length;
        pool = Arrays.copyOf(pool, needed);
        slotRow = Arrays.copyOf(slotRow, needed);
        for (int s = old; s < needed; s++) {
            UiNode widget = Objects.requireNonNull(adapter.createRowWidget(), "createRowWidget");
            widget.setVisible(false);
            pool[s] = widget;
            slotRow[s] = -1;
            addChild(widget);
        }
    }

    private int slotOf(int row) {
        for (int s = 0; s < slotRow.length; s++) {
            if (slotRow[s] == row) {
                return s;
            }
        }
        return -1;
    }

    private int freeSlot() {
        for (int s = 0; s < slotRow.length; s++) {
            if (slotRow[s] < 0) {
                return s;
            }
        }
        throw new IllegalStateException("Widget-Pool erschöpft");
    }

    private void releaseAll() {
        for (int s = 0; s < pool.length; s++) {
            slotRow[s] = -1;
            pool[s].setVisible(false);
        }
    }
}
