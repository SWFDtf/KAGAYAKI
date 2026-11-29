package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link CascadedShadowMaps} ({@code #1626}).
 */
class CascadedShadowMapsTest {

    private static final double FOV = 60.0;
    private static final double ASPECT = 16.0 / 9.0;
    private static final double NEAR = 0.1;
    private static final double FAR = 100.0;
    private static final int RESOLUTION = 512;
    private static final Vec3 LIGHT = new Vec3(-0.4, -1.0, -0.3).normalize();
    private static final Vec3 CAMERA = new Vec3(0.0, 1.7, 0.0);
    private static final double SPACING = 0.04;
    private static final double MIN_X = -20.0;
    private static final double MIN_Z = -45.0;
    private static final int NX = 1000;
    private static final int NZ = 1100;

    /** Achsenparallele Boxen auf dem Boden: {minX, minY, minZ, maxX, maxY, maxZ}. */
    private static final double[][] BOXES = {
        {-3.0, 0.0, -5.0, -1.5, 2.0, -3.5},
        {1.0, 0.0, -8.0, 3.5, 3.0, -6.0},
        {-8.0, 0.0, -14.0, -5.0, 4.0, -11.0},
        {4.0, 0.0, -18.0, 6.0, 1.5, -15.0},
        {-2.0, 0.0, -25.0, 2.0, 5.0, -22.0},
        {8.0, 0.0, -32.0, 11.0, 3.0, -28.0},
        {-12.0, 0.0, -38.0, -9.0, 6.0, -34.0},
        {0.3, 0.0, -2.5, 0.8, 1.2, -2.0}
    };

    private static double firstHit(Vec3 o, Vec3 d, double maxT) {
        double best = Double.POSITIVE_INFINITY;
        for (double[] b : BOXES) {
            double t0 = 0.0;
            double t1 = maxT;
            boolean miss = false;
            for (int axis = 0; axis < 3 && !miss; axis++) {
                double origin = o.component(axis);
                double dir = d.component(axis);
                if (Math.abs(dir) < 1e-12) {
                    miss = origin < b[axis] || origin > b[axis + 3];
                    continue;
                }
                double ta = (b[axis] - origin) / dir;
                double tb = (b[axis + 3] - origin) / dir;
                t0 = Math.max(t0, Math.min(ta, tb));
                t1 = Math.min(t1, Math.max(ta, tb));
                miss = t0 > t1;
            }
            if (!miss && t0 < best) {
                best = t0;
            }
        }
        return best;
    }

    private static Vec3 forward(double yawDegrees) {
        double pitch = Math.toRadians(-10.0);
        double yaw = Math.toRadians(yawDegrees);
        return new Vec3(-Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), -Math.cos(yaw) * Math.cos(pitch));
    }

    /** Schattenzustand aller Boden-Stichproben: -1 = nicht sichtbar, 0 = beleuchtet, 1 = verschattet. */
    private static byte[] evaluateFrame(CascadedShadowMaps csm, double yawDegrees) {
        Vec3 fwd = forward(yawDegrees);
        csm.update(CAMERA, fwd, FOV, ASPECT, NEAR, FAR, LIGHT, CascadedShadowMapsTest::firstHit);
        Vec3 right = fwd.cross(Vec3.UNIT_Y).normalize();
        Vec3 up = right.cross(fwd);
        double tan = Math.tan(Math.toRadians(FOV) * 0.5);
        byte[] state = new byte[NX * NZ];
        for (int iz = 0; iz < NZ; iz++) {
            for (int ix = 0; ix < NX; ix++) {
                Vec3 p = new Vec3(MIN_X + ix * SPACING, 0.0, MIN_Z + iz * SPACING);
                Vec3 rel = p.sub(CAMERA);
                double depth = rel.dot(fwd);
                byte s = -1;
                if (depth > NEAR && depth < FAR
                        && Math.abs(rel.dot(right)) <= depth * tan * ASPECT && Math.abs(rel.dot(up)) <= depth * tan) {
                    s = (byte) csm.shadowed(p, depth, 0.05);
                }
                state[iz * NX + ix] = s;
            }
        }
        return state;
    }

    /** Maximale Kantenpixel-Varianz zwischen aufeinanderfolgenden Frames eines langsamen Schwenks. */
    private static double maxEdgeVariance(boolean snapping, int[] totals) {
        CascadedShadowMaps csm = new CascadedShadowMaps(RESOLUTION, 0.75, 20.0).texelSnapping(snapping);
        byte[] previous = evaluateFrame(csm, 0.0);
        double worst = 0.0;
        for (int frame = 1; frame <= 24; frame++) {
            byte[] current = evaluateFrame(csm, frame * 0.05);
            int edges = 0;
            int changed = 0;
            for (int iz = 0; iz < NZ - 1; iz++) {
                for (int ix = 0; ix < NX - 1; ix++) {
                    int i = iz * NX + ix;
                    byte s = previous[i];
                    if (s < 0) {
                        continue;
                    }
                    byte r = previous[i + 1];
                    byte d = previous[i + NX];
                    if ((r >= 0 && r != s) || (d >= 0 && d != s)) {
                        edges++;
                    }
                    if (current[i] >= 0 && current[i] != s) {
                        changed++;
                    }
                }
            }
            totals[0] += edges;
            totals[1] += changed;
            worst = Math.max(worst, (double) changed / edges);
            previous = current;
        }
        return worst;
    }

    @Test
    void slowCameraPanCausesLessThanOnePercentShadowEdgeVariance() {
        int[] stable = new int[2];
        double stabilized = maxEdgeVariance(true, stable);
        int[] unstable = new int[2];
        double unsnapped = maxEdgeVariance(false, unstable);
        System.out.printf("CSM: Kantenvarianz stabilisiert max %.3f %% (%d/%d), ohne Snapping max %.3f %% (%d/%d)%n",
                stabilized * 100.0, stable[1], stable[0], unsnapped * 100.0, unstable[1], unstable[0]);
        assertTrue(stable[0] > 10_000, "zu wenige Schattenkanten-Stichproben: " + stable[0]);
        assertTrue(stabilized < 0.01, "Kantenvarianz " + stabilized);
        assertTrue(unsnapped > 0.01 && unsnapped > 5 * stabilized, "Kontrollfall ohne Snapping muss flimmern");
    }

    @Test
    void splitsBlendLogarithmicAndLinearPartitioning() {
        double[] log = CascadedShadowMaps.computeSplits(NEAR, FAR, 4, 1.0);
        double[] lin = CascadedShadowMaps.computeSplits(NEAR, FAR, 4, 0.0);
        double[] mixed = CascadedShadowMaps.computeSplits(NEAR, FAR, 4, 0.75);
        assertEquals(5, mixed.length);
        assertEquals(NEAR, mixed[0]);
        assertEquals(FAR, mixed[4]);
        for (int i = 1; i < 4; i++) {
            assertEquals(log[i] / log[i - 1], log[i + 1] / log[i], 1e-9);
            assertEquals(lin[i] - lin[i - 1], lin[i + 1] - lin[i], 1e-9);
            assertEquals(0.75 * log[i] + 0.25 * lin[i], mixed[i], 1e-12);
            assertTrue(mixed[i] > mixed[i - 1]);
        }
    }

    @Test
    void cascadeRadiusAndTexelGridAreStableUnderRotation() {
        CascadedShadowMaps csm = new CascadedShadowMaps(RESOLUTION, 0.75, 20.0);
        csm.update(CAMERA, forward(0.0), FOV, ASPECT, NEAR, FAR, LIGHT, null);
        CascadedShadowMaps.Cascade[] first = new CascadedShadowMaps.Cascade[4];
        for (int i = 0; i < 4; i++) {
            first[i] = csm.cascade(i);
        }
        csm.update(CAMERA, forward(37.0), FOV, ASPECT, NEAR, FAR, LIGHT, null);
        for (int i = 0; i < 4; i++) {
            CascadedShadowMaps.Cascade c = csm.cascade(i);
            assertEquals(first[i].radius(), c.radius());
            assertEquals(first[i].texelSize(), c.texelSize());
            double du = (c.originU() - first[i].originU()) / c.texelSize();
            assertEquals(Math.rint(du), du, 1e-6, "Ursprung verschiebt sich nur um ganze Texel");
            assertEquals(0.0, c.radius() / CascadedShadowMaps.RADIUS_QUANTUM % 1.0, 1e-9);
        }
        assertEquals(0, csm.selectCascade(0.5));
        assertEquals(3, csm.selectCascade(99.0));
        assertEquals(-1, csm.selectCascade(150.0));
    }
}
