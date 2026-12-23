package de.swfdtf.graphics;

import de.swfdtf.world.BlobAutoTiler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Kriterien der Kapitel-3-Grafikziele ohne GPU. */
class Chapter3GraphicsTest {

    @TempDir
    Path dir;

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }

    /** {@code #1523}. */
    @Test
    void autoTileMapOf200x200BuildsOneBufferBelowTenMillis() {
        int size = 200;
        BlobAutoTiler.CellTest terrain =
                (x, y) -> x >= 0 && y >= 0 && x < size && y < size && (x * 31 + y * 17) % 11 != 0;
        long best = Long.MAX_VALUE;
        AutoTileMeshBuilder.Mesh mesh = null;
        for (int run = 0; run < 8; run++) {
            long t0 = System.nanoTime();
            int[] masks = new int[size * size];
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    masks[y * size + x] = terrain.test(x, y)
                            ? BlobAutoTiler.canonicalMask(BlobAutoTiler.neighborMask(terrain, x, y)) : -1;
                }
            }
            mesh = AutoTileMeshBuilder.build(masks, size, size, 16, 0.25f, BlobAutoTiler::tileIndex, 8, 6);
            best = Math.min(best, System.nanoTime() - t0);
        }
        assertTrue(mesh.tiles() > 30_000);
        int vertices = mesh.vertices().length / AutoTileMeshBuilder.VERTEX_FLOATS;
        for (int index : mesh.indices()) {
            assertTrue(index >= 0 && index < vertices);
        }
        System.out.println("[#1523] " + mesh.tiles() + " Kacheln in " + best / 1e6 + " ms");
        if (quietMachine()) {
            assertTrue(best < 10_000_000L, best / 1e6 + " ms");
        }
        AutoTileMeshBuilder.Mesh single = AutoTileMeshBuilder.build(new int[] {0}, 1, 1, 1, 0.25f, m -> 0, 8, 6);
        assertEquals(8 * 4, single.vertices().length);
        assertEquals(6 * 3, single.indices().length);
    }

    /** {@code #1528}. */
    @Test
    void jiggleCompressionWidensPreservingAreaUntilRest() {
        float[] quad = {-1, -1, 1, -1, 1, 1, -1, 1};
        JiggleMeshDeformer deformer = new JiggleMeshDeformer(quad, 200, 8);
        int group = deformer.addGroup(0, 0, 0, 1, 2, 3);
        deformer.compress(group, 0.5);
        float[] out = new float[8];
        deformer.vertices(out);
        assertEquals(2, out[2], 1e-6);
        assertEquals(0.5, out[5], 1e-6);
        boolean overshoot = false;
        for (int i = 0; i < 600 && !deformer.atRest(); i++) {
            deformer.step(1.0 / 60);
            deformer.vertices(out);
            assertEquals(4, (out[2] - out[0]) * (out[5] - out[3]), 1e-4);
            overshoot |= deformer.scaleY(group) > 1;
        }
        assertTrue(overshoot, "Nachschwingen");
        assertTrue(deformer.atRest());
        assertArrayEquals(quad, out, 1e-3f);
    }

    /** {@code #1526}. */
    @Test
    void probeInterpolationFollowsNeighbouringRooms() {
        IrradianceGrid2D grid = new IrradianceGrid2D(2, 2, 0, 0, 10);
        float[] red = {1, 0, 0};
        float[] blue = {0, 0, 1};
        for (int y = 0; y < 2; y++) {
            grid.bake(0, y, t -> red, red, 16);
            grid.bake(1, y, t -> blue, blue, 16);
        }
        for (float nx : new float[] {-1, 0, 1}) {
            float[] lit = grid.sample(0, 5, nx, 0, (float) Math.sqrt(1 - nx * nx));
            assertEquals(0, lit[1] + lit[2], 1e-5, "kein Farbstich");
        }
        assertArrayEquals(red, grid.sample(0, 5, 0, 0, 1), 1e-5f);
        assertArrayEquals(blue, grid.sample(10, 5, 0, 0, 1), 1e-5f);
        assertArrayEquals(new float[] {0.5f, 0, 0.5f}, grid.sample(5, 5, 0, 0, 1), 1e-5f);
        IrradianceGrid2D loaded = IrradianceGrid2D.fromBytes(grid.toBytes());
        assertEquals(24 + 4 * 12 * 2, grid.toBytes().length);
        assertArrayEquals(grid.sample(3, 3, 0.6f, 0, 0.8f), loaded.sample(3, 3, 0.6f, 0, 0.8f), 1e-3f);
    }

    /** {@code #1527}. */
    @Test
    void brushWritesNormalizedVectorsAndUpdatesPreviewImmediately() {
        Path sprite = dir.resolve("hero.png");
        List<byte[]> previews = new ArrayList<>();
        NormalBrushTool tool = new NormalBrushTool(sprite, 16, 16, (w, h, rgba) -> previews.add(rgba));
        tool.paint(8, 8, 5, 1, 3, 4, 0);
        assertEquals(1, previews.size());
        Path file = dir.resolve("hero_n.png");
        assertTrue(Files.isRegularFile(file));
        byte[] written = TextureManager.readImageFileRgba(file, new int[2]);
        assertArrayEquals(previews.get(0), written);
        assertArrayEquals(new float[] {0.6f, 0.8f, 0}, tool.normal(8, 8), 1e-6f);
        tool.bevel(4, 4, 4, 1);
        assertEquals(2, previews.size());
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                float[] n = tool.normal(x, y);
                assertEquals(1, Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]), 1e-5);
            }
        }
        NormalBrushTool reopened = new NormalBrushTool(sprite, 16, 16, (w, h, rgba) -> { });
        assertArrayEquals(tool.normal(8, 8), reopened.normal(8, 8), 0.01f);
    }

    /** {@code #1518}. */
    @Test
    void everyOpaquePixelBecomesAParticleWithItsColour() {
        byte[] rgba = new byte[4 * 3 * 4];
        for (int i = 0; i < 12; i += 2) {
            rgba[i * 4] = (byte) (i * 20);
            rgba[i * 4 + 3] = (byte) 255;
        }
        SpriteShatterToVfx shatter = new SpriteShatterToVfx(rgba, 4, 3);
        assertEquals(6, shatter.particleCount());
        float[] state = shatter.startState();
        byte[] colors = shatter.colors();
        for (int p = 0; p < 6; p++) {
            int i = (int) state[p * 4 + 1] * 4 + (int) state[p * 4];
            assertEquals(rgba[i * 4], colors[p * 4]);
        }
    }

    /** {@code #1537}. */
    @Test
    void sineTonePeaksInMatchingBin() {
        AudioSpectrumTexture spectrum = new AudioSpectrumTexture(4096, 44_100);
        float[] tone = new float[5000];
        for (int i = 0; i < tone.length; i++) {
            tone[i] = (float) Math.sin(2 * Math.PI * 440 * i / 44_100);
        }
        spectrum.submit(tone, 0, tone.length);
        float[] bins = spectrum.analyze();
        int peak = 0;
        for (int k = 1; k < bins.length; k++) {
            peak = bins[k] > bins[peak] ? k : peak;
        }
        assertEquals(spectrum.binOf(440), peak);
        assertTrue(bins[peak] > 0.8f);
    }

    /** {@code #1517}. */
    @Test
    void curledPartLiesAboveFlatPage() {
        float radius = 0.1f;
        float fold = PageCurlTransition.foldAt(0.5f, radius);
        float flipped = PageCurlTransition.curl(1, fold, radius).height();
        assertEquals(2 * radius, flipped, 1e-6);
        assertEquals(0, PageCurlTransition.curl(fold - 0.1f, fold, radius).height());
        assertEquals(1, PageCurlTransition.foldAt(0, radius));
        assertTrue(PageCurlTransition.curl(1, PageCurlTransition.foldAt(1, radius), radius).x() < 0);
    }

    /** {@code #1531}: nur angeforderte Varianten, persistent, keine toten Instruktionen. */
    @Test
    void disabledFeaturesLeaveNoInstructions() throws IOException {
        String glslc = null;
        for (String candidate : new String[] {"/opt/homebrew/bin/glslc", "/usr/local/bin/glslc", "/usr/bin/glslc"}) {
            glslc = glslc == null && Files.isExecutable(Path.of(candidate)) ? candidate : glslc;
        }
        assumeTrue(glslc != null, "glslc nicht installiert");
        String head = "#version 450\nlayout(location = 0) in vec2 uv;\nlayout(location = 0) out vec4 color;\n";
        String template = head + "void main() {\n vec4 c = vec4(uv, 0.0, 1.0);\n#ifdef FOG\n"
                + " c.rgb = mix(c.rgb, vec3(0.5), uv.x);\n#endif\n color = c;\n}\n";
        String plain = head + "void main() {\n vec4 c = vec4(uv, 0.0, 1.0);\n color = c;\n}\n";
        ShaderVariantCache.Glslc compiler = new ShaderVariantCache.Glslc(glslc);
        ShaderVariantCache cache = new ShaderVariantCache(dir, compiler);
        byte[] off = cache.variant(template, "frag", Set.of());
        byte[] baseline = compiler.compile(plain, "frag");
        assertEquals(ShaderVariantCache.instructionCount(baseline), ShaderVariantCache.instructionCount(off));
        assertArrayEquals(baseline, off);
        assertEquals(1, cache.compileCount());
        byte[] on = cache.variant(template, "frag", Set.of("FOG"));
        assertTrue(ShaderVariantCache.instructionCount(on) > ShaderVariantCache.instructionCount(off));
        ShaderVariantCache second = new ShaderVariantCache(dir, compiler);
        assertArrayEquals(off, second.variant(template, "frag", Set.of()));
        assertEquals(0, second.compileCount());
    }
}
