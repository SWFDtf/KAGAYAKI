package de.swfdtf.gpu;

import de.swfdtf.graphics.HiZPyramid;
import de.swfdtf.graphics.ScreenSpaceReflections;
import de.swfdtf.graphics.ScreenSpaceReflections.Camera;
import de.swfdtf.graphics.ScreenSpaceReflections.Hit;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1638} auf echter GPU: Das Hi-Z-Raymarching im Fragment-Shader
 * ({@link ScreenSpaceReflections#TRACE_GLSL}) über die auf der GPU gebaute Nächste-Tiefe-Pyramide liefert für
 * eine Bodenfläche mit Laternen- und Charakter-Billboard-Spiegelung dieselben Treffer wie die CPU-Referenz.
 */
class ScreenSpaceReflectionsGpuTest {

    private static final int W = 640;
    private static final int H = 360;
    private static final double FLOOR_Y = -1.6;
    private static final Camera CAM = new Camera(W, H, Math.tan(Math.toRadians(30.0)), 0.1);

    private static boolean pole(double x, double y) {
        return Math.abs(x) <= 0.1 && y >= FLOOR_Y && y <= 1.4;
    }

    private static boolean character(double x, double y) {
        return x >= 0.8 && x <= 1.4 && y >= FLOOR_Y && y <= 0.2;
    }

    private static float[] depthBuffer() {
        float[] depth = new float[W * H];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                Vec3 d = CAM.unproject(x + 0.5, y + 0.5, 1.0);
                double t = 1000.0;
                if (d.y() < 0.0) {
                    t = Math.min(t, FLOOR_Y / d.y());
                }
                if (pole(d.x() * 6.0, d.y() * 6.0)) {
                    t = Math.min(t, 6.0);
                }
                if (character(d.x() * 4.0, d.y() * 4.0)) {
                    t = Math.min(t, 4.0);
                }
                depth[y * W + x] = (float) t;
            }
        }
        return depth;
    }

    @Test
    void gpuHiZRaymarchMatchesCpuReferenceOnWetFloor() {
        float[] depth = depthBuffer();
        HiZPyramid cpuPyramid = HiZPyramid.build(depth, W, H, HiZPyramid.Convention.REVERSED_Z);
        try (GlTestContext gl = GlTestContext.create(64, 64);
             HiZPyramid.GlBuilder builder = new HiZPyramid.GlBuilder(W, H, HiZPyramid.Convention.REVERSED_Z);
             ScreenSpaceReflections.GlPass pass = new ScreenSpaceReflections.GlPass()) {
            int depthTex = GlPassSupport.texture(GL30.GL_R32F, W, H, GL11.GL_RED, depth);
            builder.build(depthTex);
            int dst = GlPassSupport.texture(GL30.GL_RGBA32F, W, H, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(dst, W, H);
            float[] normal = {0f, 1f, 0f};
            pass.render(builder.texture(), builder.levels(), CAM, normal, 0.3f,
                    ScreenSpaceReflections.DEFAULT_MAX_STEPS, 60f, 500f);
            float[] out = GlPassSupport.read(W, H, GL11.GL_RGBA, 4);
            gl.assertNoGlError();

            long best = Long.MAX_VALUE;
            for (int i = 0; i < 5; i++) {
                best = Math.min(best, gl.gpuTimeNanos(() -> pass.render(builder.texture(), builder.levels(), CAM,
                        normal, 0.3f, ScreenSpaceReflections.DEFAULT_MAX_STEPS, 60f, 500f)));
            }

            int floorPixels = 0;
            int bothHit = 0;
            int disagree = 0;
            double maxErr = 0.0;
            int gpuHits = 0;
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    Vec3 d0 = CAM.unproject(x + 0.5, y + 0.5, 1.0);
                    if (d0.y() >= 0.0 || depth[y * W + x] != (float) (FLOOR_Y / d0.y())) {
                        continue;
                    }
                    floorPixels++;
                    Vec3 o = CAM.unproject(x + 0.5, y + 0.5, depth[y * W + x]);
                    Vec3 v = o.normalize();
                    ScreenSpaceReflections.Ray ray = ScreenSpaceReflections.setup(CAM, o,
                            new Vec3(v.x(), -v.y(), v.z()), 60.0);
                    Hit cpu = ScreenSpaceReflections.trace(cpuPyramid, ray, 0.3,
                            ScreenSpaceReflections.DEFAULT_MAX_STEPS);
                    int i = (y * W + x) * 4;
                    boolean gpuHit = out[i + 3] > 0.5f;
                    gpuHits += gpuHit ? 1 : 0;
                    if (gpuHit != cpu.hit()) {
                        disagree++;
                    } else if (gpuHit) {
                        bothHit++;
                        maxErr = Math.max(maxErr, Math.hypot(out[i] - cpu.x(), out[i + 1] - cpu.y()));
                    }
                }
            }
            System.out.printf("[#1638 GPU] %s: %d Bodenpixel, GPU-Treffer %d, CPU/GPU uneinig %d, gemeinsame Treffer "
                    + "%d (größte Abweichung %.3f px), Pass %.3f ms (best of 5)%n", gl.renderer(), floorPixels,
                    gpuHits, disagree, bothHit, maxErr, best / 1.0e6);
            assertTrue(gpuHits > 300, "GPU findet Spiegelungen von Laterne und Charakter: " + gpuHits);
            assertTrue(disagree <= floorPixels / 200, "Treffer-/Fehlschuss-Übereinstimmung: " + disagree);
            assertTrue(maxErr < 1.0, "Trefferposition stimmt bis auf 1 px überein: " + maxErr);
            assertEquals(0, GL11.glGetError());
        }
    }
}
