package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.List;

/**
 * Scroll-Container mit {@code position: sticky} ({@code #1853}): Sektionsüberschriften kleben am oberen Rand, bis die
 * nächste sie hinausschiebt; die erste Tabellenspalte klebt beim waagerechten Scrollen am linken Rand. Die
 * Scroll-Offsets werden auf ganze Pixel gerastet und alle Positionen daraus abgeleitet, damit nichts zittert.
 */
public class StickyScrollContainer extends UiNode {

    private static final float STEP = 40.0f;

    private record Entry(UiNode node, UiNode firstColumn, boolean header) {
    }

    private final List<Entry> entries = new ArrayList<>();
    private float columnWidth;
    private float contentWidth;
    private float contentHeight;
    private double scrollX;
    private double scrollY;

    /** Erzeugt einen leeren Container. */
    public StickyScrollContainer() {
    }

    /**
     * Beginnt eine Sektion mit klebender Überschrift.
     *
     * @param header Überschrift mit bevorzugter Höhe
     * @return {@code this}
     */
    public StickyScrollContainer addSection(UiNode header) {
        header.setZIndex(2);
        addChild(header);
        entries.add(new Entry(header, null, true));
        return this;
    }

    /**
     * Fügt eine Zeile an.
     *
     * @param row Zeile mit bevorzugter Höhe
     * @return {@code this}
     */
    public StickyScrollContainer addRow(UiNode row) {
        addChild(row);
        entries.add(new Entry(row, null, false));
        return this;
    }

    /**
     * Fügt eine Tabellenzeile mit klebender erster Spalte an.
     *
     * @param firstColumn erste Zelle; sollte einen Hintergrund haben
     * @param cells       übrige Zellen
     * @return {@code this}
     */
    public StickyScrollContainer addRow(UiNode firstColumn, UiNode cells) {
        firstColumn.setZIndex(1);
        addChild(cells);
        addChild(firstColumn);
        entries.add(new Entry(cells, firstColumn, false));
        return this;
    }

    /**
     * Legt die Spaltenmaße fest.
     *
     * @param firstColumnWidth Breite der ersten Spalte
     * @param totalWidth       Gesamtbreite inklusive erster Spalte ({@code 0} = Sichtbreite)
     * @return {@code this}
     */
    public StickyScrollContainer setColumnWidths(float firstColumnWidth, float totalWidth) {
        this.columnWidth = Math.max(0.0f, firstColumnWidth);
        this.contentWidth = Math.max(0.0f, totalWidth);
        return this;
    }

    /**
     * Setzt die Scroll-Offsets (geklemmt).
     *
     * @param x waagerecht
     * @param y senkrecht
     */
    public void setScroll(double x, double y) {
        Rect2f inner = getContentBounds();
        this.scrollX = Math.clamp(x, 0.0, Math.max(0.0, contentWidth - inner.width()));
        this.scrollY = Math.clamp(y, 0.0, Math.max(0.0, contentHeight - inner.height()));
        place();
    }

    /**
     * Senkrechter Offset.
     *
     * @return Offset
     */
    public double getScrollY() {
        return scrollY;
    }

    /**
     * Waagerechter Offset.
     *
     * @return Offset
     */
    public double getScrollX() {
        return scrollX;
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        setScroll(scrollX, scrollY);
    }

    private void place() {
        Rect2f inner = getContentBounds();
        float width = Math.max(contentWidth, inner.width());
        int n = entries.size();
        float[] heights = new float[n];
        float[] tops = new float[n];
        float total = 0.0f;
        for (int i = 0; i < n; i++) {
            Vec2f size = entries.get(i).node().measure(width, 0.0f);
            heights[i] = size.y();
            tops[i] = total;
            total += heights[i];
        }
        boolean firstPass = contentHeight != total;
        contentHeight = total;
        if (firstPass) {
            scrollY = Math.clamp(scrollY, 0.0, Math.max(0.0, total - inner.height()));
        }
        float sx = Math.round(scrollX);
        float sy = Math.round(scrollY);
        float nextHeader = Float.POSITIVE_INFINITY;
        for (int i = n - 1; i >= 0; i--) {
            Entry e = entries.get(i);
            float natural = inner.y() + tops[i] - sy;
            if (e.header()) {
                float y = Math.max(natural, Math.min(inner.y(), nextHeader - heights[i]));
                nextHeader = natural;
                e.node().layout(new Rect2f(inner.x(), y, inner.width(), heights[i]));
            } else if (e.firstColumn() == null) {
                e.node().layout(new Rect2f(inner.x() - sx, natural, width, heights[i]));
            } else {
                e.node().layout(new Rect2f(inner.x() + columnWidth - sx, natural, width - columnWidth, heights[i]));
                e.firstColumn().layout(new Rect2f(inner.x(), natural, columnWidth, heights[i]));
            }
        }
    }

    @Override
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!isVisible() || getAlpha() <= 0.0f) {
            return;
        }
        drawBackgroundBox(pipeline, getAlpha());
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, getContentBounds());
        try {
            for (UiNode child : paintOrder()) {
                if (child.isVisible() && child.getBounds().intersects(getContentBounds())) {
                    child.render(pipeline, fontManager, textureManager, elapsedSeconds);
                }
            }
        } finally {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double delta) {
        double before = scrollY;
        setScroll(scrollX, scrollY - delta * STEP);
        return before != scrollY;
    }
}
