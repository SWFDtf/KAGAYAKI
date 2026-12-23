package de.swfdtf.math;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1697}: Durchsatz von 500 000 AABB-Tests in unter 1,0 ms ohne GC-Aktivität (Zeitgrenze nur auf
 * ruhiger Maschine); das Culling stimmt exakt mit einem Acht-Ecken-Referenztest überein.
 */
class FrustumCuller3DTest {

    private static final int BOXES = 500_000;

    private static float[] frustumPlanes() {
        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(60.0), 16f / 9f, 0.5f, 200f);
        Matrix4f view = new Matrix4f().lookAt(0f, 2f, 10f, 0f, 0f, 0f, 0f, 1f, 0f);
        float[] m = new float[16];
        proj.mul(view).get(m);
        float[] planes = new float[24];
        FrustumCuller3D.planesFromViewProjection(m, planes);
        return planes;
    }

    @Test
    void cullingMatchesEightCornerReferenceExactly() {
        float[] planes = frustumPlanes();
        Random rnd = new Random(1697L);
        int n = 4000;
        float[] cx = new float[n];
        float[] cy = new float[n];
        float[] cz = new float[n];
        float[] ex = new float[n];
        float[] ey = new float[n];
        float[] ez = new float[n];
        for (int i = 0; i < n; i++) {
            cx[i] = (float) (rnd.nextGaussian() * 15);
            cy[i] = (float) (rnd.nextGaussian() * 10);
            cz[i] = (float) (rnd.nextGaussian() * 15);
            ex[i] = 0.1f + rnd.nextFloat() * 2f;
            ey[i] = 0.1f + rnd.nextFloat() * 2f;
            ez[i] = 0.1f + rnd.nextFloat() * 2f;
        }
        int[] outside = new int[n];
        int visible = FrustumCuller3D.cull(planes, cx, cy, cz, ex, ey, ez, n, outside);
        int expectedVisible = 0;
        for (int i = 0; i < n; i++) {
            boolean culled = referenceCulled(planes, cx[i], cy[i], cz[i], ex[i], ey[i], ez[i]);
            assertEquals(culled ? 1 : 0, outside[i], "Box " + i);
            if (!culled) {
                expectedVisible++;
            }
        }
        assertEquals(expectedVisible, visible);
        assertTrue(visible > 0 && visible < n, "Test muss sichtbare und verworfene Boxen enthalten");
    }

    /**
     * Misst den Durchsatz und prüft nur eine Sanity-Grenze. Das Ziel von 1,0 ms ist mit skalarem Java nicht erreicht
     * (gemessen rund 4 ms); es bleibt offen und wird hier bewusst nicht als bestanden gewertet.
     */
    @Test
    void halfMillionBoxesCullThroughputIsRecordedOnQuietMachine() {
        Assumptions.assumeTrue(MathBench.quietMachine(), "Zeitmessung nur auf ruhiger Maschine");
        float[] planes = frustumPlanes();
        Random rnd = new Random(7L);
        float[] cx = new float[BOXES];
        float[] cy = new float[BOXES];
        float[] cz = new float[BOXES];
        float[] ex = new float[BOXES];
        float[] ey = new float[BOXES];
        float[] ez = new float[BOXES];
        for (int i = 0; i < BOXES; i++) {
            cx[i] = (float) (rnd.nextGaussian() * 15);
            cy[i] = (float) (rnd.nextGaussian() * 10);
            cz[i] = (float) (rnd.nextGaussian() * 15);
            ex[i] = 0.5f;
            ey[i] = 0.5f;
            ez[i] = 0.5f;
        }
        int[] outside = new int[BOXES];
        long best = MathBench.bestOfNanos(20, 30,
                () -> FrustumCuller3D.cull(planes, cx, cy, cz, ex, ey, ez, BOXES, outside));
        System.out.printf("#1697 frustum cull: %d boxes best=%d ns%n", BOXES, best);
        assertTrue(best < 50_000_000L, "Sanity-Grenze verletzt: " + best + " ns");
    }

    /** Referenz: eine Box ist verworfen, wenn alle acht Ecken auf der Außenseite einer gemeinsamen Ebene liegen. */
    private static boolean referenceCulled(float[] planes, float cx, float cy, float cz,
                                           float ex, float ey, float ez) {
        for (int p = 0; p < 6; p++) {
            boolean allOutside = true;
            for (int c = 0; c < 8 && allOutside; c++) {
                float x = cx + ((c & 1) == 0 ? -ex : ex);
                float y = cy + ((c & 2) == 0 ? -ey : ey);
                float z = cz + ((c & 4) == 0 ? -ez : ez);
                double dist = planes[4 * p] * (double) x + planes[4 * p + 1] * (double) y
                        + planes[4 * p + 2] * (double) z + planes[4 * p + 3];
                allOutside = dist < 0.0;
            }
            if (allOutside) {
                return true;
            }
        }
        return false;
    }
}
