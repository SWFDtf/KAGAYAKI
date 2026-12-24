package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Kanban-Board mit vertikal virtualisierten Spalten, Spaltenlimits und Drag-Transfer ({@code #1944}).
 */
public class KanbanBoardWidget extends UiNode {

    private static final float HEADER_HEIGHT = 32.0f;
    private static final float CARD_HEIGHT = 40.0f;
    private static final float GAP = 8.0f;

    /**
     * Karte.
     *
     * @param id    eindeutige Kennung
     * @param title Beschriftung
     */
    public record Card(String id, String title) {
    }

    private static final class Column {
        private final String title;
        private final int limit;
        private final List<Card> cards = new ArrayList<>();
        private final TextWidget header = new TextWidget("");
        private VirtualScrollView view;

        Column(String title, int limit) {
            this.title = title;
            this.limit = limit;
        }

        void refresh() {
            header.setText(title + " (" + cards.size() + (limit > 0 ? "/" + limit : "") + ")");
            view.notifyDataChanged();
        }
    }

    private final List<Column> columns = new ArrayList<>();
    private final List<Runnable> listeners = new ArrayList<>();
    private Card dragged;

    /** Erzeugt ein leeres Board. */
    public KanbanBoardWidget() {
    }

    /**
     * Fügt eine Spalte an.
     *
     * @param title Titel
     * @param limit maximale Karten, {@code 0} unbegrenzt
     * @return Spaltenindex
     */
    public int addColumn(String title, int limit) {
        Column column = new Column(Objects.requireNonNull(title, "title"), limit);
        column.view = new VirtualScrollView(new VirtualScrollView.RowAdapter() {
            @Override
            public int rowCount() {
                return column.cards.size();
            }

            @Override
            public float rowHeight(int row) {
                return CARD_HEIGHT;
            }

            @Override
            public UiNode createRowWidget() {
                return new TextWidget("");
            }

            @Override
            public void bindRow(UiNode widget, int row) {
                ((TextWidget) widget).setText(column.cards.get(row).title().replace("[", "[["));
            }
        });
        columns.add(column);
        addChild(column.header);
        addChild(column.view);
        column.refresh();
        return columns.size() - 1;
    }

    /**
     * Legt eine Karte ab.
     *
     * @param column Spalte
     * @param card   Karte
     * @return {@code false} bei voller Spalte
     */
    public boolean addCard(int column, Card card) {
        Column target = columns.get(column);
        if (target.limit > 0 && target.cards.size() >= target.limit) {
            return false;
        }
        target.cards.add(Objects.requireNonNull(card, "card"));
        target.refresh();
        return true;
    }

    /**
     * Verschiebt eine Karte; beide Zähler stehen vor jedem Listener fest.
     *
     * @param cardId Karte
     * @param to     Zielspalte
     * @return {@code false} (ohne Änderung), wenn die Karte fehlt oder die Spalte voll ist
     */
    public boolean move(String cardId, int to) {
        Column target = columns.get(to);
        for (Column source : columns) {
            for (int i = 0; i < source.cards.size(); i++) {
                if (source.cards.get(i).id().equals(cardId)) {
                    if (source == target || target.limit > 0 && target.cards.size() >= target.limit) {
                        return false;
                    }
                    target.cards.add(source.cards.remove(i));
                    source.refresh();
                    target.refresh();
                    listeners.forEach(Runnable::run);
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Meldet abgeschlossene Verschiebungen.
     *
     * @param listener Rückruf
     */
    public void addMoveListener(Runnable listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Liefert den Spaltenzähler.
     *
     * @param column Spalte
     * @return Kartenzahl
     */
    public int count(int column) {
        return columns.get(column).cards.size();
    }

    /**
     * Liefert den Spaltenkopf.
     *
     * @param column Spalte
     * @return z. B. {@code Offen (2/5)}
     */
    public String headerText(int column) {
        return columns.get(column).header.getText();
    }

    /**
     * Liefert die virtualisierte Kartenliste.
     *
     * @param column Spalte
     * @return Liste
     */
    public VirtualScrollView view(int column) {
        return columns.get(column).view;
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        return new Vec2f(availableWidth, availableHeight);
    }

    @Override
    public void layout(Rect2f resolved) {
        setBounds(resolved);
        if (columns.isEmpty()) {
            return;
        }
        float width = (resolved.width() - GAP * (columns.size() - 1)) / columns.size();
        for (int i = 0; i < columns.size(); i++) {
            float x = resolved.x() + i * (width + GAP);
            columns.get(i).header.layout(new Rect2f(x, resolved.y(), width, HEADER_HEIGHT));
            columns.get(i).view.layout(new Rect2f(x, resolved.y() + HEADER_HEIGHT, width,
                    Math.max(0.0f, resolved.height() - HEADER_HEIGHT)));
        }
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        dragged = null;
        for (Column column : columns) {
            Rect2f area = column.view.getBounds();
            if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && area.contains(lx, ly)) {
                int row = (int) ((ly - area.y() + column.view.getScrollY()) / CARD_HEIGHT);
                if (row >= 0 && row < column.cards.size()) {
                    dragged = column.cards.get(row);
                }
            }
        }
        return dragged != null;
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        Card card = dragged;
        dragged = null;
        if (card == null) {
            return false;
        }
        for (int i = 0; i < columns.size(); i++) {
            Rect2f area = columns.get(i).view.getBounds();
            if (lx >= area.x() && lx < area.right()) {
                move(card.id(), i);
            }
        }
        return true;
    }
}
