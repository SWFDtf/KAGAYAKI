package de.swfdtf.graphics;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL40;
import org.lwjgl.opengl.GL43;

import java.util.List;

/**
 * Zeichnet viele Meshes eines Material-Archetyps aus gemeinsamen Puffern: mit {@code glMultiDrawElementsIndirect},
 * sonst als CPU-Schleife mit {@code glDrawElementsBaseVertex} ({@code #1672}). VAO samt Indexpuffer und Programm
 * bindet der Aufrufer.
 */
public final class MeshIndirectDrawer {

    /** Ints je {@code DrawElementsIndirectCommand}. */
    public static final int COMMAND_INTS = 5;

    /**
     * Ein sichtbares Mesh.
     *
     * @param indexCount Indexzahl
     * @param firstIndex erster Index
     * @param baseVertex Vertex-Offset
     */
    public record Draw(int indexCount, int firstIndex, int baseVertex) {
    }

    private final boolean indirect;

    /** Prüft die Fähigkeit des aktuellen Kontexts einmalig. */
    public MeshIndirectDrawer() {
        this.indirect = GL.getCapabilities().OpenGL43 || GL.getCapabilities().GL_ARB_multi_draw_indirect;
    }

    /**
     * Gibt an, ob der Indirect-Pfad genutzt wird.
     *
     * @return {@code true} mit Multi-Draw-Indirect
     */
    public boolean usesIndirect() {
        return indirect;
    }

    /**
     * Baut die Indirect-Commands ({@code count, instanceCount, firstIndex, baseVertex, baseInstance}).
     *
     * @param draws Meshes
     * @return Command-Daten
     */
    public static int[] commands(List<Draw> draws) {
        int[] out = new int[draws.size() * COMMAND_INTS];
        for (int i = 0; i < draws.size(); i++) {
            Draw d = draws.get(i);
            int o = i * COMMAND_INTS;
            out[o] = d.indexCount();
            out[o + 1] = 1;
            out[o + 2] = d.firstIndex();
            out[o + 3] = d.baseVertex();
        }
        return out;
    }

    /**
     * Zeichnet die Meshes (32-Bit-Indizes, Dreiecke).
     *
     * @param draws Meshes
     * @return abgesetzte Draw-Aufrufe
     */
    public int draw(List<Draw> draws) {
        if (draws.isEmpty()) {
            return 0;
        }
        if (indirect) {
            int buffer = GL15.glGenBuffers();
            GL15.glBindBuffer(GL40.GL_DRAW_INDIRECT_BUFFER, buffer);
            GL15.glBufferData(GL40.GL_DRAW_INDIRECT_BUFFER, commands(draws), GL15.GL_STREAM_DRAW);
            GL43.glMultiDrawElementsIndirect(GL11.GL_TRIANGLES, GL11.GL_UNSIGNED_INT, 0L, draws.size(), 0);
            GL15.glBindBuffer(GL40.GL_DRAW_INDIRECT_BUFFER, 0);
            GL15.glDeleteBuffers(buffer);
            return 1;
        }
        for (Draw d : draws) {
            GL32.glDrawElementsBaseVertex(GL11.GL_TRIANGLES, d.indexCount(), GL11.GL_UNSIGNED_INT,
                    (long) d.firstIndex() * Integer.BYTES, d.baseVertex());
        }
        return draws.size();
    }
}
