package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Virtualisierte Liste mit einklappbaren Gruppen und mitlaufendem Gruppenkopf ({@code #1909}). Ein äußerer
 * {@link FenwickTree} hält je Gruppe die Höhe aus Kopf und Körper, ein innerer je Gruppe die Zeilenhöhen.
 * Ein- und Ausklappen ist damit ein einziges äußeres Update in {@code O(log n)}, unabhängig von der Gruppengröße.
 */
public final class GroupedVirtualListView extends UiNode {

    /**
     * Gruppe.
     *
     * @param title Kopftext
     * @param items Einträge
     */
    public record Group(String title, List<String> items) {
        /** Kopiert die Einträge. */
        public Group {
            items = List.copyOf(items);
        }
    }

    /**
     * Sichtbare Zeile.
     *
     * @param group Gruppe
     * @param item  Eintrag oder {@code -1} für den Kopf
     * @param y     Oberkante in Canvas-Koordinaten
     * @param height Höhe
     */
    public record Row(int group, int item, float y, float height) {
    }

    private static final float FONT_SIZE = 16.0f;

    private final List<Group> groups;
    private final float headerHeight;
    private final FenwickTree[] rows;
    private final FenwickTree outer;
    private final boolean[] collapsed;
    private double scrollY;
    private long outerUpdates;

    /**
     * Erzeugt die Liste.
     *
     * @param groups       Gruppen
     * @param headerHeight Kopfhöhe
     * @param rowHeight    Zeilenhöhe
     */
    public GroupedVirtualListView(List<Group> groups, float headerHeight, float rowHeight) {
        this.groups = List.copyOf(groups);
        this.headerHeight = headerHeight;
        this.rows = new FenwickTree[this.groups.size()];
        this.collapsed = new boolean[this.groups.size()];
        double[] totals = new double[this.groups.size()];
        for (int g = 0; g < rows.length; g++) {
            double[] heights = new double[this.groups.get(g).items().size()];
            java.util.Arrays.fill(heights, rowHeight);
            rows[g] = new FenwickTree(heights);
            totals[g] = headerHeight + rows[g].total();
        }
        this.outer = new FenwickTree(totals);
    }

    /**
     * Klappt eine Gruppe ein oder aus.
     *
     * @param group Gruppe
     * @param value {@code true} für eingeklappt
     */
    public void setCollapsed(int group, boolean value) {
        if (collapsed[group] != value) {
            collapsed[group] = value;
            outer.set(group, headerHeight + (value ? 0.0 : rows[group].total()));
            outerUpdates++;
            setScrollY(scrollY);
        }
    }

    /**
     * Zustand einer Gruppe.
     *
     * @param group Gruppe
     * @return {@code true}, wenn eingeklappt
     */
    public boolean isCollapsed(int group) {
        return collapsed[group];
    }

    /**
     * Gesamthöhe des Inhalts.
     *
     * @return Höhe
     */
    public double contentHeight() {
        return outer.total();
    }

    /**
     * Anzahl der Updates des äußeren Baums (Messgröße).
     *
     * @return Updates
     */
    public long outerUpdates() {
        return outerUpdates;
    }

    /**
     * Setzt den Scroll-Offset (geklemmt).
     *
     * @param value Offset
     */
    public void setScrollY(double value) {
        scrollY = Math.max(0.0, Math.min(value, outer.total() - getContentBounds().height()));
    }

    /**
     * Scroll-Offset.
     *
     * @return Offset
     */
    public double getScrollY() {
        return scrollY;
    }

    /**
     * Sichtbare Zeilen in Zeichenreihenfolge ohne den mitlaufenden Kopf.
     *
     * @return Zeilen
     */
    public List<Row> visibleRows() {
        List<Row> out = new ArrayList<>();
        Rect2f inner = getContentBounds();
        if (groups.isEmpty()) {
            return out;
        }
        int g = outer.indexOf(scrollY);
        double top = inner.y() + outer.prefixSum(g) - scrollY;
        double end = inner.bottom();
        for (; g < groups.size() && top < end; g++) {
            if (top + headerHeight > inner.y()) {
                out.add(new Row(g, -1, (float) top, headerHeight));
            }
            if (!collapsed[g] && rows[g].size() > 0) {
                double body = top + headerHeight;
                int i = rows[g].indexOf(Math.max(0.0, inner.y() - body));
                for (; i < rows[g].size(); i++) {
                    double y = body + rows[g].prefixSum(i);
                    if (y >= end) {
                        break;
                    }
                    out.add(new Row(g, i, (float) y, (float) rows[g].get(i)));
                }
            }
            top += outer.get(g);
        }
        return out;
    }

    /**
     * Mitlaufender Kopf der obersten Gruppe; der nächste Kopf schiebt ihn hinaus.
     *
     * @return Kopf oder {@code null} bei leerer Liste
     */
    public Row stickyHeader() {
        if (groups.isEmpty()) {
            return null;
        }
        int g = outer.indexOf(scrollY);
        double nextTop = outer.prefixSum(g + 1) - scrollY;
        float y = getContentBounds().y() + (float) Math.min(0.0, nextTop - headerHeight);
        return new Row(g, -1, y, headerHeight);
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !getContentBounds().contains(lx, ly)) {
            return false;
        }
        Row sticky = stickyHeader();
        if (sticky != null && ly < sticky.y() + sticky.height()) {
            int g = sticky.group();
            setCollapsed(g, !collapsed[g]);
            setScrollY(outer.prefixSum(g));
            return true;
        }
        for (Row row : visibleRows()) {
            if (row.item() < 0 && ly >= row.y() && ly < row.y() + row.height()) {
                setCollapsed(row.group(), !collapsed[row.group()]);
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollDelta) {
        if (!getBounds().contains(lx, ly)) {
            return false;
        }
        setScrollY(scrollY - scrollDelta * 60.0);
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, getContentBounds());
        try {
            for (Row row : visibleRows()) {
                draw(pipeline, fontManager, textureManager, row);
            }
            Row sticky = stickyHeader();
            if (sticky != null) {
                draw(pipeline, fontManager, textureManager, sticky);
            }
        } finally {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }

    private void draw(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, Row row) {
        Rect2f inner = getContentBounds();
        Group group = groups.get(row.group());
        String text = group.title();
        if (row.item() >= 0) {
            text = group.items().get(row.item());
        } else {
            UiRenderSupport.drawRect(pipeline, inner.x(), row.y(), inner.width(), row.height(),
                    ThemePalette.ELEVATED, getAlpha());
            text = (collapsed[row.group()] ? "+ " : "- ") + text;
        }
        CodeTextPainter.draw(pipeline, fontManager, textureManager, text,
                inner.x() + (row.item() < 0 ? 8.0f : 24.0f), row.y() + 4.0f, FONT_SIZE,
                ThemePalette.TEXT_PRIMARY, getAlpha());
    }
}
