package de.swfdtf.gpu;

import de.swfdtf.graphics.ShaderProgram;
import de.swfdtf.tools.AttachmentFormat;
import de.swfdtf.tools.FrameCapture;
import de.swfdtf.tools.FrameCaptureInspector;
import de.swfdtf.tools.FrameCaptureRecorder;
import de.swfdtf.tools.GlFramebufferReader;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.lang.management.ManagementFactory;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echte-GPU-Test für den Frame-Capture ({@code #4645}): 200 Draws in zwei Pässen mit Multiple-Render-Targets
 * (RGBA8, RGBA16F, R32F, Tiefe 32F bzw. RGBA32F) werden per {@code glReadPixels} zurückgelesen und im Viewer
 * dekodiert.
 */
class FrameCaptureGlGpuTest {

    private static final int CELL = 16;
    private static final int DRAWS_A = 150;
    private static final int COLS_A = 15;
    private static final int DRAWS_B = 50;
    private static final int COLS_B = 10;

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            uniform vec4 uRect;
            uniform float uZ;
            void main() {
                gl_Position = vec4(mix(uRect.xy, uRect.zw, aPos), uZ, 1.0);
            }
            """;
    private static final String FRAGMENT_A = """
            #version 330 core
            uniform vec4 uColor;
            uniform float uValue;
            layout(location = 0) out vec4 o0;
            layout(location = 1) out vec4 o1;
            layout(location = 2) out float o2;
            void main() {
                o0 = vec4(uColor.rgb, 1.0);
                o1 = vec4(uColor.rgb * 4.0 - 1.0, uValue);
                o2 = uValue;
            }
            """;
    private static final String FRAGMENT_B = """
            #version 330 core
            uniform vec4 uColor;
            uniform float uValue;
            layout(location = 0) out vec4 o0;
            void main() {
                o0 = vec4(uColor.rgb * 8.0, uValue);
            }
            """;

    private static float[] colorOf(int draw) {
        return new float[] {draw % 7 / 6.0f, draw % 11 / 10.0f, draw % 13 / 12.0f};
    }

    private static boolean machineIsQuiet() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < 0.5 * cores;
    }

    /** FBO mit den angegebenen Farb-Attachments (interne Formate) und optionaler Tiefe. */
    private record Fbo(int id, int[] textures, int depthTexture, int width, int height) {
    }

    private static Fbo createFbo(int width, int height, int[] internalFormats, int[] glFormats, int[] glTypes,
                                 boolean depth) {
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        int[] textures = new int[internalFormats.length];
        IntBuffer drawBuffers = BufferUtils.createIntBuffer(internalFormats.length);
        for (int i = 0; i < textures.length; i++) {
            textures[i] = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormats[i], width, height, 0, glFormats[i], glTypes[i],
                    (java.nio.ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0 + i, GL11.GL_TEXTURE_2D,
                    textures[i], 0);
            drawBuffers.put(GL30.GL_COLOR_ATTACHMENT0 + i);
        }
        drawBuffers.flip();
        GL20.glDrawBuffers(drawBuffers);
        int depthTexture = 0;
        if (depth) {
            depthTexture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTexture);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_DEPTH_COMPONENT32F, width, height, 0,
                    GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, (java.nio.ByteBuffer) null);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D,
                    depthTexture, 0);
        }
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        return new Fbo(fbo, textures, depthTexture, width, height);
    }

    private static int createQuad() {
        int vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        int vbo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        FloatBuffer data = BufferUtils.createFloatBuffer(12);
        data.put(new float[] {0, 0, 1, 0, 1, 1, 0, 0, 1, 1, 0, 1}).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 0, 0L);
        return vao;
    }

    private static void drawCell(ShaderProgram program, int index, int cols, int width, int height, float z,
                                 float value) {
        float x0 = (index % cols * CELL) * 2.0f / width - 1.0f;
        float x1 = (index % cols * CELL + CELL) * 2.0f / width - 1.0f;
        float y0 = (index / cols * CELL) * 2.0f / height - 1.0f;
        float y1 = (index / cols * CELL + CELL) * 2.0f / height - 1.0f;
        float[] c = colorOf(index);
        program.setUniformVec4("uRect", x0, y0, x1, y1);
        program.setUniformFloat("uZ", z);
        program.setUniformVec4("uColor", c[0], c[1], c[2], 0f);
        program.setUniformFloat("uValue", value);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
    }

    private static FrameCapture capture(int snapshotInterval, ShaderProgram programA, ShaderProgram programB,
                                        Fbo a, Fbo b, int vao) {
        FrameCaptureRecorder recorder = new FrameCaptureRecorder(snapshotInterval);
        recorder.beginFrame("gl-frame");
        GL30.glBindVertexArray(vao);

        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, a.id());
        GL11.glViewport(0, 0, a.width(), a.height());
        GL30.glClearBufferfv(GL30.GL_COLOR, 0, new float[] {0f, 0f, 0f, 0f});
        GL30.glClearBufferfv(GL30.GL_COLOR, 1, new float[] {0f, 0f, 0f, 0f});
        GL30.glClearBufferfv(GL30.GL_COLOR, 2, new float[] {0f, 0f, 0f, 0f});
        GL30.glClearBufferfv(GL30.GL_DEPTH, 0, new float[] {1f});
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_ALWAYS);
        programA.bind();
        List<FrameCapture.AttachmentDesc> descsA = List.of(
                new FrameCapture.AttachmentDesc("albedo", AttachmentFormat.RGBA8_UNORM, a.width(), a.height()),
                new FrameCapture.AttachmentDesc("hdr", AttachmentFormat.RGBA16F, a.width(), a.height()),
                new FrameCapture.AttachmentDesc("id", AttachmentFormat.R32F, a.width(), a.height()),
                new FrameCapture.AttachmentDesc("depth", AttachmentFormat.DEPTH32F, a.width(), a.height()));
        recorder.beginPass("gbuffer", descsA,
                new GlFramebufferReader(a.id(), Map.of("albedo", 0, "hdr", 1, "id", 2), "depth"));
        for (int i = 0; i < DRAWS_A; i++) {
            drawCell(programA, i, COLS_A, a.width(), a.height(), i / (float) DRAWS_A * 1.8f - 0.9f, i * 0.25f);
            recorder.recordDraw("cell " + i, 6, 1, List.of("albedo", "hdr", "id", "depth"));
        }
        recorder.endPass();

        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, b.id());
        GL11.glViewport(0, 0, b.width(), b.height());
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL30.glClearBufferfv(GL30.GL_COLOR, 0, new float[] {0f, 0f, 0f, 0f});
        programB.bind();
        recorder.beginPass("lighting", List.of(
                new FrameCapture.AttachmentDesc("lit", AttachmentFormat.RGBA32F, b.width(), b.height())),
                new GlFramebufferReader(b.id(), Map.of("lit", 0), null));
        for (int i = 0; i < DRAWS_B; i++) {
            drawCell(programB, i, COLS_B, b.width(), b.height(), 0f, i * 0.5f);
            recorder.recordDraw("light " + i, 6, 1, List.of("lit"));
        }
        recorder.recordDispatch("tonemap (nicht ausgeführt: kein Compute in GL 4.1)", 4, 4, 1, List.of("lit"));
        recorder.endPass();
        return recorder.endFrame();
    }

    @Test
    void captureOf200GlDrawsIsFastAndDecodesEveryRealAttachment() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            ShaderProgram programA = new ShaderProgram(VERTEX, FRAGMENT_A);
            ShaderProgram programB = new ShaderProgram(VERTEX, FRAGMENT_B);
            int vao = createQuad();
            Fbo a = createFbo(COLS_A * CELL, (DRAWS_A / COLS_A) * CELL,
                    new int[] {GL11.GL_RGBA8, GL30.GL_RGBA16F, GL30.GL_R32F},
                    new int[] {GL11.GL_RGBA, GL11.GL_RGBA, GL11.GL_RED},
                    new int[] {GL11.GL_UNSIGNED_BYTE, GL11.GL_FLOAT, GL11.GL_FLOAT}, true);
            Fbo b = createFbo(COLS_B * CELL, (DRAWS_B / COLS_B) * CELL, new int[] {GL30.GL_RGBA32F},
                    new int[] {GL11.GL_RGBA}, new int[] {GL11.GL_FLOAT}, false);

            long best = Long.MAX_VALUE;
            FrameCapture capture = null;
            for (int run = 0; run < 5; run++) {
                capture = capture(0, programA, programB, a, b, vao);
                best = Math.min(best, capture.captureNanos());
            }
            gl.assertNoGlError();
            System.out.printf("FrameCapture GL (%s): 200 Draws + 1 Dispatch in %.2f ms (best of 5)%n", gl.renderer(),
                    best / 1e6);
            if (machineIsQuiet()) {
                assertTrue(best < 2_000_000_000L, "Capture dauerte " + best / 1e6 + " ms");
            }
            assertEquals(200, capture.drawCount());
            assertEquals(1, capture.dispatchCount());

            FrameCaptureInspector inspector = new FrameCaptureInspector(capture);
            inspector.layout(new Rect2f(0, 0, 1200, 700));
            verifyPassA(inspector, a);
            verifyPassB(inspector, b);
        }
    }

    private static void verifyPassA(FrameCaptureInspector inspector, Fbo a) {
        inspector.selectEntry(0);
        assertEquals(4, inspector.attachmentButtons().size());
        FrameCapture.DecodedImage albedo = inspector.selectAttachment(0);
        FrameCapture.DecodedImage hdr = inspector.selectAttachment(1);
        FrameCapture.DecodedImage id = inspector.selectAttachment(2);
        FrameCapture.DecodedImage depth = inspector.selectAttachment(3);
        assertEquals(AttachmentFormat.RGBA8_UNORM, albedo.format());
        assertEquals(AttachmentFormat.DEPTH32F, depth.format());
        for (int i = 0; i < DRAWS_A; i++) {
            // OpenGL-Zeile 0 liegt unten, der Leser dreht nach oben-zuerst
            int px = i % COLS_A * CELL + CELL / 2;
            int py = a.height() - 1 - (i / COLS_A * CELL + CELL / 2);
            float[] c = colorOf(i);
            float[] gotAlbedo = albedo.pixel(px, py);
            float[] gotHdr = hdr.pixel(px, py);
            for (int k = 0; k < 3; k++) {
                assertEquals(c[k], gotAlbedo[k], 0.5f / 255 + 1e-6f, "albedo Draw " + i);
                assertEquals(c[k] * 4.0f - 1.0f, gotHdr[k], 2e-3f, "hdr Draw " + i);
            }
            assertEquals(1f, gotAlbedo[3], 0f);
            assertEquals(i * 0.25f, gotHdr[3], 1e-2f + i * 0.25f * 1e-3f, "hdr.alpha Draw " + i);
            assertEquals(i * 0.25f, id.pixel(px, py)[0], 0f, "id Draw " + i);
            float z = i / (float) DRAWS_A * 1.8f - 0.9f;
            assertEquals(z * 0.5f + 0.5f, depth.pixel(px, py)[0], 2e-6f, "Tiefe Draw " + i);
        }
    }

    private static void verifyPassB(FrameCaptureInspector inspector, Fbo b) {
        inspector.selectEntry(1 + DRAWS_A);
        assertTrue(inspector.infoText().startsWith("Pass 1: lighting"), inspector.infoText());
        FrameCapture.DecodedImage lit = inspector.selectAttachment(0);
        assertEquals(AttachmentFormat.RGBA32F, lit.format());
        for (int i = 0; i < DRAWS_B; i++) {
            int px = i % COLS_B * CELL + CELL / 2;
            int py = b.height() - 1 - (i / COLS_B * CELL + CELL / 2);
            float[] c = colorOf(i);
            float[] got = lit.pixel(px, py);
            for (int k = 0; k < 3; k++) {
                assertEquals(c[k] * 8.0f, got[k], 1e-5f, "lit Draw " + i);
            }
            assertEquals(i * 0.5f, got[3], 1e-6f);
        }
    }

    @Test
    void snapshotsAfterEveryFiftiethDrawShowTheGrowingImage() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            ShaderProgram programA = new ShaderProgram(VERTEX, FRAGMENT_A);
            ShaderProgram programB = new ShaderProgram(VERTEX, FRAGMENT_B);
            int vao = createQuad();
            Fbo a = createFbo(COLS_A * CELL, (DRAWS_A / COLS_A) * CELL,
                    new int[] {GL11.GL_RGBA8, GL30.GL_RGBA16F, GL30.GL_R32F},
                    new int[] {GL11.GL_RGBA, GL11.GL_RGBA, GL11.GL_RED},
                    new int[] {GL11.GL_UNSIGNED_BYTE, GL11.GL_FLOAT, GL11.GL_FLOAT}, true);
            Fbo b = createFbo(COLS_B * CELL, (DRAWS_B / COLS_B) * CELL, new int[] {GL30.GL_RGBA32F},
                    new int[] {GL11.GL_RGBA}, new int[] {GL11.GL_FLOAT}, false);
            FrameCapture capture = capture(50, programA, programB, a, b, vao);
            gl.assertNoGlError();
            FrameCapture.Pass pass = capture.passes().get(0);
            FrameCapture.Snapshot after50 = pass.commands().get(49).snapshots().get(2);
            assertEquals("id", after50.desc().name());
            FrameCapture.DecodedImage id = FrameCapture.decode(after50);
            for (int i = 0; i < DRAWS_A; i++) {
                int px = i % COLS_A * CELL + CELL / 2;
                int py = a.height() - 1 - (i / COLS_A * CELL + CELL / 2);
                assertEquals(i < 50 ? i * 0.25f : 0f, id.pixel(px, py)[0], 0f, "nach Draw 49, Zelle " + i);
            }
            assertTrue(pass.commands().get(48).snapshots().isEmpty());
        }
    }
}
