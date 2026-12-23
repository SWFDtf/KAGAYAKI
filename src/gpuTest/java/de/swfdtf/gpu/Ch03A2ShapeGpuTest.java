package de.swfdtf.gpu;

import de.swfdtf.graphics.ProceduralPatternFill;
import de.swfdtf.graphics.SdfStylePass;
import de.swfdtf.graphics.VectorSdfLayer;
import de.swfdtf.graphics.VoronoiShatterPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1464}, {@code #1465}, {@code #1469}, {@code #1471} auf echter GPU. */
class Ch03A2ShapeGpuTest {

    private static final int N = 256;

    private static final String LOCAL_VERTEX = """
            #version 330 core
            uniform vec2 uLocalSize;
            out vec2 vLocal;
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                vLocal = (p - 0.5) * uLocalSize;
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    @Test
    void outlineWidthIsConstantUnderAnyScale() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            Ch03A2Support.target(N, N);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            int p = GlPassSupport.program(LOCAL_VERTEX, SdfStylePass.FRAGMENT_GLSL);
            GL20.glUseProgram(p);
            GL20.glUniform1i(Ch03A2Support.at(p, "uBandCount"), 2);
            GL20.glUniform1fv(Ch03A2Support.at(p, "uBandWidth"), new float[] {6f, 3f});
            GL20.glUniform4fv(Ch03A2Support.at(p, "uBandColor"), new float[] {1f, 0f, 0f, 1f, 0f, 1f, 0f, 1f});
            float[][] scales = {{0.5f, 0.5f}, {1f, 1f}, {2f, 2f}, {4f, 4f}, {4f, 1f}};
            for (float[] s : scales) {
                // Kreis in lokalen Einheiten; Radius 80 px in der kleineren Richtung.
                float radius = 80f / Math.max(s[0], s[1]);
                GL20.glUniform2f(Ch03A2Support.at(p, "uLocalSize"), N / s[0], N / s[1]);
                GL20.glUniform2f(Ch03A2Support.at(p, "uHalfSize"), radius, radius);
                GL20.glUniform1f(Ch03A2Support.at(p, "uCorner"), radius);
                float[] out = Ch03A2Support.draw(N, N);
                for (int[] dir : new int[][] {{1, 0}, {0, 1}, {1, 1}}) {
                    if (s[0] != s[1] && dir[0] == dir[1]) {
                        continue;
                    }
                    double red = 0;
                    double green = 0;
                    for (int i = 0; i < N / 2; i++) {
                        int at = 4 * ((N / 2 + i * dir[1]) * N + N / 2 + i * dir[0]);
                        red += out[at];
                        green += out[at + 1];
                    }
                    double step = Math.hypot(dir[0], dir[1]);
                    assertEquals(6.0, red * step, 0.6, "Skala " + s[0] + "x" + s[1] + " Richtung " + dir[0] + dir[1]);
                    assertEquals(3.0, green * step, 0.6);
                }
            }
            GL20.glUniform1f(Ch03A2Support.at(p, "uGlowRadius"), 8f);
            GL20.glUniform4f(Ch03A2Support.at(p, "uGlowColor"), 0f, 0f, 1f, 1f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uBevelWidth"), 10f);
            GL20.glUniform2f(Ch03A2Support.at(p, "uLightDir"), 0f, 1f);
            GL20.glUniform4f(Ch03A2Support.at(p, "uFill"), 0.5f, 0.5f, 0.5f, 1f);
            GL20.glUniform2f(Ch03A2Support.at(p, "uLocalSize"), N, N);
            GL20.glUniform2f(Ch03A2Support.at(p, "uHalfSize"), 80f, 60f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uCorner"), 10f);
            float[] out = Ch03A2Support.draw(N, N);
            int top = 4 * ((N / 2 + 57) * N + N / 2);
            int bottom = 4 * ((N / 2 - 57) * N + N / 2);
            assertTrue(out[top] > out[bottom] + 0.5f, "Bevel hellt die lichtzugewandte Kante auf");
            assertTrue(out[4 * ((N / 2) * N + N / 2 + 95) + 2] > 0.2f, "Glow außerhalb der Bänder");
            gl.assertNoGlError();
        }
    }

    @Test
    void vectorContoursStaySharpAndSmoothAtSixteenFoldZoom() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            VectorSdfLayer layer = new VectorSdfLayer();
            layer.quadratic(0, 0, 20, 40, 40, 0);
            layer.cubic(40, 0, 30, -25, 10, 5, 0, 0);
            float zoom = 16f;
            double ox = 12;
            double oy = 12;
            double half = 0.25;
            int tex = GlPassSupport.texture(GL30.GL_RGBA32F, 2 * layer.segmentCount(), 1, GL11.GL_RGBA,
                    layer.toTexels());
            Ch03A2Support.target(N, N);
            int p = Ch03A2Support.use(VectorSdfLayer.FRAGMENT_GLSL);
            Ch03A2Support.bind(p, "uSegments", 0, tex);
            GL20.glUniform1i(Ch03A2Support.at(p, "uCount"), layer.segmentCount());
            GL20.glUniform2f(Ch03A2Support.at(p, "uOrigin"), (float) ox, (float) oy);
            GL20.glUniform1f(Ch03A2Support.at(p, "uZoom"), zoom);
            GL20.glUniform1f(Ch03A2Support.at(p, "uHalfWidth"), (float) half);
            GL20.glUniform4f(Ch03A2Support.at(p, "uStroke"), 1f, 1f, 1f, 1f);
            float[] out = Ch03A2Support.draw(N, N);
            // Dichte Referenz der quadratischen Kurve, die als einzige durch den Ausschnitt läuft.
            int samples = 40_000;
            double[] xs = new double[samples + 1];
            double[] ys = new double[samples + 1];
            for (int i = 0; i <= samples; i++) {
                double t = (double) i / samples;
                xs[i] = 40 * t;
                ys[i] = 80 * (1 - t) * t;
            }
            int edges = 0;
            for (int y = 0; y < N; y++) {
                for (int x = 0; x < N; x++) {
                    float a = out[4 * (y * N + x) + 3];
                    boolean edge = a > 0.01f && a < 0.99f;
                    if (!edge && (x % 8 != 0 || y % 8 != 0)) {
                        continue;
                    }
                    double px = ox + (x + 0.5) / zoom;
                    double py = oy + (y + 0.5) / zoom;
                    double best = Double.MAX_VALUE;
                    for (int i = 0; i <= samples; i++) {
                        best = Math.min(best, (xs[i] - px) * (xs[i] - px) + (ys[i] - py) * (ys[i] - py));
                    }
                    double expected = Math.max(0, Math.min(1, 0.5 - (Math.sqrt(best) - half) * zoom));
                    assertEquals(expected, a, 0.03, x + "/" + y);
                    edges += edge ? 1 : 0;
                }
            }
            assertTrue(edges > 100 && edges < 6 * N, "schmale Kante: " + edges);

            GL20.glUniform2f(Ch03A2Support.at(p, "uOrigin"), -10f, -30f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uZoom"), 4f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uHalfWidth"), 0f);
            GL20.glUniform4f(Ch03A2Support.at(p, "uFill"), 0f, 1f, 0f, 1f);
            float[] filled = Ch03A2Support.draw(N, N);
            assertEquals(1f, filled[4 * (160 * N + 120) + 3], 0f, "innen gefüllt");
            assertEquals(0f, filled[4 * (240 * N + 120) + 3], 0f, "außen leer");
            assertEquals(0f, filled[4 * (160 * N + 5) + 3], 0f);
            gl.assertNoGlError();
        }
    }

    @Test
    void voronoiCellsAreReproducibleAndIntactWithoutExplosion() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            float[] sprite = new float[N * N * 4];
            for (int i = 0; i < sprite.length; i++) {
                sprite[i] = (i * 31 % 251) / 250f;
            }
            int tex = GlPassSupport.texture(GL30.GL_RGBA32F, N, N, GL11.GL_RGBA, sprite);
            Ch03A2Support.target(N, N);
            int p = Ch03A2Support.use(VoronoiShatterPass.FRAGMENT_GLSL);
            Ch03A2Support.bind(p, "uSprite", 0, tex);
            GL20.glUniform1i(Ch03A2Support.at(p, "uCells"), 7);
            GL30.glUniform1ui(Ch03A2Support.at(p, "uSeed"), 99);
            assertArrayEquals(sprite, Ch03A2Support.draw(N, N), 0f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uRefract"), 0.02f);
            GL20.glUniform1f(Ch03A2Support.at(p, "uEdgeWidth"), 0.1f);
            float[] refracted = Ch03A2Support.draw(N, N);
            int bent = 0;
            for (int i = 0; i < N * N; i++) {
                bent += refracted[4 * i] != sprite[4 * i] ? 1 : 0;
            }
            assertTrue(bent > 100 && bent < N * N / 2, "nur die Kanten brechen: " + bent);
            GL20.glUniform1f(Ch03A2Support.at(p, "uRefract"), 0f);
            GL20.glUniform1i(Ch03A2Support.at(p, "uDebug"), 1);
            float[] ids = Ch03A2Support.draw(N, N);
            assertArrayEquals(ids, Ch03A2Support.draw(N, N), 0f);
            int mismatches = 0;
            for (int i = 0; i < N * N; i++) {
                int gpu = (int) ids[4 * i + 1] * 7 + (int) ids[4 * i];
                int cpu = VoronoiShatterPass.cellAt((i % N + 0.5f) / N, (i / N + 0.5f) / N, 7, 99);
                mismatches += gpu == cpu ? 0 : 1;
                assertTrue(ids[4 * i + 2] >= -1e-4f, "Kantenabstand");
            }
            assertTrue(mismatches <= N * N / 1000, "CPU/GPU: " + mismatches);
            GL20.glUniform1i(Ch03A2Support.at(p, "uDebug"), 0);
            GL20.glUniform1f(Ch03A2Support.at(p, "uExplode"), 0.4f);
            float[] shattered = Ch03A2Support.draw(N, N);
            int gaps = 0;
            for (int i = 0; i < N * N; i++) {
                gaps += shattered[4 * i + 3] == 0f ? 1 : 0;
            }
            assertTrue(gaps > 100 && gaps < N * N / 2, "Scherbenlücken: " + gaps);
            gl.assertNoGlError();
        }
    }

    @Test
    void patternsTileWithoutSeamsOverFourK() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int w = 3840;
            int h = 2160;
            int tile = 512;
            Ch03A2Support.target(w, h);
            int p = Ch03A2Support.use(ProceduralPatternFill.FRAGMENT_GLSL);
            GL20.glUniform1f(Ch03A2Support.at(p, "uTile"), tile);
            GL20.glUniform4f(Ch03A2Support.at(p, "uColorA"), 0f, 0f, 0f, 1f);
            GL20.glUniform4f(Ch03A2Support.at(p, "uColorB"), 1f, 1f, 1f, 1f);
            GL30.glUniform1ui(Ch03A2Support.at(p, "uSeed"), 3);
            for (ProceduralPatternFill.Pattern pattern : ProceduralPatternFill.Pattern.values()) {
                GL20.glUniform1i(Ch03A2Support.at(p, "uPattern"), pattern.ordinal());
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                float[] k = GlPassSupport.read(w, h, GL11.GL_RED, 1);
                float inner = 0;
                float seam = 0;
                float min = 1;
                float max = 0;
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        float v = k[y * w + x];
                        min = Math.min(min, v);
                        max = Math.max(max, v);
                        if (x >= tile) {
                            assertEquals(k[y * w + x - tile], v, 1e-5f, "periodisch in X");
                        }
                        if (y >= tile) {
                            assertEquals(k[(y - tile) * w + x], v, 1e-5f, "periodisch in Y");
                        }
                        if (x > 0) {
                            float jump = Math.abs(v - k[y * w + x - 1]);
                            seam = x % tile == 0 ? Math.max(seam, jump) : seam;
                            inner = x % tile == 0 ? inner : Math.max(inner, jump);
                        }
                        if (y > 0) {
                            float jump = Math.abs(v - k[(y - 1) * w + x]);
                            seam = y % tile == 0 ? Math.max(seam, jump) : seam;
                            inner = y % tile == 0 ? inner : Math.max(inner, jump);
                        }
                    }
                }
                System.out.printf("[#1471 GPU] %s: Naht %.4f, innen %.4f%n", pattern, seam, inner);
                assertTrue(seam <= inner + 1e-3f, pattern + " Naht " + seam + " > " + inner);
                assertFalse(max - min < 0.2f, pattern + " ohne Muster");
            }
            gl.assertNoGlError();
        }
    }
}
