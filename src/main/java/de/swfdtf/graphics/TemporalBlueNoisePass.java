package de.swfdtf.graphics;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.FloatBuffer;

/**
 * Zeitliches Blue-Noise-Dithering ({@code #1497}): eine 64x64x16-Textur (16 unabhängige Void-and-Cluster-Lagen)
 * mit Golden-Ratio-Versatz je Frame quantisiert RGB und Alpha ohne Banding und harte Kanten.
 */
public final class TemporalBlueNoisePass implements AutoCloseable {

    /** Kantenlänge einer Lage. */
    public static final int SIZE = PaletteDitherPass.NOISE_SIZE;
    /** Anzahl Lagen. */
    public static final int SLICES = 16;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uSource;
            uniform sampler3D uNoise;
            uniform int uSlice;
            uniform float uOffset;
            uniform float uSteps;
            out vec4 fragColor;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                float n = texelFetch(uNoise, ivec3(p % 64, uSlice), 0).r;
                float t = fract(n + uOffset);
                fragColor = floor(texelFetch(uSource, p, 0) * uSteps + t) / uSteps;
            }
            """;

    private static float[] noise;

    private final int program = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();
    private final int texture = GL11.glGenTextures();

    /** Erzeugt Shader und Rauschtextur. */
    public TemporalBlueNoisePass() {
        float[] data = noiseVolume();
        FloatBuffer buffer = BufferUtils.createFloatBuffer(data.length).put(data).flip();
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, texture);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL30.GL_R32F, SIZE, SIZE, SLICES, 0, GL11.GL_RED,
                GL11.GL_FLOAT, buffer);
    }

    /**
     * Liefert die Rauschwerte, Lage für Lage; jede Lage enthält jeden Rang {@code (r + 0,5) / 4096} einmal.
     *
     * @return {@code 64 * 64 * 16} Werte
     */
    public static synchronized float[] noiseVolume() {
        if (noise == null) {
            float[] volume = new float[SIZE * SIZE * SLICES];
            for (int slice = 0; slice < SLICES; slice++) {
                int[] ranks = PaletteDitherPass.voidAndCluster(SIZE, 1497L + slice);
                for (int i = 0; i < ranks.length; i++) {
                    volume[slice * ranks.length + i] = (ranks[i] + 0.5f) / ranks.length;
                }
            }
            noise = volume;
        }
        return noise.clone();
    }

    /**
     * Quantisiert die Quelle ins Ziel.
     *
     * @param sourceTexture Quelle
     * @param targetFbo     Ziel-Framebuffer
     * @param width         Breite
     * @param height        Höhe
     * @param levels        Stufen je Kanal ({@code >= 2})
     * @param frame         Frame-Nummer
     */
    public void render(int sourceTexture, int targetFbo, int width, int height, int levels, int frame) {
        if (levels < 2) {
            throw new IllegalArgumentException("Mindestens 2 Stufen: " + levels);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glDisable(GL11.GL_BLEND);
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uSource"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uNoise"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uSlice"), Math.floorMod(frame, SLICES));
        double offset = frame * 0.6180339887498949;
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uOffset"), (float) (offset - Math.floor(offset)));
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uSteps"), levels - 1);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, texture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, sourceTexture);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL11.glDeleteTextures(texture);
        GL30.glDeleteVertexArrays(vao);
    }
}
