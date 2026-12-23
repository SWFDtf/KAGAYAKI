package de.swfdtf.gpu;

import de.swfdtf.graphics.HexagonBokehPass;
import de.swfdtf.graphics.SpritePolygonPacker;
import de.swfdtf.graphics.TemporalBlueNoisePass;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GL-Akzeptanz zu {@code #1491}, {@code #1496} und {@code #1497}. */
class Ch03MeshBokehNoiseGpuTest {

    private static final int S = 64;

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void polygonMeshesCutOverdrawOfTwentySpritesWithoutLosingPixels() {
        String vertex = """
                #version 330 core
                layout(location = 0) in vec2 aPos;
                void main() {
                    gl_Position = vec4(aPos / 64.0 * 2.0 - 1.0, 0.0, 1.0);
                }
                """;
        String fragment = """
                #version 330 core
                out vec4 c;
                void main() {
                    c = vec4(1.0);
                }
                """;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, S, S, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, S, S);
            GL20.glUseProgram(GlPassSupport.program(vertex, fragment));
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, GL15.glGenBuffers());
            GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 8, 0L);
            GL20.glEnableVertexAttribArray(0);
            long full = 0;
            long concave = 0;
            long convex = 0;
            for (int n = 0; n < 20; n++) {
                byte[] alpha = sprite(n);
                full += draw(new float[] {0, 0, S, 0, S, S, 0, 0, S, S, 0, S});
                SpritePolygonPacker.Mesh hull = SpritePolygonPacker.convex(alpha, S, S, 0);
                convex += draw(expand(hull));
                assertCovers(alpha);
                SpritePolygonPacker.Mesh tight = SpritePolygonPacker.concave(alpha, S, S, 0, 4);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                concave += draw(expand(tight));
                assertCovers(alpha);
            }
            assertEquals(20L * S * S, full);
            assertTrue(concave <= full * 0.55, "konkav " + concave + " von " + full);
            assertTrue(convex < full, "konvex " + convex);
            gl.assertNoGlError();
        }
    }

    private static void assertCovers(byte[] alpha) {
        float[] out = GlPassSupport.read(S, S, GL11.GL_RED, 1);
        for (int i = 0; i < alpha.length; i++) {
            if (alpha[i] != 0) {
                assertEquals(1f, out[i], "deckendes Pixel verloren: " + i);
            }
        }
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
    }

    private static float[] expand(SpritePolygonPacker.Mesh mesh) {
        float[] out = new float[mesh.indices().length * 2];
        for (int i = 0; i < mesh.indices().length; i++) {
            out[i * 2] = mesh.vertices()[mesh.indices()[i] * 2];
            out[i * 2 + 1] = mesh.vertices()[mesh.indices()[i] * 2 + 1];
        }
        return out;
    }

    private static long draw(float[] triangles) {
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, triangles, GL15.GL_STREAM_DRAW);
        int query = GL15.glGenQueries();
        GL15.glBeginQuery(GL15.GL_SAMPLES_PASSED, query);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, triangles.length / 2);
        GL15.glEndQuery(GL15.GL_SAMPLES_PASSED);
        long samples = GL33.glGetQueryObjecti64(query, GL15.GL_QUERY_RESULT);
        GL15.glDeleteQueries(query);
        return samples;
    }

    /** Figuren mit transparentem Rand: Scheiben, Ringe, Sterne, L-Formen und Schrägbalken. */
    private static byte[] sprite(int n) {
        byte[] alpha = new byte[S * S];
        double size = 20 + n % 4 * 3;
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                double dx = x - 31.5;
                double dy = y - 31.5;
                double r = Math.hypot(dx, dy);
                boolean opaque = switch (n % 5) {
                    case 0 -> r < size;
                    case 1 -> r < size + 4 && r > size - 4;
                    case 2 -> r < size * (0.6 + 0.4 * Math.cos(5 * Math.atan2(dy, dx)));
                    case 3 -> x > 10 && y > 10 && x < 54 && y < 54 && (x < 20 || y < 20);
                    default -> Math.abs(dx - dy) < 7 && Math.abs(dx) < size;
                };
                alpha[y * S + x] = (byte) (opaque ? 255 : 0);
            }
        }
        return alpha;
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void singleHdrPixelBecomesFilledHexagonDisc() {
        int centre = 40;
        int size = 81;
        float radius = 20f;
        float[] pixels = new float[size * size * 4];
        pixels[(centre * size + centre) * 4] = 5000f;
        try (GlTestContext gl = GlTestContext.create(64, 64); HexagonBokehPass pass = new HexagonBokehPass()) {
            int source = GlPassSupport.texture(GL30.GL_RGBA32F, size, size, GL11.GL_RGBA, pixels);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, size, size, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(target, size, size);
            pass.render(source, fbo, size, size, radius, HexagonBokehPass.Aperture.HEXAGON);
            float[] out = GlPassSupport.read(size, size, GL11.GL_RGBA, 4);
            float level = out[(centre * size + centre) * 4];
            double energy = 0;
            int errors = 0;
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    float v = out[(y * size + x) * 4];
                    energy += v;
                    double edge = hexagonDistance(x - centre, y - centre, radius);
                    if (edge < -0.75) {
                        assertEquals(level, v, level * 1e-5f, "Loch in der Scheibe bei " + x + "," + y);
                    } else if (edge > 0.75) {
                        assertEquals(0f, v, "Licht außerhalb bei " + x + "," + y);
                    } else if ((v > 0) != (edge <= 0)) {
                        errors++;
                    }
                }
            }
            assertEquals(5000, energy, 0.5, "energieerhaltend");
            assertTrue(errors <= 24, "Kantenabweichungen: " + errors);
            for (int k = 0; k < 6; k++) {
                int x = centre + (int) Math.round(Math.cos(k * Math.PI / 3) * (radius - 1.2));
                int y = centre + (int) Math.round(Math.sin(k * Math.PI / 3) * (radius - 1.2));
                assertTrue(out[(y * size + x) * 4] > 0, "Ecke " + k);
                int mx = centre + (int) Math.round(Math.cos(k * Math.PI / 3 + Math.PI / 6) * (radius - 1.2));
                int my = centre + (int) Math.round(Math.sin(k * Math.PI / 3 + Math.PI / 6) * (radius - 1.2));
                assertEquals(0f, out[(my * size + mx) * 4], "zwischen den Ecken flach: " + k);
            }
            pass.render(source, fbo, size, size, radius, HexagonBokehPass.Aperture.CIRCLE);
            float[] disc = GlPassSupport.read(size, size, GL11.GL_RGBA, 4);
            assertTrue(disc[((centre + 19) * size + centre) * 4] > 0, "Kreis reicht oben bis r");
            gl.assertNoGlError();
        }
    }

    /** Vorzeichenbehafteter Abstand zum idealen Sechseck aus sechs Ecken (negativ = innen). */
    private static double hexagonDistance(double x, double y, double r) {
        double worst = -1e9;
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3 + Math.PI / 6;
            worst = Math.max(worst, x * Math.cos(a) + y * Math.sin(a) - r * Math.cos(Math.PI / 6));
        }
        return worst;
    }

    @Test
    @Timeout(value = 120, unit = TimeUnit.SECONDS)
    void ditherResidualSpectrumIsHighPassWithoutPeaks() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
             TemporalBlueNoisePass pass = new TemporalBlueNoisePass()) {
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, S, S, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(target, S, S);
            float[] mean = new float[S * S];
            for (float value : new float[] {0.1f, 0.3f, 0.5f, 0.77f}) {
                float[] flat = new float[S * S * 4];
                Arrays.fill(flat, value);
                int source = GlPassSupport.texture(GL30.GL_RGBA32F, S, S, GL11.GL_RGBA, flat);
                for (int frame : new int[] {0, 1, 7, 16, 33}) {
                    pass.render(source, fbo, S, S, 2, frame);
                    float[] out = GlPassSupport.read(S, S, GL11.GL_RGBA, 4);
                    double[] residual = new double[S * S];
                    double sum = 0;
                    for (int i = 0; i < residual.length; i++) {
                        residual[i] = out[i * 4] - value;
                        sum += out[i * 4 + 3];
                    }
                    assertEquals(value, sum / residual.length, 0.01, "Alpha im Mittel erhalten");
                    assertSpectrum(residual, value + " Frame " + frame);
                }
            }
            float[] flat = new float[S * S * 4];
            Arrays.fill(flat, 0.3f);
            int source = GlPassSupport.texture(GL30.GL_RGBA32F, S, S, GL11.GL_RGBA, flat);
            for (int frame = 0; frame < 64; frame++) {
                pass.render(source, fbo, S, S, 2, frame);
                float[] out = GlPassSupport.read(S, S, GL11.GL_RGBA, 4);
                for (int i = 0; i < mean.length; i++) {
                    mean[i] += out[i * 4] / 64;
                }
            }
            for (float m : mean) {
                assertTrue(m > 0f && m < 1f, "jedes Pixel wechselt über die Zeit: " + m);
            }
            double total = 0;
            for (float m : mean) {
                total += m;
            }
            assertEquals(0.3, total / mean.length, 0.01, "zeitliches Mittel");
            gl.assertNoGlError();
        }
    }

    private static void assertSpectrum(double[] residual, String label) {
        double[] cos = new double[S];
        double[] sin = new double[S];
        for (int i = 0; i < S; i++) {
            cos[i] = Math.cos(2 * Math.PI * i / S);
            sin[i] = Math.sin(2 * Math.PI * i / S);
        }
        double low = 0;
        double high = 0;
        double total = 0;
        double peak = 0;
        int lowCount = 0;
        int highCount = 0;
        for (int v = 0; v < S; v++) {
            for (int u = 0; u < S; u++) {
                if (u == 0 && v == 0) {
                    continue;
                }
                double re = 0;
                double im = 0;
                for (int i = 0; i < S * S; i++) {
                    int k = (u * (i % S) + v * (i / S)) % S;
                    re += residual[i] * cos[k];
                    im += residual[i] * sin[k];
                }
                double power = re * re + im * im;
                double radius = Math.hypot(Math.min(u, S - u), Math.min(v, S - v));
                total += power;
                peak = Math.max(peak, power);
                if (radius < 8) {
                    low += power;
                    lowCount++;
                } else if (radius > 20) {
                    high += power;
                    highCount++;
                }
            }
        }
        double lowRatio = (low / lowCount) / (high / highCount);
        double peakRatio = peak / (total / (S * S - 1));
        assertTrue(lowRatio < 0.3, label + ": Tiefpassanteil " + lowRatio);
        assertTrue(peakRatio < 12, label + ": Spitze " + peakRatio);
    }
}
