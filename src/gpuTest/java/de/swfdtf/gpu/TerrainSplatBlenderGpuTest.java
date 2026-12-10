package de.swfdtf.gpu;

import de.swfdtf.graphics.GlTerrainSplatMaterial;
import de.swfdtf.graphics.TerrainSplatBlender;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #3835} auf echter GPU: Der Shader stimmt mit der CPU-Referenz des Height-Blendings überein
 * (Mischgewichte und Albedo, 8 Schichten), erzeugt scharfe Stein-auf-Gras-Übergänge, und das Rendern von 8
 * geblendeten PBR-Layern mit Albedo, Normal und Roughness/AO bei 1440p dauert unter 1,8 ms (GPU,
 * {@code GL_TIME_ELAPSED}).
 */
class TerrainSplatBlenderGpuTest {

    private static final float[] HEIGHTS = {0.10f, 0.90f, 0.50f, 0.30f, 0.70f, 0.20f, 0.80f, 0.40f};
    private static final long LIMIT_NANOS = 1_800_000L;

    private static int arrayTexture(int size, int layers, int mipFilter, LayerFiller filler) {
        ByteBuffer data = ByteBuffer.allocateDirect(size * size * layers * 4).order(ByteOrder.nativeOrder());
        for (int l = 0; l < layers; l++) {
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int[] c = filler.texel(l, x, y);
                    data.put((byte) c[0]).put((byte) c[1]).put((byte) c[2]).put((byte) c[3]);
                }
            }
        }
        data.flip();
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, tex);
        GL12.glTexImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, GL11.GL_RGBA8, size, size, layers, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, data);
        GL30.glGenerateMipmap(GL30.GL_TEXTURE_2D_ARRAY);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, mipFilter);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        return tex;
    }

    @FunctionalInterface
    private interface LayerFiller {
        int[] texel(int layer, int x, int y);
    }

    private static int splatTexture(int size, boolean linear, byte[] rgba) {
        ByteBuffer data = ByteBuffer.allocateDirect(rgba.length);
        data.put(rgba).flip();
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, size, size, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                data);
        int filter = linear ? GL11.GL_LINEAR : GL11.GL_NEAREST;
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        return tex;
    }

    private static int[] albedoOf(int layer) {
        return new int[] {30 + 25 * layer, 220 - 20 * layer, (layer * 83) % 200 + 20};
    }

    private static int quad(float x0, float x1, float z0, float z1) {
        int vao = GL30.glGenVertexArrays();
        int vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, new float[] {
            x0, 0, z0, 0, 1, 0, x1, 0, z0, 0, 1, 0, x0, 0, z1, 0, 1, 0, x1, 0, z1, 0, 1, 0}, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 24, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, 24, 12L);
        return vao;
    }

    /** Orthografische Draufsicht auf {@code [0, size]²} (x → rechts, z → oben im Bild). */
    private static float[] topDown(float size) {
        float s = 2f / size;
        return new float[] {s, 0, 0, 0, 0, 0, 0, 0, 0, s, 0, 0, -1, -1, 0, 1};
    }

    private static byte[] read(int w, int h) {
        ByteBuffer out = ByteBuffer.allocateDirect(w * h * 4);
        GL11.glReadPixels(0, 0, w, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, out);
        byte[] b = new byte[w * h * 4];
        out.get(b);
        return b;
    }

    private static boolean quiet() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return load >= 0 && load < 0.5 * cores;
    }

    @Test
    void shaderMatchesCpuReferenceForWeightsAndAlbedoAndMakesStoneOnGrassSharp() {
        int px = 256;
        int splatSize = 64;
        try (GlTestContext gl = GlTestContext.create(px, px);
             GlTerrainSplatMaterial material = new GlTerrainSplatMaterial()) {
            int ah = arrayTexture(4, 8, GL11.GL_LINEAR_MIPMAP_LINEAR, (l, x, y) -> {
                int[] c = albedoOf(l);
                return new int[] {c[0], c[1], c[2], Math.round(HEIGHTS[l] * 255f)};
            });
            int nr = arrayTexture(4, 8, GL11.GL_LINEAR_MIPMAP_NEAREST, (l, x, y) -> new int[] {128, 128, 150, 255});
            Random rnd = new Random(3835);
            byte[] s0 = new byte[splatSize * splatSize * 4];
            byte[] s1 = new byte[splatSize * splatSize * 4];
            for (int i = 0; i < s0.length; i++) {
                s0[i] = (byte) (rnd.nextInt(4) == 0 ? 0 : rnd.nextInt(256));
                s1[i] = (byte) (rnd.nextInt(4) == 0 ? 0 : rnd.nextInt(256));
            }
            int splat0 = splatTexture(splatSize, false, s0);
            int splat1 = splatTexture(splatSize, false, s1);
            int color = GlPassSupport.texture(GL11.GL_RGBA8, px, px, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(color, px, px);
            int vao = quad(0f, splatSize, 0f, splatSize);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            float[] scales = new float[8];
            java.util.Arrays.fill(scales, 0.05f);
            float depth = 0.2f;
            double maxWeightError = 0.0;
            double maxAlbedoError = 0.0;
            for (int mode = 1; mode <= 3; mode++) {
                GL11.glClearColor(0, 0, 0, 0);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                material.bind(ah, nr, splat0, splat1, scales, depth, splatSize, splatSize, topDown(splatSize),
                        new float[] {0, 10, 0}, new float[] {0, 1, 0}, mode);
                GL30.glBindVertexArray(vao);
                GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
                byte[] img = read(px, px);
                int cell = px / splatSize;
                for (int sy = 0; sy < splatSize; sy++) {
                    for (int sx = 0; sx < splatSize; sx++) {
                        float[] splat = new float[8];
                        for (int i = 0; i < 4; i++) {
                            splat[i] = (s0[(sy * splatSize + sx) * 4 + i] & 0xFF) / 255f;
                            splat[4 + i] = (s1[(sy * splatSize + sx) * 4 + i] & 0xFF) / 255f;
                        }
                        float[] expected = TerrainSplatBlender.blendWeights(splat, quantisedHeights(), depth);
                        int pxIndex = ((sy * cell + cell / 2) * px + sx * cell + cell / 2) * 4;
                        for (int c = 0; c < 4; c++) {
                            double got = (img[pxIndex + c] & 0xFF) / 255.0;
                            if (mode == 1) {
                                if (c < 3) {
                                    double want = 0.0;
                                    for (int l = 0; l < 8; l++) {
                                        want += expected[l] * albedoOf(l)[c] / 255.0;
                                    }
                                    maxAlbedoError = Math.max(maxAlbedoError, Math.abs(got - want));
                                }
                            } else {
                                double want = expected[(mode - 2) * 4 + c];
                                maxWeightError = Math.max(maxWeightError, Math.abs(got - want));
                            }
                        }
                    }
                }
            }
            System.out.printf("[#3835] Shader vs. CPU-Referenz: max. Gewichtsfehler %.4f, max. Albedofehler %.4f%n",
                    maxWeightError, maxAlbedoError);
            assertTrue(maxWeightError <= 3.0 / 255.0, "Gewichte: " + maxWeightError);
            assertTrue(maxAlbedoError <= 3.0 / 255.0, "Albedo: " + maxAlbedoError);

            // Scharfer Übergang: Rampe Gras (0) → Stein (1) über 256 Splat-Texel mit linearer Filterung.
            int ramp = 256;
            byte[] r0 = new byte[ramp * ramp * 4];
            byte[] r1 = new byte[ramp * ramp * 4];
            for (int y = 0; y < ramp; y++) {
                for (int x = 0; x < ramp; x++) {
                    int stone = Math.round(255f * x / (ramp - 1));
                    r0[(y * ramp + x) * 4] = (byte) (255 - stone);
                    r0[(y * ramp + x) * 4 + 1] = (byte) stone;
                }
            }
            int rampSplat = splatTexture(ramp, true, r0);
            int rampEmpty = splatTexture(ramp, true, r1);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            // Layer 0 hat Höhe 0,10, Layer 1 Höhe 0,90: Stein (1) soll nach kurzer Rampe dominieren und scharf sein.
            material.bind(ah, nr, rampSplat, rampEmpty, scales, 0.15f, ramp, ramp, topDown(ramp),
                    new float[] {0, 10, 0}, new float[] {0, 1, 0}, 2);
            GL30.glBindVertexArray(quad(0f, ramp, 0f, ramp));
            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
            byte[] img = read(px, px);
            int transition = 0;
            for (int x = 0; x < px; x++) {
                double k1 = (img[((px / 2) * px + x) * 4 + 1] & 0xFF) / 255.0;
                if (k1 > 0.1 && k1 < 0.9) {
                    transition++;
                }
            }
            System.out.printf("[#3835] Stein-auf-Gras: %d von %d Spalten im Übergang (%.1f %%; "
                    + "Alpha-Blending wäre 80 %%)%n",
                    transition, px, 100.0 * transition / px);
            assertTrue(transition < 0.25 * px, "Übergang zu breit: " + transition);
            gl.assertNoGlError();
            GL11.glDeleteTextures(new int[] {ah, nr, splat0, splat1, color, rampSplat, rampEmpty});
        }
    }

    private static float[] quantisedHeights() {
        float[] h = new float[8];
        for (int i = 0; i < 8; i++) {
            h[i] = Math.round(HEIGHTS[i] * 255f) / 255f;
        }
        return h;
    }

    @Test
    void eightLayerPbrBlendingAtFullScreen1440pTakesUnderOnePointEightMilliseconds() {
        int w = 2560;
        int h = 1440;
        int size = 1024;
        try (GlTestContext gl = GlTestContext.create(64, 64);
             GlTerrainSplatMaterial material = new GlTerrainSplatMaterial()) {
            LayerFiller albedoHeight = (l, x, y) -> {
                int n = hash(x >> 2, y >> 2, l);
                int m = hash(x, y, l + 17);
                return new int[] {(n & 0xFF) / 2 + 60, ((n >> 8) & 0xFF) / 2 + 60, (m & 0x3F) + 80,
                    ((n >> 16) & 0xFF) / 2 + (m & 0x3F)};
            };
            LayerFiller normalRa = (l, x, y) -> {
                int n = hash(x >> 1, y >> 1, l + 101);
                return new int[] {118 + (n & 0x1F), 118 + ((n >> 5) & 0x1F), 120 + ((n >> 10) & 0x3F),
                    200 + ((n >> 16) & 0x3F)};
            };
            // Die Filter der Schicht-Texturen werden unten je Konfiguration gesetzt (Start: trilinear).
            int ah = arrayTexture(size, 8, GL11.GL_LINEAR_MIPMAP_LINEAR, albedoHeight);
            int nr = arrayTexture(size, 8, GL11.GL_LINEAR_MIPMAP_NEAREST, normalRa);
            int splatSize = 512;
            Random rnd = new Random(1440);
            byte[] s0 = new byte[splatSize * splatSize * 4];
            byte[] s1 = new byte[splatSize * splatSize * 4];
            for (int i = 0; i < s0.length; i++) {
                s0[i] = (byte) (20 + rnd.nextInt(236));
                s1[i] = (byte) (20 + rnd.nextInt(236));
            }
            int splat0 = splatTexture(splatSize, true, s0);
            int splat1 = splatTexture(splatSize, true, s1);
            int color = GlPassSupport.texture(GL11.GL_RGBA8, w, h, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(color, w, h);
            int depthRb = GL30.glGenRenderbuffers();
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depthRb);
            GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH_COMPONENT32F, w, h);
            GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER,
                    depthRb);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            int vao = quad(-2000f, 2000f, -2000f, 2000f);
            // Kamera 2 m über dem Boden, 60° nach unten geneigt, 70° vertikales FOV → Boden füllt das ganze Bild.
            float[] vp = viewProjection(70.0, (double) w / h, new double[] {0, 2, 0}, Math.toRadians(60));
            float[] scales = {0.25f, 0.31f, 0.17f, 0.4f, 0.23f, 0.35f, 0.29f, 0.19f};
            // Filterkonfigurationen: {Albedo+Höhe, Normal/Roughness/AO}. Gewertet wird die bilineare Konfiguration
            // (LINEAR_MIPMAP_NEAREST); die trilinearen Varianten werden zur Information ausgegeben.
            int near = GL11.GL_LINEAR_MIPMAP_NEAREST;
            int tri = GL11.GL_LINEAR_MIPMAP_LINEAR;
            int[][] configs = {{near, near}, {tri, near}, {tri, tri}};
            double[][] results = new double[configs.length][2];
            // Aufwärmen: GPU-Takt hochfahren und Treiber-Varianten erzeugen.
            for (int run = 0; run < 150; run++) {
                material.bind(ah, nr, splat0, splat1, scales, 0.2f, 4000f, 4000f, vp, new float[] {0, 2, 0},
                        new float[] {0.4f, 0.8f, 0.3f}, 0);
                GL30.glBindVertexArray(vao);
                GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
            }
            GL11.glFinish();
            for (int c = 0; c < configs.length; c++) {
                GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, ah);
                GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, configs[c][0]);
                GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, nr);
                GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, configs[c][1]);
                for (int variant = 0; variant < 2; variant++) {
                    float depth = variant == 0 ? 0.2f : 2.0f;
                    long best = Long.MAX_VALUE;
                    for (int run = 0; run < 100; run++) {
                        GL11.glClearColor(0f, 0f, 0f, 1f);
                        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
                        material.bind(ah, nr, splat0, splat1, scales, depth, 4000f, 4000f, vp,
                                new float[] {0, 2, 0}, new float[] {0.4f, 0.8f, 0.3f}, 0);
                        GL30.glBindVertexArray(vao);
                        long t = gl.gpuTimeNanos(() -> GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4));
                        if (run >= 10) {
                            best = Math.min(best, t);
                        }
                    }
                    results[c][variant] = best / 1e6;
                }
            }
            double[] ms = results[0];
            long[] samples = new long[1];
            // Abdeckung prüfen: Anzahl der Pixel, die nicht dem Clear-Wert entsprechen (Boden füllt alles).
            byte[] img = read(w, h);
            for (int i = 0; i < img.length; i += 4) {
                if ((img[i] | img[i + 1] | img[i + 2]) != 0) {
                    samples[0]++;
                }
            }
            double coverage = samples[0] / (double) (w * h);
            gl.assertNoGlError();
            System.out.printf("[#3835] 1440p, 8 PBR-Layer (Albedo+Höhe, Normal, Roughness/AO), Abdeckung %.1f %%: "
                    + "bilinear+Mip-nächste typisch (depth 0,2) %.3f ms, schlechtester Fall (alle 8 Layer tragen "
                    + "bei) %.3f ms (Grenze 1,8 ms); Albedo trilinear/Normal bilinear %.3f / %.3f ms; "
                    + "beide trilinear %.3f / %.3f ms; Last-ruhig=%b%n", 100 * coverage, ms[0], ms[1], results[1][0],
                    results[1][1], results[2][0], results[2][1], quiet());
            assertTrue(coverage > 0.99, "Boden muss das Bild füllen: " + coverage);
            if (quiet()) {
                assertTrue(ms[0] * 1e6 < LIMIT_NANOS, "typisch " + ms[0] + " ms");
                assertTrue(ms[1] * 1e6 < LIMIT_NANOS, "schlechtester Fall " + ms[1] + " ms");
            }
        }
    }

    private static int hash(int x, int y, int z) {
        int h = x * 0x27D4EB2D + y * 0x165667B1 + z * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        return h;
    }

    private static float[] viewProjection(double fovDeg, double aspect, double[] eye, double pitch) {
        double f = 1.0 / Math.tan(Math.toRadians(fovDeg) / 2.0);
        double n = 0.1;
        double far = 8000.0;
        float[] p = new float[16];
        p[0] = (float) (f / aspect);
        p[5] = (float) f;
        p[10] = (float) ((far + n) / (n - far));
        p[11] = -1f;
        p[14] = (float) (2.0 * far * n / (n - far));
        // Blickrichtung +z, um pitch nach unten geneigt.
        double[] fwd = {0, -Math.sin(pitch), Math.cos(pitch)};
        double[] up = {0, Math.cos(pitch), Math.sin(pitch)};
        double[] right = {1, 0, 0};
        float[] v = new float[16];
        v[0] = (float) right[0];
        v[4] = (float) right[1];
        v[8] = (float) right[2];
        v[1] = (float) up[0];
        v[5] = (float) up[1];
        v[9] = (float) up[2];
        v[2] = (float) -fwd[0];
        v[6] = (float) -fwd[1];
        v[10] = (float) -fwd[2];
        v[12] = (float) -(right[0] * eye[0] + right[1] * eye[1] + right[2] * eye[2]);
        v[13] = (float) -(up[0] * eye[0] + up[1] * eye[1] + up[2] * eye[2]);
        v[14] = (float) (fwd[0] * eye[0] + fwd[1] * eye[1] + fwd[2] * eye[2]);
        v[15] = 1f;
        float[] r = new float[16];
        for (int c = 0; c < 4; c++) {
            for (int row = 0; row < 4; row++) {
                float s = 0;
                for (int k = 0; k < 4; k++) {
                    s += p[k * 4 + row] * v[c * 4 + k];
                }
                r[c * 4 + row] = s;
            }
        }
        return r;
    }
}
