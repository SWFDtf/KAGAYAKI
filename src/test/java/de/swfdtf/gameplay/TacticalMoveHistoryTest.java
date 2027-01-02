package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.BitSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link TacticalMoveHistory} ({@code #3055}): reine Bewegungen lassen sich vor einer
 * Angriffsaktion zurücknehmen; AP, Position und Kontrollzonen sind danach bitgenau im Vorzustand.
 */
class TacticalMoveHistoryTest {

    @Test
    void undoRestoresApPositionAndZoneOfControlBitIdentically() {
        TacticalGridSolver solver = new TacticalGridSolver(12, 12);
        solver.setEnemy(5, 5, true);
        solver.setEnemy(9, 2, true);

        BitSet enemiesBefore = solver.enemyMask();
        BitSet zocBefore = solver.zoneOfControlMask();
        BitSet rangeBefore = solver.movementRange(new TacticalGridSolver.Cell(2, 5), 60);

        TacticalMoveHistory history = new TacticalMoveHistory();
        history.beginTurn();
        int ap = 3;
        int unitX = 2;
        int unitY = 5;

        // Bewegung 1: Gegnerbelegung / Kontrollzone wird während des Schritts verändert
        TacticalMoveHistory.GridSnapshot snap1 = TacticalMoveHistory.capture(solver);
        unitX = 4;
        ap = 1;
        solver.setEnemy(5, 5, false);
        solver.setEnemy(6, 5, true);
        assertTrue(history.recordMove("KNIGHT", 2, 5, unitX, unitY, 3, ap, snap1));
        assertTrue(history.canUndo());
        assertEquals(1, history.depth());
        assertFalse(zocBefore.equals(solver.zoneOfControlMask()), "Kontrollzone muss sich geändert haben");

        // Zweiter Schritt stapelt sich oben drauf
        TacticalMoveHistory.GridSnapshot snap2 = TacticalMoveHistory.capture(solver);
        unitY = 6;
        ap = 0;
        assertTrue(history.recordMove("KNIGHT", 4, 5, unitX, unitY, 1, ap, snap2));
        assertEquals(2, history.depth());

        // Undo Schritt 2 -> zurück auf (4, 5), AP = 1
        Optional<TacticalMoveHistory.UndoResult> undo2 = history.undo(solver);
        assertTrue(undo2.isPresent());
        assertEquals(4, undo2.get().restoredX());
        assertEquals(5, undo2.get().restoredY());
        assertEquals(1, undo2.get().restoredAp());

        // Undo Schritt 1 -> bitgenauer Vorzustand für AP, Position, Gegnermaske, Kontrollzonen & Reichweite
        Optional<TacticalMoveHistory.UndoResult> undo1 = history.undo(solver);
        assertTrue(undo1.isPresent());
        assertEquals("KNIGHT", undo1.get().unitId());
        assertEquals(2, undo1.get().restoredX());
        assertEquals(5, undo1.get().restoredY());
        assertEquals(3, undo1.get().restoredAp());
        assertEquals(zocBefore, undo1.get().restoredZoneOfControl());
        assertEquals(enemiesBefore, solver.enemyMask());
        assertEquals(zocBefore, solver.zoneOfControlMask());
        assertEquals(rangeBefore, solver.movementRange(new TacticalGridSolver.Cell(2, 5), 60));
        assertFalse(history.canUndo());
    }

    @Test
    void attackLocksUndoUntilNextTurn() {
        TacticalGridSolver solver = new TacticalGridSolver(8, 8);
        TacticalMoveHistory history = new TacticalMoveHistory();
        history.beginTurn();

        assertTrue(history.recordMove("ARCHER", 1, 1, 2, 1, 3, 2, solver));
        assertTrue(history.canUndo());

        // Nach einer Angriffsaktion darf die Bewegung nicht mehr zurückgenommen werden
        history.lockOnAttack();
        assertTrue(history.isLockedByAttack());
        assertFalse(history.canUndo());
        assertEquals(0, history.depth());
        assertTrue(history.undo(solver).isEmpty());
        assertFalse(history.recordMove("ARCHER", 2, 1, 3, 1, 0, 0, solver));

        // Im nächsten Zug ist Undo wieder freigeschaltet
        history.beginTurn();
        assertFalse(history.isLockedByAttack());
        assertTrue(history.recordMove("ARCHER", 2, 1, 3, 1, 3, 2, solver));
        assertTrue(history.canUndo());
    }
}
