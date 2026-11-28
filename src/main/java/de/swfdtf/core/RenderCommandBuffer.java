package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Backend-neutraler Befehlspuffer für {@link RenderDevice#submit(RenderCommandBuffer, RenderTarget)}
 * ({@code #5423}).
 *
 * <p>Engine-Code zeichnet ausschließlich über diesen Puffer; welches Backend (GL 3.3, GLES 3, WebGL 2) die Befehle
 * ausführt, entscheidet allein das übergebene {@link RenderDevice}. Vertexpositionen liegen in normalisierten
 * Gerätekoordinaten ({@code [-1, 1]}, y nach oben), Farben sind vormultipliziert.</p>
 */
public final class RenderCommandBuffer {

    /** Anzahl Floats pro Vertex: {@code x, y, r, g, b, a}. */
    public static final int FLOATS_PER_VERTEX = 6;

    /** Ein aufgezeichneter Befehl. */
    public sealed interface Command permits Clear, Viewport, Scissor, Blend, DrawTriangles {
    }

    /**
     * Löscht Viewport-/Scissor-unabhängig das gesamte Target mit einer Farbe.
     *
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @param a Alpha
     */
    public record Clear(float r, float g, float b, float a) implements Command {
    }

    /**
     * Setzt den Viewport in Pixeln (Ursprung unten links).
     *
     * @param x      linke Kante
     * @param y      untere Kante
     * @param width  Breite
     * @param height Höhe
     */
    public record Viewport(int x, int y, int width, int height) implements Command {
    }

    /**
     * Aktiviert oder deaktiviert den Scissor-Test.
     *
     * @param enabled ob der Test aktiv ist
     * @param x       linke Kante
     * @param y       untere Kante
     * @param width   Breite
     * @param height  Höhe
     */
    public record Scissor(boolean enabled, int x, int y, int width, int height) implements Command {
    }

    /**
     * Setzt den Mischmodus folgender Zeichenbefehle.
     *
     * @param mode Mischmodus
     */
    public record Blend(RenderBlendMode mode) implements Command {
    }

    /**
     * Zeichnet Dreiecke aus einer Vertexliste ({@link #FLOATS_PER_VERTEX} Floats je Vertex).
     *
     * @param vertices Vertexdaten (Kopie)
     */
    public record DrawTriangles(float[] vertices) implements Command {

        /**
         * Validiert und kopiert die Vertexdaten.
         *
         * @param vertices Vertexdaten
         */
        public DrawTriangles {
            if (vertices.length % (FLOATS_PER_VERTEX * 3) != 0) {
                throw new IllegalArgumentException("Vertexanzahl muss ein Vielfaches von 3 sein");
            }
            vertices = vertices.clone();
        }

        /**
         * Kopie der Vertexdaten.
         *
         * @return Vertexdaten
         */
        @Override
        public float[] vertices() {
            return vertices.clone();
        }

        /**
         * Anzahl der Dreiecke.
         *
         * @return Dreiecke
         */
        public int triangleCount() {
            return vertices.length / (FLOATS_PER_VERTEX * 3);
        }

        float[] rawVertices() {
            return vertices;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof DrawTriangles that && Arrays.equals(vertices, that.vertices);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(vertices);
        }

        @Override
        public String toString() {
            return "DrawTriangles[triangles=" + triangleCount() + "]";
        }
    }

    private final List<Command> commands = new ArrayList<>();

    /** Erzeugt einen leeren Befehlspuffer. */
    public RenderCommandBuffer() {
    }

    /**
     * Zeichnet einen Clear-Befehl auf.
     *
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @param a Alpha
     * @return dieser Puffer
     */
    public RenderCommandBuffer clear(float r, float g, float b, float a) {
        commands.add(new Clear(r, g, b, a));
        return this;
    }

    /**
     * Zeichnet einen Viewport-Befehl auf.
     *
     * @param x      linke Kante
     * @param y      untere Kante
     * @param width  Breite
     * @param height Höhe
     * @return dieser Puffer
     */
    public RenderCommandBuffer viewport(int x, int y, int width, int height) {
        commands.add(new Viewport(x, y, width, height));
        return this;
    }

    /**
     * Aktiviert den Scissor-Test für ein Rechteck.
     *
     * @param x      linke Kante
     * @param y      untere Kante
     * @param width  Breite
     * @param height Höhe
     * @return dieser Puffer
     */
    public RenderCommandBuffer scissor(int x, int y, int width, int height) {
        commands.add(new Scissor(true, x, y, width, height));
        return this;
    }

    /**
     * Deaktiviert den Scissor-Test.
     *
     * @return dieser Puffer
     */
    public RenderCommandBuffer disableScissor() {
        commands.add(new Scissor(false, 0, 0, 0, 0));
        return this;
    }

    /**
     * Setzt den Mischmodus.
     *
     * @param mode Mischmodus
     * @return dieser Puffer
     */
    public RenderCommandBuffer blend(RenderBlendMode mode) {
        commands.add(new Blend(mode));
        return this;
    }

    /**
     * Zeichnet Dreiecke auf.
     *
     * @param vertices Vertexdaten ({@code x, y, r, g, b, a} je Vertex)
     * @return dieser Puffer
     */
    public RenderCommandBuffer drawTriangles(float... vertices) {
        commands.add(new DrawTriangles(vertices));
        return this;
    }

    /**
     * Unveränderliche Sicht auf die aufgezeichneten Befehle.
     *
     * @return Befehle in Aufzeichnungsreihenfolge
     */
    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    /** Verwirft alle Befehle (Wiederverwendung pro Frame). */
    public void reset() {
        commands.clear();
    }
}
