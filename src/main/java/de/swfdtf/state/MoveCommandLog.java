package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;

/**
 * Event-sourced Befehlslog für 2D-Bewegungen in Puzzles ({@code #1109}): pro Spielzug werden nur die tatsächlich
 * geänderten Positionen als Delta gespeichert. {@link #undo()} setzt die Deltas in umgekehrter Reihenfolge zurück.
 */
public final class MoveCommandLog {

    /**
     * Änderung der Position einer Entität in einem Zug.
     *
     * @param entity Index der Entität (Block oder Spieler)
     * @param fromX X-Position vor dem Zug
     * @param fromY Y-Position vor dem Zug
     * @param toX X-Position nach dem Zug
     * @param toY Y-Position nach dem Zug
     */
    public record Delta(int entity, int fromX, int fromY, int toX, int toY) {
    }

    private final int[] xs;
    private final int[] ys;
    private final List<List<Delta>> turns = new ArrayList<>();
    private List<Delta> current = new ArrayList<>();

    /**
     * Erstellt den Log über einer Startbelegung; die Arrays werden übernommen.
     *
     * @param xs X-Positionen aller Entitäten
     * @param ys Y-Positionen aller Entitäten
     */
    public MoveCommandLog(int[] xs, int[] ys) {
        if (xs.length != ys.length) {
            throw new IllegalArgumentException("xs und ys müssen gleich lang sein");
        }
        this.xs = xs;
        this.ys = ys;
    }

    /**
     * Verschiebt eine Entität um einen Schritt innerhalb des aktuellen Zugs.
     *
     * @param entity Index der Entität
     * @param dx Verschiebung in X
     * @param dy Verschiebung in Y
     */
    public void move(int entity, int dx, int dy) {
        int fromX = xs[entity];
        int fromY = ys[entity];
        xs[entity] = fromX + dx;
        ys[entity] = fromY + dy;
        current.add(new Delta(entity, fromX, fromY, xs[entity], ys[entity]));
    }

    /** Schließt den aktuellen Zug ab; leere Züge werden nicht gespeichert. */
    public void endTurn() {
        if (!current.isEmpty()) {
            turns.add(List.copyOf(current));
            current = new ArrayList<>();
        }
    }

    /**
     * Macht den letzten abgeschlossenen Zug rückgängig.
     *
     * @return {@code true}, wenn ein Zug zurückgenommen wurde
     */
    public boolean undo() {
        endTurn();
        if (turns.isEmpty()) {
            return false;
        }
        List<Delta> last = turns.remove(turns.size() - 1);
        for (int i = last.size() - 1; i >= 0; i--) {
            Delta d = last.get(i);
            xs[d.entity()] = d.fromX();
            ys[d.entity()] = d.fromY();
        }
        return true;
    }

    /**
     * Liefert die Anzahl abgeschlossener, rücknehmbarer Züge.
     *
     * @return Zuganzahl
     */
    public int turnCount() {
        return turns.size();
    }

    /**
     * Liefert die aktuelle X-Position einer Entität.
     *
     * @param entity Index der Entität
     * @return X-Position
     */
    public int x(int entity) {
        return xs[entity];
    }

    /**
     * Liefert die aktuelle Y-Position einer Entität.
     *
     * @param entity Index der Entität
     * @return Y-Position
     */
    public int y(int entity) {
        return ys[entity];
    }
}
