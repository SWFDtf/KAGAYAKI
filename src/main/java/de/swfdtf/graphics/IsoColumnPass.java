package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Isometrische Höhensäulen mit Tiefe je Pixel aus der Basis-Y-Linie ({@code #1524}). Jede Wand oder Figur ist eine
 * senkrechte Säule über der Bodenlinie {@code (x0, baseY0)-(x1, baseY1)}; alle Pixel übernehmen die Tiefe der
 * Bodenlinie unter sich, unabhängig von Höhe und Geschoss. Die Zeichenreihenfolge spielt keine Rolle. Bildschirm-y
 * zeigt nach unten; größere Basis-Y liegt vorn. Braucht einen Tiefenpuffer.
 */
public final class IsoColumnPass implements AutoCloseable {

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec4 aPos;
            uniform vec2 uViewport;
            out float vBase;
            out vec2 vUv;
            void main() {
                vBase = aPos.z;
                int i = gl_VertexID;
                vUv = vec2(float(i & 1), float(i >> 1));
                gl_Position = vec4(aPos.x / uViewport.x * 2.0 - 1.0, 1.0 - aPos.y / uViewport.y * 2.0, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uTexture;
            uniform bool uTextured;
            uniform vec4 uColor;
            uniform vec2 uRange;
            uniform float uLayer;
            in float vBase;
            in vec2 vUv;
            out vec4 fragColor;
            void main() {
                vec4 c = uTextured ? texture(uTexture, vUv) * uColor : uColor;
                if (c.a < 0.5) {
                    discard;
                }
                gl_FragDepth = 0.9 - 0.8 * clamp((vBase - uRange.x) / (uRange.y - uRange.x), 0.0, 1.0)
                        - uLayer * 0.000001;
                fragColor = c;
            }
            """;

    /**
     * Eine Säule.
     *
     * @param x0        linker Fußpunkt x
     * @param baseY0    linker Fußpunkt y
     * @param x1        rechter Fußpunkt x
     * @param baseY1    rechter Fußpunkt y
     * @param elevation Abstand der Unterkante über dem Boden (Geschoss)
     * @param height    Säulenhöhe
     * @param layer     Vorrang bei gleicher Tiefe (höher gewinnt)
     */
    public record Column(float x0, float baseY0, float x1, float baseY1, float elevation, float height, int layer) {
    }

    private final ShaderProgram program = new ShaderProgram(VERTEX, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();
    private final int vbo = GL15.glGenBuffers();

    /** Erzeugt den Pass (GL-Kontext erforderlich). */
    public IsoColumnPass() {
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, 16, 0L);
        GL30.glBindVertexArray(0);
    }

    /**
     * Beginnt den Pass und löscht den Tiefenpuffer.
     *
     * @param viewportW Zielbreite
     * @param viewportH Zielhöhe
     * @param minBaseY  kleinste Basis-Y der Szene
     * @param maxBaseY  größte Basis-Y der Szene
     */
    public void begin(int viewportW, int viewportH, float minBaseY, float maxBaseY) {
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        program.bind();
        program.setUniformVec2("uViewport", viewportW, viewportH);
        program.setUniformVec2("uRange", minBaseY, maxBaseY);
        program.setUniformInt("uTexture", 0);
    }

    /**
     * Zeichnet eine Säule.
     *
     * @param c       Säule
     * @param texture Textur ({@code v=0} unten) oder {@code 0}
     * @param r       Rot
     * @param g       Grün
     * @param b       Blau
     */
    public void draw(Column c, int texture, float r, float g, float b) {
        float bottom0 = c.baseY0() - c.elevation();
        float bottom1 = c.baseY1() - c.elevation();
        float[] data = {
            c.x0(), bottom0, c.baseY0(), 0, c.x1(), bottom1, c.baseY1(), 0,
            c.x0(), bottom0 - c.height(), c.baseY0(), 0, c.x1(), bottom1 - c.height(), c.baseY1(), 0};
        program.setUniformVec4("uColor", r, g, b, 1);
        program.setUniformInt("uTextured", texture != 0 ? 1 : 0);
        program.setUniformFloat("uLayer", c.layer());
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STREAM_DRAW);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        GL30.glBindVertexArray(0);
    }

    /** Beendet den Pass. */
    public void end() {
        program.unbind();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
    }

    @Override
    public void close() {
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
    }
}
