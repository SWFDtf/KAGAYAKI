package de.swfdtf.gpu;

import de.swfdtf.graphics.AudioSpectrumTexture;
import de.swfdtf.graphics.AutoTileMeshBuilder;
import de.swfdtf.graphics.IsoColumnPass;
import de.swfdtf.graphics.MsdfGlyphGenerator;
import de.swfdtf.graphics.MsdfTextGlRenderer;
import de.swfdtf.graphics.NormalBrushTool;
import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;
import de.swfdtf.graphics.OverdrawHeatmapPass;
import de.swfdtf.graphics.PageCurlTransition;
import de.swfdtf.graphics.PortalRenderPass;
import de.swfdtf.graphics.ShaderProgram;
import de.swfdtf.graphics.SpriteShatterToVfx;
import de.swfdtf.graphics.SubpixelFontPass;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel-3-Grafikziele auf echter GPU. */
class Chapter3GraphicsGpuTest {

    /** Ziel mit Farbe, Tiefe und Stencil. */
    private static int target(int w, int h) {
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        int color = GL30.glGenRenderbuffers();
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, color);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL11.GL_RGBA8, w, h);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL30.GL_RENDERBUFFER, color);
        int depth = GL30.glGenRenderbuffers();
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depth);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH24_STENCIL8, w, h);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_STENCIL_ATTACHMENT, GL30.GL_RENDERBUFFER,
                depth);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        GL11.glViewport(0, 0, w, h);
        GL11.glClearColor(0, 0, 0, 1);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_STENCIL_BUFFER_BIT);
        return fbo;
    }

    /** RGB als {@code 0xRRGGBB}, Zeile 0 unten. */
    private static int[] read(int w, int h) {
        ByteBuffer px = MemoryUtil.memAlloc(w * h * 4);
        try {
            GL11.glReadPixels(0, 0, w, h, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, px);
            int[] out = new int[w * h];
            for (int i = 0; i < out.length; i++) {
                out[i] = (px.get(i * 4) & 0xFF) << 16 | (px.get(i * 4 + 1) & 0xFF) << 8 | (px.get(i * 4 + 2) & 0xFF);
            }
            return out;
        } finally {
            MemoryUtil.memFree(px);
        }
    }

    private static int solid(int rgb) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, 1, 1, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                new int[] {0xFF000000 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | rgb >> 16});
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        return tex;
    }

    /** {@code #1517}: Rückseite zeigt Pergament/eigene Textur, stabil ohne Z-Fighting. */
    @Test
    void pageCurlShowsDefinedBackside() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             PageCurlTransition curl = new PageCurlTransition(0.08f)) {
            target(200, 100);
            int page = solid(0xFF0000);
            int next = solid(0x0000FF);
            curl.render(page, next, 0, 0.3f);
            int[] parchment = read(200, 100);
            curl.render(page, next, 0, 0.3f);
            assertArrayEquals(parchment, read(200, 100));
            float fold = PageCurlTransition.foldAt(0.3f, 0.08f);
            int x = (int) ((fold - 0.03f) * 200);
            int back = parchment[50 * 200 + x];
            assertTrue((back >> 8 & 0xFF) > 20, "Pergament statt Vorderseite: " + Integer.toHexString(back));
            assertEquals(0xFF0000, parchment[50 * 200 + 2], "flache Vorderseite");
            int revealed = parchment[50 * 200 + 199];
            assertTrue((revealed & 0xFF) > 200 && revealed >> 16 == 0, "neue Szene");
            assertTrue((parchment[50 * 200 + (int) ((fold + 0.09f) * 200)] & 0xFF) < (revealed & 0xFF), "Schatten");
            curl.render(page, next, solid(0x00FF00), 0.3f);
            assertTrue((read(200, 100)[50 * 200 + x] >> 8 & 0xFF) > 150, "eigene Rückseite");
            gl.assertNoGlError();
        }
    }

    /** {@code #1518}: Übergang ohne Sprung; freigegebene Pixel werden farbtreue Partikel. */
    @Test
    void shatterIsPixelIdenticalAtRelease() {
        int size = 32;
        byte[] rgba = new byte[size * size * 4];
        for (int i = 0; i < size * size; i++) {
            if (i % 7 != 0) {
                rgba[i * 4] = (byte) (i % 251);
                rgba[i * 4 + 1] = (byte) (i / size * 7);
                rgba[i * 4 + 2] = 90;
                rgba[i * 4 + 3] = (byte) 255;
            }
        }
        try (GlTestContext gl = GlTestContext.create(64, 64);
             SpriteShatterToVfx shatter = new SpriteShatterToVfx(rgba, size, size)) {
            target(64, 64);
            shatter.initGl();
            shatter.render(16, 16, 64, 64);
            int[] original = read(64, 64);
            float time = 0;
            for (float t : new float[] {0.1f, 0.3f, SpriteShatterToVfx.MAX_RELEASE}) {
                shatter.step(t - time);
                time = t;
            }
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            shatter.render(16, 16, 64, 64);
            int moved = 0;
            int[] later = read(64, 64);
            for (int i = 0; i < later.length; i++) {
                moved += later[i] != original[i] ? 1 : 0;
            }
            assertTrue(moved > 100, "Partikel bewegen sich");
            gl.assertNoGlError();
        }
        try (GlTestContext gl = GlTestContext.create(64, 64);
             SpriteShatterToVfx shatter = new SpriteShatterToVfx(rgba, size, size)) {
            target(64, 64);
            shatter.initGl();
            shatter.render(16, 16, 64, 64);
            int[] original = read(64, 64);
            // Alle Pixel freigegeben, noch unbewegt: das Bild besteht nur aus Partikeln und ist identisch.
            shatter.advanceFront(SpriteShatterToVfx.MAX_RELEASE);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            shatter.render(16, 16, 64, 64);
            assertArrayEquals(original, read(64, 64));
            gl.assertNoGlError();
        }
    }

    /** {@code #1522}: feinere horizontale Kanten, keine Farbverschiebung im Mittel. */
    @Test
    void subpixelTextRaisesHorizontalResolutionAtTenPoint() {
        OpenTypeFontBuilder builder = new OpenTypeFontBuilder("Sub", 1000, 800, -200);
        int bar = builder.addGlyph("l", 400, List.of(new OpenTypeFontFile.Contour(new int[] {100, 100, 250, 250},
                new int[] {0, 700, 700, 0}, new boolean[] {true, true, true, true})));
        OpenTypeFontFile font = OpenTypeFontFile.parse(builder.build());
        MsdfGlyphGenerator.MsdfBitmap bm = MsdfGlyphGenerator.generate(font.outline(bar), 0.032, 4);
        float scale = 10f / 1000 / (float) bm.scale();
        float w = bm.width() * scale;
        float h = bm.height() * scale;
        try (GlTestContext gl = GlTestContext.create(64, 64);
             SubpixelFontPass pass = new SubpixelFontPass(1)) {
            target(32, 32);
            int texture = MsdfTextGlRenderer.uploadRgba16f(bm);
            double[] error = new double[2];
            long[] sums = new long[3];
            int maxChroma = 0;
            for (int mode = 0; mode < 2; mode++) {
                pass.setSubpixel(mode == 1);
                double[] centroids = new double[6];
                for (int step = 0; step < 6; step++) {
                    float x = 8 + step / 6f;
                    GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                    pass.draw(texture, 4, new float[] {1, 1, 1, 1}, new float[] {x, 8, w, h, 0, 0, 1, 1}, 1, 32, 32);
                    int[] px = read(32, 32);
                    double mass = 0;
                    double moment = 0;
                    int row = 8 + (int) (h / 2);
                    for (int i = 0; i < 32; i++) {
                        int p = px[row * 32 + i];
                        int r = p >> 16;
                        int g = p >> 8 & 0xFF;
                        int b = p & 0xFF;
                        double[] channel = {r, g, b};
                        for (int c = 0; c < 3; c++) {
                            // Lage des Subpixels auf dem Schirm.
                            moment += channel[c] * (i + (2 * c + 1) / 6.0);
                            mass += channel[c];
                        }
                        if (mode == 1) {
                            sums[0] += r;
                            sums[1] += g;
                            sums[2] += b;
                            maxChroma = Math.max(maxChroma, Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)));
                        }
                    }
                    centroids[step] = moment / mass;
                }
                // Abweichung der wahrgenommenen Kantenlage von der echten Verschiebung.
                for (int step = 1; step < 6; step++) {
                    error[mode] += Math.abs(centroids[step] - centroids[0] - step / 6.0);
                }
            }
            double mean = (sums[0] + sums[1] + sums[2]) / 3.0;
            System.out.printf("[#1522] Lagefehler grau %.3f, subpixel %.3f; max. Farbdifferenz %d, Summen %s%n",
                    error[0], error[1], maxChroma, Arrays.toString(sums));
            assertTrue(error[1] < error[0], "Subpixel muss horizontal genauer sein");
            for (long sum : sums) {
                assertEquals(mean, sum, mean * 0.05, "kein Farbstich");
            }
            // Ungefiltert wären es 255; der Filter dämpft Farbsäume, beseitigt sie aber nicht vollständig.
            assertTrue(maxChroma < 180, "Filter begrenzt Farbsäume: " + maxChroma);
            gl.assertNoGlError();
        }
    }

    /** {@code #1523}: ein zusammenhängender Puffer, ein Draw, Laden inklusive Upload. */
    @Test
    void autoTileBufferUploadsAndDraws() {
        int[] masks = new int[200 * 200];
        Arrays.fill(masks, 255);
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            target(64, 64);
            new ShaderProgram("#version 330 core\nlayout(location = 0) in vec2 p;\n"
                    + "void main() { gl_Position = vec4(p - 1.0, 0.0, 1.0); }\n",
                    OverdrawHeatmapPass.COUNT_FRAGMENT_GLSL).bind();
            long best = Long.MAX_VALUE;
            for (int run = 0; run < 5; run++) {
                long t0 = System.nanoTime();
                AutoTileMeshBuilder.Mesh mesh = AutoTileMeshBuilder.build(masks, 200, 200, 0.01f, 0.25f, m -> 46, 8, 6);
                try (AutoTileMeshBuilder.GpuBuffer buffer = new AutoTileMeshBuilder.GpuBuffer(mesh)) {
                    best = Math.min(best, System.nanoTime() - t0);
                    buffer.draw();
                }
            }
            assertEquals(0xFF0000, read(64, 64)[10 * 64 + 10]);
            System.out.println("[#1523] Bau+Upload " + best / 1e6 + " ms");
            int cores = Runtime.getRuntime().availableProcessors();
            if (cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.75) {
                assertTrue(best < 10_000_000L, best / 1e6 + " ms");
            }
            gl.assertNoGlError();
        }
    }

    /** {@code #1524}: vor und hinter einer schrägen Mauer, unabhängig von der Zeichenreihenfolge. */
    @Test
    void characterSortsAgainstSlantedWallPerPixel() {
        try (GlTestContext gl = GlTestContext.create(64, 64); IsoColumnPass pass = new IsoColumnPass()) {
            target(128, 128);
            IsoColumnPass.Column wall = new IsoColumnPass.Column(0, 40, 128, 104, 0, 30, 0);
            IsoColumnPass.Column upper = new IsoColumnPass.Column(0, 40, 128, 104, 30, 10, 0);
            for (int x = 8; x < 112; x += 3) {
                float line = 40 + (x + 4.5f) * 0.5f;
                for (int side : new int[] {-12, 12}) {
                    IsoColumnPass.Column hero = new IsoColumnPass.Column(x, line + side, x + 8, line + side, 0, 40, 1);
                    int[] first = null;
                    for (int order = 0; order < 2; order++) {
                        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                        pass.begin(128, 128, 0, 128);
                        if (order == 0) {
                            pass.draw(wall, 0, 1, 0, 0);
                            pass.draw(upper, 0, 1, 0, 0);
                        }
                        pass.draw(hero, 0, 0, 1, 0);
                        if (order == 1) {
                            pass.draw(wall, 0, 1, 0, 0);
                            pass.draw(upper, 0, 1, 0, 0);
                        }
                        pass.end();
                        int[] px = read(128, 128);
                        int overlapY = (int) (line - 10 + Math.min(side, 0));
                        assertEquals(side < 0 ? 0xFF0000 : 0x00FF00, px[(127 - overlapY) * 128 + x + 4],
                                "x=" + x + " Seite=" + side);
                        if (first != null) {
                            assertArrayEquals(first, px);
                        }
                        first = px;
                    }
                }
            }
            gl.assertNoGlError();
        }
    }

    /** {@code #1525}: zehn Vollbild-Quads ergeben exakt 10 und Weiß auf der 10er-Skala. */
    @Test
    void tenStackedQuadsCountExactlyTen() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             OverdrawHeatmapPass pass = new OverdrawHeatmapPass(64, 32)) {
            pass.begin();
            for (int i = 0; i < 10; i++) {
                pass.countQuad(-1, -1, 2, 2);
            }
            for (float value : pass.readCounts()) {
                assertEquals(10f, value);
            }
            int screen = target(64, 32);
            pass.resolve(screen, 10);
            assertEquals(0xFFFFFF, read(64, 32)[100]);
            pass.begin();
            pass.countQuad(-1, -1, 2, 2);
            pass.resolve(screen, 10);
            assertEquals(0x0000FF, read(64, 32)[100]);
            gl.assertNoGlError();
        }
    }

    /** {@code #1530}: gegenüberstehende Portale enden bei maxDepth 4; Stencil und GL-Objekte bleiben sauber. */
    @Test
    void facingPortalsTerminateAtMaxDepth() {
        try (GlTestContext gl = GlTestContext.create(64, 64); PortalRenderPass pass = new PortalRenderPass()) {
            target(128, 128);
            List<PortalRenderPass.Portal> portals = List.of(
                    new PortalRenderPass.Portal(new Matrix4f().translate(0, 0, -3), 1, 1, 1),
                    new PortalRenderPass.Portal(new Matrix4f().translate(0, 0, 3).rotateY((float) Math.PI), 1, 1, 0));
            Matrix4f view = new Matrix4f();
            Matrix4f proj = new Matrix4f().perspective(1.2f, 1, 0.1f, 100);
            int[] calls = new int[5];
            int probe = GL30.glGenVertexArrays();
            GL30.glDeleteVertexArrays(probe);
            for (int frame = 0; frame < 50; frame++) {
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_STENCIL_BUFFER_BIT);
                pass.render(view, proj, portals, 4, (vp, depth) -> {
                    calls[depth]++;
                });
            }
            assertArrayEquals(new int[] {50, 100, 100, 100, 100}, calls);
            assertEquals(4, pass.deepestLevel());
            assertEquals(9, pass.sectorsDrawn());
            int after = GL30.glGenVertexArrays();
            assertEquals(probe, after, "keine neuen GL-Objekte je Frame");
            ByteBuffer stencil = MemoryUtil.memAlloc(128 * 128);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glReadPixels(0, 0, 128, 128, GL11.GL_STENCIL_INDEX, GL11.GL_UNSIGNED_BYTE, stencil);
            for (int i = 0; i < 128 * 128; i++) {
                assertEquals(0, stencil.get(i));
            }
            MemoryUtil.memFree(stencil);
            gl.assertNoGlError();
        }
    }

    /** {@code #1527}: die Vorschau ändert sich im selben Aufruf. */
    @Test
    void normalBrushPreviewReactsInSameFrame() throws java.io.IOException {
        java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("brush");
        byte[] albedo = new byte[16 * 16 * 4];
        Arrays.fill(albedo, (byte) 200);
        try (GlTestContext gl = GlTestContext.create(64, 64);
             NormalBrushTool.GlPreview preview = new NormalBrushTool.GlPreview(albedo, 16, 16)) {
            target(16, 16);
            NormalBrushTool tool = new NormalBrushTool(dir.resolve("s.png"), 16, 16, preview);
            preview.render(0, 0, 1);
            int flat = read(16, 16)[8 * 16 + 8];
            tool.paint(8, 8, 6, 1, 1, 0, 0);
            preview.render(0, 0, 1);
            assertTrue(read(16, 16)[8 * 16 + 8] < flat);
            gl.assertNoGlError();
        } finally {
            java.nio.file.Files.deleteIfExists(dir.resolve("s_n.png"));
            java.nio.file.Files.delete(dir);
        }
    }

    /** {@code #1537}: 440-Hz-Peak in der R32F-1D-Textur. */
    @Test
    void spectrumTextureHoldsPeakAt440Hz() {
        float[] tone = new float[4096];
        for (int i = 0; i < tone.length; i++) {
            tone[i] = (float) Math.sin(2 * Math.PI * 440 * i / 44_100);
        }
        try (GlTestContext gl = GlTestContext.create(64, 64);
             AudioSpectrumTexture spectrum = new AudioSpectrumTexture(4096, 44_100)) {
            spectrum.submit(tone, 0, tone.length);
            GL11.glBindTexture(GL11.GL_TEXTURE_1D, spectrum.upload());
            float[] bins = new float[2048];
            GL11.glGetTexImage(GL11.GL_TEXTURE_1D, 0, GL11.GL_RED, GL11.GL_FLOAT, bins);
            int peak = 0;
            for (int k = 1; k < bins.length; k++) {
                peak = bins[k] > bins[peak] ? k : peak;
            }
            assertEquals(spectrum.binOf(440), peak);
            assertEquals(GL30.GL_R32F,
                    GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_1D, 0, GL11.GL_TEXTURE_INTERNAL_FORMAT));
            gl.assertNoGlError();
        }
    }
}
