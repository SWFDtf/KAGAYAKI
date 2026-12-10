package de.swfdtf.graphics;

import de.swfdtf.graphics.DitheredLodCrossfade.Selection;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1641}: Eine kontinuierliche Kamerafahrt durch 5 LOD-Grenzen zeigt 0 sprunghafte Silhouetten-Pops im
 * Frame-Diff.
 */
class DitheredLodCrossfadeTest {

    private static final double[] BOUNDARIES = {8.0, 10.0, 13.0, 17.0, 22.0};
    /** Je LOD-Stufe die Eckenzahl der regelmäßigen Polygon-Silhouette (Stufe 0 = nah = am feinsten). */
    private static final int[] SIDES = {32, 16, 10, 7, 5, 4};
    private static final int SIZE = 256;
    private static final double FOCAL = 800.0;
    private static final double BAND = 0.08;
    /** Polygon-Drehung: keine achsparallelen Kanten (diese würden ganze Pixelzeilen auf einmal kippen lassen). */
    private static final double ROTATION = 0.35;

    /** Deckung eines regelmäßigen Polygons mit Umkreisradius {@code radius} im Pixel {@code (x, y)}. */
    private static boolean covered(int sidesCount, double radius, int x, int y) {
        double dx = x + 0.5 - SIZE / 2.0;
        double dy = y + 0.5 - SIZE / 2.0;
        double r = Math.hypot(dx, dy);
        if (r > radius) {
            return false;
        }
        double sector = 2.0 * Math.PI / sidesCount;
        double position = (Math.atan2(dy, dx) - ROTATION) / sector;
        double local = position - Math.floor(position);
        double edge = radius * Math.cos(Math.PI / sidesCount) / Math.cos((local - 0.5) * sector);
        return r <= edge;
    }

    /** Rendert ein Bild der Fahrt (LOD 0 = nah und fein, LOD 5 = fern und grob). */
    private static boolean[] render(double distance, boolean dithered) {
        double radius = FOCAL / distance;
        boolean[] img = new boolean[SIZE * SIZE];
        Selection sel = DitheredLodCrossfade.select(distance, BOUNDARIES, BAND);
        int lo = Math.max(0, (int) (SIZE / 2.0 - radius - 2));
        int hi = Math.min(SIZE, (int) (SIZE / 2.0 + radius + 3));
        for (int y = lo; y < hi; y++) {
            for (int x = lo; x < hi; x++) {
                if (!sel.blending()) {
                    img[y * SIZE + x] = covered(SIDES[sel.lodA()], radius, x, y);
                } else if (dithered) {
                    boolean near = DitheredLodCrossfade.keepNear(x, y, sel.t());
                    boolean far = DitheredLodCrossfade.keepFar(x, y, sel.t());
                    assertTrue(near ^ far, "genau eine Stufe je Fragment");
                    img[y * SIZE + x] = near ? covered(SIDES[sel.lodA()], radius, x, y)
                            : covered(SIDES[sel.lodB()], radius, x, y);
                } else {
                    img[y * SIZE + x] = covered(SIDES[sel.t() < 0.5 ? sel.lodA() : sel.lodB()], radius, x, y);
                }
            }
        }
        return img;
    }

    private static int diff(boolean[] a, boolean[] b) {
        int n = 0;
        for (int i = 0; i < a.length; i++) {
            if (a[i] != b[i]) {
                n++;
            }
        }
        return n;
    }

    /** Frame-Diffs einer Fahrt von 26 auf 6,5 Meter. */
    private static int[] run(boolean dithered) {
        int frames = 975;
        int[] diffs = new int[frames - 1];
        boolean[] previous = null;
        for (int i = 0; i < frames; i++) {
            double distance = 26.0 - 0.02 * i;
            boolean[] img = render(distance, dithered);
            if (previous != null) {
                diffs[i - 1] = diff(previous, img);
            }
            previous = img;
        }
        return diffs;
    }

    /** Anzahl der Pixel, in denen sich die Silhouetten zweier benachbarter Stufen an ihrer Grenze unterscheiden. */
    private static int silhouetteJump(int boundary) {
        double radius = FOCAL / BOUNDARIES[boundary];
        int n = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (covered(SIDES[boundary], radius, x, y) != covered(SIDES[boundary + 1], radius, x, y)) {
                    n++;
                }
            }
        }
        return n;
    }

    /**
     * Zählt Pops: Ein Frame ist ein Pop, wenn sein Diff den lokalen Median (±15 Frames, Kamerabewegung) um mehr
     * als die Hälfte des Silhouettensprungs der nächstgelegenen LOD-Grenze übersteigt, also mehr als die Hälfte des
     * LOD-Wechsels in einem einzigen Frame sichtbar wird.
     */
    private static int pops(int[] diffs) {
        int[] jump = new int[BOUNDARIES.length];
        for (int b = 0; b < jump.length; b++) {
            jump[b] = silhouetteJump(b);
        }
        int pops = 0;
        for (int i = 0; i < diffs.length; i++) {
            int from = Math.max(0, i - 15);
            int to = Math.min(diffs.length, i + 16);
            int[] window = Arrays.copyOfRange(diffs, from, to);
            Arrays.sort(window);
            int median = window[window.length / 2];
            double distance = 26.0 - 0.02 * (i + 1);
            int nearest = 0;
            for (int b = 1; b < BOUNDARIES.length; b++) {
                if (Math.abs(distance - BOUNDARIES[b]) < Math.abs(distance - BOUNDARIES[nearest])) {
                    nearest = b;
                }
            }
            if (diffs[i] - median > 0.5 * jump[nearest]) {
                pops++;
            }
        }
        return pops;
    }

    @Test
    void cameraDollyThroughFiveLodBoundariesHasNoSilhouettePops() {
        int[] dithered = run(true);
        int[] hard = run(false);
        int ditheredPops = pops(dithered);
        int hardPops = pops(hard);
        int ditheredMax = Arrays.stream(dithered).max().orElse(0);
        int hardMax = Arrays.stream(hard).max().orElse(0);
        System.out.printf("[#1641] 5 LOD-Grenzen, %d Frames: Dithering %d Pops (größter Frame-Diff %d px), harter "
                + "Wechsel %d Pops (größter Frame-Diff %d px)%n", dithered.length, ditheredPops, ditheredMax,
                hardPops, hardMax);
        assertEquals(0, ditheredPops, "kein sprunghafter Silhouetten-Pop beim Dithering");
        assertTrue(hardPops >= 5, "Kontrolle: der harte Wechsel zeigt an jeder Grenze einen Pop: " + hardPops);
        assertTrue(ditheredMax * 2 < hardMax, "Dithering glättet den größten Sprung deutlich");
    }

    @Test
    void maskAreComplementaryAndCoverageFollowsTransition() {
        for (int step = 0; step <= 64; step++) {
            double t = step / 64.0;
            int near = 0;
            for (int y = 0; y < 4; y++) {
                for (int x = 0; x < 4; x++) {
                    boolean keepNear = DitheredLodCrossfade.keepNear(x, y, t);
                    assertTrue(keepNear ^ DitheredLodCrossfade.keepFar(x, y, t), "t=" + t + " (" + x + "," + y + ")");
                    near += keepNear ? 1 : 0;
                }
            }
            assertEquals(16.0 * (1.0 - t), near, 1.0, "Anteil der nahen Stufe entspricht 1 − t bis auf 1/16");
        }
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 4; y++) {
                assertEquals(DitheredLodCrossfade.threshold(x, y), DitheredLodCrossfade.threshold(x + 4, y + 8));
            }
        }
    }

    @Test
    void thresholdsAreAFairPermutationOfSixteenLevels() {
        boolean[] seen = new boolean[16];
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                int level = (int) Math.floor(DitheredLodCrossfade.threshold(x, y) * 16.0);
                assertFalse(seen[level]);
                seen[level] = true;
            }
        }
    }

    @Test
    void selectionPicksStagesAndRampsInsideBand() {
        double[] b = {10.0, 20.0};
        assertEquals(new Selection(0, 0, 0.0), DitheredLodCrossfade.select(5.0, b, 0.1));
        Selection mid = DitheredLodCrossfade.select(10.0, b, 0.1);
        assertTrue(mid.blending());
        assertEquals(0, mid.lodA());
        assertEquals(1, mid.lodB());
        assertEquals(0.5, mid.t(), 1e-12);
        assertEquals(new Selection(1, 1, 0.0), DitheredLodCrossfade.select(15.0, b, 0.1));
        assertEquals(new Selection(2, 2, 0.0), DitheredLodCrossfade.select(50.0, b, 0.1));
    }
}
