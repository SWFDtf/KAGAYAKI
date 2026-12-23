package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link JerkBoundedProfile} (Ziel {@code #1212}). */
class JerkBoundedProfileTest {

    private static final double EPS = 1e-9;
    private static final double SAMPLE_STEP = 1e-4;

    /** Prüft Grenzen und Endzustand durch dichtes Abtasten. */
    private static void assertLimitsAndEndpoint(double distance, double vMax, double aMax, double jMax) {
        JerkBoundedProfile profile = new JerkBoundedProfile(distance, vMax, aMax, jMax);
        double[] out = new double[4];
        double maxA = 0;
        double maxJerk = 0;
        double maxV = 0;
        double duration = profile.duration();
        for (double t = 0; t <= duration + SAMPLE_STEP; t += SAMPLE_STEP) {
            profile.sample(t, out);
            maxA = Math.max(maxA, Math.abs(out[2]));
            maxJerk = Math.max(maxJerk, Math.abs(out[3]));
            maxV = Math.max(maxV, Math.abs(out[1]));
        }
        profile.sample(duration, out);
        assertTrue(maxA <= aMax + 1e-6, "Beschleunigung " + maxA + " > " + aMax);
        assertTrue(maxJerk <= jMax + EPS, "Ruck " + maxJerk + " > " + jMax);
        assertTrue(maxV <= vMax + 1e-6, "Geschwindigkeit " + maxV + " > " + vMax);
        assertEquals(distance, out[0], 1e-6, "Endposition");
        assertEquals(0.0, out[1], 1e-6, "Endgeschwindigkeit");
    }

    /** Lange Strecke: vMax wird erreicht, Gleitflugphase vorhanden. */
    @Test
    void longDistanceReachesVelocityLimitWithinBounds() {
        assertLimitsAndEndpoint(100.0, 5.0, 4.0, 10.0);
    }

    /** Kurze Strecke: vMax wird nie erreicht, Spitzengeschwindigkeit wird per Bisektion bestimmt. */
    @Test
    void shortDistanceNeverReachesVelocityLimit() {
        assertLimitsAndEndpoint(0.5, 5.0, 4.0, 10.0);
    }

    /** aMax wird nie erreicht, weil der Ruck zu gering ist. */
    @Test
    void accelerationLimitNeverReachedWhenJerkIsLow() {
        assertLimitsAndEndpoint(3.0, 5.0, 100.0, 2.0);
    }

    /** Eine Strecke von null hat keine Dauer und bleibt an Ort und Stelle. */
    @Test
    void zeroDistanceHasNoDuration() {
        JerkBoundedProfile profile = new JerkBoundedProfile(0.0, 5.0, 4.0, 10.0);
        assertEquals(0.0, profile.duration(), 0.0);
        double[] out = new double[4];
        profile.sample(1.0, out);
        assertEquals(0.0, out[0], 0.0);
    }

    /** Ungültige Grenzen werden abgelehnt. */
    @Test
    void invalidLimitsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new JerkBoundedProfile(1.0, 0.0, 1.0, 1.0));
        assertThrows(IllegalArgumentException.class, () -> new JerkBoundedProfile(-1.0, 1.0, 1.0, 1.0));
    }
}
