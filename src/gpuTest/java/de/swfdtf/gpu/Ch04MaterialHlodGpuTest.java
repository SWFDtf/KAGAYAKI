package de.swfdtf.gpu;

import de.swfdtf.graphics.LayeredPbr;
import de.swfdtf.graphics.ReversedZDepth;
import de.swfdtf.world.HlodProxyBuilder;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GPU-Belege für {@code #1654} und {@code #1656}; Fähigkeitsprobe für {@code #1625}. */
class Ch04MaterialHlodGpuTest {

    private static final int STRIP = 256;

    @Test
    void layeredShaderShowsNarrowCoatPeakOnBroadLobeAndMatchesCpu() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            String fragment = "#version 330 core\n" + LayeredPbr.GLSL + """
                    out vec4 color;
                    void main() {
                        // ohne Winkelfunktionen: die GPU-sin/cos sind für diese schmale Keule zu ungenau
                        float t = (gl_FragCoord.x / 256.0 - 0.5) * 1.6;
                        vec3 v = vec3(-0.29552021, 0.0, 0.95533649);
                        vec3 l = normalize(vec3(0.30933625 + t, 0.0, 1.0));
                        color = vec4(layeredBrdf(vec3(0.0, 0.0, 1.0), v, l, vec3(0.8), 0.55, 1.0, 1.0, 0.08,
                                vec3(0.0), 0.0, 0.0, 1.3, 0.0), 1.0);
                    }
                    """;
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA32F, STRIP, 1, GL11.GL_RGBA, null), STRIP, 1);
            GL20.glUseProgram(program);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            float[] px = GlPassSupport.read(STRIP, 1, GL11.GL_RGBA, 4);
            gl.assertNoGlError();
            LayeredPbr.Layers layers = new LayeredPbr.Layers(1, 0.08f, 0, 0, 0, 0, 0, 1.3f, 0);
            double peak = 0;
            for (int i = 0; i < STRIP; i++) {
                double t = ((i + 0.5) / STRIP - 0.5) * 1.6;
                double[] cpu = LayeredPbr.shade(new double[] {0, 0, 1},
                        new double[] {-0.29552021, 0, 0.95533649},
                        new double[] {(0.30933625 + t) / Math.hypot(0.30933625 + t, 1), 0,
                                1 / Math.hypot(0.30933625 + t, 1)},
                        new double[] {0.8, 0.8, 0.8}, 0.55, 1.0, layers);
                assertEquals(cpu[0], px[i * 4], 0.01 + 0.05 * cpu[0]);
                peak = Math.max(peak, px[i * 4]);
            }
            int aboveHalf = 0;
            for (int i = 0; i < STRIP; i++) {
                aboveHalf += px[i * 4] > peak / 2 ? 1 : 0;
            }
            assertTrue(aboveHalf < STRIP / 10, "schmale Lackkeule: " + aboveHalf);
            float shoulder = px[(STRIP * 3 / 4) * 4];
            assertTrue(shoulder > 0.2 && peak > 20 * shoulder, "breite Basis: " + shoulder + " von " + peak);
        }
    }

    @Test
    void allLayersMatchCpuReference() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            String fragment = "#version 330 core\n" + LayeredPbr.GLSL + """
                    out vec4 color;
                    void main() {
                        float t = (gl_FragCoord.x / 64.0 - 0.5) * 1.6;
                        vec3 v = vec3(-0.29552021, 0.0, 0.95533649);
                        vec3 l = normalize(vec3(t, 0.2, 1.0));
                        color = vec4(layeredBrdf(vec3(0.0, 0.0, 1.0), v, l, vec3(0.5, 0.4, 0.3), 0.5, 0.0, 0.5,
                                0.4, vec3(0.3, 0.2, 0.1), 0.6, 1.0, 2.0, 400.0), 1.0);
                    }
                    """;
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA32F, 64, 1, GL11.GL_RGBA, null), 64, 1);
            GL20.glUseProgram(program);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            float[] px = GlPassSupport.read(64, 1, GL11.GL_RGBA, 4);
            gl.assertNoGlError();
            LayeredPbr.Layers layers = new LayeredPbr.Layers(0.5f, 0.4f, 0.3f, 0.2f, 0.1f, 0.6f, 1f, 2f, 400f);
            for (int i = 0; i < 64; i++) {
                double t = ((i + 0.5) / 64 - 0.5) * 1.6;
                double len = Math.sqrt(t * t + 1.04);
                double[] cpu = LayeredPbr.shade(new double[] {0, 0, 1}, new double[] {-0.29552021, 0, 0.95533649},
                        new double[] {t / len, 0.2 / len, 1 / len}, new double[] {0.5, 0.4, 0.3}, 0.5, 0.0, layers);
                for (int c = 0; c < 3; c++) {
                    assertEquals(cpu[c], px[i * 4 + c], 0.005 + 0.02 * cpu[c], "Pixel " + i + " Kanal " + c);
                }
            }
        }
    }

    @Test
    void villageClusterSubmitsOneDrawInsteadOf180Beyond120Meters() {
        HlodProxyBuilder.SourceMesh quad = new HlodProxyBuilder.SourceMesh(
                new float[] {0, 0, 0, 1, 0, 0, 1, 1, 0, 0, 1, 0},
                new float[] {0, 0, 1, 0, 1, 1, 0, 1}, new int[] {0, 1, 2, 0, 2, 3});
        List<HlodProxyBuilder.Instance> props = new ArrayList<>();
        for (int i = 0; i < 180; i++) {
            props.add(new HlodProxyBuilder.Instance(quad, new Matrix4f().translation((i % 15) * 2f, (i / 15) * 2f, 0),
                    new HlodProxyBuilder.Texture(2, 2, new int[] {-1, -1, -1, -1})));
        }
        HlodProxyBuilder.Proxy proxy = HlodProxyBuilder.build(props, 1.0);
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int program = GlPassSupport.program("""
                    #version 330 core
                    layout(location = 0) in vec3 position;
                    uniform vec2 offset;
                    void main() {
                        gl_Position = vec4((position.xy + offset) / vec2(15.0, 12.0) - 1.0, 0.0, 1.0);
                    }
                    """, """
                    #version 330 core
                    out vec4 color;
                    void main() {
                        color = vec4(1.0);
                    }
                    """);
            GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA16F, 120, 96, GL11.GL_RGBA, null), 120, 96);
            GL20.glUseProgram(program);
            int offset = GL20.glGetUniformLocation(program, "offset");
            int prop = vao(quad.positions(), quad.indices());
            int merged = vao(proxy.positions(), proxy.indices());
            float[][] images = new float[2][];
            int[] draws = new int[2];
            double[] distances = {119.0, 121.0};
            for (int k = 0; k < 2; k++) {
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                if (HlodProxyBuilder.drawCalls(props.size(), distances[k], 120.0) == 1) {
                    GL30.glBindVertexArray(merged);
                    GL20.glUniform2f(offset, 0, 0);
                    GL11.glDrawElements(GL11.GL_TRIANGLES, proxy.indices().length, GL11.GL_UNSIGNED_INT, 0L);
                    draws[k]++;
                } else {
                    GL30.glBindVertexArray(prop);
                    for (int i = 0; i < 180; i++) {
                        GL20.glUniform2f(offset, (i % 15) * 2f, (i / 15) * 2f);
                        GL11.glDrawElements(GL11.GL_TRIANGLES, 6, GL11.GL_UNSIGNED_INT, 0L);
                        draws[k]++;
                    }
                }
                images[k] = GlPassSupport.read(120, 96, GL11.GL_RGBA, 4);
            }
            gl.assertNoGlError();
            assertEquals(180, draws[0]);
            assertEquals(1, draws[1]);
            int differing = 0;
            for (int i = 0; i < images[0].length; i += 4) {
                differing += images[0][i] != images[1][i] ? 1 : 0;
            }
            assertEquals(0, differing, "Proxy deckt dieselben Pixel ab");
            System.out.println("glClipControl verfügbar: " + ReversedZDepth.LwjglBackend.isSupported());
        }
    }

    private static int vao(float[] positions, int[] indices) {
        int vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, GL15.glGenBuffers());
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, positions, GL15.GL_STATIC_DRAW);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 0, 0L);
        GL20.glEnableVertexAttribArray(0);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, GL15.glGenBuffers());
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indices, GL15.GL_STATIC_DRAW);
        return vao;
    }
}
