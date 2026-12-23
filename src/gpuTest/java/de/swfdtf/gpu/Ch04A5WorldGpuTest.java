package de.swfdtf.gpu;

import de.swfdtf.graphics.GerstnerOcean;
import de.swfdtf.graphics.GrassBendMap;
import de.swfdtf.graphics.GrassFieldPass;
import de.swfdtf.graphics.MultiViewRenderer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch04A5WorldGpuTest {

    private static final String DUMMY = """
            #version 330 core
            out vec4 c;
            void main() { c = vec4(1.0); }
            """;

    private static GlTestContext context;

    @BeforeAll
    static void open() {
        context = GlTestContext.create(64, 64);
    }

    @AfterAll
    static void close() {
        context.close();
    }

    private static int vertexArray(float[] data, int size, int divisor) {
        int vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        int vbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, size, GL11.GL_FLOAT, false, size * 4, 0);
        GL33.glVertexAttribDivisor(0, divisor);
        return vao;
    }

    private static float[] capture(int floats, Runnable draw) {
        int buffer = GL15.glGenBuffers();
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, buffer);
        GL15.glBufferData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, floats * 4L, GL15.GL_STREAM_READ);
        GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBeginTransformFeedback(GL11.GL_POINTS);
        draw.run();
        GL30.glEndTransformFeedback();
        GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
        float[] out = new float[floats];
        GL15.glGetBufferSubData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, out);
        GL15.glDeleteBuffers(buffer);
        return out;
    }

    @Test
    void cpuWaveHeightMatchesVertexShader() {
        GerstnerOcean calm = new GerstnerOcean(List.of(
                new GerstnerOcean.Wave(1, 0.3, 0.4, 9, 0.9),
                new GerstnerOcean.Wave(-0.2, 1, 0.2, 4, 0.8),
                new GerstnerOcean.Wave(0.7, -0.7, 0.08, 2, 0.6)));
        GerstnerOcean steep = new GerstnerOcean(List.of(new GerstnerOcean.Wave(1, 0, 0.5, 4, 2.5)));
        float[] grid = new float[800];
        for (int i = 0; i < 400; i++) {
            grid[i * 2] = (i % 20) * 0.77f;
            grid[i * 2 + 1] = (i / 20) * 0.61f;
        }
        int program = GlPassSupport.program(GerstnerOcean.VERTEX_GLSL, DUMMY, "vWorld", "vFoam");
        GL20.glUseProgram(program);
        vertexArray(grid, 2, 0);
        for (double time : new double[] {0, 3.7, 1234.5}) {
            calm.apply(program, time);
            float[] out = capture(1600, () -> GL11.glDrawArrays(GL11.GL_POINTS, 0, 400));
            double moved = 0;
            for (int i = 0; i < 400; i++) {
                assertEquals(out[i * 4 + 1], calm.sampleWaveHeight(out[i * 4], out[i * 4 + 2], time), 2e-4);
                moved = Math.max(moved, Math.abs(out[i * 4] - grid[i * 2]));
            }
            assertTrue(moved > 0.3, "Horizontalverschiebung vorhanden");
        }
        steep.apply(program, 0);
        float[] out = capture(1600, () -> GL11.glDrawArrays(GL11.GL_POINTS, 0, 400));
        int foam = 0;
        for (int i = 0; i < 400; i++) {
            double j = steep.jacobian(grid[i * 2], grid[i * 2 + 1], 0);
            assertEquals(Math.max(0, Math.min(1, -j * 4)), out[i * 4 + 3], 1e-3);
            foam += out[i * 4 + 3] > 0 ? 1 : 0;
        }
        assertTrue(foam > 0 && foam < 400, "Schaum nur an Kämmen: " + foam);
        context.assertNoGlError();
    }

    @Test
    void walkingThroughGrassBendsRadiallyAndSpringsBack() {
        GrassBendMap map = new GrassBendMap(128, 16);
        try (GrassFieldPass field = new GrassFieldPass(40_000, 16, 1)) {
            int target = GlPassSupport.texture(GL11.GL_RGBA8, 64, 64, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, 64, 64);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            float[] topDown = {0.125f, 0, 0, 0, 0, 0, 0, 0, 0, 0.125f, 0, 0, -1, -1, 0, 1};
            field.render(map, topDown, 0, 0.1f);
            float[] pixels = GlPassSupport.read(64, 64, GL11.GL_RGBA, 4);
            int green = 0;
            for (int i = 1; i < pixels.length; i += 4) {
                green += pixels[i] > 0.2f ? 1 : 0;
            }
            assertTrue(green > 300, "Halme sichtbar: " + green);
        }
        float[][] around = {{8.5f, 8}, {7.5f, 8}, {8, 8.5f}, {8, 7.5f}};
        float[] blades = new float[16];
        for (int i = 0; i < 4; i++) {
            blades[i * 4] = around[i][0];
            blades[i * 4 + 1] = around[i][1];
            blades[i * 4 + 2] = 0.5f;
        }
        int program = GlPassSupport.program(GrassFieldPass.VERTEX_GLSL, DUMMY, "vWorld");
        GL20.glUseProgram(program);
        vertexArray(blades, 4, 1);
        int bend = GlPassSupport.texture(GL30.GL_RG32F, 128, 128, GL30.GL_RG, new float[128 * 128 * 2]);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uBend"), 0);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uSize"), 16);
        float[] rest = tips(map, bend);
        map.press(8, 8, 1.5);
        float[] pressed = tips(map, bend);
        for (int f = 0; f < 18; f++) {
            map.update(1.0 / 60);
        }
        float[] early = tips(map, bend);
        for (int f = 18; f < 72; f++) {
            map.update(1.0 / 60);
        }
        float[] late = tips(map, bend);
        for (int i = 0; i < 4; i++) {
            double rx = around[i][0] - 8;
            double rz = around[i][1] - 8;
            double push = ((pressed[i * 3] - rest[i * 3]) * rx + (pressed[i * 3 + 2] - rest[i * 3 + 2]) * rz) / 0.5;
            assertTrue(push > 0.2, "radial weg: " + push);
            double first = offset(pressed, rest, i);
            double middle = offset(early, rest, i);
            assertTrue(middle < first && middle > 0.1 * first, "gedämpft unterwegs: " + middle + "/" + first);
            assertTrue(offset(late, rest, i) < 0.03 * first, "nach 1,2 s zurück: " + offset(late, rest, i));
        }
        context.assertNoGlError();
    }

    private static double offset(float[] a, float[] b, int i) {
        double x = a[i * 3] - b[i * 3];
        double y = a[i * 3 + 1] - b[i * 3 + 1];
        double z = a[i * 3 + 2] - b[i * 3 + 2];
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** Spitzen der vier Halme (Vertex 10 von 12). */
    private static float[] tips(GrassBendMap map, int bendTexture) {
        float[] data = new float[128 * 128 * 2];
        for (int j = 0; j < 128; j++) {
            for (int i = 0; i < 128; i++) {
                float[] b = map.bendAt(i, j);
                data[(j * 128 + i) * 2] = b[0];
                data[(j * 128 + i) * 2 + 1] = b[1];
            }
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, bendTexture);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 128, 128, GL30.GL_RG, GL11.GL_FLOAT, data);
        float[] all = capture(4 * GrassFieldPass.VERTICES_PER_BLADE * 3,
                () -> GL31.glDrawArraysInstanced(GL11.GL_POINTS, 0, GrassFieldPass.VERTICES_PER_BLADE, 4));
        float[] out = new float[12];
        for (int i = 0; i < 4; i++) {
            System.arraycopy(all, (i * GrassFieldPass.VERTICES_PER_BLADE + 10) * 3, out, i * 3, 3);
        }
        return out;
    }

    private static long allocatedTextureBytes() {
        long sum = 0;
        for (int id = 1; id < 512; id++) {
            if (!GL11.glIsTexture(id)) {
                continue;
            }
            int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
            if (GL11.glGetError() == GL11.GL_NO_ERROR) {
                sum += 4L * GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH)
                        * GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL12.GL_TEXTURE_HEIGHT);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
            }
        }
        return sum;
    }

    @Test
    void splitScreenSharesResourcesAndShadowAtlas() {
        while (GL11.glGetError() != GL11.GL_NO_ERROR) {
            continue;
        }
        int program = GlPassSupport.program("""
                #version 330 core
                layout(location = 0) in vec2 p;
                uniform float uShift;
                void main() { gl_Position = vec4(p + vec2(uShift, 0.0), 0.0, 1.0); }
                """, """
                #version 330 core
                uniform float uShift;
                out vec4 c;
                void main() { c = vec4(0.5 + uShift, 1.0, 0.0, 1.0); }
                """);
        int mesh = vertexArray(new float[] {-0.5f, -0.5f, 0.5f, -0.5f, 0, 0.5f}, 2, 0);
        try (MultiViewRenderer renderer = new MultiViewRenderer(128, 128, 64)) {
            int[] shadows = {0};
            List<Float> drawn = new ArrayList<>();
            java.util.function.BiConsumer<Float, MultiViewRenderer.Viewport> draw = (camera, port) -> {
                drawn.add(camera);
                GL20.glUseProgram(program);
                GL20.glUniform1f(GL20.glGetUniformLocation(program, "uShift"), camera);
                GL30.glBindVertexArray(mesh);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            };
            assertEquals(List.of("shadow", "view0"), renderer.render(List.of(0f), () -> shadows[0]++, draw));
            long one = allocatedTextureBytes();
            assertEquals(List.of("shadow", "view0", "view1"),
                    renderer.render(List.of(-0.25f, 0.25f), () -> shadows[0]++, draw));
            assertEquals(one, allocatedTextureBytes());
            assertEquals(2, shadows[0], "je Frame genau ein Schattenpass");
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, renderer.framebuffer());
            float[] rgba = GlPassSupport.read(128, 128, GL11.GL_RGBA, 4);
            assertEquals(0.25f, rgba[(64 * 128 + 24) * 4], 0.01f);
            assertEquals(0.75f, rgba[(64 * 128 + 104) * 4], 0.01f);
            renderer.render(List.of(0f, 0f, 0f, 0f), () -> shadows[0]++, draw);
            assertEquals(one, allocatedTextureBytes());
            assertEquals(7, drawn.size());
        }
        context.assertNoGlError();
    }
}
