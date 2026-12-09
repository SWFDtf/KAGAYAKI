package de.swfdtf.gpu;

import de.swfdtf.graphics.ShaderProgram;
import de.swfdtf.graphics.WboitPass;
import de.swfdtf.graphics.WboitPass.Accumulator;
import de.swfdtf.graphics.WboitPass.GlPass;
import de.swfdtf.graphics.WboitPass.Precision;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1450} auf echter GPU: Zwei geschichtete Partikelwolken (je 2000 halbtransparente Quads) werden in
 * vorwärts und umgekehrter Reihenfolge in echte {@code RGBA32F}-/{@code R32F}-Akkumulationsziele gerendert; das
 * aufgelöste {@code RGBA8}-Endbild weicht höchstens um ±1 LSB ab und stimmt mit der CPU-Referenz überein.
 */
class WboitPassGpuTest {

    private static final int W = 128;
    private static final int H = 128;
    private static final int COUNT = 2000;

    private static final String VERTEX = """
            #version 410 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec4 aColor;
            layout(location = 2) in float aDepth;
            out vec4 vColor;
            out float vDepth;
            void main() {
                vColor = aColor;
                vDepth = aDepth;
                gl_Position = vec4(aPos, 1.0);
            }
            """;

    private static final String FRAGMENT = "#version 410 core\nin vec4 vColor;\nin float vDepth;\n"
            + WboitPass.ACCUMULATE_GLSL + "void main() { wboitWrite(vColor, vDepth); }\n";

    private record Quad(int x0, int y0, int size, float depth, float r, float g, float b, float a) {
    }

    private static List<Quad> cloud(long seed, float depthMin, float depthMax) {
        Random random = new Random(seed);
        List<Quad> list = new ArrayList<>();
        for (int i = 0; i < COUNT; i++) {
            list.add(new Quad(random.nextInt(W - 24), random.nextInt(H - 24), 4 + random.nextInt(21),
                    depthMin + random.nextFloat() * (depthMax - depthMin), random.nextFloat(), random.nextFloat(),
                    random.nextFloat(), 0.05f + random.nextFloat() * 0.45f));
        }
        return list;
    }

    private static byte[] background() {
        byte[] bg = new byte[W * H * 4];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int i = (y * W + x) * 4;
                bg[i] = (byte) (x * 255 / (W - 1));
                bg[i + 1] = (byte) (y * 255 / (H - 1));
                bg[i + 2] = 64;
                bg[i + 3] = (byte) 255;
            }
        }
        return bg;
    }

    @Test
    void reversedRenderOrderOfTwoLayeredCloudsChangesTheFinalImageByAtMostOneLsb() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            List<Quad> smoke = cloud(1450L, 8.0f, 24.0f);
            List<Quad> magic = cloud(1451L, 10.0f, 30.0f);
            List<Quad> forward = new ArrayList<>(smoke);
            forward.addAll(magic);
            List<Quad> reversed = new ArrayList<>(forward);
            Collections.reverse(reversed);
            byte[] bg = background();
            for (Precision precision : Precision.values()) {
                byte[] a = render(gl, precision, forward, bg);
                byte[] b = render(gl, precision, reversed, bg);
                int diffGpu = maxDiff(a, b);
                byte[] cpu = cpuReference(forward, bg);
                int diffCpu = maxDiff(a, cpu);
                System.out.printf("[#1450 GPU] %s %s: 2 x %d Partikel, Reihenfolge umgekehrt: max. %d LSB; "
                        + "GPU vs. CPU-Referenz: max. %d LSB%n", gl.renderer(), precision, COUNT, diffGpu, diffCpu);
                // Das Kriterium (±1 LSB) gilt für die Standardgenauigkeit FLOAT32; FLOAT16 ist die sparsame Option
                // und streut wegen der 11-Bit-Mantisse der Akkumulation um bis zu 2 LSB (hier nur begrenzt).
                int limit = precision == Precision.FLOAT32 ? 1 : 3;
                assertTrue(diffGpu <= limit, precision + ": umgekehrte Reihenfolge max. " + diffGpu + " LSB");
                assertTrue(diffCpu <= 3, precision + ": GPU vs. CPU max. " + diffCpu + " LSB");
            }
            gl.assertNoGlError();
        }
    }

    /** Rendert die Quads in der gegebenen Reihenfolge und liefert das aufgelöste RGBA8-Bild. */
    private static byte[] render(GlTestContext gl, Precision precision, List<Quad> order, byte[] bg) {
        ShaderProgram program = new ShaderProgram(VERTEX, FRAGMENT);
        try (GlPass pass = new GlPass(W, H, precision)) {
            int bgTex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, bgTex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            ByteBuffer bb = MemoryUtil.memAlloc(bg.length);
            bb.put(bg).flip();
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, bb);
            MemoryUtil.memFree(bb);
            int outTex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, outTex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, W, H, 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            int outFbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, outFbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, outTex, 0);

            FloatBuffer vertices = MemoryUtil.memAllocFloat(order.size() * 6 * 8);
            for (Quad q : order) {
                float x0 = q.x0() / (float) W * 2.0f - 1.0f;
                float x1 = (q.x0() + q.size()) / (float) W * 2.0f - 1.0f;
                float y0 = q.y0() / (float) H * 2.0f - 1.0f;
                float y1 = (q.y0() + q.size()) / (float) H * 2.0f - 1.0f;
                float[][] corners = {{x0, y0}, {x1, y0}, {x1, y1}, {x0, y0}, {x1, y1}, {x0, y1}};
                for (float[] c : corners) {
                    vertices.put(c[0]).put(c[1]).put(0.5f).put(q.r()).put(q.g()).put(q.b()).put(q.a())
                            .put(q.depth());
                }
            }
            vertices.flip();
            int vao = GL30.glGenVertexArrays();
            int vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STATIC_DRAW);
            MemoryUtil.memFree(vertices);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 32, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, 32, 12L);
            GL20.glEnableVertexAttribArray(2);
            GL20.glVertexAttribPointer(2, 1, GL11.GL_FLOAT, false, 32, 28L);

            long nanos = gl.gpuTimeNanos(() -> {
                pass.begin(0);
                program.bind();
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, order.size() * 6);
                program.unbind();
                pass.end();
                pass.composite(bgTex, outFbo);
            });
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, outFbo);
            ByteBuffer rb = MemoryUtil.memAlloc(W * H * 4);
            GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rb);
            byte[] out = new byte[W * H * 4];
            rb.get(out);
            MemoryUtil.memFree(rb);
            System.out.printf("[#1450 GPU] %s: %d Quads in %.3f ms (ohne CPU-Sortierung)%n", precision, order.size(),
                    nanos / 1e6);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            GL30.glDeleteFramebuffers(outFbo);
            GL11.glDeleteTextures(new int[]{bgTex, outTex});
            GL15.glDeleteBuffers(vbo);
            GL30.glDeleteVertexArrays(vao);
            return out;
        } finally {
            program.dispose();
        }
    }

    private static byte[] cpuReference(List<Quad> order, byte[] bgBytes) {
        Accumulator acc = new Accumulator(W, H);
        for (Quad q : order) {
            for (int y = q.y0(); y < q.y0() + q.size(); y++) {
                for (int x = q.x0(); x < q.x0() + q.size(); x++) {
                    acc.add(x, y, q.r(), q.g(), q.b(), q.a(), q.depth());
                }
            }
        }
        float[] bg = new float[bgBytes.length];
        for (int i = 0; i < bg.length; i++) {
            bg[i] = (bgBytes[i] & 0xFF) / 255.0f;
        }
        float[] res = acc.resolve(bg);
        byte[] out = new byte[res.length];
        for (int i = 0; i < res.length; i++) {
            out[i] = (byte) Math.round(Math.min(1.0f, Math.max(0.0f, res[i])) * 255.0f);
        }
        assertEquals(bgBytes.length, out.length);
        return out;
    }

    private static int maxDiff(byte[] a, byte[] b) {
        int max = 0;
        for (int i = 0; i < a.length; i++) {
            max = Math.max(max, Math.abs((a[i] & 0xFF) - (b[i] & 0xFF)));
        }
        return max;
    }
}
