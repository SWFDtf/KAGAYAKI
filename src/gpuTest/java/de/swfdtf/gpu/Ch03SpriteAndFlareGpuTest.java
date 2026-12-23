package de.swfdtf.gpu;

import de.swfdtf.graphics.AnamorphicFlarePass;
import de.swfdtf.graphics.IndexedPaletteSprite;
import de.swfdtf.graphics.PerspectiveQuad2D;
import de.swfdtf.graphics.PixelPerfectCamera;
import de.swfdtf.graphics.ShaderCompareOverlay;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GL-Akzeptanz zu {@code #1489}, {@code #1492}, {@code #1495}, {@code #1499} und {@code #1500}. */
class Ch03SpriteAndFlareGpuTest {

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void paletteRowSwapChangesAllOutfitColorsWithOneDrawCall() {
        byte[] indices = new byte[64];
        for (int i = 0; i < 64; i++) {
            indices[i] = (byte) (i % 4);
        }
        int[][] palettes = {
            {0, 0xFFFF0000, 0xFF00FF00, 0xFF0000FF},
            {0, 0xFF00FFFF, 0xFFFF00FF, 0xFFFFFF00}
        };
        try (GlTestContext gl = GlTestContext.create(64, 64);
             IndexedPaletteSprite sprite = new IndexedPaletteSprite(8, 8, indices, palettes)) {
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, 8, 8, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, 8, 8);
            float[][] images = new float[2][];
            for (int row = 0; row < 2; row++) {
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                int before = sprite.drawCalls();
                int query = GL15.glGenQueries();
                GL15.glBeginQuery(GL30.GL_PRIMITIVES_GENERATED, query);
                sprite.render(row, -1, -1, 2, 2);
                GL15.glEndQuery(GL30.GL_PRIMITIVES_GENERATED);
                assertEquals(2, GL15.glGetQueryObjecti(query, GL15.GL_QUERY_RESULT), "ein Quad");
                assertEquals(before + 1, sprite.drawCalls());
                images[row] = GlPassSupport.read(8, 8, GL11.GL_RGBA, 4);
            }
            for (int i = 0; i < 64; i++) {
                if (indices[i] != 0) {
                    int expected = palettes[1][indices[i]];
                    assertEquals((expected >> 16 & 255) / 255f, images[1][i * 4], 1e-3f);
                    assertNotEquals(images[0][i * 4] + 2 * images[0][i * 4 + 1] + 4 * images[0][i * 4 + 2],
                            images[1][i * 4] + 2 * images[1][i * 4 + 1] + 4 * images[1][i * 4 + 2]);
                }
            }
            gl.assertNoGlError();
        }
    }

    @Test
    @Timeout(value = 120, unit = TimeUnit.SECONDS)
    void cameraPanOverCheckerboardNeverPulsesPixelWidths() {
        String fragment = """
                #version 330 core
                uniform float uOffset;
                uniform float uZoom;
                out vec4 c;
                void main() {
                    float texel = floor((gl_FragCoord.x + uOffset) / uZoom);
                    c = vec4(mod(texel, 2.0));
                }
                """;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, 240, 1, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, 240, 1);
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
            GL20.glUseProgram(program);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            PixelPerfectCamera camera = new PixelPerfectCamera(2.5);
            assertEquals(2, camera.zoom());
            Set<Integer> snapped = new HashSet<>();
            Set<Integer> unsnapped = new HashSet<>();
            for (int frame = 0; frame < 120; frame++) {
                camera.setPosition(frame * 0.137, 0);
                snapped.addAll(runs(program, camera.pixelOffsetX(), camera.zoom()));
                unsnapped.addAll(runs(program, (float) (camera.x() * 2.5), 2.5f));
            }
            assertEquals(Set.of(2), snapped, "0 Pixelbreiten-Pulsieren");
            assertEquals(Set.of(2, 3), unsnapped, "Kontrolle: ohne Raster pulsiert es");
            gl.assertNoGlError();
        }
    }

    private static Set<Integer> runs(int program, float offset, float zoom) {
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uOffset"), offset);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uZoom"), zoom);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        float[] row = GlPassSupport.read(240, 1, GL11.GL_RED, 1);
        Set<Integer> widths = new HashSet<>();
        int start = -1;
        for (int x = 1; x < row.length; x++) {
            if (row[x] != row[x - 1]) {
                if (start >= 0) {
                    widths.add(x - start);
                }
                start = x;
            }
        }
        return widths;
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void tiltedCardHasNoAffineWarping() {
        int size = 256;
        double[] c = PerspectiveQuad2D.tilt(128, 128, 200, 180, 1.0, 0.4, 300);
        float[] uvImage = new float[size * size * 4];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                uvImage[(y * size + x) * 4] = (x + 0.5f) / size;
                uvImage[(y * size + x) * 4 + 1] = (y + 0.5f) / size;
                uvImage[(y * size + x) * 4 + 3] = 1f;
            }
        }
        try (GlTestContext gl = GlTestContext.create(64, 64);
             PerspectiveQuad2D.GlRenderer renderer = new PerspectiveQuad2D.GlRenderer()) {
            int texture = GlPassSupport.texture(GL30.GL_RGBA32F, size, size, GL11.GL_RGBA, uvImage);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, size, size, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, size, size);
            float[] vertices = PerspectiveQuad2D.vertices(c);
            float[] affine = vertices.clone();
            for (int i = 0; i < 4; i++) {
                affine[i * 5 + 2] /= affine[i * 5 + 4];
                affine[i * 5 + 3] /= affine[i * 5 + 4];
                affine[i * 5 + 4] = 1f;
            }
            double[] h = homography(c);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            renderer.render(texture, vertices, size, size);
            assertTrue(maxUvError(GlPassSupport.read(size, size, GL11.GL_RGBA, 4), h, size) < 0.004);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            renderer.render(texture, affine, size, size);
            assertTrue(maxUvError(GlPassSupport.read(size, size, GL11.GL_RGBA, 4), h, size) > 0.03,
                    "Kontrolle: affine Interpolation knickt");
            gl.assertNoGlError();
        }
    }

    /** Größter UV-Fehler gegen die unabhängig berechnete Homographie Bildschirm → UV (nur inneres Gebiet). */
    private static double maxUvError(float[] image, double[] h, int size) {
        double worst = 0;
        int inside = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double px = x + 0.5;
                double py = y + 0.5;
                double w = h[6] * px + h[7] * py + 1;
                double u = (h[0] * px + h[1] * py + h[2]) / w;
                double v = (h[3] * px + h[4] * py + h[5]) / w;
                if (u > 0.02 && u < 0.98 && v > 0.02 && v < 0.98) {
                    int i = (y * size + x) * 4;
                    worst = Math.max(worst, Math.max(Math.abs(image[i] - u), Math.abs(image[i + 1] - v)));
                    inside++;
                }
            }
        }
        assertTrue(inside > 3000, "Karte sichtbar: " + inside);
        return worst;
    }

    private static double[] homography(double[] c) {
        double[] uv = {0, 0, 1, 0, 1, 1, 0, 1};
        double[][] m = new double[8][9];
        for (int i = 0; i < 4; i++) {
            double x = c[i * 2];
            double y = c[i * 2 + 1];
            double u = uv[i * 2];
            double v = uv[i * 2 + 1];
            m[i * 2] = new double[] {x, y, 1, 0, 0, 0, -u * x, -u * y, u};
            m[i * 2 + 1] = new double[] {0, 0, 0, x, y, 1, -v * x, -v * y, v};
        }
        for (int col = 0; col < 8; col++) {
            int pivot = col;
            for (int r = col + 1; r < 8; r++) {
                if (Math.abs(m[r][col]) > Math.abs(m[pivot][col])) {
                    pivot = r;
                }
            }
            double[] swap = m[col];
            m[col] = m[pivot];
            m[pivot] = swap;
            for (int r = 0; r < 8; r++) {
                if (r != col) {
                    double f = m[r][col] / m[col][col];
                    for (int k = col; k < 9; k++) {
                        m[r][k] -= f * m[col][k];
                    }
                }
            }
        }
        double[] h = new double[8];
        for (int i = 0; i < 8; i++) {
            h[i] = m[i][8] / m[i][i];
        }
        return h;
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void pointHighlightBecomesTintedHorizontalStreak() {
        int w = 256;
        int h = 33;
        try (GlTestContext gl = GlTestContext.create(64, 64);
             AnamorphicFlarePass pass = new AnamorphicFlarePass(w, h, 5)) {
            float[] pixels = new float[w * h * 4];
            int center = (16 * w + 128) * 4;
            pixels[center] = 40f;
            pixels[center + 1] = 40f;
            pixels[center + 2] = 40f;
            int source = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, pixels);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(target, w, h);
            pass.render(source, fbo, 1f, 0.25f, 0.5f, 1f);
            float[] out = GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
            for (int dx : new int[] {-40, -8, 8, 40}) {
                int i = center + dx * 4;
                assertTrue(out[i + 2] > 0.01f, "Streifen bei " + dx);
                assertEquals(0.25f, out[i] / out[i + 2], 0.01f, "Tönung Rot");
                assertEquals(0.5f, out[i + 1] / out[i + 2], 0.01f, "Tönung Grün");
            }
            assertTrue(out[center + 8 * 4 + 2] > out[center + 40 * 4 + 2], "fällt nach außen ab");
            for (int x = 0; x < w; x++) {
                assertEquals(0f, out[(15 * w + x) * 4 + 2], "keine vertikale Ausbreitung");
                assertEquals(0f, out[(17 * w + x) * 4 + 2], "keine vertikale Ausbreitung");
            }
            pixels[center] = 0.9f;
            pixels[center + 1] = 0.9f;
            pixels[center + 2] = 0.9f;
            int dim = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, pixels);
            pass.render(dim, fbo, 1f, 0.25f, 0.5f, 1f);
            assertEquals(0f, GlPassSupport.read(w, h, GL11.GL_RGBA, 4)[center + 8 * 4 + 2], "unter Schwelle");
            gl.assertNoGlError();
        }
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void draggingDividerSwitchesPixelsExactlyBetweenTwoPasses() {
        int w = 200;
        int h = 16;
        float[] a = new float[w * h * 4];
        float[] b = new float[w * h * 4];
        for (int i = 0; i < a.length; i++) {
            a[i] = (i % 251) / 251f;
            b[i] = 1f - a[i];
        }
        try (GlTestContext gl = GlTestContext.create(64, 64);
             ShaderCompareOverlay overlay = new ShaderCompareOverlay("scene", "bloom")) {
            int texA = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, a);
            int texB = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, b);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(target, w, h);
            assertFalse(overlay.press(10, w), "weit weg von der Linie");
            assertTrue(overlay.press(101, w));
            for (int mouse : new int[] {0, 1, 57, 150, 200, 260}) {
                overlay.drag(mouse, w);
                int split = Math.min(mouse, w);
                assertEquals(split, overlay.splitColumn(w));
                overlay.render(name -> "scene".equals(name) ? texA : texB, fbo, w, h, 0);
                float[] out = GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
                for (int i = 0; i < out.length; i++) {
                    assertEquals((i / 4) % w < split ? a[i] : b[i], out[i], 0f, "Trennung bei " + split);
                }
            }
            overlay.release();
            overlay.drag(5, w);
            assertEquals(w, overlay.splitColumn(w), "nach dem Loslassen fest");
            gl.assertNoGlError();
        }
    }
}
