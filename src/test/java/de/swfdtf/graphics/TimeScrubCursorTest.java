package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Prüft {@link TimeScrubCursor} (Ziel {@code #1189}). */
class TimeScrubCursorTest {

    private static final TimeScrubCursor.Trajectory PLATFORM =
            (t, out) -> {
                out[0] = 2.0 + 3.0 * Math.sin(2.0 * Math.PI * t / 4.0);
                out[1] = 5.0;
            };

    private static final TimeScrubCursor.Trajectory PROJECTILE =
            (t, out) -> {
                out[0] = 1.5 * t;
                out[1] = 4.0 * t - 4.9 * t * t;
            };

    private static final TimeScrubCursor.Trajectory ELEVATOR =
            (t, out) -> {
                double phase = (t / 2.0) - Math.floor(t / 2.0);
                out[0] = 7.0;
                out[1] = 10.0 * (phase < 0.5 ? 2.0 * phase : 2.0 - 2.0 * phase);
            };

    /** Vorwärts bis 3.0, zurück auf 1.2 liefert dieselben Koordinaten wie direkt bei 1.2. */
    @Test
    void reverseScrubToOneAndTwoTenthsMatchesDirectForwardPlayback() {
        TimeScrubCursor.Trajectory[] objects = {PLATFORM, PROJECTILE, ELEVATOR};
        for (TimeScrubCursor.Trajectory object : objects) {
            TimeScrubCursor scrubbed = new TimeScrubCursor(600);
            scrubbed.seek(3.0);
            scrubbed.seek(1.2);
            TimeScrubCursor direct = new TimeScrubCursor(600);
            direct.seek(1.2);

            double[] a = new double[2];
            double[] b = new double[2];
            scrubbed.evaluate(object, a);
            direct.evaluate(object, b);
            assertArrayEquals(b, a, 0.0, "Koordinaten müssen bitgleich sein");
        }
    }

    /** Rückwärts-Schritte über ganze Ticks sind exakt umkehrbar. */
    @Test
    void integerTickStepsReturnExactlyToStartingState() {
        TimeScrubCursor cursor = new TimeScrubCursor(60);
        cursor.seek(1.2);
        long start = cursor.tick();
        cursor.step(180);
        cursor.step(-180);
        assertEquals(start, cursor.tick());
        assertEquals(1.2, cursor.time(), 0.0);
    }

    /** Negative Zeiten und Ticks werden auf 0 geklemmt. */
    @Test
    void negativeTimeIsClampedToZero() {
        TimeScrubCursor cursor = new TimeScrubCursor(60);
        cursor.seek(-5.0);
        assertEquals(0L, cursor.tick());
        cursor.step(-10);
        assertEquals(0L, cursor.tick());
    }

    /** Eine nicht positive Auflösung ist ungültig. */
    @Test
    void zeroTicksPerSecondIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new TimeScrubCursor(0));
    }
}
