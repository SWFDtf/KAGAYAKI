package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link MotionMatchingDatabase} (Ziel {@code #1210}). */
class MotionMatchingDatabaseTest {

    private static final double[] WEIGHTS = {1, 1, 1, 1, 1, 1};

    /** Merkmale: Geschwindigkeit, Blickrichtung, Trajektorie in 0,2 s. */
    private static double[] feature(double vx, double vy, double fx, double fy) {
        return new double[] {vx, vy, fx, fy, 0.2 * vx, 0.2 * vy};
    }

    private static MotionMatchingDatabase database() {
        MotionMatchingDatabase db = new MotionMatchingDatabase(6, WEIGHTS);
        for (int i = 0; i < 30; i++) {
            db.addFrame("sprint", i, feature(6.0, 0.0, 1.0, 0.0));
        }
        for (int i = 0; i < 20; i++) {
            double a = Math.PI * i / 19.0;
            db.addFrame("turn", i, feature(6.0 * Math.cos(a), 6.0 * Math.sin(a), Math.cos(a), Math.sin(a)));
        }
        for (int i = 0; i < 30; i++) {
            db.addFrame("runLeft", i, feature(-6.0, 0.0, -1.0, 0.0));
        }
        db.build();
        return db;
    }

    /** Die Suche entspricht einer unabhängigen Brute-Force-Auswertung für beliebige Anfragen. */
    @Test
    void queryMatchesIndependentBruteForceArgmin() {
        MotionMatchingDatabase db = database();
        java.util.Random random = new java.util.Random(1L);
        for (int trial = 0; trial < 200; trial++) {
            double[] q = feature(random.nextDouble() * 12 - 6, random.nextDouble() * 12 - 6,
                    random.nextDouble() * 2 - 1, random.nextDouble() * 2 - 1);
            int chosen = db.query(q);
            assertEquals(bruteForce(db, q), chosen, "Trefferindex bei Anfrage " + trial);
        }
    }

    /** Nach einer Umkehr der Eingabe liegt der Treffer innerhalb von zwei Frames nicht mehr im Sprint. */
    @Test
    void reversalLeavesSprintWithinTwoFrames() {
        MotionMatchingDatabase db = database();
        double vx = 6.0;
        double vy = 0.0;
        boolean leftSprint = false;
        for (int frame = 0; frame < 2; frame++) {
            vx += (-6.0 - vx) * 0.5;
            int hit = db.query(feature(vx, vy, -1.0, 0.0));
            if (!"sprint".equals(db.clipOf(hit))) {
                leftSprint = true;
            }
        }
        assertTrue(leftSprint, "Im Sprint geblieben");
    }

    /** Ohne Build ist eine Anfrage nicht erlaubt. */
    @Test
    void queryBeforeBuildIsRejected() {
        MotionMatchingDatabase db = new MotionMatchingDatabase(6, WEIGHTS);
        db.addFrame("idle", 0, feature(0, 0, 0, 0));
        assertThrows(IllegalStateException.class, () -> db.query(feature(0, 0, 0, 0)));
        assertFalse(db.size() == 0);
    }

    private static int bruteForce(MotionMatchingDatabase db, double[] q) {
        int best = 0;
        double bestCost = Double.POSITIVE_INFINITY;
        int n = db.size();
        double[][] raw = new double[n][];
        for (int i = 0; i < n; i++) {
            raw[i] = normalizedRaw(db, i);
        }
        double[] mean = new double[6];
        double[] std = new double[6];
        for (double[] f : raw) {
            for (int d = 0; d < 6; d++) {
                mean[d] += f[d] / n;
            }
        }
        for (double[] f : raw) {
            for (int d = 0; d < 6; d++) {
                std[d] += (f[d] - mean[d]) * (f[d] - mean[d]) / n;
            }
        }
        for (int d = 0; d < 6; d++) {
            std[d] = Math.sqrt(std[d]) > 1e-12 ? Math.sqrt(std[d]) : 1.0;
        }
        for (int i = 0; i < n; i++) {
            double cost = 0;
            for (int d = 0; d < 6; d++) {
                double diff = (raw[i][d] - mean[d]) / std[d] - (q[d] - mean[d]) / std[d];
                cost += diff * diff;
            }
            if (cost < bestCost) {
                bestCost = cost;
                best = i;
            }
        }
        return best;
    }

    private static double[] normalizedRaw(MotionMatchingDatabase db, int i) {
        String clip = db.clipOf(i);
        int frame = db.frameOf(i);
        switch (clip) {
            case "sprint":
                return feature(6.0, 0.0, 1.0, 0.0);
            case "turn":
                double a = Math.PI * frame / 19.0;
                return feature(6.0 * Math.cos(a), 6.0 * Math.sin(a), Math.cos(a), Math.sin(a));
            default:
                return feature(-6.0, 0.0, -1.0, 0.0);
        }
    }
}
