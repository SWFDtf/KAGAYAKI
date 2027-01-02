package de.swfdtf.gameplay;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Deque;
import java.util.Objects;
import java.util.Optional;

/**
 * Taktik-Kampf-Undo-System für reine Bewegungszüge in {@code TURN_TACTICS} ({@code #3055}): erlaubt das
 * Zurücknehmen von Bewegungen, solange noch keine Angriffsaktion ausgeführt wurde. Nach dem Undo sind
 * Aktionspunkte (AP), Einheitenposition und Kontrollzonen im {@link TacticalGridSolver} bitgenau im Vorzustand.
 * Nicht thread-sicher.
 */
public final class TacticalMoveHistory {

    /**
     * Unveränderlicher Schnappschuss des {@link TacticalGridSolver} vor einem Bewegungszug.
     *
     * @param enemies       Gegner-Bitmaske vor der Bewegung
     * @param zoneOfControl Kontrollzonen-Bitmaske vor der Bewegung
     */
    public record GridSnapshot(BitSet enemies, BitSet zoneOfControl) {
        /** Erzeugt defensive Kopien der Bitmasken. */
        public GridSnapshot {
            enemies = (BitSet) Objects.requireNonNull(enemies, "enemies").clone();
            zoneOfControl = (BitSet) Objects.requireNonNull(zoneOfControl, "zoneOfControl").clone();
        }

        /**
         * Liefert eine defensive Kopie der Gegner-Bitmaske.
         *
         * @return Gegner-Bitmaske
         */
        @Override
        public BitSet enemies() {
            return (BitSet) enemies.clone();
        }

        /**
         * Liefert eine defensive Kopie der Kontrollzonen-Bitmaske.
         *
         * @return Kontrollzonen-Bitmaske
         */
        @Override
        public BitSet zoneOfControl() {
            return (BitSet) zoneOfControl.clone();
        }
    }

    /**
     * Protokolleintrag eines einzelnen rücknehmbaren Bewegungszugs.
     *
     * @param unitId       Einheiten-Kennung
     * @param fromX        Ausgangsspalte
     * @param fromY        Ausgangszeile
     * @param toX          Zielspalte
     * @param toY          Zielzeile
     * @param previousAp   Aktionspunkte vor der Bewegung
     * @param newAp        Aktionspunkte nach der Bewegung
     * @param gridBefore   Schnappschuss der Gegnerbelegung und Kontrollzonen vor der Bewegung
     */
    public record MoveEntry(
            String unitId,
            int fromX,
            int fromY,
            int toX,
            int toY,
            int previousAp,
            int newAp,
            GridSnapshot gridBefore
    ) {
        /** Prüft die Angaben. */
        public MoveEntry {
            if (unitId == null || unitId.isBlank()) {
                throw new IllegalArgumentException("unitId darf nicht leer sein");
            }
            if (previousAp < 0 || newAp < 0) {
                throw new IllegalArgumentException("AP dürfen nicht negativ sein");
            }
            Objects.requireNonNull(gridBefore, "gridBefore");
        }
    }

    /**
     * Wiederhergestellter Zustand nach einem erfolgreichen Undo.
     *
     * @param unitId                zurückgesetzte Einheit
     * @param restoredX             wiederhergestellte Spalte
     * @param restoredY             wiederhergestellte Zeile
     * @param restoredAp            wiederhergestellte Aktionspunkte
     * @param restoredZoneOfControl wiederhergestellte Kontrollzonen-Bitmaske
     */
    public record UndoResult(
            String unitId,
            int restoredX,
            int restoredY,
            int restoredAp,
            BitSet restoredZoneOfControl
    ) {
        /** Erzeugt eine defensive Kopie der Kontrollzonen-Bitmaske. */
        public UndoResult {
            restoredZoneOfControl = (BitSet) Objects.requireNonNull(
                    restoredZoneOfControl, "restoredZoneOfControl").clone();
        }

        /**
         * Liefert eine defensive Kopie der wiederhergestellten Kontrollzonen-Bitmaske.
         *
         * @return Kontrollzonen-Bitmaske
         */
        @Override
        public BitSet restoredZoneOfControl() {
            return (BitSet) restoredZoneOfControl.clone();
        }
    }

    private final Deque<MoveEntry> stack = new ArrayDeque<>();
    private boolean lockedByAttack;

    /** Erzeugt eine leere Bewegungshistorie. */
    public TacticalMoveHistory() {
    }

    /**
     * Erfasst Gegnerbelegung und Kontrollzonen des {@link TacticalGridSolver} vor einem Bewegungsschritt.
     *
     * @param solver aktiver Raster-Solver
     * @return unveränderlicher Schnappschuss
     */
    public static GridSnapshot capture(TacticalGridSolver solver) {
        Objects.requireNonNull(solver, "solver");
        return new GridSnapshot(solver.enemyMask(), solver.zoneOfControlMask());
    }

    /**
     * Zeichnet einen reinen Bewegungszug auf. Nach einer Angriffsaktion in demselben Zug werden keine
     * rücknehmbaren Bewegungen mehr angenommen, bis {@link #beginTurn()} aufgerufen wird.
     *
     * @param unitId     Einheiten-ID
     * @param fromX      Ausgangsspalte
     * @param fromY      Ausgangszeile
     * @param toX        Zielspalte
     * @param toY        Zielzeile
     * @param previousAp AP vor der Bewegung
     * @param newAp      AP nach der Bewegung
     * @param gridBefore zuvor mit {@link #capture(TacticalGridSolver)} erfasster Raster-Schnappschuss
     * @return {@code true}, wenn der Eintrag gespeichert wurde
     */
    public boolean recordMove(
            String unitId,
            int fromX,
            int fromY,
            int toX,
            int toY,
            int previousAp,
            int newAp,
            GridSnapshot gridBefore
    ) {
        if (lockedByAttack) {
            return false;
        }
        stack.push(new MoveEntry(unitId, fromX, fromY, toX, toY, previousAp, newAp, gridBefore));
        return true;
    }

    /**
     * Zeichnet einen reinen Bewegungszug auf und erfasst den aktuellen Zustand des {@code solverBeforeMove}
     * direkt als Vorzustand.
     *
     * @param unitId           Einheiten-ID
     * @param fromX            Ausgangsspalte
     * @param fromY            Ausgangszeile
     * @param toX              Zielspalte
     * @param toY              Zielzeile
     * @param previousAp       AP vor der Bewegung
     * @param newAp            AP nach der Bewegung
     * @param solverBeforeMove Solver im Zustand vor der Bewegung
     * @return {@code true}, wenn der Eintrag gespeichert wurde
     */
    public boolean recordMove(
            String unitId,
            int fromX,
            int fromY,
            int toX,
            int toY,
            int previousAp,
            int newAp,
            TacticalGridSolver solverBeforeMove
    ) {
        return recordMove(unitId, fromX, fromY, toX, toY, previousAp, newAp, capture(solverBeforeMove));
    }

    /**
     * Sperrt das Zurücknehmen nach Ausführung einer Angriffsaktion und leert die offene Bewegungshistorie.
     */
    public void lockOnAttack() {
        stack.clear();
        lockedByAttack = true;
    }

    /**
     * Beginnt einen neuen Einheiten- oder Spielerzug: leert alte Einträge und hebt eine Angriffssperre auf.
     */
    public void beginTurn() {
        stack.clear();
        lockedByAttack = false;
    }

    /**
     * Gibt an, ob ein Bewegungszug zurückgenommen werden kann.
     *
     * @return {@code true} bei vorhandenem Eintrag ohne aktive Angriffssperre
     */
    public boolean canUndo() {
        return !lockedByAttack && !stack.isEmpty();
    }

    /**
     * Gibt an, ob das Undo im laufenden Zug durch eine Angriffsaktion gesperrt wurde.
     *
     * @return {@code true} nach {@link #lockOnAttack()}
     */
    public boolean isLockedByAttack() {
        return lockedByAttack;
    }

    /**
     * Liefert die Anzahl aktuell rücknehmbarer Bewegungsschritte.
     *
     * @return Stapeltiefe
     */
    public int depth() {
        return stack.size();
    }

    /**
     * Liefert den zuletzt aufgezeichneten Bewegungszug ohne ihn zu entfernen.
     *
     * @return oberster Eintrag oder leer
     */
    public Optional<MoveEntry> peek() {
        return Optional.ofNullable(stack.peek());
    }

    /**
     * Nimmt den letzten reinen Bewegungszug zurück und stellt die Kontrollzonen im {@code solver} bitgenau
     * wieder her.
     *
     * @param solver Raster-Solver, dessen Belegung und Kontrollzonen wiederhergestellt werden
     * @return wiederhergestellte Werte oder {@link Optional#empty()}, wenn Undo nicht erlaubt/verfügbar ist
     */
    public Optional<UndoResult> undo(TacticalGridSolver solver) {
        Objects.requireNonNull(solver, "solver");
        if (!canUndo()) {
            return Optional.empty();
        }
        MoveEntry entry = stack.pop();
        solver.restoreEnemies(entry.gridBefore().enemies());
        BitSet restoredZoc = solver.zoneOfControlMask();
        return Optional.of(new UndoResult(
                entry.unitId(),
                entry.fromX(),
                entry.fromY(),
                entry.previousAp(),
                restoredZoc
        ));
    }
}
