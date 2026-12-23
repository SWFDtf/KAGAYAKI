package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Tabellen-Editor im Studio über {@link CsvTableModel} ({@code #1350}): Klick wählt eine Zelle, Tippen ersetzt ihren
 * Inhalt, Enter übernimmt, Escape verwirft. Ungültige Zellen sind rot hinterlegt; Sortieren über die Kopfzeile.
 */
public class CsvTableEditor extends DataTableWidget {

    private static final float COLUMN_WIDTH = 140.0f;

    private final CsvTableModel data;
    private int editRow = -1;
    private int editColumn = -1;
    private final StringBuilder buffer = new StringBuilder();
    private boolean untouched;

    /**
     * Erzeugt den Editor.
     *
     * @param data Tabelle
     */
    public CsvTableEditor(CsvTableModel data) {
        super(data, columns(data));
        this.data = data;
        setFocusable(true);
    }

    private static List<Column> columns(CsvTableModel data) {
        List<Column> columns = new ArrayList<>();
        for (int i = 0; i < data.header().size(); i++) {
            columns.add(new Column(data.header().get(i),
                    data.type(i) == CsvTableModel.CellType.TEXT ? ColumnType.TEXT : ColumnType.NUMBER, COLUMN_WIDTH));
        }
        return columns;
    }

    /**
     * Beginnt die Bearbeitung einer Zelle.
     *
     * @param row    Modell-Zeile
     * @param column Spalte
     */
    public void beginEdit(int row, int column) {
        commit();
        editRow = row;
        editColumn = column;
        buffer.setLength(0);
        buffer.append(data.text(row, column));
        untouched = true;
    }

    /** Übernimmt die laufende Eingabe in das Modell. */
    public void commit() {
        if (editRow >= 0) {
            data.set(editRow, editColumn, buffer.toString());
            editRow = -1;
        }
    }

    /**
     * Übernimmt die Eingabe und speichert.
     *
     * @return {@code false}, wenn ungültige Zellen das Speichern verhindern
     */
    public boolean save() {
        commit();
        return data.save();
    }

    @Override
    protected String cellText(int row, int column) {
        if (row == editRow && column == editColumn) {
            return buffer + "|";
        }
        return data.text(row, column);
    }

    @Override
    protected String cellBackgroundHex(int row, int column) {
        boolean valid = data.isValid(row, column) || row == editRow && column == editColumn;
        return valid ? null : ThemePalette.ERROR;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        boolean handled = super.onMouseDown(lx, ly, button);
        Rect2f area = getBody().getBounds();
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !area.contains(lx, ly)) {
            return handled;
        }
        double y = ly - area.y() + getBody().getScrollY();
        int column = -1;
        float right = area.x();
        for (int i = 0; i < data.header().size() && column < 0; i++) {
            right += getColumnWidth(i);
            column = lx < right ? i : -1;
        }
        for (int view = 0; view < data.rowCount() && column >= 0; view++) {
            double top = getBody().rowTop(view);
            double bottom = view + 1 < data.rowCount() ? getBody().rowTop(view + 1) : getBody().getContentHeight();
            if (y >= top && y < bottom) {
                beginEdit(modelRowAt(view), column);
                break;
            }
        }
        return true;
    }

    @Override
    protected boolean onCharTyped(char ch) {
        if (editRow < 0 || Character.isISOControl(ch)) {
            return false;
        }
        if (untouched) {
            buffer.setLength(0);
            untouched = false;
        }
        buffer.append(ch);
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (key == GLFW.GLFW_KEY_S && (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0) {
            save();
            return true;
        }
        if (editRow < 0) {
            return false;
        }
        switch (key) {
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> commit();
            case GLFW.GLFW_KEY_ESCAPE -> editRow = -1;
            case GLFW.GLFW_KEY_BACKSPACE -> {
                untouched = false;
                if (buffer.length() > 0) {
                    buffer.setLength(buffer.offsetByCodePoints(buffer.length(), -1));
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }
}
