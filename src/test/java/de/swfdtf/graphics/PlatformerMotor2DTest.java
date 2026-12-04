package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #1046}: Wall-Slide, Wall-Jump mit Input-Lock und Corner-Correction. */
class PlatformerMotor2DTest {

    private static final double DT = 1.0 / 60.0;

    /** Achsenparallele Rechtecke {minX, minY, maxX, maxY}. */
    private static SolidWorld2D world(List<double[]> rects) {
        return (x0, y0, x1, y1) -> {
            for (double[] r : rects) {
                if (x0 < r[2] && x1 > r[0] && y0 < r[3] && y1 > r[1]) {
                    return true;
                }
            }
            return false;
        };
    }

    private static final double[] GROUND = {-2000, 300, 2000, 400};

    @Test
    void cornerCorrectionShiftsXAndPassesTheGapForFourPixelOverlap() {
        // Decke: links bis x=100, Lücke 100..140, rechts ab 140; Unterkante y=220 (Sprungscheitel liegt bei etwa y=193)
        List<double[]> rects = List.of(GROUND, new double[] {-2000, 160, 100, 220}, new double[] {140, 160, 2000, 220});
        PlatformerMotor2D motor = new PlatformerMotor2D(world(rects), PlatformerMotor2D.Config.defaults(), 16, 32);
        motor.setPosition(96.0, 268.0); // 4 px Überlappung mit der linken Deckenplatte (96..100)
        assertTrue(motor.isGrounded());
        double minTop = motor.y();
        double minVy = 0.0;
        motor.step(DT, 0.0, true);
        for (int i = 0; i < 40; i++) {
            minTop = Math.min(minTop, motor.y());
            minVy = Math.min(minVy, motor.vy());
            motor.step(DT, 0.0, false);
        }
        assertEquals(100.0, motor.x(), 1e-6, "X wurde automatisch um 4 px aus der Deckenkante geschoben");
        assertTrue(minTop < 200.0, "Lücke passiert, Sprung ohne Abbruch bis zum Scheitel: " + minTop);
        assertTrue(minVy < -100.0);
    }

    @Test
    void withoutCorrectionOrWithTooLargeOverlapTheHeadBumpsTheCeiling() {
        List<double[]> rects = List.of(GROUND, new double[] {-2000, 160, 100, 220}, new double[] {140, 160, 2000, 220});
        PlatformerMotor2D.Config off = new PlatformerMotor2D.Config(1800, 600, 200, 2400, 1200, 520, 60, 0.25, 240,
                480, 0.18, 0.0);
        PlatformerMotor2D noCorrection = new PlatformerMotor2D(world(rects), off, 16, 32);
        noCorrection.setPosition(96.0, 268.0);
        PlatformerMotor2D tooBig = new PlatformerMotor2D(world(rects), PlatformerMotor2D.Config.defaults(), 16, 32);
        tooBig.setPosition(90.0, 268.0); // 10 px Überlappung > 6 px
        for (PlatformerMotor2D m : List.of(noCorrection, tooBig)) {
            double x0 = m.x();
            m.step(DT, 0.0, true);
            double minTop = m.y();
            for (int i = 0; i < 40; i++) {
                m.step(DT, 0.0, false);
                minTop = Math.min(minTop, m.y());
            }
            assertEquals(x0, m.x(), 1e-9);
            assertTrue(minTop >= 220.0 - 1e-3, "Kopf stößt an die Decke (Unterkante 220): " + minTop);
        }
    }

    @Test
    void wallSlideDampsAndCapsTheFallSpeedOnlyWhenPushingIntoTheWall() {
        List<double[]> rects = List.of(GROUND, new double[] {100, -5000, 120, 300});
        PlatformerMotor2D sliding = new PlatformerMotor2D(world(rects), PlatformerMotor2D.Config.defaults(), 16, 32);
        PlatformerMotor2D free = new PlatformerMotor2D(world(rects), PlatformerMotor2D.Config.defaults(), 16, 32);
        sliding.setPosition(84.0, -1000.0);
        free.setPosition(84.0, -1000.0);
        double maxSlide = 0.0;
        double maxFree = 0.0;
        for (int i = 0; i < 90; i++) {
            sliding.step(DT, 1.0, false);
            free.step(DT, 0.0, false);
            maxSlide = Math.max(maxSlide, sliding.vy());
            maxFree = Math.max(maxFree, free.vy());
        }
        assertTrue(sliding.isWallSliding());
        assertEquals(1, sliding.wallDirection());
        assertTrue(maxSlide <= 60.0 + 1e-9, "Wandgleiten auf 60 px/s begrenzt: " + maxSlide);
        assertEquals(60.0, sliding.vy(), 1e-9);
        assertTrue(maxFree > 500.0, "ohne Wandkontakt-Eingabe frei fallen: " + maxFree);
        assertFalse(free.isWallSliding());
    }

    @Test
    void wallJumpLaunchesAwayFromTheWallAndLocksHorizontalInput() {
        List<double[]> rects = List.of(GROUND, new double[] {100, -5000, 120, 300});
        PlatformerMotor2D motor = new PlatformerMotor2D(world(rects), PlatformerMotor2D.Config.defaults(), 16, 32);
        motor.setPosition(84.0, -1000.0);
        for (int i = 0; i < 30; i++) {
            motor.step(DT, 1.0, false);
        }
        assertTrue(motor.isWallSliding());
        motor.step(DT, 1.0, true); // Absprung, Eingabe weiter gegen die Wand
        assertTrue(motor.vx() < -100.0, "weg von der rechten Wand: " + motor.vx());
        assertTrue(motor.vy() < -300.0, "nach oben: " + motor.vy());
        assertEquals(-1, motor.facing());
        assertTrue(motor.inputLockRemaining() > 0.0);
        double vxAtLaunch = motor.vx();
        int frames = 1;
        while (true) {
            motor.step(DT, 1.0, false);
            frames++;
            if (motor.inputLockRemaining() <= 0.0) {
                break;
            }
            assertEquals(vxAtLaunch, motor.vx(), 1e-9, "während des Locks ignoriert die Eingabe");
        }
        assertTrue(frames >= 10 && frames <= 12, "0,18 s Lock: " + frames);
        double vxAfterLock = motor.vx();
        motor.step(DT, 1.0, false);
        assertTrue(motor.vx() > vxAfterLock, "nach dem Lock wirkt die Eingabe wieder");
    }

    @Test
    void wallJumpFromTheLeftWallMirrorsAndGroundJumpTakesPriority() {
        List<double[]> rects = List.of(GROUND, new double[] {0, -5000, 20, 300});
        PlatformerMotor2D motor = new PlatformerMotor2D(world(rects), PlatformerMotor2D.Config.defaults(), 16, 32);
        motor.setPosition(20.0, -1000.0);
        for (int i = 0; i < 20; i++) {
            motor.step(DT, -1.0, false);
        }
        assertEquals(-1, motor.wallDirection());
        motor.step(DT, -1.0, true);
        assertTrue(motor.vx() > 100.0);
        // Bodensprung an der Wand: normaler Sprung ohne Lock
        PlatformerMotor2D ground = new PlatformerMotor2D(world(rects), PlatformerMotor2D.Config.defaults(), 16, 32);
        ground.setPosition(20.0, 268.0);
        ground.step(DT, -1.0, true);
        assertEquals(0.0, ground.inputLockRemaining(), 0.0);
        assertTrue(ground.vy() < -400.0);
    }
}
