package de.swfdtf.gpu;

import de.swfdtf.core.DynamicBufferRing;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1753} auf echter GPU (OpenGL 4.1, kein {@code glBufferStorage}): drei VBOs mit
 * {@code glBufferSubData}, Verwaisung über {@code glBufferData(null)} und Fences, die nur mit Timeout {@code 0}
 * abgefragt werden. Die Helligkeit jedes Frames steckt in den Vertexdaten des Rings; die Pixelprüfung am Ende
 * zeigt, ob der letzte Frame unverfälscht gezeichnet wurde. Geprüft werden außerdem keine {@code GL_WAIT_FAILED}
 * und keine GL-Fehler.
 */
class DynamicBufferRingGpuTest {

    private static final int FRAMES = 600;
    private static final int SLOT_BYTES = 4096;

    private static final String VS = """
            #version 330 core
            layout(location = 0) in vec4 position;
            out float shade;
            void main() {
                gl_Position = vec4(position.xy, 0.0, 1.0);
                shade = position.z;
            }
            """;

    private static final String FS = """
            #version 330 core
            in float shade;
            out vec4 frag;
            void main() {
                frag = vec4(shade, shade, shade, 1.0);
            }
            """;

    /** Treiberanbindung ohne blockierende Wartefunktion; zählt fehlgeschlagene Fence-Abfragen. */
    private static final class GlRingBackend implements DynamicBufferRing.Backend {
        private final int[] buffers = new int[DynamicBufferRing.SLOTS];
        int waitFailed;

        GlRingBackend() {
            for (int i = 0; i < buffers.length; i++) {
                buffers[i] = GL15.glGenBuffers();
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[i]);
                GL15.glBufferData(GL15.GL_ARRAY_BUFFER, SLOT_BYTES, GL15.GL_STREAM_DRAW);
            }
        }

        @Override
        public void upload(int slot, long offset, ByteBuffer data) {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[slot]);
            GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, offset, data);
        }

        @Override
        public void orphan(int slot) {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[slot]);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, SLOT_BYTES, GL15.GL_STREAM_DRAW);
        }

        @Override
        public long fence() {
            return GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        }

        @Override
        public boolean signaled(long fence) {
            int status = GL32.glClientWaitSync(fence, 0, 0L);
            if (status == GL32.GL_WAIT_FAILED) {
                waitFailed++;
                return false;
            }
            return status == GL32.GL_ALREADY_SIGNALED || status == GL32.GL_CONDITION_SATISFIED;
        }

        @Override
        public void deleteFence(long fence) {
            GL32.glDeleteSync(fence);
        }

        int bufferOf(int slot) {
            return buffers[slot];
        }
    }

    @Test
    void sixHundredFramesWithoutWaitFailureAndLastFrameIsPixelCorrect() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int program = link();
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GlRingBackend backend = new GlRingBackend();
            DynamicBufferRing ring = new DynamicBufferRing(backend, SLOT_BYTES);
            float lastShade = 0f;

            for (int frame = 0; frame < FRAMES; frame++) {
                ring.beginFrame();
                float shade = (frame % 251) / 250f;
                // Direktpuffer: LWJGL übergibt Heap-Puffer nicht sicher an den Treiber (führte hier zum Absturz).
                ByteBuffer data = ByteBuffer.allocateDirect(3 * 4 * Float.BYTES).order(ByteOrder.nativeOrder());
                // Fullscreen-Dreieck; z-Komponente trägt die Helligkeit des Frames.
                float[] triangle = {-1f, -1f, shade, 1f, 3f, -1f, shade, 1f, -1f, 3f, shade, 1f};
                for (float v : triangle) {
                    data.putFloat(v);
                }
                data.flip();
                long offset = ring.write(data);
                ring.endFrame();

                GL20.glUseProgram(program);
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, backend.bufferOf(ring.currentSlot()));
                GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, 0, offset);
                GL20.glEnableVertexAttribArray(0);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                GL11.glFlush();
                lastShade = shade;
            }

            assertEquals(0, backend.waitFailed, "GL_WAIT_FAILED");
            gl.assertNoGlError();

            float[] pixel = new float[4];
            GL11.glReadPixels(32, 32, 1, 1, GL11.GL_RGBA, GL11.GL_FLOAT, pixel);
            assertTrue(Math.abs(pixel[0] - lastShade) < 0.02f,
                    "Helligkeit des letzten Frames: " + pixel[0] + " statt " + lastShade);
            System.out.printf("DynamicBufferRing: %d Verwaisungen bei %d Frames, WAIT_FAILED %d%n",
                    ring.orphanCount(), FRAMES, backend.waitFailed);
        }
    }

    private static int link() {
        int vs = compile(GL20.GL_VERTEX_SHADER, VS);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, FS);
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        GL20.glLinkProgram(program);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("link: " + GL20.glGetProgramInfoLog(program));
        }
        return program;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("compile: " + GL20.glGetShaderInfoLog(shader));
        }
        return shader;
    }
}
