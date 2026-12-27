package de.swfdtf.graphics;

import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.system.MemoryUtil;

import java.nio.IntBuffer;
import java.util.function.IntUnaryOperator;

/**
 * GL-3.3-Seite des {@link UiDrawListCompiler} ({@code #1831}): je Gruppe genau ein
 * {@code glMultiDrawElementsBaseVertex} ({@code glMultiDrawElementsIndirect} gibt es erst ab GL 4.3). Vertexpositionen
 * sind Framebuffer-Pixel mit Ursprung unten links.
 */
public final class GlUiDrawBackend implements UiDrawListCompiler.DrawBackend, AutoCloseable {

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUv;
            layout(location = 2) in vec4 aColor;
            uniform vec2 uViewport;
            out vec2 vUv;
            out vec4 vColor;
            void main() {
                vUv = aUv;
                vColor = aColor;
                gl_Position = vec4(aPos / uViewport * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            in vec2 vUv;
            in vec4 vColor;
            uniform sampler2D uAtlas;
            out vec4 fragColor;
            void main() {
                fragColor = texture(uAtlas, vUv) * vColor;
            }
            """;

    private final IntUnaryOperator textureOfAtlas;
    private final ShaderProgram program = new ShaderProgram(VERTEX, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();
    private final int vbo = GL15.glGenBuffers();
    private final int ibo = GL15.glGenBuffers();
    private int[] commands = new int[0];

    /**
     * Legt Shader und Puffer an (GL-Kontext erforderlich).
     *
     * @param textureOfAtlas liefert zur Atlas-ID das GL-Texturhandle
     */
    public GlUiDrawBackend(IntUnaryOperator textureOfAtlas) {
        this.textureOfAtlas = textureOfAtlas;
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ibo);
        int stride = UiDrawListCompiler.VERTEX_FLOATS * Float.BYTES;
        int[] sizes = {2, 2, 4};
        long offset = 0;
        for (int i = 0; i < sizes.length; i++) {
            GL20.glEnableVertexAttribArray(i);
            GL20.glVertexAttribPointer(i, sizes[i], GL11.GL_FLOAT, false, stride, offset);
            offset += (long) sizes[i] * Float.BYTES;
        }
        GL30.glBindVertexArray(0);
    }

    /**
     * Lädt die Geometrie hoch und bindet Shader und Puffer; danach {@link UiDrawListCompiler#submit} aufrufen.
     *
     * @param list           DrawList
     * @param viewportWidth  Zielbreite in Pixeln
     * @param viewportHeight Zielhöhe in Pixeln
     */
    public void upload(UiDrawListCompiler.DrawList list, int viewportWidth, int viewportHeight) {
        commands = list.commands();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, list.vertices(), GL15.GL_STREAM_DRAW);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, list.indices(), GL15.GL_STREAM_DRAW);
        program.bind();
        program.setUniformVec2("uViewport", viewportWidth, viewportHeight);
        program.setUniformInt("uAtlas", 0);
    }

    @Override
    public void setScissor(UiDrawListCompiler.Scissor scissor) {
        if (scissor == null) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        } else {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(scissor.x(), scissor.y(), scissor.w(), scissor.h());
        }
    }

    @Override
    public void bindAtlas(int atlasId) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureOfAtlas.applyAsInt(atlasId));
    }

    @Override
    public void multiDrawElementsIndirect(int firstCommand, int commandCount) {
        IntBuffer counts = MemoryUtil.memAllocInt(commandCount);
        IntBuffer baseVertices = MemoryUtil.memAllocInt(commandCount);
        PointerBuffer offsets = MemoryUtil.memAllocPointer(commandCount);
        try {
            for (int i = 0; i < commandCount; i++) {
                int c = (firstCommand + i) * UiDrawListCompiler.COMMAND_INTS;
                counts.put(i, commands[c]);
                offsets.put(i, (long) commands[c + 2] * Integer.BYTES);
                baseVertices.put(i, commands[c + 3]);
            }
            GL32.glMultiDrawElementsBaseVertex(GL11.GL_TRIANGLES, counts, GL11.GL_UNSIGNED_INT, offsets,
                    baseVertices);
        } finally {
            MemoryUtil.memFree(counts);
            MemoryUtil.memFree(baseVertices);
            MemoryUtil.memFree(offsets);
        }
    }

    @Override
    public void close() {
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
        GL15.glDeleteBuffers(ibo);
    }
}
