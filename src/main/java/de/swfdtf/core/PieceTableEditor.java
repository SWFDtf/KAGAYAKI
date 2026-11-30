package de.swfdtf.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Editor-Dokument auf Basis von {@link PieceTable} mit gruppierten Edit-Transaktionen und Undo-Reduktion
 * ({@code #1224}).
 *
 * <p>Jede Transaktion merkt sich nur die unveränderlichen Versionen vor und nach der Änderung (strukturell
 * geteilt), Undo/Redo sind daher {@code O(1)} und bytegenau. Explizite Transaktionen
 * ({@link #beginTransaction(String)}/{@link #commitTransaction()}) bündeln beliebig viele Änderungen zu einem
 * Undo-Schritt. Einzeländerungen außerhalb einer Transaktion werden reduziert: zusammenhängendes Tippen bzw.
 * zusammenhängendes Rückwärtslöschen (Backspace) verschmilzt mit dem vorherigen Undo-Schritt, bis ein
 * Zeilenumbruch eingefügt wird, die Richtung wechselt oder {@link #MAX_COALESCED_EDITS} erreicht ist.</p>
 */
public final class PieceTableEditor {

    /** Maximale Zahl von Einzeländerungen, die zu einem Undo-Schritt verschmolzen werden. */
    public static final int MAX_COALESCED_EDITS = 256;

    private enum Kind {
        INSERT, DELETE, GROUP
    }

    /**
     * Ein abgeschlossener Undo-Schritt.
     *
     * @param label  Beschriftung
     * @param before Version vor der Transaktion
     * @param after  Version nach der Transaktion
     * @param edits  Anzahl enthaltener Einzeländerungen
     */
    public record Transaction(String label, PieceTable before, PieceTable after, int edits) {
    }

    private final Deque<Transaction> undo = new ArrayDeque<>();
    private final Deque<Transaction> redo = new ArrayDeque<>();
    private final int maxUndo;
    private PieceTable current;
    private PieceTable txBefore;
    private String txLabel;
    private int txEdits;
    private Kind lastKind;
    private int lastCaret = -1;
    private boolean sealed = true;

    /**
     * Erzeugt einen Editor mit unbegrenzter Undo-Tiefe.
     *
     * @param initial Anfangsversion
     */
    public PieceTableEditor(PieceTable initial) {
        this(initial, Integer.MAX_VALUE);
    }

    /**
     * Erzeugt einen Editor.
     *
     * @param initial Anfangsversion
     * @param maxUndo maximale Zahl aufbewahrter Undo-Schritte ({@code >= 1})
     */
    public PieceTableEditor(PieceTable initial, int maxUndo) {
        this.current = Objects.requireNonNull(initial, "initial");
        if (maxUndo < 1) {
            throw new IllegalArgumentException("maxUndo >= 1 erwartet");
        }
        this.maxUndo = maxUndo;
    }

    /**
     * Liefert die aktuelle Version.
     *
     * @return Version
     */
    public PieceTable current() {
        return current;
    }

    /**
     * Fügt Text ein.
     *
     * @param offset Position
     * @param text   Text
     */
    public void insert(int offset, String text) {
        PieceTable before = current;
        current = current.insert(offset, text);
        record(before, Kind.INSERT, offset, offset + text.length(), text.indexOf('\n') >= 0, "insert");
    }

    /**
     * Löscht Text.
     *
     * @param offset Startposition
     * @param length Anzahl Zeichen
     */
    public void delete(int offset, int length) {
        PieceTable before = current;
        current = current.delete(offset, length);
        record(before, Kind.DELETE, offset + length, offset, false, "delete");
    }

    /**
     * Ersetzt einen Bereich als ein Undo-Schritt.
     *
     * @param offset Startposition
     * @param length zu ersetzende Länge
     * @param text   neuer Text
     */
    public void replace(int offset, int length, String text) {
        boolean own = txBefore == null;
        if (own) {
            beginTransaction("replace");
        }
        delete(offset, length);
        insert(offset, text);
        if (own) {
            commitTransaction();
        }
    }

    /**
     * Öffnet eine explizite Transaktion; alle folgenden Änderungen bilden einen Undo-Schritt.
     *
     * @param label Beschriftung
     * @throws IllegalStateException falls bereits eine Transaktion offen ist
     */
    public void beginTransaction(String label) {
        if (txBefore != null) {
            throw new IllegalStateException("Transaktion bereits offen: " + txLabel);
        }
        txBefore = current;
        txLabel = Objects.requireNonNull(label, "label");
        txEdits = 0;
    }

    /**
     * Schließt die offene Transaktion ab (leere Transaktionen werden verworfen).
     *
     * @throws IllegalStateException ohne offene Transaktion
     */
    public void commitTransaction() {
        requireOpen();
        if (txEdits > 0) {
            push(new Transaction(txLabel, txBefore, current, txEdits));
            redo.clear();
        }
        txBefore = null;
        sealed = true;
    }

    /**
     * Verwirft die offene Transaktion und stellt die Version vor ihrem Beginn wieder her.
     *
     * @throws IllegalStateException ohne offene Transaktion
     */
    public void rollbackTransaction() {
        requireOpen();
        current = txBefore;
        txBefore = null;
        sealed = true;
    }

    /**
     * Beendet die laufende Undo-Reduktion; die nächste Änderung beginnt einen neuen Undo-Schritt.
     */
    public void seal() {
        sealed = true;
    }

    /**
     * Macht den letzten Undo-Schritt rückgängig.
     *
     * @return {@code true}, falls etwas rückgängig gemacht wurde
     */
    public boolean undo() {
        if (txBefore != null) {
            throw new IllegalStateException("Undo während offener Transaktion");
        }
        Transaction t = undo.pollLast();
        if (t == null) {
            return false;
        }
        current = t.before();
        redo.addLast(t);
        sealed = true;
        return true;
    }

    /**
     * Wiederholt den zuletzt rückgängig gemachten Schritt.
     *
     * @return {@code true}, falls etwas wiederholt wurde
     */
    public boolean redo() {
        Transaction t = redo.pollLast();
        if (t == null) {
            return false;
        }
        current = t.after();
        undo.addLast(t);
        sealed = true;
        return true;
    }

    /**
     * Liefert die Zahl verfügbarer Undo-Schritte.
     *
     * @return Undo-Tiefe
     */
    public int undoDepth() {
        return undo.size();
    }

    /**
     * Liefert die Zahl verfügbarer Redo-Schritte.
     *
     * @return Redo-Tiefe
     */
    public int redoDepth() {
        return redo.size();
    }

    private void record(PieceTable before, Kind kind, int caretBefore, int caretAfter, boolean breaks,
                        String label) {
        if (before == current) {
            return;
        }
        if (txBefore != null) {
            txEdits++;
            return;
        }
        redo.clear();
        Transaction last = undo.peekLast();
        boolean coalesce = !sealed && last != null && lastKind == kind && lastCaret == caretBefore
                && last.edits() < MAX_COALESCED_EDITS && last.after() == before;
        if (coalesce) {
            undo.pollLast();
            undo.addLast(new Transaction(last.label(), last.before(), current, last.edits() + 1));
        } else {
            push(new Transaction(label, before, current, 1));
        }
        lastKind = kind;
        lastCaret = caretAfter;
        sealed = breaks;
    }

    private void push(Transaction t) {
        undo.addLast(t);
        while (undo.size() > maxUndo) {
            undo.pollFirst();
        }
        lastKind = Kind.GROUP;
    }

    private void requireOpen() {
        if (txBefore == null) {
            throw new IllegalStateException("Keine Transaktion offen");
        }
    }
}
