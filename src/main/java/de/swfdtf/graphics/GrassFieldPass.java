package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;

import java.util.SplittableRandom;

/**
 * Instanziertes Zeichnen zehntausender gekrümmter Grashalme mit {@link GrassBendMap} und Windböen
 * ({@code #1726}). Braucht einen aktiven GL-3.3-Kontext.
 */
public final class GrassFieldPass implements AutoCloseable {

    /** Segmente je Halm. */
    public static final int SEGMENTS = 5;
    /** Vertices je Halm (Triangle-Strip). */
    public static final int VERTICES_PER_BLADE = (SEGMENTS + 1) * 2;

    /** Vertex-Shader mit Ausgang {@code vWorld}. */
    public static final String VERTEX_GLSL = """
            #version 330 core
            layout(location = 0) in vec4 aBlade;
            uniform sampler2D uBend;
            uniform float uSize;
            uniform float uTime;
            uniform float uWind;
            uniform mat4 uViewProjection;
            out vec3 vWorld;
            void main() {
                float s = float(gl_VertexID / 2) / 5.0;
                float side = float(gl_VertexID % 2) * 2.0 - 1.0;
                vec2 bend = texture(uBend, aBlade.xy / uSize).rg;
                float gust = uWind * sin(uTime * 2.0 + aBlade.x * 0.7 + aBlade.y * 0.4);
                float h = aBlade.z;
                vec2 across = vec2(cos(aBlade.w), sin(aBlade.w));
                vec2 lean = (bend * 0.9 + vec2(-across.y, across.x) * 0.2 + vec2(gust, 0.0)) * h * s * s;
                float amount = min(length(bend), 1.0);
                vec3 p = vec3(aBlade.x, h * s * (1.0 - 0.6 * amount * s), aBlade.y);
                p.xz += lean + across * side * 0.02 * (1.0 - s);
                vWorld = p;
                gl_Position = uViewProjection * vec4(p, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            in vec3 vWorld;
            out vec4 fragColor;
            void main() {
                float h = clamp(vWorld.y * 2.0, 0.0, 1.0);
                fragColor = vec4(mix(vec3(0.08, 0.3, 0.05), vec3(0.4, 0.75, 0.2), h), 1.0);
            }
            """;

    private final ShaderProgram program = new ShaderProgram(VERTEX_GLSL, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();
    private final int instances = GL15.glGenBuffers();
    private final int texture = GL11.glGenTextures();
    private final int count;

    /**
     * Streut Halme deterministisch über die Fläche der Karte.
     *
     * @param count Halmzahl
     * @param size Kantenlänge
     * @param seed Startwert
     */
    public GrassFieldPass(int count, double size, long seed) {
        this.count = count;
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instances);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, blades(count, size, seed), GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, 16, 0);
        GL33.glVertexAttribDivisor(0, 1);
        GL30.glBindVertexArray(0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
    }

    /**
     * Instanzdaten je Halm: x, z, Höhe, Drehung.
     *
     * @param count Halmzahl
     * @param size Kantenlänge
     * @param seed Startwert
     * @return {@code count*4} Werte
     */
    public static float[] blades(int count, double size, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        float[] out = new float[count * 4];
        for (int i = 0; i < count; i++) {
            out[i * 4] = (float) (random.nextDouble() * size);
            out[i * 4 + 1] = (float) (random.nextDouble() * size);
            out[i * 4 + 2] = (float) (0.3 + 0.2 * random.nextDouble());
            out[i * 4 + 3] = (float) (random.nextDouble() * Math.PI);
        }
        return out;
    }

    /**
     * Zeichnet das Feld in das gebundene Ziel.
     *
     * @param map Biegekarte
     * @param viewProjection Matrix (spaltenweise)
     * @param time Zeit
     * @param wind Windstärke
     */
    public void render(GrassBendMap map, float[] viewProjection, float time, float wind) {
        program.bind();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RG32F, map.resolution(), map.resolution(), 0, GL30.GL_RG,
                GL11.GL_FLOAT, map.data());
        program.setUniformInt("uBend", 0);
        program.setUniformFloat("uSize", (float) map.size());
        program.setUniformFloat("uTime", time);
        program.setUniformFloat("uWind", wind);
        GL20.glUniformMatrix4fv(program.getUniformLocation("uViewProjection"), false, viewProjection);
        GL30.glBindVertexArray(vao);
        GL31.glDrawArraysInstanced(GL11.GL_TRIANGLE_STRIP, 0, VERTICES_PER_BLADE, count);
        GL30.glBindVertexArray(0);
        program.unbind();
    }

    @Override
    public void close() {
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(instances);
        GL11.glDeleteTextures(texture);
    }
}
