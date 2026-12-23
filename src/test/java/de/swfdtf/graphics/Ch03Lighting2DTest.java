package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.stb.STBImageWrite;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests zu {@code #1452}–{@code #1460} (CPU-Referenzen). */
class Ch03Lighting2DTest {

    private static final double[] UP = {0, 0, 1};

    @Test
    void lineLightShowsUniformSpecularStripeAlongWholeEdge() {
        AreaLight2D.Segment tube = new AreaLight2D.Segment(20, 64, 220, 64, 16, 0);
        for (double row : new double[] {64, 70}) {
            double first = AreaLight2D.specular(tube, 20, row, UP, 64);
            assertTrue(first > 0.05);
            for (double x = 20; x <= 220; x += 0.25) {
                assertEquals(first, AreaLight2D.specular(tube, x, row, UP, 64), 1e-9, "Perle bei x=" + x);
            }
            assertTrue(AreaLight2D.specular(tube, 260, row, UP, 64) < 0.5 * first);
        }
        assertEquals(1.0, AreaLight2D.specular(tube, 120, 64, UP, 64), 1e-9);
    }

    @Test
    void analyticAreaDiffuseMatchesNumericIntegration() {
        double[] n = {0.3, 0.2, Math.sqrt(1 - 0.13)};
        AreaLight2D.Segment line = new AreaLight2D.Segment(10, 40, 90, 60, 12, 0);
        AreaLight2D.Rect window = new AreaLight2D.Rect(30, 30, 70, 50, 20);
        double px = 25;
        double py = 15;
        double len = Math.hypot(80, 20);
        double sum = 0;
        for (int i = 0; i < 20000; i++) {
            double t = (i + 0.5) / 20000;
            double[] d = {10 + 80 * t - px, 40 + 20 * t - py, 12};
            double r = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
            sum += Math.max(0, n[0] * d[0] + n[1] * d[1] + n[2] * d[2]) / (r * r * r) * len / 20000;
        }
        assertEquals(0.5 * 12 * sum, AreaLight2D.diffuse(line, px, py, n), 1e-6);
        double area = 0;
        for (int i = 0; i < 400; i++) {
            for (int j = 0; j < 200; j++) {
                double[] d = {30 + (i + 0.5) * 0.1 - px, 30 + (j + 0.5) * 0.1 - py, 20};
                double r = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
                area += (n[0] * d[0] + n[1] * d[1] + n[2] * d[2]) * 20 / (r * r * r * r) * 0.01;
            }
        }
        assertEquals(area / Math.PI, AreaLight2D.diffuse(window, px, py, n), 1e-5);
        assertEquals(1.0, AreaLight2D.specular(window, 50, 40, UP, 64), 1e-9);
    }

    @Test
    void reliefShadowLengthFollowsHeightmapSlope(@TempDir Path dir) throws IOException {
        float[] wall = new float[128 * 16];
        for (int y = 0; y < 16; y++) {
            Arrays.fill(wall, y * 128 + 40, y * 128 + 44, 1.0f);
        }
        HeightGrid grid = new HeightGrid(128, 16, wall, false);
        // Schattenende: lz·(X − 44) = 8·(X − 10), also X = 66,67 (lz 20) bzw. X = 112 (lz 12).
        assertEquals(66, lastShadow(ParallaxHeightShadow.visibility(grid, 8, 10, 8.5, 20), 128, 8), 1);
        // Halber Schritt an der Wandkante wirkt mit dem Faktor lz / (lz − h) = 3, also 1,5 Texel.
        assertEquals(111, lastShadow(ParallaxHeightShadow.visibility(grid, 8, 10, 8.5, 12), 128, 8), 2);
        float[] ramp = new float[64];
        for (int x = 0; x < 64; x++) {
            ramp[x] = x < 20 ? 1.0f : Math.max(0.0f, 1.0f - (x - 20) / 30.0f);
        }
        HeightGrid slope = new HeightGrid(64, 1, ramp, false);
        // Gefälle 1 Texel je Texel: Lichtstrahl bei x=40 mit Steigung 0,74 (lz 40) bzw. 1,23 (lz 60).
        assertEquals(0.0f, ParallaxHeightShadow.visibility(slope, 30, 0, 0.5, 40)[40]);
        assertEquals(1.0f, ParallaxHeightShadow.visibility(slope, 30, 0, 0.5, 60)[40]);

        Path albedo = dir.resolve("stein.png");
        assertTrue(ParallaxHeightShadow.load(albedo).isEmpty());
        ByteBuffer px = ByteBuffer.allocateDirect(2).put(new byte[] {0, (byte) 255}).flip();
        assertTrue(STBImageWrite.stbi_write_png(dir.resolve("stein_h.png").toString(), 2, 1, 1, px, 2));
        assertArrayEquals(new float[] {0, 1}, ParallaxHeightShadow.load(albedo).orElseThrow().samples());
    }

    private static int lastShadow(float[] vis, int width, int row) {
        int last = -1;
        for (int x = 44; x < width; x++) {
            if (vis[row * width + x] == 0.0f) {
                last = x;
            }
        }
        return last;
    }

    @Test
    void backlightRimAppearsOnlyOnFacingEdgeNormals() {
        int size = 96;
        double radius = 40;
        float[] albedo = new float[4 * size * size];
        float[] normal = new float[3 * size * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double nx = (x + 0.5 - size / 2.0) / radius;
                double ny = (size / 2.0 - (y + 0.5)) / radius;
                int i = y * size + x;
                if (nx * nx + ny * ny <= 1.0) {
                    Arrays.fill(albedo, 4 * i, 4 * i + 4, 1.0f);
                    normal[3 * i] = (float) (nx * 0.5 + 0.5);
                    normal[3 * i + 1] = (float) (ny * 0.5 + 0.5);
                    normal[3 * i + 2] = (float) (Math.sqrt(1 - nx * nx - ny * ny) * 0.5 + 0.5);
                }
            }
        }
        SpriteNormalRimLighting.Sprite disc = new SpriteNormalRimLighting.Sprite(size, size, albedo, normal,
                new float[4 * size * size], 100, 0);
        List<SpriteNormalRimLighting.Light> back = List.of(
                new SpriteNormalRimLighting.Light(new Vec3(20, 0, -8), 1, 0.8f, 0.6f, 100));
        float[] with = SpriteNormalRimLighting.render(disc, back, null,
                new SpriteNormalRimLighting.Params(0, 3, 1.5, 0.5, 3));
        float[] without = SpriteNormalRimLighting.render(disc, back, null,
                new SpriteNormalRimLighting.Params(0, 3, 0, 0.5, 3));
        int rimPixels = 0;
        for (int i = 0; i < size * size; i++) {
            float rim = with[4 * i] - without[4 * i];
            if (rim <= 1e-6f) {
                continue;
            }
            double nx = (i % size + 0.5 - size / 2.0) / radius;
            double ny = (size / 2.0 - (i / size + 0.5)) / radius;
            assertTrue(nx > 0, "Saum auf abgewandter Normale bei Pixel " + i);
            assertTrue(Math.hypot(nx, ny) * radius > radius - 5, "Saum im Inneren bei Pixel " + i);
            rimPixels++;
        }
        assertTrue(rimPixels > 100, "Saum fehlt: " + rimPixels);
        assertTrue(with[4 * (48 * size + 87)] > 0.3f, "Saum am zugewandten Rand zu schwach");
    }

    @Test
    void whiteUiNextToEmissiveCrystalHasNoHalo() {
        int w = 64;
        int h = 32;
        float[] color = new float[3 * w * h];
        float[] emission = new float[3 * w * h];
        for (int y = 8; y < 24; y++) {
            Arrays.fill(color, 3 * (y * w + 10), 3 * (y * w + 26), 1.0f);
        }
        assertArrayEquals(color, SelectiveEmissionPass.composite(color, emission, w, h, 8, 1.0f), 0.0f);
        float[] crystalColor = new float[color.length];
        for (int y = 10; y < 20; y++) {
            Arrays.fill(emission, 3 * (y * w + 36), 3 * (y * w + 44), 4.0f);
        }
        float[] ui = SelectiveEmissionPass.composite(color, emission, w, h, 8, 1.0f);
        float[] crystalOnly = SelectiveEmissionPass.composite(crystalColor, emission, w, h, 8, 1.0f);
        for (int i = 0; i < ui.length; i++) {
            assertEquals(color[i] + crystalOnly[i], ui[i], 1e-6f, "UI-Halo bei " + i);
        }
        assertTrue(crystalOnly[3 * (15 * w + 33)] > 0.1f, "Kristall muss blühen");
    }

    @Test
    void sunShadowEdgesStayBitIdenticalWhilePanningAcrossTenThousandPixels() {
        Random rnd = new Random(1456);
        List<SunShadow2D.Occluder> occluders = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            double x = rnd.nextDouble() * 11000;
            double y = rnd.nextDouble() * 500;
            occluders.add(new SunShadow2D.Occluder(x, y, x + 20 + rnd.nextDouble() * 60, y + rnd.nextDouble() * 20));
        }
        double[][] points = new double[6000][];
        for (int i = 0; i < points.length; i++) {
            points[i] = new double[] {rnd.nextDouble() * 11000, rnd.nextDouble() * 720};
        }
        Double[] first = new Double[points.length];
        SunShadow2D sun = new SunShadow2D(0.6, 0.8, 4, 2048, 1.0);
        int edges = 0;
        int lit = 0;
        int dark = 0;
        for (double camX = 640; camX <= 10640; camX += 7.37) {
            sun.render(camX, 360, occluders);
            for (int i = 0; i < points.length; i++) {
                if (Math.abs(points[i][0] - camX) > 640) {
                    continue;
                }
                double v = sun.visibility(points[i][0], points[i][1]);
                if (first[i] == null) {
                    first[i] = v;
                    edges += v > 0 && v < 1 ? 1 : 0;
                    lit += v == 1 ? 1 : 0;
                    dark += v == 0 ? 1 : 0;
                }
                assertEquals(first[i], v, 0.0, "Zittern bei Kamera " + camX);
            }
        }
        assertTrue(edges > 5 && lit > 100 && dark > 100, edges + "/" + lit + "/" + dark);
    }

    @Test
    void tileBinningMatchesBruteForceAndHandlesMaximum() {
        Random rnd = new Random(1457);
        float[] lights = new float[LightGrid2D.MAX_LIGHTS * LightGrid2D.STRIDE];
        for (int i = 0; i < LightGrid2D.MAX_LIGHTS; i++) {
            float[] l = {rnd.nextFloat() * 320, rnd.nextFloat() * 200, 8 + rnd.nextFloat() * 40, 1, 0.5f, 0.25f};
            System.arraycopy(l, 0, lights, i * LightGrid2D.STRIDE, l.length);
        }
        LightGrid2D grid = new LightGrid2D(320, 200);
        grid.bin(lights, LightGrid2D.MAX_LIGHTS);
        for (int p = 0; p < 500; p++) {
            int x = rnd.nextInt(320);
            int y = rnd.nextInt(200);
            double expected = 0;
            for (int i = 0; i < LightGrid2D.MAX_LIGHTS; i++) {
                double dx = x + 0.5 - lights[i * 6];
                double dy = y + 0.5 - lights[i * 6 + 1];
                double q = 1 - (dx * dx + dy * dy) / (lights[i * 6 + 2] * lights[i * 6 + 2]);
                expected += q > 0 ? q * q : 0;
            }
            assertEquals(expected, grid.shade(x, y)[0], 1e-3);
        }
        assertTrue(grid.lightsInTile(5, 5).length < LightGrid2D.MAX_LIGHTS / 4);
    }

    @Test
    void warmBacklightRaisesRedScatterInThinAreasWithoutOverexposure() {
        double[] skin = {0.9, 0.7, 0.6};
        double[] towardViewer = {0, 0, 1};
        double[] behind = {0.3, 0.2, -1};
        double[] warm = {4.0, 2.4, 1.2};
        double[] off = WrapLight2D.shade(skin, towardViewer, behind, new double[3], 0.5, 0.0);
        double[] thin = WrapLight2D.shade(skin, towardViewer, behind, warm, 0.5, 0.1);
        double[] thick = WrapLight2D.shade(skin, towardViewer, behind, warm, 0.5, 0.9);
        assertEquals(0.0, off[0], 0.0);
        assertTrue(thin[0] > thick[0] + 0.3);
        assertTrue(thin[0] - thick[0] > thin[1] - thick[1] && thin[0] - thick[0] > thin[2] - thick[2]);
        for (double v : thin) {
            assertTrue(v >= 0 && v <= 1.0, "Überbelichtung " + v);
        }
    }

    @Test
    void metalReflectsNeonAndTorchColoursDependingOnPosition() {
        List<EnvProbe2D.Emitter> lights = List.of(
                new EnvProbe2D.Emitter(0, 0, 40, 15, 3, 0.1f, 2),
                new EnvProbe2D.Emitter(400, 0, 40, 15, 3, 1.4f, 0.1f));
        List<EnvProbe2D> probes = List.of(EnvProbe2D.capture(60, 0, lights), EnvProbe2D.capture(340, 0, lights));
        float[] white = {1, 1, 1};
        // Normale halbiert zwischen Blick (+z) und Richtung zur jeweiligen Lichtquelle.
        float[] atNeon = EnvProbe2D.reflect(probes, 60, 0, halfway(-60, 40), white);
        float[] atTorch = EnvProbe2D.reflect(probes, 340, 0, halfway(60, 40), white);
        assertTrue(atNeon[2] > 1.0f && atNeon[2] > 3 * atNeon[1], Arrays.toString(atNeon));
        assertTrue(atTorch[1] > 0.6f && atTorch[1] > 3 * atTorch[2], Arrays.toString(atTorch));
        float[] away = EnvProbe2D.reflect(probes, 60, 0, halfway(60, 40), white);
        assertTrue(away[0] < 0.1f, "Richtung ohne Lichtquelle: " + away[0]);
    }

    private static double[] halfway(double dx, double dz) {
        double l = Math.hypot(dx, dz);
        double x = dx / l;
        double z = dz / l + 1.0;
        double h = Math.hypot(x, z);
        return new double[] {x / h, 0, z / h};
    }

    @Test
    void concentricConeYieldsNormalizedRadialNormals() {
        int size = 129;
        float[] cone = new float[size * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                cone[y * size + x] = (float) Math.max(0, 1 - Math.hypot(x - 64, y - 64) / 60);
            }
        }
        for (HeightToNormalPass.Kernel kernel : HeightToNormalPass.Kernel.values()) {
            float[] n = HeightToNormalPass.generate(new HeightGrid(size, size, cone, false), kernel, 60);
            for (int i = 0; i < size * size; i++) {
                double x = n[3 * i];
                double y = n[3 * i + 1];
                double z = n[3 * i + 2];
                assertEquals(1.0, Math.sqrt(x * x + y * y + z * z), 1e-4);
                double dx = i % size - 64;
                double dy = i / size - 64;
                double r = Math.hypot(dx, dy);
                if (r > 4 && r < 56) {
                    assertEquals(Math.sqrt(0.5), z, 0.01);
                    assertTrue((x * dx + y * dy) / (r * Math.hypot(x, y)) > 0.999);
                }
            }
        }
    }
}
