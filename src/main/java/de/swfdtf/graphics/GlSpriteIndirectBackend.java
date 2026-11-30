package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL33;
import org.lwjgl.opengl.GL40;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Echtes OpenGL-4.1-Backend des {@link MultiDrawIndirectBatcher} ({@code #1425}) für Treiber ohne GL 4.3+
 * (macOS: OpenGL 4.1 Core).
 *
 * <p>Abbildung der GL-4.6-Bausteine auf GL 4.1:</p>
 * <ul>
 *   <li>Persistent gemappter Triple-Buffer: die Batcher-Ringpuffer liegen im CPU-Speicher; pro Bucket wird der
 *       geschriebene Instanzbereich per {@code glMapBufferRange(GL_MAP_UNSYNCHRONIZED_BIT |
 *       GL_MAP_INVALIDATE_RANGE_BIT)} in denselben Offset des GL-Ringpuffers kopiert. Die Synchronisation
 *       übernehmen wie bei persistenter Abbildung die Fences ({@code glFenceSync}/{@code glClientWaitSync})
 *       je Ringsegment.</li>
 *   <li>SSBO + {@code gl_BaseInstance}: Instanzattribute mit {@code glVertexAttribDivisor(…, 1)}, deren Zeiger
 *       je Bucket auf {@code baseInstance} gesetzt wird.</li>
 *   <li>{@code glMultiDrawArraysIndirect}: genau ein {@code glDrawArraysIndirect} (GL 4.0) je Bucket aus dem
 *       {@code GL_DRAW_INDIRECT_BUFFER} (Command mit {@code baseInstance = 0}, wie GL 4.1 verlangt).</li>
 *   <li>{@code GL_TEXTURE_2D_ARRAY}-Indirektion: unverändert, die Ebene steht in den Instanzdaten.</li>
 * </ul>
 * Alle Methoden verlangen einen aktuellen GL-Kontext.
 */
public final class GlSpriteIndirectBackend implements MultiDrawIndirectBatcher.IndirectDrawBackend, AutoCloseable {

    /** GLSL-4.10-Vertex-Shader: Instanzdaten als Attribute mit Divisor 1, Ecke aus {@code gl_VertexID}. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 410 core
            layout(location = 0) in vec4 aRect;
            layout(location = 1) in vec4 aParams;
            uniform mat4 uProjection;
            out vec2 vUv;
            flat out float vLayer;
            out vec4 vColor;

            void main() {
                vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                vec2 local = (corner - 0.5) * aRect.zw;
                float c = cos(aParams.x);
                float sn = sin(aParams.x);
                vec2 rotated = vec2(c * local.x - sn * local.y, sn * local.x + c * local.y);
                vec2 world = aRect.xy + aRect.zw * 0.5 + rotated;
                vUv = corner;
                vLayer = aParams.y;
                vColor = unpackUnorm4x8(floatBitsToUint(aParams.z));
                gl_Position = uProjection * vec4(world, aParams.w, 1.0);
            }
            """;

    /** GLSL-4.10-Fragment-Shader mit {@code sampler2DArray}-Indirektion. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 410 core
            uniform sampler2DArray uTextures;
            in vec2 vUv;
            flat in float vLayer;
            in vec4 vColor;
            out vec4 fragColor;

            void main() {
                fragColor = texture(uTextures, vec3(vUv, vLayer)) * vColor;
            }
            """;

    private final int[] materialTextureArrays;
    private final long[] fences = new long[MultiDrawIndirectBatcher.FRAMES_IN_FLIGHT];
    private final ShaderProgram program;
    private final int vao;
    private int instanceBuffer;
    private int commandBuffer;
    private ByteBuffer instances;
    private ByteBuffer commands;
    private int drawCalls;
    private int totalDrawCalls;
    private int fenceWaits;

    /**
     * Erzeugt das Backend mit Shader und VAO.
     *
     * @param maxMaterials maximale Material-Buckets (wie beim Batcher)
     */
    public GlSpriteIndirectBackend(int maxMaterials) {
        this.materialTextureArrays = new int[maxMaterials];
        this.program = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
        this.vao = GL30.glGenVertexArrays();
    }

    /**
     * Ordnet einem Material-Bucket sein {@code GL_TEXTURE_2D_ARRAY} zu.
     *
     * @param material     Bucket-ID des Batchers
     * @param textureArray GL-Name des Textur-Arrays
     */
    public void setMaterialTextureArray(int material, int textureArray) {
        materialTextureArrays[material] = textureArray;
    }

    /**
     * Setzt die Projektionsmatrix (spaltenweise).
     *
     * @param columnMajor 16 Werte
     */
    public void setProjection(float[] columnMajor) {
        program.bind();
        program.setUniformMat4("uProjection", columnMajor);
        program.setUniformInt("uTextures", 0);
        program.unbind();
    }

    @Override
    public ByteBuffer mapPersistentBuffer(int bytes, String kind) {
        ByteBuffer cpu = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
        int buffer = GL15.glGenBuffers();
        if ("commands".equals(kind)) {
            GL15.glBindBuffer(GL40.GL_DRAW_INDIRECT_BUFFER, buffer);
            GL15.glBufferData(GL40.GL_DRAW_INDIRECT_BUFFER, bytes, GL15.GL_STREAM_DRAW);
            GL15.glBindBuffer(GL40.GL_DRAW_INDIRECT_BUFFER, 0);
            commandBuffer = buffer;
            commands = cpu;
        } else {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, bytes, GL15.GL_STREAM_DRAW);
            GL30.glBindVertexArray(vao);
            GL20.glEnableVertexAttribArray(0);
            GL20.glEnableVertexAttribArray(1);
            GL33.glVertexAttribDivisor(0, 1);
            GL33.glVertexAttribDivisor(1, 1);
            GL30.glBindVertexArray(0);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            instanceBuffer = buffer;
            instances = cpu;
        }
        return cpu;
    }

    @Override
    public void waitForSlot(int slot) {
        drawCalls = 0;
        long fence = fences[slot];
        if (fence != 0L) {
            int r = GL32.glClientWaitSync(fence, GL32.GL_SYNC_FLUSH_COMMANDS_BIT, 1_000_000_000L);
            if (r == GL32.GL_TIMEOUT_EXPIRED || r == GL32.GL_WAIT_FAILED) {
                throw new IllegalStateException("Fence des Ringsegments " + slot + " nicht signalisiert");
            }
            GL32.glDeleteSync(fence);
            fences[slot] = 0L;
            fenceWaits++;
        }
    }

    @Override
    public void bindMaterial(int material) {
        program.bind();
        GL30.glBindVertexArray(vao);
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, materialTextureArrays[material]);
    }

    @Override
    public void multiDrawArraysIndirect(int material, long commandByteOffset, int drawCount) {
        GL15.glBindBuffer(GL40.GL_DRAW_INDIRECT_BUFFER, commandBuffer);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instanceBuffer);
        for (int d = 0; d < drawCount; d++) {
            int c = (int) commandByteOffset + d * MultiDrawIndirectBatcher.COMMAND_BYTES;
            int count = commands.getInt(c);
            int instanceCount = commands.getInt(c + 4);
            int first = commands.getInt(c + 8);
            int baseInstance = commands.getInt(c + 12);
            long instanceOffset = (long) baseInstance * MultiDrawIndirectBatcher.INSTANCE_BYTES;
            long instanceBytes = (long) instanceCount * MultiDrawIndirectBatcher.INSTANCE_BYTES;
            ByteBuffer dst = GL30.glMapBufferRange(GL15.GL_ARRAY_BUFFER, instanceOffset, instanceBytes,
                    GL30.GL_MAP_WRITE_BIT | GL30.GL_MAP_UNSYNCHRONIZED_BIT | GL30.GL_MAP_INVALIDATE_RANGE_BIT);
            if (dst == null) {
                throw new IllegalStateException("glMapBufferRange fehlgeschlagen");
            }
            MemoryUtil.memCopy(MemoryUtil.memAddress(instances) + instanceOffset, MemoryUtil.memAddress(dst),
                    instanceBytes);
            GL15.glUnmapBuffer(GL15.GL_ARRAY_BUFFER);
            GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, MultiDrawIndirectBatcher.INSTANCE_BYTES,
                    instanceOffset);
            GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, MultiDrawIndirectBatcher.INSTANCE_BYTES,
                    instanceOffset + 4L * Float.BYTES);
            GL15.glBufferSubData(GL40.GL_DRAW_INDIRECT_BUFFER, c, new int[]{count, instanceCount, first, 0});
            GL40.glDrawArraysIndirect(GL11.GL_TRIANGLE_STRIP, c);
            drawCalls++;
            totalDrawCalls++;
        }
    }

    @Override
    public void fenceSlot(int slot) {
        fences[slot] = GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        GL30.glBindVertexArray(0);
        program.unbind();
    }

    /**
     * Liefert die GL-Draw-Calls des laufenden/letzten Frames.
     *
     * @return Anzahl
     */
    public int drawCalls() {
        return drawCalls;
    }

    /**
     * Liefert alle bisher abgesetzten GL-Draw-Calls.
     *
     * @return Anzahl
     */
    public int totalDrawCalls() {
        return totalDrawCalls;
    }

    /**
     * Liefert, wie oft auf die Fence eines Ringsegments gewartet wurde.
     *
     * @return Anzahl
     */
    public int fenceWaits() {
        return fenceWaits;
    }

    @Override
    public void close() {
        for (int i = 0; i < fences.length; i++) {
            if (fences[i] != 0L) {
                GL32.glDeleteSync(fences[i]);
                fences[i] = 0L;
            }
        }
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(instanceBuffer);
        GL15.glDeleteBuffers(commandBuffer);
    }
}
