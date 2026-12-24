package de.swfdtf.ui;

import de.swfdtf.core.GamepadNavigationRouter.NavigationDirection;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.Objects;
import java.util.function.Function;

/**
 * Zweistick-Inventar ({@code #1953}): linker Stick wählt Gitterzellen, rechter Stick scrollt die Beschreibung.
 *
 * <p>Solange der rechte Stick ausgelenkt ist, bleibt die gewählte Zelle gesperrt. Der {@link ScreenManager}
 * leitet beide Sticks an das fokussierte Widget.</p>
 */
public class DualStickInventoryMode extends UiNode implements GamepadNavigationCapture {

    private static final float SCROLL_PIXELS_PER_SECOND = 900.0f;
    private static final float GAP = 16.0f;

    private final InventoryMatrixWidget grid;
    private final int columns;
    private final int rows;
    private final float cellSize;
    private final Viewport card = new Viewport();
    private final TextWidget lore = new TextWidget("");
    private final Function<InventoryMatrixWidget.Item, String> describe;
    private int column;
    private int row;
    private boolean rightStickActive;

    /**
     * Erzeugt Gitter und Infokasten.
     *
     * @param columns   Spalten
     * @param rows      Zeilen
     * @param cellSize  Zellgröße
     * @param describe  Beschreibung eines Gegenstands
     */
    public DualStickInventoryMode(int columns, int rows, float cellSize,
                                  Function<InventoryMatrixWidget.Item, String> describe) {
        this.grid = new InventoryMatrixWidget(columns, rows, cellSize);
        this.columns = columns;
        this.rows = rows;
        this.cellSize = cellSize;
        this.describe = Objects.requireNonNull(describe, "describe");
        card.addChild(lore);
        addChild(grid);
        addChild(card);
        setFocusable(true);
    }

    /**
     * Liefert das Gitter zum Befüllen.
     *
     * @return Inventar-Gitter
     */
    public InventoryMatrixWidget grid() {
        return grid;
    }

    /**
     * Liefert den Infokasten.
     *
     * @return scrollbarer Bereich
     */
    public Viewport infoCard() {
        return card;
    }

    /**
     * Liefert die gewählte Spalte.
     *
     * @return Spalte
     */
    public int selectedColumn() {
        return column;
    }

    /**
     * Liefert die gewählte Zeile.
     *
     * @return Zeile
     */
    public int selectedRow() {
        return row;
    }

    /**
     * Wertet den rechten Stick aus.
     *
     * @param x  X-Auslenkung nach Deadzone
     * @param y  Y-Auslenkung nach Deadzone
     * @param dt Sekunden
     */
    public void applyRightStick(float x, float y, double dt) {
        rightStickActive = x != 0.0f || y != 0.0f;
        if (y != 0.0f) {
            card.setScrollY(card.getScrollY() + y * (float) (SCROLL_PIXELS_PER_SECOND * dt));
        }
    }

    @Override
    public boolean navigate(NavigationDirection direction) {
        int dx = direction == NavigationDirection.LEFT ? -1 : direction == NavigationDirection.RIGHT ? 1 : 0;
        int dy = direction == NavigationDirection.UP ? -1 : direction == NavigationDirection.DOWN ? 1 : 0;
        if (dx == 0 && dy == 0) {
            return false;
        }
        if (!rightStickActive) {
            select(column + dx, row + dy);
        }
        return true;
    }

    /**
     * Wählt eine Zelle und zeigt ihre Beschreibung von oben.
     *
     * @param newColumn Spalte (wird begrenzt)
     * @param newRow    Zeile (wird begrenzt)
     */
    public void select(int newColumn, int newRow) {
        column = Math.clamp(newColumn, 0, columns - 1);
        row = Math.clamp(newRow, 0, rows - 1);
        InventoryMatrixWidget.Placement placement = grid.placementAt(column, row);
        lore.setText(placement == null ? "" : describe.apply(placement.item()));
        card.setScrollY(0.0f);
        Rect2f bounds = getBounds();
        if (bounds != null) {
            layout(bounds);
        }
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        return new Vec2f(columns * cellSize * 2.0f + GAP, rows * cellSize);
    }

    @Override
    public void layout(Rect2f resolved) {
        setBounds(resolved);
        float width = columns * cellSize;
        grid.layout(new Rect2f(resolved.x(), resolved.y(), width, rows * cellSize));
        card.layout(new Rect2f(resolved.x() + width + GAP, resolved.y(),
                Math.max(0.0f, resolved.width() - width - GAP), resolved.height()));
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (isFocused()) {
            Rect2f b = getBounds();
            UiRenderSupport.drawRect(pipeline, b.x() + column * cellSize, b.y() + (row + 1) * cellSize - 4.0f,
                    cellSize, 4.0f, ThemePalette.ACTIVE_SELECTED, getAlpha());
        }
    }
}
