package de.swfdtf.gpu;

import de.swfdtf.graphics.GpuUploadQueue;
import de.swfdtf.graphics.Texture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GPU-Test der zeitbudgetierten Upload-Warteschlange ({@code #5645}). */
@Timeout(value = 120, unit = TimeUnit.SECONDS)
class GpuUploadQueueGpuTest {

    private static final int COUNT = 100;
    private static final int WIDTH = 1024;
    private static final int HEIGHT = 512;
    private static final long BUDGET_NANOS = 2_000_000;
    private static final String FRAGMENT = """
            #version 330 core
            in vec2 vUv;
            out vec4 color;
            uniform sampler2D tex;
            void main() { color = texture(tex, vUv); }
            """;

    @Test
    void hundredTexturesWithTwoMillisecondBudgetKeepFramesBelowTwentyMilliseconds() {
        byte[] pixels = new byte[WIDTH * HEIGHT * 4];
        new Random(5645).nextBytes(pixels);
        for (int i = 3; i < pixels.length; i += 4) {
            pixels[i] = (byte) 255;
        }
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, FRAGMENT);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GL20.glUseProgram(program);
            GL11.glViewport(0, 0, 64, 64);

            // Aufwärmen (Shader-Übersetzung, erster Upload)
            GpuUploadQueue warmup = new GpuUploadQueue(1_000_000_000L);
            CompletableFuture<Texture> first = warmup.uploadTexture("warmup", WIDTH, HEIGHT, pixels);
            warmup.processFrame();
            draw(first.join());
            GL11.glFinish();
            first.join().dispose();

            GpuUploadQueue queue = new GpuUploadQueue(BUDGET_NANOS);
            List<CompletableFuture<Texture>> pending = new ArrayList<>();
            for (int i = 0; i < COUNT; i++) {
                pending.add(queue.uploadTexture("t" + i, WIDTH, HEIGHT, pixels));
            }
            List<Texture> done = new ArrayList<>();
            long worst = 0;
            int frames = 0;
            while (done.size() < COUNT && frames < 5000) {
                long start = System.nanoTime();
                queue.processFrame();
                while (done.size() < COUNT && pending.get(done.size()).isDone()) {
                    Texture texture = pending.get(done.size()).join();
                    draw(texture);
                    done.add(texture);
                }
                GL11.glFinish();
                worst = Math.max(worst, System.nanoTime() - start);
                frames++;
            }
            assertEquals(COUNT, done.size());
            verifyContent(done.get(COUNT - 1), pixels);
            done.forEach(Texture::dispose);

            // Kontrolle: dieselbe Last ohne Budget in einem Frame
            GpuUploadQueue unbudgeted = new GpuUploadQueue(Long.MAX_VALUE);
            List<CompletableFuture<Texture>> all = new ArrayList<>();
            for (int i = 0; i < COUNT; i++) {
                all.add(unbudgeted.uploadTexture("u" + i, WIDTH, HEIGHT, pixels));
            }
            long start = System.nanoTime();
            unbudgeted.processFrame();
            all.forEach(f -> draw(f.join()));
            GL11.glFinish();
            long single = System.nanoTime() - start;
            all.forEach(f -> f.join().dispose());

            verifyBufferUpload(pixels);
            gl.assertNoGlError();

            int cores = Runtime.getRuntime().availableProcessors();
            double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            boolean enforce = cores >= 8 && load >= 0 && load < 0.5 * cores;
            System.out.printf("GpuUploadQueue: %s, %d Frames, schlechtester Frame %.2f ms, ohne Budget %.2f ms, "
                            + "Zeitgrenze aktiv=%b (Kerne=%d, Load=%.2f)%n", gl.renderer(), frames, worst / 1e6,
                    single / 1e6, enforce, cores, load);
            if (enforce) {
                assertTrue(worst <= 20_000_000, "schlechtester Frame " + worst / 1e6 + " ms");
                assertTrue(single > 20_000_000, "Kontrolle ohne Budget " + single / 1e6 + " ms");
            }
        }
    }

    private static void draw(Texture texture) {
        texture.bind(0);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    private static void verifyContent(Texture texture, byte[] expected) {
        ByteBuffer read = ByteBuffer.allocateDirect(expected.length);
        texture.bind(0);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, read);
        assertEquals(ByteBuffer.wrap(expected), read);
    }

    private static void verifyBufferUpload(byte[] expected) {
        GpuUploadQueue queue = new GpuUploadQueue(BUDGET_NANOS);
        CompletableFuture<Integer> buffer = queue.uploadBuffer(expected);
        for (int frame = 0; frame < 1000 && !buffer.isDone(); frame++) {
            queue.processFrame();
        }
        ByteBuffer read = ByteBuffer.allocateDirect(expected.length);
        GL15.glBindBuffer(GL31.GL_COPY_READ_BUFFER, buffer.join());
        GL15.glGetBufferSubData(GL31.GL_COPY_READ_BUFFER, 0, read);
        assertEquals(ByteBuffer.wrap(expected), read);
        GL15.glDeleteBuffers(buffer.join());
    }
}
