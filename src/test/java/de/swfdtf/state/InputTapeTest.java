package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des deterministischen Input-Tapes ({@code #1051}).
 */
class InputTapeTest {

    private static final int TICKS = 3_600;
    private static final long LEFT = 1L;
    private static final long RIGHT = 1L << 1;
    private static final long JUMP = 1L << 2;
    private static final long DASH = 1L << 3;

    /** Kleiner 2D-Platformer mit Float-Physik (Schwerkraft, Reibung, Sprung, Dash, Plattformen, Wände). */
    static final class Platformer implements InputTape.Simulation {
        private static final float DT = 1f / 60f;
        private final float gravity;
        float x = 2f;
        float y;
        float vx;
        float vy;
        private boolean grounded = true;
        private int dashCooldown;

        Platformer(float gravity) {
            this.gravity = gravity;
        }

        @Override
        public void step(long tick, long mask) {
            float accel = 0f;
            if ((mask & LEFT) != 0) {
                accel -= 42f;
            }
            if ((mask & RIGHT) != 0) {
                accel += 42f;
            }
            vx += accel * DT;
            vx *= grounded ? 0.86f : 0.985f;
            if ((mask & DASH) != 0 && dashCooldown == 0 && vx != 0f) {
                vx += Math.copySign(9.5f, vx);
                dashCooldown = 45;
            }
            if (dashCooldown > 0) {
                dashCooldown--;
            }
            if ((mask & JUMP) != 0 && grounded) {
                vy = 11.25f;
                grounded = false;
            }
            vy -= gravity * DT;
            vx = Math.max(-14f, Math.min(14f, vx));
            x += vx * DT;
            y += vy * DT;
            if (x < 0f || x > 120f) {
                x = Math.max(0f, Math.min(120f, x));
                vx = -vx * 0.3f;
            }
            float floor = platformHeight(x);
            if (y <= floor && vy <= 0f) {
                y = floor;
                vy = 0f;
                grounded = true;
            } else if (y > floor + 0.001f) {
                grounded = false;
            }
        }

        private static float platformHeight(float px) {
            if (px > 20f && px < 32f) {
                return 3.5f;
            }
            if (px > 55f && px < 61.5f) {
                return 6.25f;
            }
            if (px > 90f) {
                return 1.75f;
            }
            return 0f;
        }

        @Override
        public void capture(float[] out) {
            out[0] = x;
            out[1] = y;
            out[2] = vx;
            out[3] = vy;
        }
    }

    /**
     * Akzeptanz {@code #1051}: Ein 3.600-Tick-Replay einer Platformer-Session liefert exakte Bit-Gleichheit zu
     * Position und Velocity der Originalaufnahme (alle Zwischen-Snapshots und Endzustand, nach Binär-Roundtrip).
     */
    @Test
    void replayOf3600TickPlatformerSessionIsBitExactInPositionAndVelocity() {
        Platformer original = new Platformer(31f);
        InputTape tape = new InputTape(4);
        long seed = 0x9E3779B97F4A7C15L;
        long mask = 0;
        float[] state = new float[4];
        for (int tick = 0; tick < TICKS; tick++) {
            if (tick % 7 == 0) { // „Spieler“: wechselt alle paar Ticks die Eingabe
                seed = seed * 6364136223846793005L + 1442695040888963407L;
                mask = (seed >>> 59) & (LEFT | RIGHT | JUMP | DASH);
            }
            tape.record(tick, mask);
            original.step(tick, mask);
            if (tick % 60 == 59) {
                original.capture(state);
                tape.recordSnapshot(tick, state);
            }
        }
        float[] originalFinal = new float[4];
        original.capture(originalFinal);
        assertEquals(TICKS, tape.length());
        assertEquals(60, tape.snapshotCount());
        assertTrue(tape.runCount() < TICKS, "Run-Length-Kodierung");
        assertTrue(Math.abs(originalFinal[0] - 2f) > 1f || originalFinal[1] != 0f, "Session bewegt den Spieler");

        InputTape loaded = InputTape.fromBytes(tape.toBytes());
        InputTape.ReplayResult result = loaded.replay(new Platformer(31f), TICKS);
        assertTrue(result.bitExact(), "erste Abweichung bei Tick " + result.firstMismatch());
        assertEquals(60, result.snapshots());
        assertEquals(TICKS, result.ticks());
        for (int i = 0; i < 4; i++) {
            assertEquals(Float.floatToRawIntBits(originalFinal[i]), Float.floatToRawIntBits(result.finalState()[i]),
                    "Bit-Gleichheit Komponente " + i);
        }
        for (int tick = 0; tick < TICKS; tick++) {
            assertEquals(tape.maskAt(tick), loaded.maskAt(tick));
        }
        assertArrayEquals(tape.toBytes(), loaded.toBytes());
    }

    @Test
    void divergingSimulationIsDetectedAtTheFirstSnapshot() {
        InputTape tape = new InputTape(4);
        Platformer original = new Platformer(31f);
        float[] state = new float[4];
        for (int tick = 0; tick < 600; tick++) {
            long mask = tick % 90 < 40 ? RIGHT | (tick % 90 == 0 ? JUMP : 0) : LEFT;
            tape.record(tick, mask);
            original.step(tick, mask);
            if (tick % 30 == 29) {
                original.capture(state);
                tape.recordSnapshot(tick, state);
            }
        }
        InputTape.ReplayResult result = tape.replay(new Platformer(31.001f), 600);
        assertFalse(result.bitExact());
        assertEquals(29, result.firstMismatch());
    }

    @Test
    void corruptTapeIsRejected() {
        InputTape tape = new InputTape(2);
        tape.record(0, 3);
        byte[] bytes = tape.toBytes();
        bytes[10] ^= 1;
        assertThrows(IllegalArgumentException.class, () -> InputTape.fromBytes(bytes));
        assertThrows(IllegalArgumentException.class, () -> tape.record(5, 1));
    }
}
