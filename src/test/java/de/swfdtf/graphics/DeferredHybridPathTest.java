package de.swfdtf.graphics;

import de.swfdtf.graphics.DeferredHybridPath.RenderPath;
import de.swfdtf.graphics.PbrLighting.Light;
import de.swfdtf.graphics.PbrLighting.Surface;
import de.swfdtf.tools.ImageRegressionHarness;
import de.swfdtf.tools.PngImageCodec;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1631} (headless): Der Render-Graph wechselt nahtlos zwischen Forward+ und Deferred-Hybrid; die
 * G-Buffer-Quantisierung (RGB10_A2 + Halbfloat + Oktaeder-Normalen + Tiefenrekonstruktion) verändert die
 * PBR-Beleuchtungsreferenz nicht (SSIM &gt; 0,99).
 */
class DeferredHybridPathTest {

    private static final Set<GpuTextureFormat> DEVICE = EnumSet.of(GpuTextureFormat.RGBA8, GpuTextureFormat.RGB10_A2,
            GpuTextureFormat.RGBA16F, GpuTextureFormat.R32F, GpuTextureFormat.DEPTH32F);
    private static final int W = 160;
    private static final int H = 90;
    private static final double FOV = 60.0;

    private static FrameGraph3D.Compiled plan(RenderPath path, List<String> log, Set<GpuTextureFormat> device) {
        return DeferredHybridPath.plan(path, W, H, name -> ctx -> log.add(name), device);
    }

    @Test
    void graphSwitchesSeamlesslyBetweenForwardPlusAndDeferredHybrid() {
        List<String> log = new ArrayList<>();
        FrameGraph3D.Compiled forward = plan(RenderPath.FORWARD_PLUS, log, DEVICE);
        FrameGraph3D.Compiled deferred = plan(RenderPath.DEFERRED_HYBRID, log, DEVICE);
        assertEquals(List.of("lightCulling", "forwardPlusOpaque", "forwardTransparent", "tonemap"),
                forward.passOrder());
        assertEquals(List.of("lightCulling", "gbuffer", "deferredLighting", "forwardTransparent", "tonemap"),
                deferred.passOrder());
        assertEquals(FrameGraph3D.PassKind.GBUFFER, deferred.passKind("gbuffer"));
        assertEquals(FrameGraph3D.PassKind.FORWARD_PLUS, forward.passKind("forwardPlusOpaque"));
        // G-Buffer: drei Farbziele + Tiefe
        assertEquals(3, deferred.colorAttachments("gbuffer").size());
        assertNotNull(deferred.depthAttachment("gbuffer"));
        assertEquals(List.of(GpuTextureFormat.RGB10_A2, GpuTextureFormat.RGBA16F, GpuTextureFormat.RGBA16F),
                deferred.colorAttachments("gbuffer").stream().map(deferred.plan()::format).toList());
        // Ohne RGB10_A2 weicht der Albedo-Träger auf RGBA8 aus.
        FrameGraph3D.Compiled fallback = plan(RenderPath.DEFERRED_HYBRID, log,
                EnumSet.of(GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16F, GpuTextureFormat.R32F,
                        GpuTextureFormat.DEPTH32F));
        assertEquals(GpuTextureFormat.RGBA8, fallback.plan().format(fallback.colorAttachments("gbuffer").get(0)));
        // Gemeinsamer Rest: identische Pässe ab dem opaken HDR-Bild; der Backbuffer wird von beiden beschrieben.
        List<String> forwardTail = forward.passOrder().subList(forward.passOrder().size() - 2,
                forward.passOrder().size());
        List<String> deferredTail = deferred.passOrder().subList(deferred.passOrder().size() - 2,
                deferred.passOrder().size());
        assertEquals(forwardTail, deferredTail);
        // Wechsel im laufenden Betrieb: jeder Frame führt genau die Pässe seines Pfads aus.
        for (int frame = 0; frame < 6; frame++) {
            log.clear();
            FrameGraph3D.Compiled c = plan(frame % 2 == 0 ? RenderPath.FORWARD_PLUS : RenderPath.DEFERRED_HYBRID,
                    log, DEVICE);
            c.execute();
            assertEquals(c.passOrder(), log, "Frame " + frame);
        }
    }

    @Test
    void octahedralNormalsRoundTripAccurately() {
        Random random = new Random(1631L);
        double maxExact = 0;
        double maxHalf = 0;
        List<float[]> normals = new ArrayList<>(List.of(new float[]{0, 0, 1}, new float[]{0, 0, -1},
                new float[]{1, 0, 0}, new float[]{-1, 0, 0}, new float[]{0, 1, 0}, new float[]{0, -1, 0}));
        for (int i = 0; i < 50000; i++) {
            double x = random.nextGaussian();
            double y = random.nextGaussian();
            double z = random.nextGaussian();
            double len = Math.sqrt(x * x + y * y + z * z);
            normals.add(new float[]{(float) (x / len), (float) (y / len), (float) (z / len)});
        }
        for (float[] n : normals) {
            float[] exact = GBufferPacking.decodeOctahedral(GBufferPacking.encodeOctahedral(n));
            maxExact = Math.max(maxExact, angleDegrees(n, exact));
            Surface s = new Surface(new float[]{0.5f, 0.5f, 0.5f}, n, 0.5f, 0.5f, 1.0f, new float[]{0, 0, 0});
            maxHalf = Math.max(maxHalf, angleDegrees(n, GBufferPacking.unpack(GBufferPacking.pack(s)).normal()));
        }
        System.out.printf("[#1631 CPU] Oktaeder-Normalen: max. Winkelfehler %.5f Grad (float), %.4f Grad (Halbfloat)%n",
                maxExact, maxHalf);
        assertTrue(maxExact < 0.001, "float-Roundtrip " + maxExact);
        assertTrue(maxHalf < 0.12, "Halbfloat-Roundtrip " + maxHalf);
        assertEquals(20, GBufferPacking.bytesPerPixel());
    }

    private static double angleDegrees(float[] a, float[] b) {
        double dot = (double) a[0] * b[0] + (double) a[1] * b[1] + (double) a[2] * b[2];
        double cx = (double) a[1] * b[2] - (double) a[2] * b[1];
        double cy = (double) a[2] * b[0] - (double) a[0] * b[2];
        double cz = (double) a[0] * b[1] - (double) a[1] * b[0];
        return Math.toDegrees(Math.atan2(Math.sqrt(cx * cx + cy * cy + cz * cz), dot));
    }

    // ---- CPU-Referenzszene: Kugel + Boden, per Strahlverfolgung beleuchtet ----

    private static final float[] SPHERE_CENTER = {0.0f, 0.1f, -4.2f};
    private static final float SPHERE_RADIUS = 1.4f;
    private static final float FLOOR_Y = -1.5f;

    private static List<Light> lights() {
        return List.of(new Light(-2.5f, 2.5f, -2.0f, 9.0f, 7.0f, 6.5f, 6.0f),
                new Light(3.0f, 1.5f, -3.0f, 8.0f, 2.0f, 4.0f, 8.0f),
                new Light(0.5f, 3.0f, -6.5f, 10.0f, 8.0f, 5.0f, 3.0f),
                new Light(-1.0f, -0.5f, -2.0f, 6.0f, 3.0f, 6.0f, 3.0f),
                new Light(2.5f, 2.0f, -7.5f, 12.0f, 5.0f, 5.0f, 5.0f));
    }

    private static Surface sphereSurface(float[] n) {
        return new Surface(new float[]{0.55f + 0.35f * n[0], 0.5f + 0.3f * n[1], 0.45f + 0.25f * n[2]}, n,
                0.25f + 0.5f * (0.5f + 0.5f * n[1]), 0.5f + 0.5f * n[0], 0.8f + 0.2f * n[1],
                new float[]{0.6f * Math.max(0.0f, n[1] - 0.8f) / 0.2f, 0.0f, 0.0f});
    }

    private static Surface floorSurface(float x, float z) {
        return new Surface(new float[]{0.4f + 0.02f * x, 0.55f, 0.5f}, new float[]{0, 1, 0},
                Math.min(1.0f, Math.max(0.1f, 0.5f + 0.03f * z)), 0.0f, 1.0f, new float[]{0, 0, 0});
    }

    /** Liefert {@code {Position, Oberfläche}} oder {@code null} (Himmel) für einen Pixelstrahl. */
    private static Object[] trace(float[] dir) {
        float len = (float) Math.sqrt(dir[0] * dir[0] + dir[1] * dir[1] + dir[2] * dir[2]);
        float[] d = {dir[0] / len, dir[1] / len, dir[2] / len};
        double best = Double.MAX_VALUE;
        Object[] hit = null;
        // Kugel
        double ox = -SPHERE_CENTER[0];
        double oy = -SPHERE_CENTER[1];
        double oz = -SPHERE_CENTER[2];
        double b = ox * d[0] + oy * d[1] + oz * d[2];
        double c = ox * ox + oy * oy + oz * oz - SPHERE_RADIUS * SPHERE_RADIUS;
        double disc = b * b - c;
        if (disc > 0) {
            double t = -b - Math.sqrt(disc);
            if (t > 0) {
                float[] p = {(float) (t * d[0]), (float) (t * d[1]), (float) (t * d[2])};
                float nx = (p[0] - SPHERE_CENTER[0]) / SPHERE_RADIUS;
                float ny = (p[1] - SPHERE_CENTER[1]) / SPHERE_RADIUS;
                float nz = (p[2] - SPHERE_CENTER[2]) / SPHERE_RADIUS;
                float[] n = {nx, ny, nz};
                best = t;
                hit = new Object[]{p, sphereSurface(n)};
            }
        }
        // Boden
        if (d[1] < -1.0e-6f) {
            double t = FLOOR_Y / d[1];
            if (t > 0 && t < best) {
                float[] p = {(float) (t * d[0]), FLOOR_Y, (float) (t * d[2])};
                if (p[2] > -14.0f && p[2] < -0.5f && Math.abs(p[0]) < 10.0f) {
                    hit = new Object[]{p, floorSurface(p[0], p[2])};
                }
            }
        }
        return hit;
    }

    private static float[] depthReconstruct(float[] proj, float[] p) {
        // NDC-Tiefe in float32, wie sie im Tiefenpuffer läge, und Rückrechnung wie im Lighting-Shader.
        float clampW = -p[2];
        float ndcZ = (proj[10] * p[2] + proj[14]) / clampW;
        float stored = ndcZ * 0.5f + 0.5f;
        float z = -proj[14] / (stored * 2.0f - 1.0f + proj[10]);
        float ndcX = proj[0] * p[0] / clampW;
        float ndcY = proj[5] * p[1] / clampW;
        return new float[]{ndcX * (-z) / proj[0], ndcY * (-z) / proj[5], z};
    }

    private static byte[] tonemap(float[] rgb) {
        byte[] out = new byte[4];
        for (int c = 0; c < 3; c++) {
            float v = Math.max(0.0f, rgb[c]);
            v = v / (1.0f + v);
            out[c] = (byte) Math.round(Math.pow(v, 1.0 / 2.2) * 255.0);
        }
        out[3] = (byte) 255;
        return out;
    }

    @Test
    void gBufferQuantizationKeepsThePbrReferenceAboveSsim099() {
        float[] proj = ReversedZDepth.conventionalProjection(FOV, (double) W / H, 0.5, 100.0);
        double tanHalf = Math.tan(Math.toRadians(FOV) / 2.0);
        List<Light> lights = lights();
        byte[] forward = new byte[W * H * 4];
        byte[] deferred = new byte[W * H * 4];
        double maxRelative = 0;
        int covered = 0;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                float ndcX = (x + 0.5f) / W * 2.0f - 1.0f;
                float ndcY = (y + 0.5f) / H * 2.0f - 1.0f;
                float[] dir = {(float) (ndcX * tanHalf * W / H), (float) (ndcY * tanHalf), -1.0f};
                Object[] hit = trace(dir);
                float[] f = {0, 0, 0};
                float[] g = {0, 0, 0};
                if (hit != null) {
                    covered++;
                    float[] p = (float[]) hit[0];
                    Surface s = (Surface) hit[1];
                    f = PbrLighting.shade(s, p, lights);
                    Surface restored = GBufferPacking.unpack(GBufferPacking.pack(s));
                    g = PbrLighting.shade(restored, depthReconstruct(proj, p), lights);
                    for (int c = 0; c < 3; c++) {
                        maxRelative = Math.max(maxRelative, Math.abs(g[c] - f[c]) / Math.max(0.05, f[c]));
                    }
                }
                System.arraycopy(tonemap(f), 0, forward, (y * W + x) * 4, 4);
                System.arraycopy(tonemap(g), 0, deferred, (y * W + x) * 4, 4);
            }
        }
        double ssim = ImageRegressionHarness.ssim(new PngImageCodec.Image(W, H, forward),
                new PngImageCodec.Image(W, H, deferred));
        System.out.printf("[#1631 CPU] Forward+ vs. Deferred-Hybrid (G-Buffer-quantisiert): SSIM %.6f, max. relative "
                + "Radianzabweichung %.4f, %d von %d Pixeln belegt%n", ssim, maxRelative, covered, W * H);
        assertTrue(covered > W * H / 2, "Szene füllt das Bild");
        assertTrue(ssim > 0.99, "SSIM " + ssim);
    }
}
