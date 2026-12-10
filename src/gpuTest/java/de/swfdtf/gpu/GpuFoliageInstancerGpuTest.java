package de.swfdtf.gpu;

import de.swfdtf.graphics.GpuFoliageInstancer;
import de.swfdtf.graphics.HiZPyramid;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #3837} auf echter GPU: 250.000 Gras-Büschel werden auf der GPU gecullt (Frustum + Hi-Z) und per
 * {@code glDrawTransformFeedback} gezeichnet. Geprüft werden Culling-Korrektheit gegen eine CPU-Referenz, Hi-Z-
 * Verdeckung durch eine Wand, die CPU-Dispatch-Zeit ({@code < 0,1 ms}) und die Bildrate (60+ FPS, 1080p).
 */
class GpuFoliageInstancerGpuTest {

    private static final int W = 1920;
    private static final int H = 1080;
    private static final int COUNT = 250_000;
    private static final float FIELD = 500f;

    // ---------------------------------------------------------------------------------------------------------
    // Matrizen
    // ---------------------------------------------------------------------------------------------------------

    private static float[] perspective(double fovY, double aspect, double n, double f) {
        double t = 1.0 / Math.tan(fovY / 2.0);
        float[] m = new float[16];
        m[0] = (float) (t / aspect);
        m[5] = (float) t;
        m[10] = (float) ((f + n) / (n - f));
        m[11] = -1f;
        m[14] = (float) (2.0 * f * n / (n - f));
        return m;
    }

    private static float[] lookAt(double[] eye, double[] at, double[] up) {
        double[] f = norm(new double[] {at[0] - eye[0], at[1] - eye[1], at[2] - eye[2]});
        double[] s = norm(cross(f, up));
        double[] u = cross(s, f);
        float[] m = new float[16];
        m[0] = (float) s[0];
        m[4] = (float) s[1];
        m[8] = (float) s[2];
        m[1] = (float) u[0];
        m[5] = (float) u[1];
        m[9] = (float) u[2];
        m[2] = (float) -f[0];
        m[6] = (float) -f[1];
        m[10] = (float) -f[2];
        m[12] = (float) -(s[0] * eye[0] + s[1] * eye[1] + s[2] * eye[2]);
        m[13] = (float) -(u[0] * eye[0] + u[1] * eye[1] + u[2] * eye[2]);
        m[14] = (float) (f[0] * eye[0] + f[1] * eye[1] + f[2] * eye[2]);
        m[15] = 1f;
        return m;
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] norm(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return new double[] {v[0] / l, v[1] / l, v[2] / l};
    }

    private static float[] mul(float[] a, float[] b) {
        float[] r = new float[16];
        for (int c = 0; c < 4; c++) {
            for (int row = 0; row < 4; row++) {
                float s = 0;
                for (int k = 0; k < 4; k++) {
                    s += a[k * 4 + row] * b[c * 4 + k];
                }
                r[c * 4 + row] = s;
            }
        }
        return r;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Szene
    // ---------------------------------------------------------------------------------------------------------

    private static float[] instances(int count, float x0, float x1, float z0, float z1, long seed) {
        Random rnd = new Random(seed);
        float[] d = new float[count * GpuFoliageInstancer.INSTANCE_FLOATS];
        for (int i = 0; i < count; i++) {
            int o = i * GpuFoliageInstancer.INSTANCE_FLOATS;
            d[o] = x0 + rnd.nextFloat() * (x1 - x0);
            d[o + 1] = 0f;
            d[o + 2] = z0 + rnd.nextFloat() * (z1 - z0);
            d[o + 3] = 0.6f + rnd.nextFloat() * 0.8f;
            d[o + 4] = rnd.nextFloat() * 6.2831853f;
            d[o + 5] = rnd.nextFloat();
        }
        return d;
    }

    /** CPU-Referenz des Culling ohne Hi-Z: Sichtweite, LOD-Klasse, Hüllkugel gegen die sechs Ebenen. */
    private static int[] referenceCounts(float[] data, int count, float[] viewProjection, double[] cam, float lod0,
                                         float lod1, float max) {
        float[] planes = GpuFoliageInstancer.frustumPlanes(viewProjection);
        int[] result = new int[3];
        for (int i = 0; i < count; i++) {
            int o = i * GpuFoliageInstancer.INSTANCE_FLOATS;
            float s = data[o + 3];
            double cx = data[o];
            double cy = data[o + 1] + 0.5 * GpuFoliageInstancer.HEIGHT * s;
            double cz = data[o + 2];
            double dist = Math.sqrt((cx - cam[0]) * (cx - cam[0]) + (cy - cam[1]) * (cy - cam[1])
                    + (cz - cam[2]) * (cz - cam[2]));
            if (dist > max) {
                continue;
            }
            int lod = dist < lod0 ? 0 : (dist < lod1 ? 1 : 2);
            boolean inside = true;
            for (int p = 0; p < 6 && inside; p++) {
                double d = planes[4 * p] * cx + planes[4 * p + 1] * cy + planes[4 * p + 2] * cz + planes[4 * p + 3];
                inside = d >= -0.7 * s;
            }
            if (inside) {
                result[lod]++;
            }
        }
        return result;
    }

    private static final class Target implements AutoCloseable {
        final int color = GlPassSupport.texture(GL11.GL_RGBA8, W, H, GL11.GL_RGBA, null);
        final int depth;
        final int fbo;

        Target() {
            depth = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, depth);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_DEPTH_COMPONENT32F, W, H, 0, GL11.GL_DEPTH_COMPONENT,
                    GL11.GL_FLOAT, (ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            fbo = GlPassSupport.framebuffer(color, W, H);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depth, 0);
        }

        void bind() {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL11.glViewport(0, 0, W, H);
        }

        @Override
        public void close() {
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(new int[] {color, depth});
        }
    }

    private static final class Wall implements AutoCloseable {
        final int program = GlPassSupport.program("""
                #version 330 core
                layout(location = 0) in vec3 aPos;
                uniform mat4 uViewProjection;
                void main() {
                    gl_Position = uViewProjection * vec4(aPos, 1.0);
                }
                """, """
                #version 330 core
                out vec4 fragColor;
                void main() {
                    fragColor = vec4(0.5, 0.5, 0.5, 1.0);
                }
                """);
        final int vao = GL30.glGenVertexArrays();
        final int vbo = GL15.glGenBuffers();

        Wall(float x0, float x1, float y1, float z) {
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, new float[] {x0, 0, z, x1, 0, z, x0, y1, z, x1, y1, z},
                    GL15.GL_STATIC_DRAW);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 12, 0L);
        }

        void draw(float[] viewProjection) {
            GL20.glUseProgram(program);
            GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(program, "uViewProjection"), false, viewProjection);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        }

        @Override
        public void close() {
            GL20.glDeleteProgram(program);
            GL30.glDeleteVertexArrays(vao);
            GL15.glDeleteBuffers(vbo);
        }
    }

    private static boolean quiet() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return load >= 0 && load < 0.5 * cores;
    }

    private static void enableDepth() {
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
    }

    // ---------------------------------------------------------------------------------------------------------
    // Tests
    // ---------------------------------------------------------------------------------------------------------

    @Test
    void frustumCullingMatchesCpuReferenceAndHiZRemovesOnlyOccludedTufts() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             Target target = new Target();
             Wall wall = new Wall(150f, 350f, 20f, 60f);
             GpuFoliageInstancer foliage = new GpuFoliageInstancer(COUNT);
             HiZPyramid.GlBuilder hizBuilder = new HiZPyramid.GlBuilder(W, H, HiZPyramid.Convention.STANDARD)) {
            enableDepth();
            double[] eye = {250.0, 4.0, 0.0};
            float[] vp = mul(perspective(Math.toRadians(70), (double) W / H, 0.1, 600.0),
                    lookAt(eye, new double[] {250.0, 4.0, 100.0}, new double[] {0, 1, 0}));
            foliage.setRanges(40f, 120f, 400f, 1.0e-4f);
            // Frustum: gesamtes Feld, GPU-Zähler = CPU-Referenz.
            float[] field = instances(COUNT, 0f, FIELD, 0f, FIELD, 1L);
            foliage.setInstances(field, COUNT);
            target.bind();
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            foliage.beginFrame(vp, eye[0], eye[1], eye[2], 0, 0, 0, 0);
            int[] gpu = foliage.countVisible();
            int[] cpu = referenceCounts(field, COUNT, vp, eye, 40f, 120f, 400f);
            System.out.println("[#3837] Frustum-Culling GPU " + Arrays.toString(gpu) + " vs. CPU "
                    + Arrays.toString(cpu));
            int total = 0;
            for (int l = 0; l < 3; l++) {
                total += gpu[l];
                assertTrue(Math.abs(gpu[l] - cpu[l]) <= Math.max(3, cpu[l] / 2000),
                        "LOD " + l + ": GPU " + gpu[l] + " vs. CPU " + cpu[l]);
            }
            assertTrue(total > 5000 && total < COUNT, "Frustum schneidet einen echten Teil heraus: " + total);
            // Hi-Z: Wand bei z = 60 verdeckt Büschel dahinter, lässt Büschel davor unberührt.
            float[] behind = instances(20_000, 225f, 275f, 100f, 200f, 2L);
            float[] front = instances(20_000, 225f, 275f, 8f, 55f, 3L);
            int[] frontNoHiz;
            int[] frontHiz;
            int[] behindNoHiz;
            int[] behindHiz;
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            wall.draw(vp);
            hizBuilder.build(target.depth);
            target.bind();
            foliage.setInstances(behind, 20_000);
            foliage.beginFrame(vp, eye[0], eye[1], eye[2], 0, 0, 0, 0);
            behindNoHiz = foliage.countVisible();
            foliage.beginFrame(vp, eye[0], eye[1], eye[2], hizBuilder.texture(), W, H, hizBuilder.levels());
            behindHiz = foliage.countVisible();
            foliage.setInstances(front, 20_000);
            foliage.beginFrame(vp, eye[0], eye[1], eye[2], 0, 0, 0, 0);
            frontNoHiz = foliage.countVisible();
            foliage.beginFrame(vp, eye[0], eye[1], eye[2], hizBuilder.texture(), W, H, hizBuilder.levels());
            frontHiz = foliage.countVisible();
            System.out.println("[#3837] Hi-Z: hinter der Wand " + Arrays.toString(behindNoHiz) + " → "
                    + Arrays.toString(behindHiz) + ", vor der Wand " + Arrays.toString(frontNoHiz) + " → "
                    + Arrays.toString(frontHiz));
            assertTrue(Arrays.stream(behindNoHiz).sum() > 5000, "Kontrolle: ohne Hi-Z sind die Büschel sichtbar");
            assertEquals(0, Arrays.stream(behindHiz).sum(), "Verdeckte Büschel müssen entfallen");
            assertEquals(Arrays.stream(frontNoHiz).sum(), Arrays.stream(frontHiz).sum(),
                    "Hi-Z darf sichtbare Büschel nicht entfernen");
            gl.assertNoGlError();
        }
    }

    @Test
    void quarterMillionTuftsCostUnderZeroPointOneMillisecondsCpuDispatchAndRunAbove60Fps() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             Target target = new Target();
             Wall wall = new Wall(120f, 200f, 12f, 150f);
             GpuFoliageInstancer foliage = new GpuFoliageInstancer(COUNT);
             HiZPyramid.GlBuilder hizBuilder = new HiZPyramid.GlBuilder(W, H, HiZPyramid.Convention.STANDARD)) {
            enableDepth();
            float[] field = instances(COUNT, 0f, FIELD, 0f, FIELD, 7L);
            foliage.setInstances(field, COUNT);
            foliage.setRanges(60f, 160f, 700f, 1.0e-4f);
            // Schlechtester Fall: Blick aus 80 m Höhe schräg über das Feld, fast alle Büschel im Bild.
            double[] eye = {250.0, 80.0, -120.0};
            float[] vp = mul(perspective(Math.toRadians(75), (double) W / H, 0.5, 900.0),
                    lookAt(eye, new double[] {250.0, 0.0, 300.0}, new double[] {0, 1, 0}));
            long best = Long.MAX_VALUE;
            long[] dispatch = new long[1500];
            // Aufwärmen
            for (int f = 0; f < 200; f++) {
                frame(target, wall, hizBuilder, foliage, vp, eye);
            }
            GL11.glFinish();
            for (int f = 0; f < dispatch.length; f++) {
                prepare(target, wall, hizBuilder, vp);
                long t0 = System.nanoTime();
                foliage.beginFrame(vp, eye[0], eye[1], eye[2], hizBuilder.texture(), W, H, hizBuilder.levels());
                foliage.draw();
                dispatch[f] = System.nanoTime() - t0;
                if (f % 4 == 3) {
                    GL11.glFinish();
                }
            }
            GL11.glFinish();
            long[] sorted = dispatch.clone();
            Arrays.sort(sorted);
            best = sorted[0];
            foliage.beginFrame(vp, eye[0], eye[1], eye[2], hizBuilder.texture(), W, H, hizBuilder.levels());
            int[] counts = foliage.countVisible();
            // Bildrate und GPU-Zeit
            long t0 = System.nanoTime();
            int frames = 300;
            for (int f = 0; f < frames; f++) {
                frame(target, wall, hizBuilder, foliage, vp, eye);
                GL11.glFinish();
            }
            double seconds = (System.nanoTime() - t0) / 1e9;
            double fps = frames / seconds;
            long gpuNanos = Long.MAX_VALUE;
            for (int f = 0; f < 20; f++) {
                prepare(target, wall, hizBuilder, vp);
                gpuNanos = Math.min(gpuNanos, gl.gpuTimeNanos(() -> {
                    foliage.beginFrame(vp, eye[0], eye[1], eye[2], hizBuilder.texture(), W, H, hizBuilder.levels());
                    foliage.draw();
                }));
            }
            gl.assertNoGlError();
            System.out.printf("[#3837] %d Büschel, sichtbar je LOD %s (Σ %d); CPU-Dispatch (beginFrame+draw): "
                    + "best %.1f µs, "
                    + "Median %.1f µs, p99 %.1f µs; GPU cull+draw %.2f ms; %.1f FPS (1080p, inkl. Hi-Z-Aufbau und "
                    + "Wand, glFinish je Frame); Last-ruhig=%b%n", COUNT, Arrays.toString(counts),
                    Arrays.stream(counts).sum(), best / 1e3, sorted[sorted.length / 2] / 1e3,
                    sorted[(int) (sorted.length * 0.99)] / 1e3, gpuNanos / 1e6, fps, quiet());
            assertTrue(Arrays.stream(counts).sum() > 100_000, "Szene ist mit Büscheln gefüllt");
            assertTrue(fps >= 60.0, "FPS " + fps);
            if (quiet()) {
                assertTrue(best < 100_000L, "CPU-Dispatch best " + best / 1e3 + " µs");
                assertTrue(sorted[sorted.length / 2] < 100_000L,
                        "CPU-Dispatch Median " + sorted[sorted.length / 2] / 1e3);
            }
        }
    }

    private static void prepare(Target target, Wall wall, HiZPyramid.GlBuilder hiz, float[] vp) {
        target.bind();
        enableDepth();
        GL11.glClearColor(0.5f, 0.7f, 0.9f, 1f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        wall.draw(vp);
        hiz.build(target.depth);
        target.bind();
        enableDepth();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    private static void frame(Target target, Wall wall, HiZPyramid.GlBuilder hiz, GpuFoliageInstancer foliage,
                              float[] vp, double[] eye) {
        prepare(target, wall, hiz, vp);
        foliage.beginFrame(vp, eye[0], eye[1], eye[2], hiz.texture(), W, H, hiz.levels());
        foliage.draw();
    }
}
