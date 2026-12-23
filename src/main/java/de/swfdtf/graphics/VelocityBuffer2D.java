package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 2D-Bewegungsvektor-Puffer ({@code #1514}): je Pixel {@code aktuelle − vorherige Position} in Pixeln.
 *
 * <p>Konvention wie {@link TemporalAntiAliasing}: Zeile {@code y = 0} zuerst, RG-Werte in Pixeln. Die Rechtecke
 * müssen aus <b>ungejitterten</b> Transformationen stammen, damit ruhende Objekte exakt {@code (0, 0)} liefern.
 * Unbedeckte Pixel sind {@code (0, 0)}; später gezeichnete Objekte überschreiben frühere.</p>
 */
public final class VelocityBuffer2D {

    /**
     * Achsenparalleles Rechteck in Pixeln.
     *
     * @param x linke Kante
     * @param y erste Zeile
     * @param width Breite
     * @param height Höhe
     */
    public record Quad(float x, float y, float width, float height) {
    }

    /**
     * Bewegung eines Objekts zwischen zwei Bildern.
     *
     * @param previous Lage im Vorbild
     * @param current Lage im aktuellen Bild
     */
    public record Motion(Quad previous, Quad current) {
    }

    private Map<Object, Quad> previous = new HashMap<>();
    private Map<Object, Quad> current = new HashMap<>();

    /** Erzeugt einen leeren Puffer ohne bekannte Vorlagen. */
    public VelocityBuffer2D() {
        // Zustand steckt in den Feldern.
    }

    /**
     * Meldet die Lage eines Objekts im aktuellen Bild.
     *
     * @param key Objekt-Schlüssel (über Bilder hinweg stabil)
     * @param quad aktuelle Lage
     * @return Bewegung; beim ersten Auftauchen ohne Verschiebung
     */
    public Motion track(Object key, Quad quad) {
        Objects.requireNonNull(quad, "quad");
        current.put(Objects.requireNonNull(key, "key"), quad);
        return new Motion(previous.getOrDefault(key, quad), quad);
    }

    /** Schließt das Bild ab; nicht mehr gemeldete Objekte werden vergessen. */
    public void endFrame() {
        previous = current;
        current = new HashMap<>();
    }

    /**
     * CPU-Referenz des Velocity-Passes.
     *
     * @param motions Bewegungen in Zeichenreihenfolge
     * @param width Pufferbreite
     * @param height Pufferhöhe
     * @return {@code float[width·height·2]}
     */
    public static float[] rasterize(List<Motion> motions, int width, int height) {
        float[] out = new float[width * height * 2];
        for (Motion m : motions) {
            Quad c = m.current();
            Quad p = m.previous();
            for (int y = 0; y < height; y++) {
                float ly = (y + 0.5f - c.y()) / c.height();
                if (ly < 0f || ly >= 1f) {
                    continue;
                }
                for (int x = 0; x < width; x++) {
                    float lx = (x + 0.5f - c.x()) / c.width();
                    if (lx >= 0f && lx < 1f) {
                        out[(y * width + x) * 2] = c.x() - p.x() + lx * (c.width() - p.width());
                        out[(y * width + x) * 2 + 1] = c.y() - p.y() + ly * (c.height() - p.height());
                    }
                }
            }
        }
        return out;
    }

    /** GPU-Velocity-Pass in eine {@code RG32F}-Textur (verlangt einen aktuellen GL-Kontext). */
    public static final class GlPass implements AutoCloseable {

        private static final String VERTEX = """
                #version 330 core
                uniform vec4 uRect;
                uniform vec2 uTarget;
                out vec2 vLocal;
                void main() {
                    vec2 c = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                    vLocal = c;
                    gl_Position = vec4((uRect.xy + c * uRect.zw) / uTarget * 2.0 - 1.0, 0.0, 1.0);
                }
                """;

        private static final String FRAGMENT = """
                #version 330 core
                uniform vec2 uShift;
                uniform vec2 uGrow;
                in vec2 vLocal;
                out vec2 velocity;
                void main() {
                    velocity = uShift + vLocal * uGrow;
                }
                """;

        private final int width;
        private final int height;
        private final int program = VfxGlSupport.program(VERTEX, FRAGMENT);
        private final int vao = GL30.glGenVertexArrays();
        private final int texture;
        private final int fbo;

        /**
         * Legt Puffer und Programm an.
         *
         * @param width Breite
         * @param height Höhe
         */
        public GlPass(int width, int height) {
            this.width = width;
            this.height = height;
            this.texture = PassGl.texture(GL30.GL_RG32F, width, height, GL11.GL_NEAREST);
            this.fbo = PassGl.framebuffer(texture);
        }

        /**
         * Schreibt die Bewegungsvektoren des Bildes (Puffer wird zuvor geleert, Blending aus).
         *
         * @param motions Bewegungen in Zeichenreihenfolge
         */
        public void render(List<Motion> motions) {
            PassGl.target(fbo, width, height);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[]{0f, 0f, 0f, 0f});
            GL20.glUseProgram(program);
            GL30.glBindVertexArray(vao);
            for (Motion m : motions) {
                Quad c = m.current();
                Quad p = m.previous();
                PassGl.uniform(program, "uRect", c.x(), c.y(), c.width(), c.height());
                PassGl.uniform(program, "uTarget", width, height);
                PassGl.uniform(program, "uShift", c.x() - p.x(), c.y() - p.y());
                PassGl.uniform(program, "uGrow", c.width() - p.width(), c.height() - p.height());
                GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
            }
            GL30.glBindVertexArray(0);
            GL20.glUseProgram(0);
        }

        /**
         * Liefert die Velocity-Textur.
         *
         * @return Textur-ID
         */
        public int texture() {
            return texture;
        }

        /**
         * Liefert das FBO (z. B. zum Auslesen).
         *
         * @return FBO-ID
         */
        public int framebuffer() {
            return fbo;
        }

        @Override
        public void close() {
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(texture);
            GL30.glDeleteVertexArrays(vao);
            GL20.glDeleteProgram(program);
        }
    }
}
