package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Mehrzelliges Matrix-Inventar mit rechteckigen Item-Flächen, Stapeln, Schnelltransfer, Auto-Sort und
 * Kategorie-Filter ({@code #1839}).
 *
 * <p>Die Belegung liegt als Zellenraster vor: Platzierungs- und Kollisionsprüfung eines {@code w×h}-Items liest
 * höchstens {@code w*h} Zellen, unabhängig von der Anzahl bereits abgelegter Items. Bedienung: Linksklick nimmt
 * auf bzw. legt ab (gleiche Items werden gestapelt), Rechtsklick halbiert einen Stapel, {@code Shift+Klick}
 * überträgt in das Ziel-Inventar, {@code Escape} legt zurück.</p>
 */
public class InventoryMatrixWidget extends UiNode {

    /**
     * Unveränderlicher Item-Stapel.
     *
     * @param id       Item-Typ (gleiche IDs sind stapelbar)
     * @param category Kategorie für den Filter
     * @param width    Breite in Zellen
     * @param height   Höhe in Zellen
     * @param count    Anzahl im Stapel
     * @param maxStack maximale Stapelgröße
     */
    public record Item(String id, String category, int width, int height, int count, int maxStack) {
        /** Prüft Maße und Anzahl. */
        public Item {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(category, "category");
            if (width < 1 || height < 1 || count < 1 || maxStack < count) {
                throw new IllegalArgumentException("Ungültiges Item: " + id);
            }
        }

        /**
         * Liefert denselben Typ mit anderer Anzahl.
         *
         * @param newCount Anzahl
         * @return neuer Stapel
         */
        public Item withCount(int newCount) {
            return new Item(id, category, width, height, newCount, maxStack);
        }
    }

    /**
     * Abgelegter Stapel.
     *
     * @param handle stabile Kennung innerhalb dieses Inventars
     * @param item   Stapel
     * @param x      linke Spalte
     * @param y      obere Zeile
     */
    public record Placement(int handle, Item item, int x, int y) {
    }

    private final int columns;
    private final int rows;
    private final float cellSize;
    private int[] cells;
    private Map<Integer, Placement> placements = new LinkedHashMap<>();
    private int nextHandle = 1;
    private int lastProbeCount;
    private String categoryFilter;
    private InventoryMatrixWidget transferTarget;
    private int heldHandle;
    private int grabX;
    private int grabY;

    /**
     * Erzeugt ein leeres Inventar.
     *
     * @param columns  Spalten
     * @param rows     Zeilen
     * @param cellSize Zellengröße in logischen Pixeln
     */
    public InventoryMatrixWidget(int columns, int rows, float cellSize) {
        if (columns < 1 || rows < 1 || cellSize <= 0.0f) {
            throw new IllegalArgumentException("Ungültiges Raster");
        }
        this.columns = columns;
        this.rows = rows;
        this.cellSize = cellSize;
        this.cells = new int[columns * rows];
        setFocusable(true);
    }

    /**
     * Prüft, ob eine Fläche frei ist.
     *
     * @param width  Breite in Zellen
     * @param height Höhe in Zellen
     * @param x      linke Spalte
     * @param y      obere Zeile
     * @return {@code true} wenn die Fläche im Raster liegt und frei ist
     */
    public boolean canPlace(int width, int height, int x, int y) {
        return fits(width, height, x, y, 0);
    }

    private boolean fits(int width, int height, int x, int y, int ignoreHandle) {
        lastProbeCount = 0;
        if (x < 0 || y < 0 || x + width > columns || y + height > rows) {
            return false;
        }
        for (int row = y; row < y + height; row++) {
            for (int col = x; col < x + width; col++) {
                lastProbeCount++;
                int occupant = cells[row * columns + col];
                if (occupant != 0 && occupant != ignoreHandle) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Liefert die Zahl der bei der letzten Prüfung gelesenen Zellen.
     *
     * @return Zellzugriffe
     */
    public int getLastProbeCount() {
        return lastProbeCount;
    }

    /**
     * Legt einen Stapel an eine feste Position.
     *
     * @param item Stapel
     * @param x    linke Spalte
     * @param y    obere Zeile
     * @return Handle oder {@code 0} bei Ablehnung
     */
    public int place(Item item, int x, int y) {
        if (!fits(item.width(), item.height(), x, y, 0)) {
            return 0;
        }
        Placement placement = new Placement(nextHandle++, item, x, y);
        placements.put(placement.handle(), placement);
        fill(placement, placement.handle());
        return placement.handle();
    }

    /**
     * Fügt Items ein: erst vorhandene Stapel auffüllen, dann freie Flächen zeilenweise belegen.
     *
     * @param item Stapel
     * @return nicht untergebrachte Anzahl
     */
    public int add(Item item) {
        int remaining = item.count();
        for (Placement p : List.copyOf(placements.values())) {
            if (remaining > 0 && p.item().id().equals(item.id())) {
                int moved = Math.min(remaining, p.item().maxStack() - p.item().count());
                if (moved > 0) {
                    replace(p, p.item().withCount(p.item().count() + moved));
                    remaining -= moved;
                }
            }
        }
        return remaining > 0 && !placeFirstFree(item.withCount(remaining)) ? remaining : 0;
    }

    private boolean placeFirstFree(Item item) {
        for (int y = 0; y + item.height() <= rows; y++) {
            for (int x = 0; x + item.width() <= columns; x++) {
                if (place(item, x, y) != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Entfernt einen Stapel.
     *
     * @param handle Handle
     * @return entfernter Stapel oder {@code null}
     */
    public Item remove(int handle) {
        Placement p = placements.remove(handle);
        if (p == null) {
            return null;
        }
        fill(p, 0);
        if (heldHandle == handle) {
            heldHandle = 0;
        }
        return p.item();
    }

    /**
     * Verschiebt einen Stapel.
     *
     * @param handle Handle
     * @param x      linke Spalte
     * @param y      obere Zeile
     * @return {@code false} bei Überlappung oder unbekanntem Handle (Raster bleibt unverändert)
     */
    public boolean move(int handle, int x, int y) {
        Placement p = placements.get(handle);
        if (p == null || !fits(p.item().width(), p.item().height(), x, y, handle)) {
            return false;
        }
        fill(p, 0);
        Placement moved = new Placement(handle, p.item(), x, y);
        placements.put(handle, moved);
        fill(moved, handle);
        return true;
    }

    /**
     * Teilt einen Stapel; der abgetrennte Teil landet auf der ersten freien Fläche.
     *
     * @param handle Handle
     * @param amount abzutrennende Anzahl
     * @return {@code false} bei ungültiger Anzahl oder fehlendem Platz
     */
    public boolean split(int handle, int amount) {
        Placement p = placements.get(handle);
        if (p == null || amount < 1 || amount >= p.item().count() || !placeFirstFree(p.item().withCount(amount))) {
            return false;
        }
        replace(p, p.item().withCount(p.item().count() - amount));
        return true;
    }

    /**
     * Überträgt einen Stapel (ganz oder soweit Platz ist) in ein anderes Inventar.
     *
     * @param handle Handle
     * @param target Ziel
     * @return übertragene Anzahl
     */
    public int quickTransfer(int handle, InventoryMatrixWidget target) {
        Placement p = placements.get(handle);
        if (p == null || target == null || target == this) {
            return 0;
        }
        int leftover = target.add(p.item());
        if (leftover == 0) {
            remove(handle);
        } else if (leftover < p.item().count()) {
            replace(p, p.item().withCount(leftover));
        }
        return p.item().count() - leftover;
    }

    /**
     * Sortiert deterministisch (Fläche, Höhe, Kategorie, ID, Anzahl) und packt zeilenweise neu.
     *
     * @return {@code false}, wenn die Neupackung nicht aufgeht; dann bleibt alles unverändert
     */
    public boolean autoSort() {
        List<Placement> order = new ArrayList<>(placements.values());
        order.sort(Comparator
                .comparingInt((Placement p) -> -p.item().width() * p.item().height())
                .thenComparingInt(p -> -p.item().height())
                .thenComparing(p -> p.item().category())
                .thenComparing(p -> p.item().id())
                .thenComparingInt(p -> -p.item().count())
                .thenComparingInt(Placement::handle));
        int[] oldCells = cells;
        Map<Integer, Placement> oldPlacements = placements;
        cells = new int[columns * rows];
        placements = new LinkedHashMap<>();
        for (Placement p : order) {
            if (!reinsert(p)) {
                cells = oldCells;
                placements = oldPlacements;
                return false;
            }
        }
        heldHandle = 0;
        return true;
    }

    private boolean reinsert(Placement p) {
        for (int y = 0; y + p.item().height() <= rows; y++) {
            for (int x = 0; x + p.item().width() <= columns; x++) {
                if (fits(p.item().width(), p.item().height(), x, y, 0)) {
                    Placement placed = new Placement(p.handle(), p.item(), x, y);
                    placements.put(p.handle(), placed);
                    fill(placed, p.handle());
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Setzt den Kategorie-Filter; ausgefilterte Items sind abgedunkelt und nicht anklickbar.
     *
     * @param category Kategorie oder {@code null} für alle
     */
    public void setCategoryFilter(String category) {
        this.categoryFilter = category;
        heldHandle = 0;
    }

    /**
     * Liefert die zum Filter passenden Stapel.
     *
     * @return Platzierungen
     */
    public List<Placement> getVisiblePlacements() {
        return placements.values().stream().filter(this::matchesFilter).toList();
    }

    /**
     * Liefert alle Stapel.
     *
     * @return Platzierungen
     */
    public List<Placement> getPlacements() {
        return List.copyOf(placements.values());
    }

    /**
     * Liefert den Stapel an einer Zelle.
     *
     * @param x Spalte
     * @param y Zeile
     * @return Platzierung oder {@code null}
     */
    public Placement placementAt(int x, int y) {
        if (x < 0 || y < 0 || x >= columns || y >= rows) {
            return null;
        }
        return placements.get(cells[y * columns + x]);
    }

    /**
     * Setzt das Ziel für {@code Shift+Klick}.
     *
     * @param target Ziel-Inventar oder {@code null}
     */
    public void setTransferTarget(InventoryMatrixWidget target) {
        this.transferTarget = target;
    }

    /**
     * Liefert den gerade aufgenommenen Stapel.
     *
     * @return Handle oder {@code 0}
     */
    public int getHeldHandle() {
        return heldHandle;
    }

    private boolean matchesFilter(Placement p) {
        return categoryFilter == null || categoryFilter.equals(p.item().category());
    }

    private void replace(Placement p, Item item) {
        placements.put(p.handle(), new Placement(p.handle(), item, p.x(), p.y()));
    }

    private void fill(Placement p, int value) {
        for (int row = p.y(); row < p.y() + p.item().height(); row++) {
            for (int col = p.x(); col < p.x() + p.item().width(); col++) {
                cells[row * columns + col] = value;
            }
        }
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        return new Vec2f(columns * cellSize + getPaddingLeft() + getPaddingRight(),
                rows * cellSize + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        Rect2f inner = getContentBounds();
        int x = (int) Math.floor((lx - inner.x()) / cellSize);
        int y = (int) Math.floor((ly - inner.y()) / cellSize);
        if (x < 0 || y < 0 || x >= columns || y >= rows) {
            return false;
        }
        Placement clicked = placementAt(x, y);
        if (clicked != null && !matchesFilter(clicked)) {
            clicked = null;
        }
        if (heldHandle != 0) {
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                drop(clicked, x, y);
            }
        } else if (clicked != null && button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            split(clicked.handle(), clicked.item().count() / 2);
        } else if (clicked != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if ((UiNode.activeModifiers() & GLFW.GLFW_MOD_SHIFT) != 0) {
                quickTransfer(clicked.handle(), transferTarget);
            } else {
                heldHandle = clicked.handle();
                grabX = x - clicked.x();
                grabY = y - clicked.y();
            }
        }
        return true;
    }

    private void drop(Placement clicked, int x, int y) {
        Placement held = placements.get(heldHandle);
        if (clicked != null && clicked.handle() != heldHandle && clicked.item().id().equals(held.item().id())) {
            int moved = Math.min(held.item().count(), clicked.item().maxStack() - clicked.item().count());
            if (moved > 0) {
                replace(clicked, clicked.item().withCount(clicked.item().count() + moved));
                if (moved == held.item().count()) {
                    remove(held.handle());
                } else {
                    replace(held, held.item().withCount(held.item().count() - moved));
                }
                heldHandle = 0;
            }
        } else if (move(heldHandle, x - grabX, y - grabY)) {
            heldHandle = 0;
        }
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE && heldHandle != 0) {
            heldHandle = 0;
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        Rect2f inner = getContentBounds();
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                UiRenderSupport.drawRect(pipeline, inner.x() + x * cellSize + 1.0f, inner.y() + y * cellSize + 1.0f,
                        cellSize - 2.0f, cellSize - 2.0f, ThemePalette.PANEL_SURFACE, getAlpha());
            }
        }
        for (Placement p : placements.values()) {
            float x = inner.x() + p.x() * cellSize;
            float y = inner.y() + p.y() * cellSize;
            float alpha = matchesFilter(p) ? getAlpha() : getAlpha() * 0.25f;
            UiRenderSupport.drawRect(pipeline, x + 2.0f, y + 2.0f, p.item().width() * cellSize - 4.0f,
                    p.item().height() * cellSize - 4.0f,
                    p.handle() == heldHandle ? ThemePalette.ACTIVE_SELECTED : ThemePalette.ACCENT_IDLE, alpha);
            String label = p.item().count() > 1 ? p.item().id() + " x" + p.item().count() : p.item().id();
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, label, x + 5.0f, y + 5.0f, 12.0f,
                    ThemePalette.TEXT_PRIMARY, false);
        }
    }
}
