package de.swfdtf.graphics;

import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.IntBuffer;
import java.util.List;

/**
 * GL-Puffer eines {@link StaticBatchCompiler.Batch}: ein VBO, ein IBO, ein {@code glMultiDrawElements} für alle
 * sichtbaren Subchunks ({@code #1673}). Attribute: 0 Position, 1 Normale, 2 UV.
 */
public final class StaticBatchGpuMesh implements AutoCloseable {

    private final int vao = GL30.glGenVertexArrays();
    private final int vbo = GL15.glGenBuffers();
    private final int ibo = GL15.glGenBuffers();

    /**
     * Lädt den Batch hoch.
     *
     * @param batch Batch
     */
    public StaticBatchGpuMesh(StaticBatchCompiler.Batch batch) {
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, batch.vertices(), GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, batch.indices(), GL15.GL_STATIC_DRAW);
        int stride = StaticBatchCompiler.VERTEX_FLOATS * Float.BYTES;
        int[] sizes = {3, 3, 2};
        long offset = 0;
        for (int i = 0; i < sizes.length; i++) {
            GL20.glEnableVertexAttribArray(i);
            GL20.glVertexAttribPointer(i, sizes[i], GL11.GL_FLOAT, false, stride, offset);
            offset += (long) sizes[i] * Float.BYTES;
        }
        GL30.glBindVertexArray(0);
    }

    /**
     * Zeichnet die Subchunks mit dem gebundenen Programm.
     *
     * @param chunks sichtbare Subchunks
     * @return Anzahl der Draw-Calls ({@code 0} oder {@code 1})
     */
    public int draw(List<StaticBatchCompiler.Subchunk> chunks) {
        if (chunks.isEmpty()) {
            return 0;
        }
        IntBuffer counts = MemoryUtil.memAllocInt(chunks.size());
        PointerBuffer offsets = MemoryUtil.memAllocPointer(chunks.size());
        for (StaticBatchCompiler.Subchunk c : chunks) {
            counts.put(c.indexCount());
            offsets.put((long) c.firstIndex() * Integer.BYTES);
        }
        counts.flip();
        offsets.flip();
        GL30.glBindVertexArray(vao);
        GL14.glMultiDrawElements(GL11.GL_TRIANGLES, counts, GL11.GL_UNSIGNED_INT, offsets);
        GL30.glBindVertexArray(0);
        MemoryUtil.memFree(counts);
        MemoryUtil.memFree(offsets);
        return 1;
    }

    @Override
    public void close() {
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
        GL15.glDeleteBuffers(ibo);
    }
}
