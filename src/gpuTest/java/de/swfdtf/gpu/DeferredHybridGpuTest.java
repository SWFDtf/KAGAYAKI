package de.swfdtf.gpu;

import de.swfdtf.graphics.ClusteredForwardPlus;
import de.swfdtf.graphics.DeferredHybridPath;
import de.swfdtf.graphics.DeferredHybridPath.RenderPath;
import de.swfdtf.graphics.DeferredHybridRenderer;
import de.swfdtf.graphics.FrameGraph3D;
import de.swfdtf.graphics.GpuTextureFormat;
import de.swfdtf.graphics.PbrLighting;
import de.swfdtf.graphics.PbrLighting.Light;
import de.swfdtf.graphics.PbrLighting.Surface;
import de.swfdtf.graphics.ReversedZDepth;
import de.swfdtf.tools.ImageRegressionHarness;
import de.swfdtf.tools.PngImageCodec;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1631} auf echter GPU: Der Render-Graph rendert dieselbe PBR-Szene (Kugel + Boden + transparente Kugel,
 * fünf Punktlichter) wahlweise mit Clustered Forward+ oder mit dem Deferred-Hybrid-Pfad (echte G-Buffer-Ziele
 * {@code RGB10_A2}/{@code RGBA16F}/{@code RGBA16F}, Tiefenrekonstruktion, Forward-Pass für die Transparenz). Beide
 * Bilder weichen untereinander und von der CPU-PBR-Referenz (Strahlverfolgung) mit SSIM &gt; 0,99 nicht ab; der Pfad
 * wechselt zwischen den Frames ohne Änderung des Ergebnisses.
 */
class DeferredHybridGpuTest {

    private static final int W = 320;
    private static final int H = 180;
    private static final double FOV = 60.0;
    private static final Set<GpuTextureFormat> DEVICE = EnumSet.of(GpuTextureFormat.RGBA8, GpuTextureFormat.RGB10_A2,
            GpuTextureFormat.RGBA16F, GpuTextureFormat.R32F, GpuTextureFormat.DEPTH32F);

    private static final float[] SPHERE_CENTER = {0.0f, 0.1f, -4.2f};
    private static final float SPHERE_RADIUS = 1.4f;
    private static final float[] GLASS_CENTER = {1.6f, -0.3f, -2.8f};
    private static final float GLASS_RADIUS = 0.7f;
    private static final float GLASS_ALPHA = 0.35f;
    private static final float FLOOR_Y = -1.5f;

    private static final List<Light> SCENE_LIGHTS = List.of(
            new Light(-2.5f, 2.5f, -2.0f, 9.0f, 7.0f, 6.5f, 6.0f),
            new Light(3.0f, 1.5f, -3.0f, 8.0f, 2.0f, 4.0f, 8.0f),
            new Light(0.5f, 3.0f, -6.5f, 10.0f, 8.0f, 5.0f, 3.0f),
            new Light(-1.0f, -0.5f, -2.0f, 6.0f, 3.0f, 6.0f, 3.0f),
            new Light(2.5f, 2.0f, -7.5f, 12.0f, 5.0f, 5.0f, 5.0f));

    // ---- Materialfunktionen (für Mesh-Attribute und CPU-Referenz identisch) ----

    private static Surface sphereSurface(float[] n) {
        return new Surface(new float[]{0.55f + 0.35f * n[0], 0.5f + 0.3f * n[1], 0.45f + 0.25f * n[2]}, n,
                0.25f + 0.5f * (0.5f + 0.5f * n[1]), 0.5f + 0.5f * n[0], 0.8f + 0.2f * n[1],
                new float[]{0.6f * Math.max(0.0f, n[1] - 0.8f) / 0.2f, 0.0f, 0.0f});
    }

    private static Surface floorSurface(float x, float z) {
        return new Surface(new float[]{0.4f + 0.02f * x, 0.55f, 0.5f}, new float[]{0, 1, 0},
                Math.min(1.0f, Math.max(0.1f, 0.5f + 0.03f * z)), 0.0f, 1.0f, new float[]{0, 0, 0});
    }

    private static Surface glassSurface(float[] n) {
        return new Surface(new float[]{0.2f, 0.5f, 0.9f}, n, 0.3f, 0.0f, 1.0f, new float[]{0, 0, 0});
    }

    // ---- Meshes ----

    private static void vertex(List<Float> out, float[] p, Surface s) {
        for (float v : p) {
            out.add(v);
        }
        for (float v : s.normal()) {
            out.add(v);
        }
        for (float v : s.albedo()) {
            out.add(v);
        }
        out.add(s.roughness());
        out.add(s.metallic());
        out.add(s.ao());
        for (float v : s.emissive()) {
            out.add(v);
        }
    }

    private record Mesh(float[] vertices, int[] indices) {
    }

    private static Mesh sphere(float[] center, float radius, int stacks, int slices, boolean glass) {
        List<Float> v = new ArrayList<>();
        for (int i = 0; i <= stacks; i++) {
            double phi = Math.PI * i / stacks;
            for (int j = 0; j <= slices; j++) {
                double theta = 2.0 * Math.PI * j / slices;
                float nx = (float) (Math.sin(phi) * Math.cos(theta));
                float ny = (float) Math.cos(phi);
                float nz = (float) (Math.sin(phi) * Math.sin(theta));
                float[] n = {nx, ny, nz};
                float[] p = {center[0] + radius * n[0], center[1] + radius * n[1], center[2] + radius * n[2]};
                vertex(v, p, glass ? glassSurface(n) : sphereSurface(n));
            }
        }
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                int a = i * (slices + 1) + j;
                int b = a + slices + 1;
                idx.addAll(List.of(a, a + 1, b, a + 1, b + 1, b));
            }
        }
        return new Mesh(toFloats(v), idx.stream().mapToInt(Integer::intValue).toArray());
    }

    private static Mesh floor(int n) {
        List<Float> v = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            for (int j = 0; j <= n; j++) {
                float x = -10.0f + 20.0f * j / n;
                float z = -0.5f - 13.5f * i / n;
                vertex(v, new float[]{x, FLOOR_Y, z}, floorSurface(x, z));
            }
        }
        List<Integer> idx = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int a = i * (n + 1) + j;
                int b = a + n + 1;
                idx.addAll(List.of(a, a + 1, b, a + 1, b + 1, b));
            }
        }
        return new Mesh(toFloats(v), idx.stream().mapToInt(Integer::intValue).toArray());
    }

    private static float[] toFloats(List<Float> list) {
        float[] out = new float[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.get(i);
        }
        return out;
    }

    private static Mesh merge(Mesh a, Mesh b) {
        float[] v = Arrays.copyOf(a.vertices(), a.vertices().length + b.vertices().length);
        System.arraycopy(b.vertices(), 0, v, a.vertices().length, b.vertices().length);
        int offset = a.vertices().length / DeferredHybridRenderer.FLOATS_PER_VERTEX;
        int[] idx = Arrays.copyOf(a.indices(), a.indices().length + b.indices().length);
        for (int i = 0; i < b.indices().length; i++) {
            idx[a.indices().length + i] = b.indices()[i] + offset;
        }
        return new Mesh(v, idx);
    }

    // ---- CPU-Referenz per Strahlverfolgung ----

    private static double sphereHit(float[] d, float[] c, float r) {
        double b = -(c[0] * d[0] + c[1] * d[1] + c[2] * d[2]);
        double cc = c[0] * c[0] + c[1] * c[1] + c[2] * c[2] - r * r;
        double disc = b * b - cc;
        return disc > 0 ? -b - Math.sqrt(disc) : -1.0;
    }

    private static float[] unitNormal(float[] p, float[] center, float radius) {
        float nx = (p[0] - center[0]) / radius;
        float ny = (p[1] - center[1]) / radius;
        float nz = (p[2] - center[2]) / radius;
        return new float[]{nx, ny, nz};
    }

    private static byte[] cpuReference(List<Light> lights) {
        double tanHalf = Math.tan(Math.toRadians(FOV) / 2.0);
        byte[] out = new byte[W * H * 4];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                float ndcX = (x + 0.5f) / W * 2.0f - 1.0f;
                float ndcY = (y + 0.5f) / H * 2.0f - 1.0f;
                float[] dir = {(float) (ndcX * tanHalf * W / H), (float) (ndcY * tanHalf), -1.0f};
                float len = (float) Math.sqrt(dir[0] * dir[0] + dir[1] * dir[1] + 1.0f);
                float[] d = {dir[0] / len, dir[1] / len, dir[2] / len};
                float[] color = {0, 0, 0};
                double opaqueT = Double.MAX_VALUE;
                double ts = sphereHit(d, SPHERE_CENTER, SPHERE_RADIUS);
                if (ts > 0) {
                    float[] p = {(float) (ts * d[0]), (float) (ts * d[1]), (float) (ts * d[2])};
                    float[] n = unitNormal(p, SPHERE_CENTER, SPHERE_RADIUS);
                    color = PbrLighting.shade(sphereSurface(n), p, lights);
                    opaqueT = ts;
                }
                if (d[1] < -1.0e-6f) {
                    double tf = FLOOR_Y / d[1];
                    float px = (float) (tf * d[0]);
                    float pz = (float) (tf * d[2]);
                    if (tf > 0 && tf < opaqueT && pz > -14.0f && pz < -0.5f && Math.abs(px) < 10.0f) {
                        color = PbrLighting.shade(floorSurface(px, pz), new float[]{px, FLOOR_Y, pz}, lights);
                        opaqueT = tf;
                    }
                }
                double tg = sphereHit(d, GLASS_CENTER, GLASS_RADIUS);
                if (tg > 0 && tg < opaqueT) {
                    float[] p = {(float) (tg * d[0]), (float) (tg * d[1]), (float) (tg * d[2])};
                    float[] n = unitNormal(p, GLASS_CENTER, GLASS_RADIUS);
                    float[] glass = PbrLighting.shade(glassSurface(n), p, lights);
                    for (int c = 0; c < 3; c++) {
                        color[c] = glass[c] * GLASS_ALPHA + color[c] * (1.0f - GLASS_ALPHA);
                    }
                }
                for (int c = 0; c < 3; c++) {
                    float v = Math.max(0.0f, color[c]);
                    v = v / (1.0f + v);
                    out[(y * W + x) * 4 + c] = (byte) Math.round(Math.pow(v, 1.0 / 2.2) * 255.0);
                }
                out[(y * W + x) * 4 + 3] = (byte) 255;
            }
        }
        return out;
    }

    // ---- GL-Hilfen ----

    private static byte[] read(int fbo) {
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
        ByteBuffer buf = MemoryUtil.memAlloc(W * H * 4);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
        byte[] out = new byte[W * H * 4];
        buf.get(out);
        MemoryUtil.memFree(buf);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
        return out;
    }

    private static double ssim(byte[] a, byte[] b) {
        return ImageRegressionHarness.ssim(new PngImageCodec.Image(W, H, a), new PngImageCodec.Image(W, H, b));
    }

    private static Mesh opaqueMesh() {
        return merge(sphere(SPHERE_CENTER, SPHERE_RADIUS, 96, 192, false), floor(32));
    }

    @Test
    void graphSwitchesBetweenForwardPlusAndDeferredHybridWithoutDeviatingFromThePbrReference() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             DeferredHybridRenderer renderer = new DeferredHybridRenderer(W, H)) {
            Mesh opaque = opaqueMesh();
            Mesh glass = sphere(GLASS_CENTER, GLASS_RADIUS, 48, 96, true);
            renderer.setOpaqueMesh(opaque.vertices(), opaque.indices());
            renderer.setTransparentMesh(glass.vertices(), glass.indices(), GLASS_ALPHA);
            ClusteredForwardPlus grid = new ClusteredForwardPlus(FOV, (double) W / H, 0.5, 100.0);
            for (Light l : SCENE_LIGHTS) {
                grid.addPointLight(l.x(), l.y(), l.z(), l.radius(), l.r(), l.g(), l.b());
            }
            renderer.setLights(grid);
            float[] proj = ReversedZDepth.conventionalProjection(FOV, (double) W / H, 0.5, 100.0);

            int outTex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, outTex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                    (ByteBuffer) null);
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, outTex, 0);

            RenderPath fwd = RenderPath.FORWARD_PLUS;
            RenderPath def = RenderPath.DEFERRED_HYBRID;
            RenderPath[] sequence = {fwd, def, fwd, def, def, fwd};
            Map<RenderPath, List<byte[]>> images = new EnumMap<>(RenderPath.class);
            Map<RenderPath, Long> best = new EnumMap<>(RenderPath.class);
            for (RenderPath path : sequence) {
                FrameGraph3D.Compiled plan = DeferredHybridPath.plan(path, W, H, renderer.executors(proj, fbo),
                        DEVICE);
                long nanos = gl.gpuTimeNanos(plan::execute);
                gl.assertNoGlError();
                images.computeIfAbsent(path, k -> new ArrayList<>()).add(read(fbo));
                best.merge(path, nanos, Math::min);
            }
            byte[] reference = cpuReference(SCENE_LIGHTS);
            byte[] forward = images.get(RenderPath.FORWARD_PLUS).get(0);
            byte[] deferred = images.get(RenderPath.DEFERRED_HYBRID).get(0);
            double between = ssim(forward, deferred);
            double forwardVsRef = ssim(forward, reference);
            double deferredVsRef = ssim(deferred, reference);
            System.out.printf("[#1631 GPU] %s: SSIM Forward+ vs. Deferred-Hybrid %.6f; Forward+ vs. CPU-PBR-Referenz "
                            + "%.6f; Deferred-Hybrid vs. CPU-PBR-Referenz %.6f; Szene %d Dreiecke; "
                            + "GPU best-of-3 Forward+ %.3f ms, Deferred-Hybrid %.3f ms%n", gl.renderer(), between,
                    forwardVsRef, deferredVsRef, (opaque.indices().length + glass.indices().length) / 3,
                    best.get(RenderPath.FORWARD_PLUS) / 1e6, best.get(RenderPath.DEFERRED_HYBRID) / 1e6);
            assertTrue(between > 0.99, "Forward+ vs. Deferred-Hybrid SSIM " + between);
            assertTrue(forwardVsRef > 0.99, "Forward+ vs. PBR-Referenz SSIM " + forwardVsRef);
            assertTrue(deferredVsRef > 0.99, "Deferred-Hybrid vs. PBR-Referenz SSIM " + deferredVsRef);
            // Pfadwechsel ändert das Ergebnis nicht: gleiche Pfade liefern in jedem Frame identische Bilder.
            for (List<byte[]> list : images.values()) {
                for (byte[] img : list) {
                    assertArrayEquals(list.get(0), img, "gleicher Pfad -> gleiches Bild nach Zwischenwechseln");
                }
            }
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(outTex);
        }
    }

    @Test
    void lightHeavyInteriorStaysEquivalentAndReportsTimings() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             DeferredHybridRenderer renderer = new DeferredHybridRenderer(W, H)) {
            Mesh opaque = opaqueMesh();
            renderer.setOpaqueMesh(opaque.vertices(), opaque.indices());
            Mesh glass = sphere(GLASS_CENTER, GLASS_RADIUS, 32, 64, true);
            renderer.setTransparentMesh(glass.vertices(), glass.indices(), GLASS_ALPHA);
            ClusteredForwardPlus grid = new ClusteredForwardPlus(FOV, (double) W / H, 0.5, 100.0);
            Random random = new Random(1631L);
            List<Light> lights = new ArrayList<>();
            for (int i = 0; i < 400; i++) {
                Light l = new Light(-9.0f + random.nextFloat() * 18.0f, -1.0f + random.nextFloat() * 4.0f,
                        -1.5f - random.nextFloat() * 11.0f, 2.0f + random.nextFloat() * 1.5f,
                        0.4f + random.nextFloat() * 1.2f, 0.4f + random.nextFloat() * 1.2f,
                        0.4f + random.nextFloat() * 1.2f);
                lights.add(l);
                grid.addPointLight(l.x(), l.y(), l.z(), l.radius(), l.r(), l.g(), l.b());
            }
            renderer.setLights(grid);
            float[] proj = ReversedZDepth.conventionalProjection(FOV, (double) W / H, 0.5, 100.0);
            int outTex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, outTex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                    (ByteBuffer) null);
            int fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, outTex, 0);
            Map<RenderPath, byte[]> images = new EnumMap<>(RenderPath.class);
            for (RenderPath path : RenderPath.values()) {
                long best = Long.MAX_VALUE;
                for (int run = 0; run < 5; run++) {
                    FrameGraph3D.Compiled plan = DeferredHybridPath.plan(path, W, H, renderer.executors(proj, fbo),
                            DEVICE);
                    best = Math.min(best, gl.gpuTimeNanos(plan::execute));
                }
                gl.assertNoGlError();
                images.put(path, read(fbo));
                System.out.printf("[#1631 GPU] 400 Lichter, %s: GPU best-of-5 %.3f ms%n", path, best / 1e6);
            }
            double between = ssim(images.get(RenderPath.FORWARD_PLUS), images.get(RenderPath.DEFERRED_HYBRID));
            System.out.printf("[#1631 GPU] 400 Lichter: SSIM Forward+ vs. Deferred-Hybrid %.6f%n", between);
            assertTrue(between > 0.99, "SSIM " + between);
            assertEquals(0, GL11.glGetError());
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(outTex);
        }
    }
}
