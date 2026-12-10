package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.Objects;

/**
 * Batched-Line-Renderer für das Physik-Debug-Overlay ({@code #3650}): zeichnet den Inhalt eines
 * {@link DebugLineBuffer} (Collider-Formen, Kontaktpunkte und -normalen, AABB-Baum-Knoten, Sleep-Farbcodierung) mit
 * <em>einem</em> instanzierten Draw-Call. Der GPU-Vertexpuffer wird genau einmal in der Kapazität des CPU-Puffers
 * angelegt und danach nur noch mit {@code glBufferSubData} beschrieben, es gibt also keine Per-Frame-Reallokation
 * ({@link #bufferAllocations()} bleibt 1). Benötigt einen aktuellen OpenGL-Kontext (3.3 Core genügt).
 */
public final class PhysicsDebugRenderer implements AutoCloseable {

    /** Vertex-Shader: Position und Farbe je Linienvertex (kein Instancing). */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec4 aColor;
            uniform vec4 uView;
            out vec4 vColor;
            void main() {
                gl_Position = vec4(aPos * uView.xy + uView.zw, 0.0, 1.0);
                vColor = aColor;
            }
            """;

    /** Fragment-Shader: vormultiplizierte Ausgabe. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            in vec4 vColor;
            out vec4 fragColor;
            void main() {
                fragColor = vec4(vColor.rgb * vColor.a, vColor.a);
            }
            """;

    private static final int VERTEX_BYTES = DebugLineBuffer.LINE_BYTES / 2;

    private final DebugLineBuffer lines;
    private final ShaderProgram program;
    private final int vao;
    private final int vbo;
    private final int capacityBytes;
    private int bufferAllocations;

    /**
     * Erzeugt den Renderer samt GL-Puffer in der Kapazität des CPU-Puffers.
     *
     * @param lines Linienpuffer, den dieser Renderer zeichnet (Besitz bleibt beim Aufrufer)
     */
    public PhysicsDebugRenderer(DebugLineBuffer lines) {
        this.lines = Objects.requireNonNull(lines, "lines");
        this.program = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
        this.capacityBytes = lines.capacity() * DebugLineBuffer.LINE_BYTES;
        this.vao = GL30.glGenVertexArrays();
        this.vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) capacityBytes, GL15.GL_STREAM_DRAW);
        bufferAllocations = 1;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, VERTEX_BYTES, 0L);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_UNSIGNED_BYTE, true, VERTEX_BYTES, 8L);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Lädt die Linien hoch (ohne Reallokation) und zeichnet sie mit einem Draw-Call.
     *
     * @param scaleX Weltkoordinate → NDC: Faktor für x (z. B. {@code 2 / sichtbareBreite})
     * @param scaleY Faktor für y
     * @param offX   Verschiebung in NDC für x
     * @param offY   Verschiebung in NDC für y
     * @return Zahl gezeichneter Linien
     */
    public int draw(float scaleX, float scaleY, float offX, float offY) {
        upload();
        return drawUploaded(scaleX, scaleY, offX, offY);
    }

    /** Überträgt die belegten Bytes des CPU-Puffers in den vorhandenen GPU-Puffer ({@code glBufferSubData}). */
    public void upload() {
        ByteBuffer data = lines.data();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        if (data.remaining() > 0) {
            GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, data);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Zeichnet den zuletzt hochgeladenen Inhalt.
     *
     * @param scaleX Faktor für x (Welt → NDC)
     * @param scaleY Faktor für y
     * @param offX   NDC-Verschiebung x
     * @param offY   NDC-Verschiebung y
     * @return Zahl gezeichneter Linien
     */
    public int drawUploaded(float scaleX, float scaleY, float offX, float offY) {
        int count = lines.lineCount();
        if (count == 0) {
            return 0;
        }
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        program.bind();
        program.setUniformVec4("uView", scaleX, scaleY, offX, offY);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_LINES, 0, count * 2);
        GL30.glBindVertexArray(0);
        program.unbind();
        if (!blend) {
            GL11.glDisable(GL11.GL_BLEND);
        }
        return count;
    }

    /**
     * Liefert die Zahl der GPU-Puffer-Allokationen seit Erzeugung (stets 1).
     *
     * @return Allokationen
     */
    public int bufferAllocations() {
        return bufferAllocations;
    }

    /**
     * Liefert den Namen des GPU-Vertexpuffers (bleibt über die gesamte Lebensdauer gleich).
     *
     * @return GL-Puffername
     */
    public int bufferName() {
        return vbo;
    }

    /**
     * Liefert die Größe des GPU-Puffers in Bytes.
     *
     * @return Bytes
     */
    public int bufferCapacityBytes() {
        return capacityBytes;
    }

    @Override
    public void close() {
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
    }
}
