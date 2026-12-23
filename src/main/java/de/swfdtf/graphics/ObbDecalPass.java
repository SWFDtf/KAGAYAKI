package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Deferred-Decal-Pass über orientierte Quader ({@code #1682}).
 *
 * <p>Die Weltposition jedes Pixels wird aus der Tiefentextur rekonstruiert und in den Decal-Raum
 * {@code [-1, 1]³} transformiert; Pixel außerhalb werden verworfen. Projiziert wird entlang der lokalen
 * {@code z}-Achse. Ziel ist ein G-Buffer-FBO mit drei Farbzielen (Albedo, Normale als {@code n·0,5+0,5},
 * Roughness); die Tiefentextur darf nicht an diesem FBO hängen. Es wird keine Geometrie dupliziert.</p>
 */
public final class ObbDecalPass implements AutoCloseable {

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uDepth;
            uniform sampler2D uDecal;
            uniform mat4 uInvViewProjection;
            uniform mat4 uWorldToDecal;
            uniform vec2 uViewport;
            uniform vec4 uNormalStrength;
            uniform float uRoughness;
            layout(location = 0) out vec4 oAlbedo;
            layout(location = 1) out vec4 oNormal;
            layout(location = 2) out vec4 oRoughness;
            void main() {
                vec2 uv = gl_FragCoord.xy / uViewport;
                float depth = texture(uDepth, uv).r;
                if (depth >= 1.0) discard;
                vec4 world = uInvViewProjection * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
                vec3 local = (uWorldToDecal * vec4(world.xyz / world.w, 1.0)).xyz;
                if (any(greaterThan(abs(local), vec3(1.0)))) discard;
                vec4 decal = texture(uDecal, local.xy * 0.5 + 0.5);
                oAlbedo = decal;
                oNormal = vec4(normalize(uNormalStrength.xyz) * 0.5 + 0.5, decal.a * uNormalStrength.w);
                oRoughness = vec4(uRoughness, 0.0, 0.0, decal.a);
            }
            """;

    private final FullscreenProgram program = new FullscreenProgram(FRAGMENT);

    /** Übersetzt den Shader; benötigt einen GL-Kontext. */
    public ObbDecalPass() {
    }

    /**
     * Projiziert ein Decal in den G-Buffer.
     *
     * @param gbuffer FBO mit Albedo, Normale und Roughness (Draw-Buffers 0 bis 2)
     * @param width Breite
     * @param height Höhe
     * @param depthTexture Szenentiefe
     * @param decalTexture Decal-Farbe, Alpha als Maske
     * @param viewProjection Kameramatrix der Tiefentextur
     * @param decalBox Modellmatrix des Würfels {@code [-1, 1]³} in der Welt
     * @param normal Ersatz-Weltnormale
     * @param normalStrength Stärke der Normalen-Überschreibung in {@code [0, 1]}
     * @param roughness Ersatz-Roughness
     */
    public void apply(int gbuffer, int width, int height, int depthTexture, int decalTexture,
                      Matrix4f viewProjection, Matrix4f decalBox, float[] normal, float normalStrength,
                      float roughness) {
        ShaderProgram shader = program.begin(gbuffer, width, height);
        program.texture(0, "uDepth", depthTexture);
        program.texture(1, "uDecal", decalTexture);
        shader.setUniformMat4("uInvViewProjection", new Matrix4f(viewProjection).invert());
        shader.setUniformMat4("uWorldToDecal", new Matrix4f(decalBox).invert());
        shader.setUniformVec2("uViewport", width, height);
        shader.setUniformVec4("uNormalStrength", normal[0], normal[1], normal[2], normalStrength);
        shader.setUniformFloat("uRoughness", roughness);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        program.draw();
        GL11.glDisable(GL11.GL_BLEND);
    }

    @Override
    public void close() {
        program.close();
    }
}
