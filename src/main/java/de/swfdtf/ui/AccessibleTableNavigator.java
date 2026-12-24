package de.swfdtf.ui;

import org.lwjgl.glfw.GLFW;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Pfeilnavigation durch Tabellenzellen mit Zeilen- und Spaltenkopf für Screenreader ({@code #1940}).
 *
 * <p>Wird an ein {@link DataTableWidget} gebunden; dessen Zellen erscheinen dann auch im Accessibility-Tree.</p>
 */
public final class AccessibleTableNavigator {

    private final DataTableWidget table;
    private final String tableName;
    private final Consumer<String> announcer;
    private int row;
    private int column;

    /**
     * Bindet den Navigator an eine Tabelle.
     *
     * @param table     Tabelle
     * @param tableName Name, z. B. {@code Inventar}
     * @param announcer Sprachausgabe, z. B. {@code bridge.announce}
     */
    public AccessibleTableNavigator(DataTableWidget table, String tableName, Consumer<String> announcer) {
        this.table = Objects.requireNonNull(table, "table");
        this.tableName = Objects.requireNonNull(tableName, "tableName");
        this.announcer = Objects.requireNonNull(announcer, "announcer");
        table.setNavigator(this);
    }

    /**
     * Vollständiger Header-Pfad samt Wert einer Zelle.
     *
     * @param viewRow Zeile der Anzeige ab 0
     * @param col     Spalte ab 0
     * @return z. B. {@code Inventar, Reihe 3, Gewicht: 2 kg}
     */
    public String describe(int viewRow, int col) {
        return tableName + ", Reihe " + (viewRow + 1) + ", " + table.columns().get(col).title() + ": "
                + table.viewCellText(viewRow, col);
    }

    /**
     * Liefert die aktive Zeile.
     *
     * @return Zeile ab 0
     */
    public int row() {
        return row;
    }

    /**
     * Liefert die aktive Spalte.
     *
     * @return Spalte ab 0
     */
    public int column() {
        return column;
    }

    boolean keyPressed(int key) {
        int nextRow = row + (key == GLFW.GLFW_KEY_DOWN ? 1 : key == GLFW.GLFW_KEY_UP ? -1 : 0);
        int nextColumn = column + (key == GLFW.GLFW_KEY_RIGHT ? 1 : key == GLFW.GLFW_KEY_LEFT ? -1 : 0);
        if (nextRow == row && nextColumn == column || table.rowCount() == 0) {
            return false;
        }
        row = Math.clamp(nextRow, 0, table.rowCount() - 1);
        column = Math.clamp(nextColumn, 0, table.columns().size() - 1);
        table.getBody().scrollToRow(row);
        announcer.accept(describe(row, column));
        return true;
    }
}
