package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Sortierbare Multi-Spalten-Datentabelle mit feststehender Kopfzeile, ziehbaren Spaltenbreiten und
 * Bereichs-Selektion auf Basis von {@link VirtualScrollView} ({@code #1840}).
 *
 * <p>Klick auf eine Kopfzelle sortiert nach dieser Spalte (erneut: Richtung umkehren), {@code Shift+Klick} ergänzt
 * eine nachrangige Sortierspalte. Sortiert wird stabil per TimSort ({@link Arrays#sort(Object[], Comparator)}).
 * Zeilen: Klick wählt, {@code Shift+Klick} wählt den Bereich ab dem Anker, {@code Strg+Klick} schaltet um.</p>
 */
public class DataTableWidget extends UiNode {

    private static final float HEADER_HEIGHT = 28.0f;
    private static final float ROW_HEIGHT = 24.0f;
    private static final float RESIZE_GRIP = 5.0f;
    private static final float MIN_COLUMN_WIDTH = 24.0f;

    /** Datenquelle in Modell-Zeilenreihenfolge. */
    public interface Model {
        /**
         * Liefert die Zeilenanzahl.
         *
         * @return Anzahl
         */
        int rowCount();

        /**
         * Liefert den Zahlenwert einer {@link ColumnType#NUMBER}-Zelle.
         *
         * @param row    Modell-Zeile
         * @param column Spalte
         * @return Wert
         */
        double number(int row, int column);

        /**
         * Liefert den Text einer {@link ColumnType#TEXT}-Zelle.
         *
         * @param row    Modell-Zeile
         * @param column Spalte
         * @return Text
         */
        String text(int row, int column);
    }

    /** Datentyp einer Spalte. */
    public enum ColumnType {
        /** Numerisch sortiert. */
        NUMBER,
        /** Lexikografisch sortiert. */
        TEXT
    }

    /**
     * Spaltendefinition.
     *
     * @param title Kopftext
     * @param type  Datentyp
     * @param width Anfangsbreite
     */
    public record Column(String title, ColumnType type, float width) {
        /** Prüft Pflichtfelder. */
        public Column {
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(type, "type");
        }
    }

    /**
     * Sortierschlüssel.
     *
     * @param column    Spalte
     * @param ascending Richtung
     */
    public record SortKey(int column, boolean ascending) {
    }

    private final Model model;
    private final List<Column> columns;
    private final float[] widths;
    private final VirtualScrollView body;
    private final BitSet selection = new BitSet();
    private List<SortKey> sortKeys = List.of();
    private int[] order;
    private int anchorRow = -1;
    private int resizingColumn = -1;
    private float resizeStartX;
    private float resizeStartWidth;

    /**
     * Erzeugt die Tabelle in Modellreihenfolge.
     *
     * @param model   Datenquelle
     * @param columns Spalten
     */
    public DataTableWidget(Model model, List<Column> columns) {
        this.model = Objects.requireNonNull(model, "model");
        this.columns = List.copyOf(columns);
        this.widths = new float[this.columns.size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = Math.max(MIN_COLUMN_WIDTH, this.columns.get(i).width());
        }
        this.order = identity(model.rowCount());
        this.body = new VirtualScrollView(new VirtualScrollView.RowAdapter() {
            @Override
            public int rowCount() {
                return order.length;
            }

            @Override
            public float rowHeight(int row) {
                return ROW_HEIGHT;
            }

            @Override
            public UiNode createRowWidget() {
                return new RowNode();
            }

            @Override
            public void bindRow(UiNode widget, int row) {
                ((RowNode) widget).viewRow = row;
            }
        });
        addChild(body);
    }

    private AccessibleTableNavigator navigator;

    void setNavigator(AccessibleTableNavigator value) {
        this.navigator = value;
        setFocusable(true);
    }

    AccessibleTableNavigator getNavigator() {
        return navigator;
    }

    int rowCount() {
        return order.length;
    }

    List<Column> columns() {
        return columns;
    }

    String viewCellText(int viewRow, int column) {
        return Objects.toString(cellText(order[viewRow], column), "");
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        return isFocused() && navigator != null && navigator.keyPressed(key);
    }

    /** Liest die Daten neu ein; Selektion wird verworfen, die Sortierung neu angewendet. */
    public void notifyDataChanged() {
        selection.clear();
        anchorRow = -1;
        sortBy(sortKeys);
    }

    /**
     * Sortiert nach den Schlüsseln in Rangfolge; leere Liste stellt die Modellreihenfolge her.
     *
     * @param keys Sortierschlüssel
     */
    public void sortBy(List<SortKey> keys) {
        sortKeys = List.copyOf(keys);
        int rows = model.rowCount();
        int[] next = identity(rows);
        if (!sortKeys.isEmpty()) {
            Comparator<Integer> comparator = null;
            for (SortKey key : sortKeys) {
                Comparator<Integer> step = comparatorFor(key.column(), rows);
                step = key.ascending() ? step : step.reversed();
                comparator = comparator == null ? step : comparator.thenComparing(step);
            }
            Integer[] boxed = new Integer[rows];
            for (int i = 0; i < rows; i++) {
                boxed[i] = i;
            }
            Arrays.sort(boxed, comparator);
            for (int i = 0; i < rows; i++) {
                next[i] = boxed[i];
            }
        }
        order = next;
        body.notifyDataChanged();
    }

    private Comparator<Integer> comparatorFor(int column, int rows) {
        if (columns.get(column).type() == ColumnType.NUMBER) {
            double[] values = new double[rows];
            for (int i = 0; i < rows; i++) {
                values[i] = model.number(i, column);
            }
            return (a, b) -> Double.compare(values[a], values[b]);
        }
        String[] values = new String[rows];
        for (int i = 0; i < rows; i++) {
            values[i] = Objects.toString(model.text(i, column), "");
        }
        return (a, b) -> values[a].compareTo(values[b]);
    }

    private static int[] identity(int rows) {
        int[] result = new int[rows];
        for (int i = 0; i < rows; i++) {
            result[i] = i;
        }
        return result;
    }

    /**
     * Liefert die aktiven Sortierschlüssel.
     *
     * @return Schlüssel in Rangfolge
     */
    public List<SortKey> getSortKeys() {
        return sortKeys;
    }

    /**
     * Liefert die Modell-Zeile an einer Anzeigeposition.
     *
     * @param viewRow Anzeigeposition
     * @return Modell-Zeile
     */
    public int modelRowAt(int viewRow) {
        return order[viewRow];
    }

    /**
     * Liefert die selektierten Modell-Zeilen.
     *
     * @return aufsteigende Indizes
     */
    public List<Integer> getSelectedModelRows() {
        List<Integer> result = new ArrayList<>(selection.cardinality());
        for (int i = selection.nextSetBit(0); i >= 0; i = selection.nextSetBit(i + 1)) {
            result.add(i);
        }
        return result;
    }

    /**
     * Liefert die aktuelle Breite einer Spalte.
     *
     * @param column Spalte
     * @return Breite
     */
    public float getColumnWidth(int column) {
        return widths[column];
    }

    /**
     * Liefert den virtualisierten Zeilenbereich.
     *
     * @return Scroll-Ansicht
     */
    public VirtualScrollView getBody() {
        return body;
    }

    /**
     * Liefert den Bereich der feststehenden Kopfzeile.
     *
     * @return Rechteck
     */
    public Rect2f getHeaderBounds() {
        Rect2f inner = getContentBounds();
        return new Rect2f(inner.x(), inner.y(), inner.width(), Math.min(HEADER_HEIGHT, inner.height()));
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        Rect2f inner = getContentBounds();
        body.layout(new Rect2f(inner.x(), inner.y() + HEADER_HEIGHT, inner.width(),
                Math.max(0.0f, inner.height() - HEADER_HEIGHT)));
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        int mods = UiNode.activeModifiers();
        if (getHeaderBounds().contains(lx, ly)) {
            headerPressed(lx, (mods & GLFW.GLFW_MOD_SHIFT) != 0);
            return true;
        }
        Rect2f area = body.getBounds();
        if (!area.contains(lx, ly)) {
            return false;
        }
        int viewRow = (int) ((ly - area.y() + body.getScrollY()) / ROW_HEIGHT);
        if (viewRow >= 0 && viewRow < order.length) {
            select(viewRow, mods);
        }
        return true;
    }

    private void headerPressed(float lx, boolean additive) {
        float right = getContentBounds().x();
        for (int i = 0; i < widths.length; i++) {
            float left = right;
            right += widths[i];
            if (Math.abs(lx - right) <= RESIZE_GRIP) {
                resizingColumn = i;
                resizeStartX = lx;
                resizeStartWidth = widths[i];
                return;
            }
            if (lx >= left && lx < right) {
                toggleSort(i, additive);
                return;
            }
        }
    }

    private void toggleSort(int column, boolean additive) {
        List<SortKey> next = new ArrayList<>(additive ? sortKeys : List.of());
        int existing = -1;
        for (int i = 0; i < sortKeys.size(); i++) {
            if (sortKeys.get(i).column() == column) {
                existing = i;
            }
        }
        boolean ascending = existing < 0 || !sortKeys.get(existing).ascending();
        if (additive && existing >= 0) {
            next.set(existing, new SortKey(column, ascending));
        } else {
            next.add(new SortKey(column, ascending));
        }
        sortBy(next);
    }

    private void select(int viewRow, int mods) {
        int row = order[viewRow];
        if ((mods & GLFW.GLFW_MOD_SHIFT) != 0 && anchorRow >= 0) {
            int anchorView = viewRow;
            for (int i = 0; i < order.length; i++) {
                if (order[i] == anchorRow) {
                    anchorView = i;
                    break;
                }
            }
            selection.clear();
            for (int i = Math.min(anchorView, viewRow); i <= Math.max(anchorView, viewRow); i++) {
                selection.set(order[i]);
            }
            return;
        }
        if ((mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0) {
            selection.flip(row);
        } else {
            selection.clear();
            selection.set(row);
        }
        anchorRow = row;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (resizingColumn >= 0) {
            widths[resizingColumn] = Math.max(MIN_COLUMN_WIDTH, resizeStartWidth + lx - resizeStartX);
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && resizingColumn >= 0) {
            resizingColumn = -1;
            return true;
        }
        return false;
    }

    @Override
    public void render(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        UiRenderSupport.ScissorState scissor = UiRenderSupport.pushScissor(pipeline, getContentBounds());
        try {
            super.render(pipeline, fontManager, textureManager, elapsedSeconds);
        } finally {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }

    @Override
    protected void renderSelf(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        Rect2f header = getHeaderBounds();
        UiRenderSupport.drawRect(pipeline, header.x(), header.y(), header.width(), header.height(),
                ThemePalette.ELEVATED, getAlpha());
        float x = header.x();
        for (int i = 0; i < widths.length; i++) {
            String title = columns.get(i).title();
            for (SortKey key : sortKeys) {
                if (key.column() == i) {
                    title += key.ascending() ? " ^" : " v";
                }
            }
            StudioWidgetPaint.text(pipeline, fontManager, textureManager, title, x + 6.0f, header.y() + 6.0f,
                    14.0f, ThemePalette.TEXT_PRIMARY, false);
            x += widths[i];
            UiRenderSupport.drawRect(pipeline, x - 1.0f, header.y(), 1.0f, header.height(),
                    ThemePalette.BORDER, getAlpha());
        }
    }

    private final class RowNode extends UiNode {
        private int viewRow;

        @Override
        protected void renderSelf(
                RenderPipeline2D pipeline,
                FontManager fontManager,
                TextureManager textureManager,
                double elapsedSeconds
        ) {
            Rect2f b = getBounds();
            int row = order[viewRow];
            if (selection.get(row)) {
                UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(),
                        ThemePalette.ACCENT_IDLE, getAlpha());
            }
            float x = b.x();
            for (int i = 0; i < widths.length; i++) {
                String background = cellBackgroundHex(row, i);
                if (background != null) {
                    UiRenderSupport.drawRect(pipeline, x, b.y(), widths[i], b.height(), background, getAlpha());
                }
                StudioWidgetPaint.text(pipeline, fontManager, textureManager, cellText(row, i), x + 6.0f,
                        b.y() + 4.0f, 13.0f, ThemePalette.TEXT_PRIMARY, false);
                x += widths[i];
            }
        }
    }

    /**
     * Liefert den angezeigten Zellentext.
     *
     * @param row    Modell-Zeile
     * @param column Spalte
     * @return Text
     */
    protected String cellText(int row, int column) {
        return columns.get(column).type() == ColumnType.NUMBER
                ? formatNumber(model.number(row, column)) : model.text(row, column);
    }

    /**
     * Liefert die Hintergrundfarbe einer Zelle zur Markierung.
     *
     * @param row    Modell-Zeile
     * @param column Spalte
     * @return Farbe oder {@code null} ohne Markierung
     */
    protected String cellBackgroundHex(int row, int column) {
        return null;
    }

    private static String formatNumber(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }
}
