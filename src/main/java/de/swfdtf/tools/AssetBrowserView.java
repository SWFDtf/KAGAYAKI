package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.util.List;
import java.util.Objects;

/**
 * Virtualisiertes Treffer-Grid des Asset-Browsers ({@code #1243}): nur die sichtbaren Zellen existieren als
 * Widgets, unabhängig von der Trefferzahl. Mausrad scrollt zeilenweise.
 */
public final class AssetBrowserView extends UiNode {

    /** Zellbreite. */
    public static final float CELL_WIDTH = 160.0f;
    /** Zellhöhe. */
    public static final float CELL_HEIGHT = 40.0f;

    private final AssetSearchIndex index;
    private AssetSearchIndex.Result result;
    private int firstRow;

    /**
     * Erzeugt den Browser mit allen Assets.
     *
     * @param index Suchindex
     */
    public AssetBrowserView(AssetSearchIndex index) {
        this.index = Objects.requireNonNull(index, "index");
        this.result = index.search(new AssetSearchIndex.Query(null, null, null, null, null, null, null, null, null));
    }

    /**
     * Führt die Abfrage aus und baut das Grid neu auf.
     *
     * @param query Abfrage
     * @return Ergebnis
     */
    public AssetSearchIndex.Result apply(AssetSearchIndex.Query query) {
        result = index.search(query);
        firstRow = 0;
        layout(getBounds());
        return result;
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        int columns = Math.max(1, (int) (area.width() / CELL_WIDTH));
        int rows = Math.max(0, (int) Math.ceil(area.height() / CELL_HEIGHT));
        List<AssetCatalogIndex.AssetRecord> hits = result.hits();
        int maxRow = Math.max(0, (hits.size() + columns - 1) / columns - (int) (area.height() / CELL_HEIGHT));
        firstRow = Math.clamp(firstRow, 0, maxRow);
        int start = firstRow * columns;
        int visible = Math.max(0, Math.min(rows * columns, hits.size() - start));
        while (getChildren().size() > visible) {
            removeChild(getChildren().get(getChildren().size() - 1));
        }
        while (getChildren().size() < visible) {
            addChild(new TextWidget(""));
        }
        for (int i = 0; i < visible; i++) {
            String path = hits.get(start + i).path();
            TextWidget cell = (TextWidget) getChildren().get(i);
            cell.setText(path.substring(path.lastIndexOf('/') + 1));
            cell.layout(new Rect2f(area.x() + i % columns * CELL_WIDTH, area.y() + i / columns * CELL_HEIGHT,
                    CELL_WIDTH, CELL_HEIGHT));
        }
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        firstRow -= (int) Math.signum(scrollY);
        layout(getBounds());
        return true;
    }
}
