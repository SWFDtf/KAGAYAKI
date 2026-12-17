package de.swfdtf.xr;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * GL-Durchgang für Bewegungsvignette und feste Horizontlinie ({@code #6031}), OpenGL 3.3 Core.
 *
 * <p>Wird nach der Szene je Auge in das gebundene Ziel mit aktuellem Viewport gezeichnet. Verändert Programm,
 * VAO und Blend-Zustand (danach ist Blending aus); Tiefen- und Cull-Test müssen nicht vorbereitet werden.</p>
 */
public final class XrComfortPass implements AutoCloseable {

    private static final String VERTEX = """
            #version 330 core
            uniform vec4 uTan;
            out vec2 vTan;
            void main() {
                vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                vTan = vec2(mix(uTan.x, uTan.y, uv.x), mix(uTan.w, uTan.z, uv.y));
                gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            in vec2 vTan;
            uniform float uAperture;
            uniform vec3 uHorizon;
            uniform bool uShowHorizon;
            out vec4 color;
            void main() {
                float angle = atan(length(vTan));
                float shade = smoothstep(uAperture - 0.05, uAperture, angle);
                color = vec4(0.0, 0.0, 0.0, shade);
                if (uShowHorizon) {
                    float d = dot(uHorizon.xy, vTan) + uHorizon.z;
                    float width = max(fwidth(d), 1e-5) * 1.5;
                    if (abs(d) < width && shade < 0.5) {
                        color = vec4(0.55, 0.75, 1.0, 0.6);
                    }
                }
            }
            """;

    private final int program = XrGlPrograms.link(VERTEX, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();

    /** Übersetzt das Programm im aktuellen GL-Kontext. */
    public XrComfortPass() {
    }

    /**
     * Zeichnet Vignette und Horizontlinie für ein Auge.
     *
     * @param fov Sichtfeld des Auges
     * @param apertureDegrees sichtbarer halber Öffnungswinkel
     * @param horizon Koeffizienten aus {@link XrComfort#horizonLine(XrPose)} oder {@code null} ohne Linie
     */
    public void render(XrFov fov, float apertureDegrees, float[] horizon) {
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
        GL20.glUseProgram(program);
        GL20.glUniform4f(GL20.glGetUniformLocation(program, "uTan"), tan(fov.angleLeft()), tan(fov.angleRight()),
                tan(fov.angleUp()), tan(fov.angleDown()));
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uAperture"), (float) Math.toRadians(apertureDegrees));
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uShowHorizon"), horizon == null ? 0 : 1);
        if (horizon != null) {
            GL20.glUniform3f(GL20.glGetUniformLocation(program, "uHorizon"), horizon[0], horizon[1], horizon[2]);
        }
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
        GL11.glDisable(GL11.GL_BLEND);
    }

    private static float tan(float angle) {
        return (float) Math.tan(angle);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL30.glDeleteVertexArrays(vao);
    }
}
