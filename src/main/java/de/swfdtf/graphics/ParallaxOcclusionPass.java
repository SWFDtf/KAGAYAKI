package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

/**
 * Parallax-Occlusion-Mapping mit Selbstverschattung ({@code #1718}) auf einem Quad in der Ebene {@code z = 0},
 * {@code x, y ∈ [−1, 1]}.
 *
 * <p>Die Höhenkarte (Rot, {@code 1} = Quad-Oberfläche) wird im Tangentenraum abgetastet; Strahlen, die den UV-Bereich
 * vor einem Treffer verlassen, werden verworfen (Silhouette). Die Fragment-Tiefe entspricht dem Trefferpunkt.
 * Verlangt einen aktuellen GL-Kontext; Ziel mit Tiefenpuffer ist erlaubt.</p>
 */
public final class ParallaxOcclusionPass implements AutoCloseable {

    private static final String VERTEX = """
            #version 330 core
            uniform mat4 uViewProj;
            out vec3 vPos;
            void main() {
                vec2 p = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1)) * 2.0 - 1.0;
                vPos = vec3(p, 0.0);
                gl_Position = uViewProj * vec4(vPos, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uAlbedo;
            uniform sampler2D uHeight;
            uniform mat4 uViewProj;
            uniform vec3 uCamera;
            uniform vec3 uLight;
            uniform float uScale;
            uniform int uShadow;
            in vec3 vPos;
            out vec4 fragColor;
            const int STEPS = 96;
            float depthAt(vec2 uv) { return 1.0 - textureLod(uHeight, uv, 0.0).r; }
            void main() {
                vec3 v = normalize(uCamera - vPos);
                vec2 uv0 = vPos.xy * 0.5 + 0.5;
                vec2 full = -v.xy / max(v.z, 0.05) * uScale * 0.5;
                float ray = 0.0;
                vec2 uv = uv0;
                float prevRay = 0.0;
                float prevDiff = -depthAt(uv0);
                for (int i = 0; i <= STEPS; i++) {
                    ray = float(i) / float(STEPS);
                    uv = uv0 + full * ray;
                    if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) discard;
                    float diff = ray - depthAt(uv);
                    if (diff >= 0.0) {
                        if (i > 0) ray = mix(prevRay, ray, prevDiff / (prevDiff - diff));
                        uv = uv0 + full * ray;
                        break;
                    }
                    prevRay = ray;
                    prevDiff = diff;
                }
                float lit = 1.0;
                vec3 l = normalize(uLight);
                if (uShadow == 1 && ray > 0.001) {
                    vec2 toLight = l.xy / max(l.z, 0.05) * uScale * 0.5;
                    for (int i = 1; i <= STEPS; i++) {
                        float t = float(i) / float(STEPS);
                        float d = ray * (1.0 - t);
                        if (depthAt(uv + toLight * ray * t) < d - 0.01) { lit = 0.25; break; }
                    }
                }
                vec3 hit = vPos - v * (ray * uScale / max(v.z, 0.05));
                vec4 clip = uViewProj * vec4(hit, 1.0);
                gl_FragDepth = clip.z / clip.w * 0.5 + 0.5;
                fragColor = vec4(textureLod(uAlbedo, uv, 0.0).rgb * lit, 1.0);
            }
            """;

    private final ShaderProgram program = new ShaderProgram(VERTEX, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();

    /** Kompiliert den Shader (verlangt einen GL-Kontext). */
    public ParallaxOcclusionPass() {
    }

    /**
     * Zeichnet das Quad in das gebundene Ziel.
     *
     * @param viewProj    View-Projektion
     * @param camera      Kameraposition
     * @param light       Richtung zum Licht
     * @param heightScale Relieftiefe in Welteinheiten ({@code 0} = flach)
     * @param albedo      Farbtextur
     * @param height      Höhenkarte
     * @param selfShadow  Selbstverschattung
     */
    public void draw(Matrix4f viewProj, Vector3f camera, Vector3f light, float heightScale, int albedo, int height,
            boolean selfShadow) {
        program.bind();
        program.setUniformMat4("uViewProj", viewProj);
        PassGl.uniform(program.getProgramId(), "uCamera", camera.x, camera.y, camera.z);
        PassGl.uniform(program.getProgramId(), "uLight", light.x, light.y, light.z);
        program.setUniformFloat("uScale", heightScale);
        program.setUniformInt("uShadow", selfShadow ? 1 : 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, height);
        program.setUniformInt("uHeight", 1);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, albedo);
        program.setUniformInt("uAlbedo", 0);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        GL30.glBindVertexArray(0);
        program.unbind();
    }

    @Override
    public void close() {
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
    }
}
