package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5043}: Absichtlich eingefügter Float-Nichtdeterminismus wird innerhalb von 60 Ticks erkannt
 * und der erste abweichende Tick exakt gemeldet.
 */
class DesyncDetectorTest {

    private static final int INTERVAL = 10;
    private static final int LATENCY_TICKS = 4;
    private static final int HISTORY = 64;

    /** Ein simulierter Peer mit Gleitkomma-Zustand. */
    private static final class Peer {
        final String id;
        final float[] state = {0.123f, 0.456f, 0.789f, 0.321f};
        final DesyncDetector detector = new DesyncDetector(INTERVAL, HISTORY);

        Peer(String id) {
            this.id = id;
        }

        void step(long tick) {
            // chaotische logistische Abbildung: ein einzelnes ULP Abweichung wird nicht weggerundet
            for (int i = 0; i < state.length; i++) {
                float x = state[i];
                state[i] = 3.99f * x * (1.0f - x);
            }
        }
    }

    private record Message(long deliverAt, DesyncDetector.Checksum checksum) {
    }

    /**
     * Lässt zwei Peers laufen; Peer B addiert optional bei {@code injectTick} ein einzelnes ULP.
     *
     * @return {@code {detectionTick, firstDivergentTick}} oder {@code {-1, -1}} ohne Erkennung
     */
    private static long[] run(int ticks, long injectTick) {
        Peer a = new Peer("A");
        Peer b = new Peer("B");
        Deque<Message> toA = new ArrayDeque<>();
        Deque<Message> toB = new ArrayDeque<>();
        long detection = -1;
        long first = -1;
        for (long tick = 0; tick < ticks; tick++) {
            a.step(tick);
            b.step(tick);
            if (tick == injectTick) {
                b.state[2] = Math.nextUp(b.state[2]);
            }
            Optional<DesyncDetector.Checksum> ca = a.detector.recordLocal(tick, DesyncDetector.hashFloats(a.state));
            Optional<DesyncDetector.Checksum> cb = b.detector.recordLocal(tick, DesyncDetector.hashFloats(b.state));
            if (ca.isPresent()) {
                toB.add(new Message(tick + LATENCY_TICKS, ca.get()));
            }
            if (cb.isPresent()) {
                toA.add(new Message(tick + LATENCY_TICKS, cb.get()));
            }
            while (!toA.isEmpty() && toA.peekFirst().deliverAt() <= tick) {
                a.detector.receive("B", toA.pollFirst().checksum());
            }
            while (!toB.isEmpty() && toB.peekFirst().deliverAt() <= tick) {
                b.detector.receive("A", toB.pollFirst().checksum());
            }
            if (detection < 0 && !a.detector.desyncs().isEmpty()) {
                detection = tick;
                DesyncDetector.Desync d = a.detector.desyncs().get(0);
                long from = d.lastAgreedTick() + 1;
                // Antwortnachricht des Peers: Tick-Hashes des Fensters zwischen den Prüfpunkten
                long[] peerWindow = b.detector.localHistory(from, d.checkpointTick());
                OptionalLong resolved = a.detector.resolve("B", from, peerWindow);
                first = resolved.orElse(-1);
            }
        }
        return new long[] {detection, first};
    }

    @Test
    void injectedFloatNondeterminismIsDetectedWithin60TicksAtExactTick() {
        for (long inject : new long[] {3, 25, 41, 97, 130}) {
            long[] r = run((int) inject + 90, inject);
            assertNotEquals(-1, r[0], "Desync bei Injektion " + inject + " nicht erkannt");
            assertTrue(r[0] - inject <= 60, "Erkennung nach " + (r[0] - inject) + " Ticks (Injektion " + inject + ")");
            assertEquals(inject, r[1], "erster abweichender Tick");
        }
    }

    @Test
    void identicalPeersProduceNoFalsePositives() {
        long[] r = run(2000, -1);
        assertEquals(-1, r[0]);
    }

    @Test
    void singleUlpChangesTheHashButEqualBitsDoNot() {
        float[] x = {1.5f, 2.5f};
        float[] y = x.clone();
        assertEquals(DesyncDetector.hashFloats(x), DesyncDetector.hashFloats(y));
        y[1] = Math.nextUp(y[1]);
        assertNotEquals(DesyncDetector.hashFloats(x), DesyncDetector.hashFloats(y));
        float[] z = {0.0f};
        float[] nz = {-0.0f};
        assertNotEquals(DesyncDetector.hashFloats(z), DesyncDetector.hashFloats(nz));
    }

    @Test
    void checksumArrivingBeforeLocalTickIsComparedLater() {
        DesyncDetector d = new DesyncDetector(5, 32);
        d.receive("P", new DesyncDetector.Checksum(5, 7L));
        d.receive("P", new DesyncDetector.Checksum(10, 42L));
        for (long t = 0; t <= 10; t++) {
            d.recordLocal(t, t == 10 ? 43L : 7L);
        }
        assertEquals(1, d.desyncs().size());
        assertEquals(10, d.desyncs().get(0).checkpointTick());
        assertEquals(5, d.desyncs().get(0).lastAgreedTick());
    }
}
