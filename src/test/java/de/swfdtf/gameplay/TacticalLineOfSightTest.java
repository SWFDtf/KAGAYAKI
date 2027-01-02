package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link TacticalLineOfSight} ({@code #3056}): symmetrische Bresenham-Sichtlinie ohne
 * Eck-Tunneling, volle/halbe Deckung sowie +25 % Flankenschaden.
 */
class TacticalLineOfSightTest {

    @Test
    void diagonalCornerWallsBlockSymmetricallyWithoutTunneling() {
        TacticalLineOfSight los = new TacticalLineOfSight(8, 8);
        // Geschlossene diagonale Ecke aus zwei vollen Wandkacheln: (3, 2) und (2, 3)
        los.setCover(3, 2, TacticalLineOfSight.CoverType.FULL);
        los.setCover(2, 3, TacticalLineOfSight.CoverType.FULL);

        TacticalGridSolver.Cell a = new TacticalGridSolver.Cell(2, 2);
        TacticalGridSolver.Cell b = new TacticalGridSolver.Cell(3, 3);
        TacticalGridSolver.Cell farA = new TacticalGridSolver.Cell(1, 1);
        TacticalGridSolver.Cell farB = new TacticalGridSolver.Cell(5, 5);

        // Kein Tunneling durch die Ecke, in beiden Richtungen identisch blockiert
        assertFalse(los.hasLineOfSight(a, b), "Diagonale Ecke muss Sichtlinie blockieren");
        assertFalse(los.hasLineOfSight(b, a), "Blockade muss symmetrisch sein");
        assertFalse(los.hasLineOfSight(farA, farB), "Langer Diagonalstrahl darf nicht tunneln");
        assertFalse(los.hasLineOfSight(farB, farA), "Langer Rückstrahl muss symmetrisch blockieren");

        // Halbe Deckung an beiden Ecken blockiert die Sichtlinie hingegen nicht
        TacticalLineOfSight halfCorner = new TacticalLineOfSight(8, 8);
        halfCorner.setCover(3, 2, TacticalLineOfSight.CoverType.HALF);
        halfCorner.setCover(2, 3, TacticalLineOfSight.CoverType.HALF);
        assertTrue(halfCorner.hasLineOfSight(a, b));
        assertTrue(halfCorner.hasLineOfSight(b, a));
    }

    @Test
    void lineOfSightAndRayTraceAreStrictlySymmetricAcrossRandomObstacleGrid() {
        TacticalLineOfSight los = new TacticalLineOfSight(12, 12);
        SeededRandom rng = new SeededRandom(3056L);
        for (int y = 0; y < 12; y++) {
            for (int x = 0; x < 12; x++) {
                int r = rng.nextInt(5);
                if (r == 0) {
                    los.setCover(x, y, TacticalLineOfSight.CoverType.FULL);
                } else if (r == 1) {
                    los.setCover(x, y, TacticalLineOfSight.CoverType.HALF);
                }
            }
        }

        for (int i = 0; i < 300; i++) {
            TacticalGridSolver.Cell a = new TacticalGridSolver.Cell(rng.nextInt(12), rng.nextInt(12));
            TacticalGridSolver.Cell b = new TacticalGridSolver.Cell(rng.nextInt(12), rng.nextInt(12));
            assertEquals(los.hasLineOfSight(a, b), los.hasLineOfSight(b, a),
                    "Asymmetrische Sichtlinie zwischen " + a + " und " + b);
            List<TacticalGridSolver.Cell> forward = los.traceRay(a, b);
            List<TacticalGridSolver.Cell> backward = los.traceRay(b, a);
            assertEquals(forward.size(), backward.size());
            for (int k = 0; k < forward.size(); k++) {
                assertEquals(forward.get(k), backward.get(backward.size() - 1 - k));
            }
        }
    }

    @Test
    void halfCoverFullCoverAndFlankDamageBonusComputeExactMultipliers() {
        TacticalLineOfSight los = new TacticalLineOfSight(10, 10);
        // Halbe Deckung westlich des Ziels (5, 5)
        los.setCover(4, 5, TacticalLineOfSight.CoverType.HALF);
        TacticalGridSolver.Cell target = new TacticalGridSolver.Cell(5, 5);

        // Frontalangriff durch halbe Deckung: -25 % (0.75x)
        TacticalLineOfSight.ShotEvaluation halfCoverShot = los.evaluateShot(
                new TacticalGridSolver.Cell(2, 5), target, TacticalLineOfSight.Facing.WEST, 20);
        assertTrue(halfCoverShot.lineOfSight());
        assertEquals(TacticalLineOfSight.CoverType.HALF, halfCoverShot.cover());
        assertFalse(halfCoverShot.flanking());
        assertEquals(0.75, halfCoverShot.damageMultiplier(), 0.0);
        assertEquals(15, halfCoverShot.finalDamage());

        // Flankenangriff von Osten (Rückseite / Deckung umgangen): +25 % (1.25x)
        TacticalLineOfSight.ShotEvaluation flankShot = los.evaluateShot(
                new TacticalGridSolver.Cell(7, 5), target, TacticalLineOfSight.Facing.WEST, 20);
        assertTrue(flankShot.lineOfSight());
        assertEquals(TacticalLineOfSight.CoverType.NONE, flankShot.cover());
        assertTrue(flankShot.flanking());
        assertEquals(1.25, flankShot.damageMultiplier(), 0.0);
        assertEquals(25, flankShot.finalDamage());

        // Volle Deckung schräg am Eck (Angreifer bei (3, 4), volle Deckung bei (4, 5)): 0.50x
        TacticalLineOfSight fullLos = new TacticalLineOfSight(10, 10);
        fullLos.setCover(4, 5, TacticalLineOfSight.CoverType.FULL);
        TacticalLineOfSight.ShotEvaluation fullCoverShot = fullLos.evaluateShot(
                new TacticalGridSolver.Cell(4, 4), target, TacticalLineOfSight.Facing.NORTH, 20);
        assertTrue(fullCoverShot.lineOfSight());
        assertEquals(TacticalLineOfSight.CoverType.NONE, fullCoverShot.cover());
        TacticalLineOfSight.ShotEvaluation peekShot = fullLos.evaluateShot(
                new TacticalGridSolver.Cell(3, 4), target, TacticalLineOfSight.Facing.WEST, 20);
        assertTrue(peekShot.lineOfSight());
        assertEquals(TacticalLineOfSight.CoverType.FULL, peekShot.cover());
        assertEquals(0.50, peekShot.damageMultiplier(), 0.0);
        assertEquals(10, peekShot.finalDamage());

        // Steiler Nordangriff (4, 2) -> (5, 5) passiert die offene Nordkante (5, 4): keine Deckung von (4, 5)
        TacticalLineOfSight.ShotEvaluation steepNorthShot = fullLos.evaluateShot(
                new TacticalGridSolver.Cell(4, 2), target, TacticalLineOfSight.Facing.NORTH, 20);
        assertTrue(steepNorthShot.lineOfSight());
        assertEquals(TacticalLineOfSight.CoverType.NONE, steepNorthShot.cover());
        assertEquals(1.0, steepNorthShot.damageMultiplier(), 0.0);

        // Beide Ecknachbarn (4, 5) und (5, 4) mit Deckung: exakt diagonaler Schuss erhält die schwächere Stufe
        fullLos.setCover(5, 4, TacticalLineOfSight.CoverType.HALF);
        TacticalLineOfSight.ShotEvaluation cornerCoverShot = fullLos.evaluateShot(
                new TacticalGridSolver.Cell(4, 4), target, TacticalLineOfSight.Facing.NORTH, 20);
        assertTrue(cornerCoverShot.lineOfSight());
        assertEquals(TacticalLineOfSight.CoverType.HALF, cornerCoverShot.cover());
        assertEquals(0.75, cornerCoverShot.damageMultiplier(), 0.0);
        assertEquals(15, cornerCoverShot.finalDamage());
    }
}
