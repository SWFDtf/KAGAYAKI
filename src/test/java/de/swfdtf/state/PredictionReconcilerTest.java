package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #5037}: bei 150 ms RTT lokal verzögerungsfrei, Korrekturen unter 5 cm. */
class PredictionReconcilerTest {

    private static final double DT = 1.0 / 60.0;
    private static final double SPEED = 5.0;
    /** 4 Ticks Hin- + 5 Ticks Rückweg bei 60 Hz = 9 Ticks = 150 ms RTT. */
    private static final int UP_TICKS = 4;
    private static final int DOWN_TICKS = 5;

    private record Pos(double x, double y) {
    }

    private record Move(double dx, double dy) {
    }

    private record Stamped<T>(int deliverAtTick, T payload) {
    }

    private record ServerUpdate(int sequence, Pos state) {
    }

    private static Pos step(Pos p, Move m, double factor) {
        return new Pos(p.x() + m.dx() * SPEED * DT * factor, p.y() + m.dy() * SPEED * DT * factor);
    }

    private static double dist(Pos a, Pos b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y());
    }

    private record Result(double maxCorrection, double maxSnapWithoutReplay, int worstDisplayLagTicks,
                          long replayed) {
    }

    /**
     * Simuliert 20 s bei 60 Hz mit wechselnden Eingaben. Der Server rechnet mit 1 % langsamerem Tempo als der
     * Client (unbekannter Bodeneinfluss), sodass Korrekturen nötig sind.
     */
    private static Result simulate(double serverSpeedFactor, long seed) {
        Random random = new Random(seed);
        PredictionReconciler<Pos, Move> reconciler = new PredictionReconciler<>(new Pos(0, 0),
                (p, m) -> step(p, m, 1.0), PredictionReconcilerTest::dist);
        Pos serverState = new Pos(0, 0);
        Deque<Stamped<int[]>> toServer = new ArrayDeque<>();
        Deque<Move> toServerMoves = new ArrayDeque<>();
        Deque<Stamped<ServerUpdate>> toClient = new ArrayDeque<>();
        Move current = new Move(1, 0);
        double maxSnap = 0;
        Pos lastServerShown = new Pos(0, 0);
        int worstLag = 0;
        for (int tick = 0; tick < 1200; tick++) {
            if (random.nextInt(25) == 0) {
                double angle = random.nextDouble() * 2 * Math.PI;
                current = new Move(Math.cos(angle), Math.sin(angle));
            }
            Pos before = reconciler.state();
            int sequence = reconciler.predict(current);
            // Lokal verzögerungsfrei: der angezeigte Zustand enthält die Eingabe im selben Tick.
            assertEquals(step(before, current, 1.0), reconciler.state());
            toServer.addLast(new Stamped<>(tick + UP_TICKS, new int[] {sequence}));
            toServerMoves.addLast(current);

            while (!toServer.isEmpty() && toServer.peekFirst().deliverAtTick() <= tick) {
                int seq = toServer.removeFirst().payload()[0];
                serverState = step(serverState, toServerMoves.removeFirst(), serverSpeedFactor);
                toClient.addLast(new Stamped<>(tick + DOWN_TICKS, new ServerUpdate(seq, serverState)));
            }
            while (!toClient.isEmpty() && toClient.peekFirst().deliverAtTick() <= tick) {
                ServerUpdate update = toClient.removeFirst().payload();
                // Vergleich: ohne Neuabspielen müsste der Client auf den (9 Ticks alten) Serverzustand springen.
                maxSnap = Math.max(maxSnap, dist(reconciler.state(), update.state()));
                reconciler.reconcile(update.sequence(), update.state());
                lastServerShown = update.state();
                worstLag = Math.max(worstLag, reconciler.pendingInputs());
            }
        }
        assertTrue(dist(lastServerShown, reconciler.state()) < 1.0);
        return new Result(reconciler.maxCorrection(), maxSnap, worstLag, reconciler.replayedInputs());
    }

    /** #5037: Bei 150 ms RTT bleibt jede Korrektur unter 5 cm; Eingaben wirken lokal im selben Tick. */
    @Test
    void movementIsDelayFreeLocallyAndCorrectionsStayBelowFiveCentimetresAt150msRtt() {
        double worst = 0;
        long replayed = 0;
        double worstSnap = 0;
        for (long seed = 1; seed <= 5; seed++) {
            Result r = simulate(0.99, seed);
            worst = Math.max(worst, r.maxCorrection());
            worstSnap = Math.max(worstSnap, r.maxSnapWithoutReplay());
            replayed += r.replayed();
            assertTrue(r.worstDisplayLagTicks() <= UP_TICKS + DOWN_TICKS + 1);
        }
        System.out.printf("#5037 max correction = %.2f cm (ohne Neuabspielen: %.1f cm), replays=%d%n",
                worst * 100, worstSnap * 100, replayed);
        assertTrue(worst < 0.05, "max correction " + worst + " m");
        assertTrue(replayed > 0);
        // Ohne Reconciliation-Replay wäre der Sprung auf den Serverzustand ca. 9 Ticks Bewegung groß.
        assertTrue(worstSnap > 0.5, "snap distance " + worstSnap);
    }

    /** Ein Server ohne Abweichung erzeugt keine Korrektur; eine Teleport-Korrektur wird vollständig übernommen. */
    @Test
    void identicalServerYieldsZeroCorrectionAndLargeServerOverrideIsAdopted() {
        assertEquals(0.0, simulate(1.0, 7).maxCorrection(), 1e-9);

        PredictionReconciler<Pos, Move> r = new PredictionReconciler<>(new Pos(0, 0),
                (p, m) -> step(p, m, 1.0), PredictionReconcilerTest::dist);
        int s1 = r.predict(new Move(1, 0));
        r.predict(new Move(1, 0));
        double correction = r.reconcile(s1, new Pos(10, 0));
        assertEquals(1, r.pendingInputs());
        assertEquals(step(new Pos(10, 0), new Move(1, 0), 1.0), r.state());
        assertTrue(correction > 9.0);
        assertEquals(0.0, r.reconcile(s1 - 1, new Pos(-5, -5)));
    }
}
