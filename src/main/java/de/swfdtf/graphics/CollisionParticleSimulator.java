package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * GPU-Partikel mit Tiefenpuffer-Kollision per Ping-Pong-Transform-Feedback unter GL 3.3 Core
 * ({@code #1695}).
 *
 * <p>Je Partikel {@code vec4(position.xyz, leben)} und {@code vec4(tempo.xyz, 0)}. Koordinaten sind der
 * Clip-Raum der Tiefenkarte: {@code xy} in {@code [-1, 1]}, {@code z} als Tiefenwert {@code [0, 1]} mit
 * wachsender Entfernung. Taucht ein Partikel hinter die Oberfläche, wird es an der Normale der Tiefenkarte
 * gespiegelt. Nach der Initialisierung lädt die CPU keine Vertices mehr hoch.</p>
 */
public final class CollisionParticleSimulator implements AutoCloseable {

    private static final String UPDATE = """
            #version 330 core
            layout(location = 0) in vec4 aPos;
            layout(location = 1) in vec4 aVel;
            uniform sampler2D uDepth;
            uniform float uDt;
            uniform vec4 uGravity;
            out vec4 vPos;
            out vec4 vVel;
            float surface(vec2 p) { return texture(uDepth, p * 0.5 + 0.5).r; }
            void main() {
                vec3 v = aVel.xyz + uGravity.xyz * uDt;
                vec3 p = aPos.xyz + v * uDt;
                float s = surface(p.xy);
                if (p.z > s && aPos.z <= surface(aPos.xy) + 0.05) {
                    float e = 2.0 / float(textureSize(uDepth, 0).x);
                    vec3 n = normalize(vec3((surface(p.xy + vec2(e, 0.0)) - surface(p.xy - vec2(e, 0.0)))
                            / (2.0 * e), (surface(p.xy + vec2(0.0, e)) - surface(p.xy - vec2(0.0, e))) / (2.0 * e),
                            -1.0));
                    if (dot(v, n) < 0.0) v = reflect(v, n) * uGravity.w;
                    p = vec3(aPos.xy, min(aPos.z, s));
                }
                vPos = vec4(p, aPos.w - uDt);
                vVel = vec4(v, 0.0);
            }
            """;

    private final int count;
    private final int program;
    private final int[] buffers = new int[2];
    private final int[] arrays = new int[2];
    private int current;
    private long uploadedBytes;

    /**
     * Lädt die Startpartikel einmalig hoch.
     *
     * @param initial je Partikel 8 Floats: Position, Leben, Tempo, 0
     */
    public CollisionParticleSimulator(float[] initial) {
        if (initial.length == 0 || initial.length % 8 != 0) {
            throw new IllegalArgumentException("8 Floats je Partikel erwartet");
        }
        this.count = initial.length / 8;
        int shader = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
        GL20.glShaderSource(shader, UPDATE);
        GL20.glCompileShader(shader);
        program = GL20.glCreateProgram();
        GL20.glAttachShader(program, shader);
        GL30.glTransformFeedbackVaryings(program, new CharSequence[] {"vPos", "vVel"}, GL30.GL_INTERLEAVED_ATTRIBS);
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(shader);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Partikel-Shader: " + GL20.glGetProgramInfoLog(program));
        }
        for (int i = 0; i < 2; i++) {
            arrays[i] = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(arrays[i]);
            buffers[i] = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[i]);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, initial, GL15.GL_DYNAMIC_COPY);
            uploadedBytes += (long) initial.length * Float.BYTES;
            for (int a = 0; a < 2; a++) {
                GL20.glEnableVertexAttribArray(a);
                GL20.glVertexAttribPointer(a, 4, GL11.GL_FLOAT, false, 32, a * 16L);
            }
        }
        GL30.glBindVertexArray(0);
    }

    /**
     * Rechnet einen Zeitschritt vollständig auf der GPU.
     *
     * @param depthTexture Tiefenkarte der Szene
     * @param dt Zeitschritt
     * @param gravity Beschleunigung (xyz)
     * @param bounce Restgeschwindigkeit nach dem Abprall
     */
    public void step(int depthTexture, float dt, float[] gravity, float bounce) {
        GL20.glUseProgram(program);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTexture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uDepth"), 0);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uDt"), dt);
        GL20.glUniform4f(GL20.glGetUniformLocation(program, "uGravity"), gravity[0], gravity[1], gravity[2], bounce);
        GL30.glBindVertexArray(arrays[current]);
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, buffers[1 - current]);
        GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBeginTransformFeedback(GL11.GL_POINTS);
        GL11.glDrawArrays(GL11.GL_POINTS, 0, count);
        GL30.glEndTransformFeedback();
        GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, 0);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
        current = 1 - current;
    }

    /**
     * Liefert: Vertex-Array mit dem aktuellen Zustand (Attribut 0 = Position) zum Zeichnen als Punkte.
     *
     * @return Vertex-Array mit dem aktuellen Zustand (Attribut 0 = Position) zum Zeichnen als Punkte
     */
    public int vertexArray() {
        return arrays[current];
    }

    /**
     * Liest den Zustand zurück (nur für Werkzeuge und Tests).
     *
     * @return 8 Floats je Partikel
     */
    public float[] readBack() {
        float[] data = new float[count * 8];
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[current]);
        GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, 0, data);
        return data;
    }

    /**
     * Liefert: insgesamt von der CPU hochgeladene Vertex-Bytes.
     *
     * @return insgesamt von der CPU hochgeladene Vertex-Bytes
     */
    public long uploadedBytes() {
        return uploadedBytes;
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL15.glDeleteBuffers(buffers);
        GL30.glDeleteVertexArrays(arrays);
    }
}
