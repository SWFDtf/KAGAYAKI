package de.swfdtf.gpu;

import de.swfdtf.graphics.DdgiProbeGrid;
import de.swfdtf.graphics.LightPropagationVolume;
import de.swfdtf.graphics.ScreenSpaceGiPass;
import de.swfdtf.graphics.ShaderProgram;
import de.swfdtf.graphics.VolumetricCloudPass;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1712}–{@code #1715} auf echter GPU. */
class Ch04A4LightingGpuTest {

    private static float[] read(int fbo, int w, int h) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        return GlPassSupport.read(w, h, GL11.GL_RGBA, 4);
    }

    private static int target(int w, int h) {
        return GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA16F, w, h, GL11.GL_RGBA, null), w, h);
    }

    private static DdgiProbeGrid.Box box(float x0, float y0, float z0, float x1, float y1, float z1) {
        return new DdgiProbeGrid.Box(new Vector3f(x0, y0, z0), new Vector3f(x1, y1, z1),
                new Vector3f(0.8f, 0.8f, 0.8f));
    }

    /** Sonniger Hof (x &gt; 0,15), 15-cm-Wand, geschlossener Keller (x &lt; 0). */
    private static List<DdgiProbeGrid.Box> house() {
        return List.of(box(0, -1, -4, 0.15f, 3, 4), box(-5, -1, -4, 6, 0, 4), box(-5, 2.5f, -4, 0.15f, 3, 4),
                box(-5, -1, -4, -4, 3, 4), box(-5, -1, -4, 0, 3, -3), box(-5, -1, 3, 0, 3, 4));
    }

    @Test
    void ddgiShowsNoLeakThroughThinWall() {
        String fs = "#version 330 core\n" + DdgiProbeGrid.GLSL + """
                uniform int uSide;
                out vec4 c;
                void main() {
                    vec2 g = gl_FragCoord.xy / 64.0;
                    vec3 p = vec3(uSide == 0 ? -0.001 : 0.151, 0.05 + g.y * 2.3, g.x * 4.0 - 2.0);
                    c = vec4(ddgi(p, vec3(uSide == 0 ? -1.0 : 1.0, 0.0, 0.0)), 1.0);
                }
                """;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int fbo = target(64, 64);
            ShaderProgram program = new ShaderProgram("""
                    #version 330 core
                    void main() {
                        gl_Position = vec4(vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0, 0.0, 1.0);
                    }
                    """, fs);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            for (float offset : new float[] {0, 0.17f, 0.43f, 0.71f}) {
                DdgiProbeGrid grid = new DdgiProbeGrid(new Vector3f(-2.5f + offset, 0.3f, -2.5f), 1, 6, 3, 6);
                grid.update(house(), new Vector3f(0.5f, 1, 0.2f), new Vector3f(3, 3, 3), new Vector3f(0.5f, 0.6f, 0.9f),
                        1024);
                program.bind();
                int[] tex = grid.bind(program);
                float[][] side = new float[2][];
                for (int s = 0; s < 2; s++) {
                    program.setUniformInt("uSide", s);
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                    GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                    side[s] = read(fbo, 64, 64);
                }
                float cellar = 0;
                float yard = 0;
                for (int i = 0; i < side[0].length; i += 4) {
                    cellar = Math.max(cellar, side[0][i] + side[0][i + 1] + side[0][i + 2]);
                    yard += side[1][i];
                }
                assertEquals(0f, cellar, 0f, "0 Lichtdurchschlag bei Versatz " + offset);
                assertTrue(yard / 4096 > 0.1f, "Hof bleibt beleuchtet: " + yard / 4096);
                assertEquals(0f, grid.sample(new Vector3f(-0.001f, 1, 0), new Vector3f(-1, 0, 0)).length(), 0f);
                GL11.glDeleteTextures(tex);
            }
            gl.assertNoGlError();
            program.dispose();
        }
    }

    @Test
    void redStainedGlassTintsWhiteWallAtRuntime() {
        String fs = "#version 330 core\n" + LightPropagationVolume.GLSL + """
                out vec4 c;
                void main() {
                    vec2 g = gl_FragCoord.xy / 32.0;
                    vec3 wallPoint = vec3(0.05, g.y * 2.0 + 0.5, g.x * 1.5 + 0.1);
                    c = vec4(vec3(0.9) * lpv(wallPoint, vec3(1.0, 0.0, 0.0)), 1.0);
                }
                """;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int fbo = target(32, 32);
            ShaderProgram program = new ShaderProgram("""
                    #version 330 core
                    void main() {
                        gl_Position = vec4(vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0, 0.0, 1.0);
                    }
                    """, fs);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            program.bind();
            LightPropagationVolume lpv = new LightPropagationVolume(new Vector3f(), 0.25f, 16);
            float[][] sums = new float[2][3];
            Vector3f[] glass = {new Vector3f(0.9f, 0.08f, 0.05f), new Vector3f(0.9f, 0.9f, 0.9f)};
            for (int g = 0; g < 2; g++) {
                // Fenster in der Stirnwand z = 0, direkt neben der Stuckwand x = 0.
                lpv.update(LightPropagationVolume.window(new Vector3f(0.3f, 0.8f, 0), new Vector3f(1, 0, 0),
                        new Vector3f(0, 1.4f, 0), new Vector3f(0, 0, 1), new Vector3f(4, 4, 4), glass[g], 8), 12);
                int[] tex = lpv.upload(program);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                float[] px = read(fbo, 32, 32);
                for (int i = 0; i < px.length; i++) {
                    if (i % 4 < 3) {
                        sums[g][i % 4] += px[i] / 1024;
                    }
                }
                GL11.glDeleteTextures(tex);
            }
            assertTrue(sums[0][0] > 0.02f, "sichtbar: " + sums[0][0]);
            assertTrue(sums[0][0] > 4 * sums[0][1], "rötlich: " + Arrays.toString(sums[0]));
            assertEquals(sums[1][0], sums[1][1], 1e-5f, "Klarglas bleibt neutral");
            gl.assertNoGlError();
            program.dispose();
        }
    }

    @Test
    void ssgiTransfersColourBetweenNearbySurfacesWithinBudget() {
        int w = 1920;
        int h = 1080;
        float[] pos = new float[w * h * 4];
        float[] nrm = new float[w * h * 4];
        float[] col = new float[w * h * 4];
        Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(60), (float) w / h, 0.1f, 50);
        float tan = (float) Math.tan(Math.toRadians(30));
        // Boden y = -1 (unbeleuchtet) und rote Wand x = 1,2.
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float dx = ((x + 0.5f) / w * 2 - 1) * tan * w / h;
                float dy = ((y + 0.5f) / h * 2 - 1) * tan;
                float floor = dy < 0 ? -1 / dy : 100;
                float wall = dx > 0 ? 1.2f / dx : 100;
                boolean onWall = wall < floor && wall * dy < 0.8f && wall < 8;
                float t = onWall ? wall : floor;
                int i = (y * w + x) * 4;
                if (t < 8) {
                    pos[i] = dx * t;
                    pos[i + 1] = dy * t;
                    pos[i + 2] = -t;
                    nrm[i] = onWall ? -1 : 0;
                    nrm[i + 1] = onWall ? 0 : 1;
                    col[i] = onWall ? 1 : 0;
                }
            }
        }
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int p = GlPassSupport.texture(GL30.GL_RGBA32F, w, h, GL11.GL_RGBA, pos);
            int n = GlPassSupport.texture(GL30.GL_RGBA16F, w, h, GL11.GL_RGBA, nrm);
            int c = GlPassSupport.texture(GL30.GL_RGBA16F, w, h, GL11.GL_RGBA, col);
            int fbo = target(w, h);
            try (ScreenSpaceGiPass pass = new ScreenSpaceGiPass(w, h)) {
                long[] times = new long[60];
                for (int f = 0; f < 64 + times.length; f++) {
                    if (f < 64) {
                        pass.render(p, n, c, proj, proj, fbo);
                    } else {
                        times[f - 64] = gl.gpuTimeNanos(() -> pass.render(p, n, c, proj, proj, fbo));
                    }
                }
                Arrays.sort(times);
                double ms = times[times.length / 2] / 1e6;
                float[] out = read(fbo, w, h);
                System.out.println("[#1715] " + gl.renderer() + " SSGI 1080p Median " + ms + " ms");
                for (float[] probe : new float[][] {{0.7f, -3.5f}, {0, -3.5f}}) {
                    double got = 0;
                    int count = 0;
                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            int i = (y * w + x) * 4;
                            if (nrm[i + 1] == 1 && Math.hypot(pos[i] - probe[0], pos[i + 2] - probe[1]) < 0.1) {
                                got += out[i];
                                count++;
                                assertEquals(0f, out[i + 1], 1e-4f, "keine Fremdfarbe");
                            }
                        }
                    }
                    got /= count;
                    double expected = reference(probe[0], probe[1]);
                    System.out.println("[#1715] x=" + probe[0] + " SSGI " + got + " Referenz " + expected);
                    assertEquals(expected, got, expected * 0.35, "Farbübertragung bei x=" + probe[0]);
                }
                assertTrue(ms < 1.5, "Pass " + ms + " ms");
            }
            gl.assertNoGlError();
        }
    }

    /** Unabhängige Monte-Carlo-Referenz: Anteil kosinusverteilter Strahlen, die die Wand binnen 3 m treffen. */
    private static double reference(double px, double pz) {
        Random rnd = new Random(3);
        int hits = 0;
        int rays = 400_000;
        for (int i = 0; i < rays; i++) {
            double u = rnd.nextDouble();
            double phi = rnd.nextDouble() * 2 * Math.PI;
            double dx = Math.sqrt(u) * Math.cos(phi);
            double dz = Math.sqrt(u) * Math.sin(phi);
            double dy = Math.sqrt(1 - u);
            double t = dx > 0 ? (1.2 - px) / dx : -1;
            if (t > 0 && t < 3 && -1 + dy * t < 0.8 && -(pz + dz * t) < 8) {
                hits++;
            }
        }
        return (double) hits / rays;
    }

    @Test
    void cloudPassStaysInBudgetWithSoftMovingGroundShadows() {
        int w = 1920;
        int h = 1080;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int fbo = target(w, h);
            Vector3f f = new Vector3f(0, 0.35f, -1).normalize();
            Vector3f r = new Vector3f(1, 0, 0);
            VolumetricCloudPass.View view = new VolumetricCloudPass.View(new Vector3f(), f, r,
                    new Vector3f(r).cross(f), 0.577f);
            Vector3f sun = new Vector3f(0.2f, 0.8f, -0.55f);
            try (VolumetricCloudPass pass = new VolumetricCloudPass(w, h, 5)) {
                long[] times = new long[64];
                for (int i = 0; i < 16; i++) {
                    pass.render(view, sun, 0, 0, fbo);
                }
                for (int i = 0; i < times.length; i++) {
                    float wind = i;
                    times[i] = gl.gpuTimeNanos(() -> pass.render(view, sun, wind, 0, fbo));
                }
                Arrays.sort(times);
                double ms = times[times.length / 2] / 1e6;
                System.out.println("[#1712] " + gl.renderer() + " Wolken 1080p Median " + ms + " ms");
                float[] sky = read(fbo, w, h);
                List<Float> values = new ArrayList<>();
                for (int i = 4 * w * h / 2; i < sky.length; i += 401 * 4) {
                    values.add(sky[i]);
                }
                assertTrue(values.stream().mapToDouble(v -> v).max().orElse(0)
                        - values.stream().mapToDouble(v -> v).min().orElse(0) > 0.1, "Wolken sichtbar");
                pass.render(view, sun, 0, 0, fbo);
                float[] before = texture(pass.shadowTexture());
                // Wind um 8 Texel: die Schatten wandern mit.
                pass.render(view, sun, 8 * VolumetricCloudPass.SHADOW_EXTENT / VolumetricCloudPass.SHADOW_SIZE, 0, fbo);
                float[] after = texture(pass.shadowTexture());
                int n = VolumetricCloudPass.SHADOW_SIZE;
                float min = 1;
                float max = 0;
                float step = 0;
                double shifted = 0;
                double still = 0;
                for (int y = 0; y < n; y++) {
                    for (int x = 0; x < n - 8; x++) {
                        int i = (y * n + x) * 4;
                        min = Math.min(min, before[i]);
                        max = Math.max(max, before[i]);
                        step = Math.max(step, Math.abs(before[i + 4] - before[i]));
                        shifted += Math.abs(after[i] - before[i + 32]);
                        still += Math.abs(after[i] - before[i]);
                    }
                }
                System.out.println("[#1712] Schatten " + min + ".." + max + " maxStufe " + step);
                assertTrue(max - min > 0.3f, "Schatten vorhanden");
                assertTrue(step < 0.25f, "weich: " + step);
                assertTrue(shifted < still * 0.1, "wandern: " + shifted + " vs " + still);
                assertTrue(ms < 1.5, "Pass " + ms + " ms");
            }
            gl.assertNoGlError();
        }
    }

    private static float[] texture(int tex) {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        float[] out = new float[VolumetricCloudPass.SHADOW_SIZE * VolumetricCloudPass.SHADOW_SIZE * 4];
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_FLOAT, out);
        return out;
    }
}
