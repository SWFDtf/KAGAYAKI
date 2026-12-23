package de.swfdtf.graphics;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * 2.5D-Karte mit perspektivisch korrekten UVs über eine homogene {@code q}-Koordinate ({@code #1489}).
 *
 * <p>Ecken stehen als {@code x, y} in der Reihenfolge unten links, unten rechts, oben rechts, oben links
 * (UV {@code 00, 10, 11, 01}).</p>
 */
public final class PerspectiveQuad2D {

    private static final double[] UV = {0, 0, 1, 0, 1, 1, 0, 1};

    private PerspectiveQuad2D() {
    }

    /**
     * Projiziert eine um die Hochachse ({@code yaw}) und Querachse ({@code pitch}) gekippte Karte.
     *
     * @param cx     Mitte X
     * @param cy     Mitte Y
     * @param width  Breite
     * @param height Höhe
     * @param yaw    Drehung um die Hochachse in Radiant
     * @param pitch  Drehung um die Querachse in Radiant
     * @param focal  Brennweite in denselben Einheiten
     * @return vier Ecken
     */
    public static double[] tilt(double cx, double cy, double width, double height, double yaw, double pitch,
                                double focal) {
        double[] out = new double[8];
        for (int i = 0; i < 4; i++) {
            double x = (UV[i * 2] - 0.5) * width;
            double y = (UV[i * 2 + 1] - 0.5) * height;
            double x1 = x * Math.cos(yaw);
            double z1 = x * Math.sin(yaw);
            double y2 = y * Math.cos(pitch) - z1 * Math.sin(pitch);
            double z2 = y * Math.sin(pitch) + z1 * Math.cos(pitch);
            double s = focal / (focal + z2);
            out[i * 2] = cx + x1 * s;
            out[i * 2 + 1] = cy + y2 * s;
        }
        return out;
    }

    /**
     * Erzeugt je Ecke {@code x, y, u*q, v*q, q}.
     *
     * @param c konvexes Viereck
     * @return 20 Werte
     * @throws IllegalArgumentException wenn das Viereck nicht konvex ist
     */
    public static float[] vertices(double[] c) {
        double d = (c[4] - c[0]) * (c[7] - c[3]) - (c[5] - c[1]) * (c[6] - c[2]);
        double s = ((c[2] - c[0]) * (c[7] - c[3]) - (c[3] - c[1]) * (c[6] - c[2])) / d;
        double t = ((c[2] - c[0]) * (c[5] - c[1]) - (c[3] - c[1]) * (c[4] - c[0])) / d;
        if (!(s > 0 && s < 1 && t > 0 && t < 1)) {
            throw new IllegalArgumentException("Viereck ist nicht konvex");
        }
        double[] q = {1 / (1 - s), 1 / (1 - t), 1 / s, 1 / t};
        float[] out = new float[20];
        for (int i = 0; i < 4; i++) {
            out[i * 5] = (float) c[i * 2];
            out[i * 5 + 1] = (float) c[i * 2 + 1];
            out[i * 5 + 2] = (float) (UV[i * 2] * q[i]);
            out[i * 5 + 3] = (float) (UV[i * 2 + 1] * q[i]);
            out[i * 5 + 4] = (float) q[i];
        }
        return out;
    }

    /** GL-Renderer: teilt im Fragment-Shader {@code uq/q}. */
    public static final class GlRenderer implements AutoCloseable {

        private static final String VERTEX = """
                #version 330 core
                layout(location = 0) in vec2 aPos;
                layout(location = 1) in vec3 aUvq;
                uniform vec2 uViewport;
                out vec3 vUvq;
                void main() {
                    vUvq = aUvq;
                    gl_Position = vec4(aPos / uViewport * 2.0 - 1.0, 0.0, 1.0);
                }
                """;

        private static final String FRAGMENT = """
                #version 330 core
                uniform sampler2D uTexture;
                in vec3 vUvq;
                out vec4 fragColor;
                void main() {
                    fragColor = texture(uTexture, vUvq.xy / vUvq.z);
                }
                """;

        private final int program = VfxGlSupport.program(VERTEX, FRAGMENT);
        private final int vao = GL30.glGenVertexArrays();
        private final int vbo = GL15.glGenBuffers();

        /** Legt Programm und Vertex-Puffer an. */
        public GlRenderer() {
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 20, 0L);
            GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, 20, 8L);
            GL20.glEnableVertexAttribArray(0);
            GL20.glEnableVertexAttribArray(1);
            GL30.glBindVertexArray(0);
        }

        /**
         * Zeichnet die Karte in den gebundenen Framebuffer.
         *
         * @param texture   Textur
         * @param vertices  Ergebnis von {@link PerspectiveQuad2D#vertices(double[])} in Viewport-Pixeln
         * @param viewportW Viewport-Breite
         * @param viewportH Viewport-Höhe
         */
        public void render(int texture, float[] vertices, int viewportW, int viewportH) {
            GL20.glUseProgram(program);
            GL20.glUniform2f(GL20.glGetUniformLocation(program, "uViewport"), viewportW, viewportH);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER,
                    BufferUtils.createFloatBuffer(vertices.length).put(vertices).flip(), GL15.GL_STREAM_DRAW);
            GL11.glDrawArrays(GL11.GL_TRIANGLE_FAN, 0, 4);
            GL30.glBindVertexArray(0);
            GL20.glUseProgram(0);
        }

        @Override
        public void close() {
            GL20.glDeleteProgram(program);
            GL15.glDeleteBuffers(vbo);
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
