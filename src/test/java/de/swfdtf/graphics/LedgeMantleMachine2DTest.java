package de.swfdtf.graphics;

import de.swfdtf.graphics.LedgeMantleMachine2D.State;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Akzeptanztest für {@code #1047}: deterministische Zustandsfolge FALLING, LEDGE_HANG, MANTLING, GROUNDED. */
class LedgeMantleMachine2DTest {

    private static final double DT = 1.0 / 60.0;
    private static final double[] GROUND = {-2000, 300, 2000, 400};
    /** Zielplattform: Oberkante y=100, linke Kante x=200. */
    private static final double[] PLATFORM = {200, 100, 400, 300};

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

    private static List<State> run(List<double[]> rects, double startY, double[] outFinal, boolean climb) {
        SolidWorld2D w = world(rects);
        PlatformerMotor2D motor = new PlatformerMotor2D(w, PlatformerMotor2D.Config.defaults(), 16, 32);
        LedgeMantleMachine2D machine = new LedgeMantleMachine2D(w, motor, LedgeMantleMachine2D.Config.defaults());
        motor.setPosition(184.0, startY);
        List<State> seq = new ArrayList<>();
        seq.add(machine.state());
        double hangTime = 0.0;
        for (int i = 0; i < 600; i++) {
            State s = machine.state();
            boolean press = climb && s == State.LEDGE_HANG && hangTime >= 0.3;
            if (s == State.LEDGE_HANG) {
                hangTime += DT;
            }
            State next = machine.update(DT, 0.0, false, press, false);
            if (seq.get(seq.size() - 1) != next) {
                seq.add(next);
            }
        }
        outFinal[0] = motor.x();
        outFinal[1] = motor.y();
        return seq;
    }

    @Test
    void fallingCharacterHangsMantlesAndEndsGroundedOnTheTargetPlatformHeight() {
        double[] fin = new double[2];
        List<State> seq = run(List.of(GROUND, PLATFORM), 40.0, fin, true);
        assertEquals(List.of(State.FALLING, State.LEDGE_HANG, State.MANTLING, State.GROUNDED), seq);
        assertEquals(100.0, fin[1] + 32.0, 1e-4, "Füße auf Zielplattformhöhe");
        assertEquals(200.0, fin[0], 1e-9, "Körper steht auf der Plattform an der Kante");
    }

    @Test
    void sequenceIsDeterministic() {
        double[] a = new double[2];
        double[] b = new double[2];
        assertEquals(run(List.of(GROUND, PLATFORM), 40.0, a, true), run(List.of(GROUND, PLATFORM), 40.0, b, true));
        assertEquals(a[0], b[0], 0.0);
        assertEquals(a[1], b[1], 0.0);
    }

    @Test
    void hangWaitsForMinimumTimeAndHoldsUntilClimbIsPressed() {
        SolidWorld2D w = world(List.of(GROUND, PLATFORM));
        PlatformerMotor2D motor = new PlatformerMotor2D(w, PlatformerMotor2D.Config.defaults(), 16, 32);
        LedgeMantleMachine2D m = new LedgeMantleMachine2D(w, motor, LedgeMantleMachine2D.Config.defaults());
        motor.setPosition(184.0, 40.0);
        int guard = 0;
        while (m.state() != State.LEDGE_HANG && guard++ < 600) {
            m.update(DT, 0.0, false, false, false);
        }
        assertEquals(State.LEDGE_HANG, m.state());
        assertEquals(0.0, motor.vy(), 0.0);
        assertEquals(State.LEDGE_HANG, m.update(DT, 0.0, false, true, false), "zu früh: Mindestwartezeit");
        for (int i = 0; i < 60; i++) {
            assertEquals(State.LEDGE_HANG, m.update(DT, 0.0, false, false, false), "ohne Eingabe bleibt der Hang");
        }
        assertEquals(State.MANTLING, m.update(DT, 0.0, false, true, false));
        assertEquals(184.0, m.hangPosition()[0], 1e-9);
    }

    @Test
    void dropReleasesTheLedgeAndTheCharacterLandsOnTheGround() {
        SolidWorld2D w = world(List.of(GROUND, PLATFORM));
        PlatformerMotor2D motor = new PlatformerMotor2D(w, PlatformerMotor2D.Config.defaults(), 16, 32);
        LedgeMantleMachine2D m = new LedgeMantleMachine2D(w, motor, LedgeMantleMachine2D.Config.defaults());
        motor.setPosition(184.0, 40.0);
        int guard = 0;
        while (m.state() != State.LEDGE_HANG && guard++ < 600) {
            m.update(DT, 0.0, false, false, false);
        }
        assertEquals(State.FALLING, m.update(DT, 0.0, false, false, true));
        for (int i = 0; i < 300 && m.state() != State.GROUNDED; i++) {
            assertFalse(m.update(DT, 0.0, false, false, false) == State.LEDGE_HANG);
        }
        assertEquals(State.GROUNDED, m.state());
        assertEquals(300.0, motor.y() + 32.0, 0.01);
    }

    @Test
    void noGrabWhenHeadroomAboveTheLedgeIsBlocked() {
        List<double[]> rects = List.of(GROUND, PLATFORM, new double[] {200, -500, 400, 70});
        double[] fin = new double[2];
        List<State> seq = run(rects, 75.0, fin, true);
        assertFalse(seq.contains(State.LEDGE_HANG));
        assertEquals(State.GROUNDED, seq.get(seq.size() - 1));
    }
}
