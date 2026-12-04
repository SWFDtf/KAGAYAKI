package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link SlopeMover2D} gegen das Akzeptanzkriterium von {@code #1048}. */
class SlopeMover2DTest {

    private static final double DT = 1.0 / 60.0;
    private static final double TAN35 = Math.tan(Math.toRadians(35.0));

    /** Rampe 0..20 flach, 20..40 mit 35° ansteigend, danach Plateau; Spiegelung gibt die Bergabfahrt. */
    private static SlopeMover2D.PolylineGround2D ramp() {
        double rise = 20.0 * TAN35;
        return new SlopeMover2D.PolylineGround2D(0, 0, 10, 0, 30, rise, 40, rise);
    }

    @Test
    void uphillAndDownhillOn35DegreeRampKeepsConstantHorizontalSpeedWithoutLiftOff() {
        SlopeMover2D.PolylineGround2D ground = ramp();
        double speed = 4.0;
        SlopeMover2D up = new SlopeMover2D(ground, 40.0, 0.3, 30.0, 0.0);
        int rampFrames = 0;
        while (up.x() < 38.0) {
            double before = up.x();
            SlopeMover2D.Step s = up.step(speed, DT);
            assertEquals(speed * DT, up.x() - before, 1.0e-12, "konstante Horizontalgeschwindigkeit bergauf");
            assertTrue(s.grounded(), "kein Abheben bergauf");
            assertFalse(s.blocked());
            assertEquals(ground.heightAt(up.x()), up.y(), 1.0e-12, "Füße exakt auf dem Boden");
            if (up.x() > 11.0 && up.x() < 29.0) {
                assertEquals(speed * TAN35, s.velocityY(), 1.0e-9, "Hangprojektion der Vertikalkomponente");
                assertEquals(35.0, s.slopeDeg(), 1.0e-9);
                rampFrames++;
            }
        }
        assertTrue(rampFrames > 100);

        SlopeMover2D down = new SlopeMover2D(ground, 40.0, 0.3, 30.0, 38.0);
        while (down.x() > 2.0) {
            double before = down.x();
            SlopeMover2D.Step s = down.step(-speed, DT);
            assertEquals(-speed * DT, down.x() - before, 1.0e-12, "konstante Horizontalgeschwindigkeit bergab");
            assertTrue(s.grounded(), "kein Abheben bergab");
            assertFalse(s.blocked());
            assertEquals(ground.heightAt(down.x()), down.y(), 1.0e-12);
            if (down.x() > 11.0 && down.x() < 29.0) {
                assertEquals(-speed * TAN35, s.velocityY(), 1.0e-9, "Hangprojektion bergab");
            }
        }
    }

    @Test
    void slopeSteeperThanLimitBlocksWalkingUp() {
        SlopeMover2D.PolylineGround2D steep = new SlopeMover2D.PolylineGround2D(0, 0, 5, 0, 10, 5 * Math.tan(
                Math.toRadians(50.0)));
        SlopeMover2D mover = new SlopeMover2D(steep, 40.0, 0.3, 30.0, 0.0);
        boolean blocked = false;
        for (int i = 0; i < 600; i++) {
            blocked |= mover.step(4.0, DT).blocked();
        }
        assertTrue(blocked);
        assertTrue(mover.x() < 5.1, "bleibt am Fuß der 50°-Schräge");
    }

    @Test
    void stepsUpToStepHeightWithoutJumpingAndBlocksHigherEdges() {
        // Treppe aus drei Stufen à 0,25 und danach eine Kante von 0,6
        SlopeMover2D.PolylineGround2D stairs = new SlopeMover2D.PolylineGround2D(
                0, 0, 2, 0, 2, 0.25, 4, 0.25, 4, 0.5, 6, 0.5, 6, 0.75, 8, 0.75, 8, 1.35, 10, 1.35);
        SlopeMover2D mover = new SlopeMover2D(stairs, 40.0, 0.3, 30.0, 0.0);
        int steps = 0;
        boolean blockedAtWall = false;
        for (int i = 0; i < 1200; i++) {
            SlopeMover2D.Step s = mover.step(3.0, DT);
            assertTrue(s.grounded(), "kein Sprung/Abheben auf Treppen");
            assertEquals(stairs.heightAt(mover.x()), mover.y(), 1.0e-12);
            if (s.stepped()) {
                steps++;
            }
            blockedAtWall |= s.blocked();
        }
        assertEquals(3, steps);
        assertTrue(blockedAtWall, "0,6-Kante übersteigt stepHeight");
        assertTrue(mover.x() < 8.0 + 1.0e-9);
        assertEquals(0.75, mover.y(), 1.0e-12);
    }

    @Test
    void walkingOffLedgeHigherThanStepHeightFallsAndLands() {
        SlopeMover2D.PolylineGround2D ledge = new SlopeMover2D.PolylineGround2D(0, 2, 3, 2, 3, 0, 10, 0);
        SlopeMover2D mover = new SlopeMover2D(ledge, 40.0, 0.3, 30.0, 0.0);
        boolean airborne = false;
        for (int i = 0; i < 300; i++) {
            airborne |= !mover.step(2.0, DT).grounded();
        }
        assertTrue(airborne);
        assertTrue(mover.isGrounded());
        assertEquals(0.0, mover.y(), 1.0e-12);
    }
}
