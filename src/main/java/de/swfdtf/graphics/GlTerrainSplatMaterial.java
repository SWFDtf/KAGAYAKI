package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Objects;

/**
 * OpenGL-Material für das 8-Layer-Splatmap-Height-Blending ({@code #3835}): kompiliert
 * {@link TerrainSplatBlender#VERTEX_SHADER_GLSL}/{@link TerrainSplatBlender#FRAGMENT_SHADER_GLSL} und bindet die
 * Texturen ({@code GL_TEXTURE_2D_ARRAY} für Albedo+Höhe und Normal/Roughness/AO, zwei Splat-Texturen) samt Uniforms.
 * Die Geometrie liefert der Aufrufer mit {@code vec3}-Position (Attribut 0) und {@code vec3}-Normale (Attribut 1).
 * Benötigt einen aktuellen GL-Kontext (3.3 Core oder neuer).
 */
public final class GlTerrainSplatMaterial implements AutoCloseable {

    private final int program;
    private final int viewProjection;
    private final int layerScale;
    private final int blendDepth;
    private final int terrainSize;
    private final int camera;
    private final int lightDir;
    private final int mode;

    /**
     * Kompiliert und linkt das Material.
     *
     * @throws IllegalStateException bei Shader-Fehlern
     */
    public GlTerrainSplatMaterial() {
        int vs = compile(GL20.GL_VERTEX_SHADER, TerrainSplatBlender.VERTEX_SHADER_GLSL);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, TerrainSplatBlender.FRAGMENT_SHADER_GLSL);
        program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != GL11.GL_TRUE) {
            throw new IllegalStateException("Splat-Material nicht linkbar: " + GL20.glGetProgramInfoLog(program));
        }
        viewProjection = GL20.glGetUniformLocation(program, "uViewProjection");
        layerScale = GL20.glGetUniformLocation(program, "uLayerScale");
        blendDepth = GL20.glGetUniformLocation(program, "uBlendDepth");
        terrainSize = GL20.glGetUniformLocation(program, "uTerrainSize");
        camera = GL20.glGetUniformLocation(program, "uCamera");
        lightDir = GL20.glGetUniformLocation(program, "uLightDir");
        mode = GL20.glGetUniformLocation(program, "uMode");
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) != GL11.GL_TRUE) {
            throw new IllegalStateException("Splat-Material nicht kompilierbar: " + GL20.glGetShaderInfoLog(shader));
        }
        return shader;
    }

    /**
     * Aktiviert das Programm, bindet die Texturen auf die Einheiten 0–3 und setzt alle Uniforms.
     *
     * @param albedoHeightArray {@code GL_TEXTURE_2D_ARRAY} (RGBA8: Albedo + Höhe)
     * @param normalArray       {@code GL_TEXTURE_2D_ARRAY} (RGBA8: Normal xy, Roughness, AO)
     * @param splat0            {@code RGBA8}-Textur der Schichten 0–3
     * @param splat1            {@code RGBA8}-Textur der Schichten 4–7
     * @param layerScales       acht Kachelfaktoren (Wiederholungen je Meter)
     * @param depth             Übergangstiefe des Height-Blendings
     * @param terrainWidth      Terrain-Ausdehnung X in Metern (Splat-UV)
     * @param terrainDepth      Terrain-Ausdehnung Z in Metern
     * @param viewProj          View-Projection-Matrix (16 Floats, spaltenweise)
     * @param camPos            Kameraposition (3 Floats)
     * @param light             Richtung zum Licht (3 Floats)
     * @param outputMode        {@code 0} PBR-beleuchtet, {@code 1} Albedo, {@code 2}/{@code 3} Mischgewichte
     */
    public void bind(int albedoHeightArray, int normalArray, int splat0, int splat1, float[] layerScales,
                     float depth, float terrainWidth, float terrainDepth, float[] viewProj, float[] camPos,
                     float[] light, int outputMode) {
        Objects.requireNonNull(layerScales, "layerScales");
        if (layerScales.length != TerrainSplatBlender.LAYERS) {
            throw new IllegalArgumentException("acht Kachelfaktoren erwartet");
        }
        GL20.glUseProgram(program);
        bindTexture(0, GL30.GL_TEXTURE_2D_ARRAY, albedoHeightArray, "uAlbedoHeight");
        bindTexture(1, GL30.GL_TEXTURE_2D_ARRAY, normalArray, "uNormalRA");
        bindTexture(2, GL11.GL_TEXTURE_2D, splat0, "uSplat0");
        bindTexture(3, GL11.GL_TEXTURE_2D, splat1, "uSplat1");
        GL20.glUniform1fv(layerScale, layerScales);
        GL20.glUniform1f(blendDepth, depth);
        GL20.glUniform2f(terrainSize, terrainWidth, terrainDepth);
        GL20.glUniformMatrix4fv(viewProjection, false, viewProj);
        GL20.glUniform3f(camera, camPos[0], camPos[1], camPos[2]);
        GL20.glUniform3f(lightDir, light[0], light[1], light[2]);
        GL20.glUniform1i(mode, outputMode);
    }

    private void bindTexture(int unit, int target, int texture, String uniform) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(target, texture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, uniform), unit);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
    }
}
