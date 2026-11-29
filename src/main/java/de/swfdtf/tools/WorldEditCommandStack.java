package de.swfdtf.tools;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Transaktionaler Undo/Redo-Stack des World-Editors ({@code #3827}). Eine Transaktion (z. B. ein Pinselstrich)
 * bündelt beliebig viele {@link WorldEditDelta}s, die der Aufrufer bereits auf die Szene angewandt hat. Undo macht die
 * Deltas in umgekehrter Reihenfolge rückgängig, Redo wendet sie in Originalreihenfolge erneut an. Die History ist
 * über ihren Byte-Bedarf begrenzt (Standard 64 MB); bei Überschreitung fallen die ältesten Transaktionen weg.
 */
public final class WorldEditCommandStack {

    /** Standardobergrenze der History: 64 MB. */
    public static final long DEFAULT_MAX_HISTORY_BYTES = 64L * 1024 * 1024;

    private record Transaction(String label, List<WorldEditDelta> deltas, long bytes) {
    }

    private final WorldEditorScene scene;
    private final long maxHistoryBytes;
    private final Deque<Transaction> undo = new ArrayDeque<>();
    private final Deque<Transaction> redo = new ArrayDeque<>();
    private String openLabel;
    private List<WorldEditDelta> openDeltas;
    private long historyBytes;

    /**
     * Erzeugt einen Stack mit {@link #DEFAULT_MAX_HISTORY_BYTES}.
     *
     * @param scene Szene
     */
    public WorldEditCommandStack(WorldEditorScene scene) {
        this(scene, DEFAULT_MAX_HISTORY_BYTES);
    }

    /**
     * Erzeugt einen Stack.
     *
     * @param scene           Szene
     * @param maxHistoryBytes Obergrenze der History ({@code > 0})
     */
    public WorldEditCommandStack(WorldEditorScene scene, long maxHistoryBytes) {
        this.scene = Objects.requireNonNull(scene, "scene");
        if (maxHistoryBytes <= 0) {
            throw new IllegalArgumentException("maxHistoryBytes > 0 erwartet");
        }
        this.maxHistoryBytes = maxHistoryBytes;
    }

    /**
     * Szene des Stacks.
     *
     * @return Szene
     */
    public WorldEditorScene scene() {
        return scene;
    }

    /**
     * Öffnet eine Transaktion.
     *
     * @param label Beschreibung (z. B. „Tile-Pinsel“)
     * @throws IllegalStateException wenn bereits eine offen ist
     */
    public void begin(String label) {
        if (openDeltas != null) {
            throw new IllegalStateException("Transaktion bereits offen: " + openLabel);
        }
        openLabel = Objects.requireNonNull(label, "label");
        openDeltas = new ArrayList<>();
    }

    /**
     * Ob eine Transaktion offen ist.
     *
     * @return {@code true}, wenn offen
     */
    public boolean isOpen() {
        return openDeltas != null;
    }

    /**
     * Nimmt ein bereits angewandtes Delta in die offene Transaktion auf.
     *
     * @param delta Delta
     * @throws IllegalStateException ohne offene Transaktion
     */
    public void record(WorldEditDelta delta) {
        if (openDeltas == null) {
            throw new IllegalStateException("keine offene Transaktion");
        }
        openDeltas.add(Objects.requireNonNull(delta, "delta"));
    }

    /**
     * Schließt die offene Transaktion ab; leere Transaktionen werden verworfen. Leert die Redo-History.
     *
     * @return {@code true}, wenn eine nicht leere Transaktion gespeichert wurde
     */
    public boolean commit() {
        if (openDeltas == null) {
            throw new IllegalStateException("keine offene Transaktion");
        }
        List<WorldEditDelta> deltas = openDeltas;
        String label = openLabel;
        openDeltas = null;
        openLabel = null;
        if (deltas.isEmpty()) {
            return false;
        }
        long bytes = 64;
        for (WorldEditDelta d : deltas) {
            bytes += d.historyBytes() + 8;
        }
        for (Transaction t : redo) {
            historyBytes -= t.bytes();
        }
        redo.clear();
        undo.push(new Transaction(label, List.copyOf(deltas), bytes));
        historyBytes += bytes;
        while (historyBytes > maxHistoryBytes && undo.size() > 1) {
            historyBytes -= undo.removeLast().bytes();
        }
        return true;
    }

    /**
     * Verwirft die offene Transaktion und macht ihre Deltas in umgekehrter Reihenfolge rückgängig.
     */
    public void rollback() {
        if (openDeltas == null) {
            throw new IllegalStateException("keine offene Transaktion");
        }
        for (int i = openDeltas.size() - 1; i >= 0; i--) {
            openDeltas.get(i).revert(scene);
        }
        openDeltas = null;
        openLabel = null;
    }

    /**
     * Macht die letzte Transaktion rückgängig.
     *
     * @return {@code false}, wenn nichts rückgängig zu machen ist
     */
    public boolean undo() {
        requireClosed();
        Transaction t = undo.poll();
        if (t == null) {
            return false;
        }
        for (int i = t.deltas().size() - 1; i >= 0; i--) {
            t.deltas().get(i).revert(scene);
        }
        redo.push(t);
        return true;
    }

    /**
     * Wiederholt die zuletzt rückgängig gemachte Transaktion.
     *
     * @return {@code false}, wenn nichts zu wiederholen ist
     */
    public boolean redo() {
        requireClosed();
        Transaction t = redo.poll();
        if (t == null) {
            return false;
        }
        for (WorldEditDelta d : t.deltas()) {
            d.apply(scene);
        }
        undo.push(t);
        return true;
    }

    private void requireClosed() {
        if (openDeltas != null) {
            throw new IllegalStateException("Transaktion offen: " + openLabel);
        }
    }

    /**
     * Anzahl rückgängig machbarer Transaktionen.
     *
     * @return Anzahl
     */
    public int undoSize() {
        return undo.size();
    }

    /**
     * Anzahl wiederholbarer Transaktionen.
     *
     * @return Anzahl
     */
    public int redoSize() {
        return redo.size();
    }

    /**
     * Beschreibung der nächsten Undo-Transaktion.
     *
     * @return Beschreibung, falls vorhanden
     */
    public Optional<String> nextUndoLabel() {
        Transaction t = undo.peek();
        return t == null ? Optional.empty() : Optional.of(t.label());
    }

    /**
     * Geschätzter Heap-Bedarf der gesamten History (Undo und Redo).
     *
     * @return Bytes
     */
    public long historyBytes() {
        return historyBytes;
    }

    /**
     * Obergrenze der History.
     *
     * @return Bytes
     */
    public long maxHistoryBytes() {
        return maxHistoryBytes;
    }
}
