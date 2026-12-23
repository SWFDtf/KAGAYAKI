package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import java.util.List;
import java.util.Objects;

/**
 * Color-Grading mit 32³-LUTs und Live-Blending zwischen Kamera-Zonen ({@code #1710}).
 *
 * <p>Trilineare Interpolation auf dem Residuum {@code LUT(g) − g}; eine Identitäts-LUT ändert dadurch keinen Wert,
 * bei jedem Mischfaktor. {@link #update} wählt die Zonen-LUT zur Kameraposition und blendet zeitlich über;
 * wechselt die Zone mitten in einer Blende zu einer dritten LUT, beginnt die neue Blende bei der bisherigen
 * Zielfarbe.</p>
 */
public final class LutZoneGrading {

    /** Verlangte Gittergröße. */
    public static final int LUT_SIZE = 32;

    /**
     * Kamera-Zone (Rechteck in der XZ-Ebene).
     *
     * @param minX links
     * @param minZ vorn
     * @param maxX rechts
     * @param maxZ hinten
     * @param lut  LUT der Zone
     */
    public record Zone(float minX, float minZ, float maxX, float maxZ, CubeLut3DPass.Lut lut) {
    }

    private final List<Zone> zones;
    private final CubeLut3DPass.Lut outside;
    private final float fadeSeconds;
    private CubeLut3DPass.Lut from;
    private CubeLut3DPass.Lut to;
    private float blend = 1;

    /**
     * Erzeugt die Steuerung.
     *
     * @param zones       Zonen, erste passende gewinnt
     * @param outside     LUT außerhalb aller Zonen
     * @param fadeSeconds Blenddauer
     */
    public LutZoneGrading(List<Zone> zones, CubeLut3DPass.Lut outside, float fadeSeconds) {
        this.zones = List.copyOf(zones);
        this.outside = requireSize(outside);
        this.zones.forEach(z -> requireSize(z.lut()));
        if (!(fadeSeconds > 0)) {
            throw new IllegalArgumentException("fadeSeconds muss positiv sein");
        }
        this.fadeSeconds = fadeSeconds;
        this.from = outside;
        this.to = outside;
    }

    private static CubeLut3DPass.Lut requireSize(CubeLut3DPass.Lut lut) {
        if (Objects.requireNonNull(lut, "lut").size() != LUT_SIZE) {
            throw new IllegalArgumentException("LUT muss 32³ sein");
        }
        return lut;
    }

    /**
     * Aktualisiert Zone und Blendfaktor.
     *
     * @param cameraX Kamera X
     * @param cameraZ Kamera Z
     * @param dt      Zeitschritt in Sekunden
     */
    public void update(float cameraX, float cameraZ, float dt) {
        CubeLut3DPass.Lut target = zones.stream()
                .filter(z -> cameraX >= z.minX && cameraX <= z.maxX && cameraZ >= z.minZ && cameraZ <= z.maxZ)
                .map(Zone::lut).findFirst().orElse(outside);
        if (target != to) {
            if (target == from) {
                from = to;
                blend = 1 - blend;
            } else {
                from = to;
                blend = 0;
            }
            to = target;
        }
        blend = Math.min(1, blend + dt / fadeSeconds);
    }

    /**
     * Ausgangs-LUT der Blende.
     *
     * @return LUT
     */
    public CubeLut3DPass.Lut from() {
        return from;
    }

    /**
     * Ziel-LUT der Blende.
     *
     * @return LUT
     */
    public CubeLut3DPass.Lut to() {
        return to;
    }

    /**
     * Blendfaktor von {@link #from()} nach {@link #to()}.
     *
     * @return {@code 0..1}
     */
    public float blend() {
        return blend;
    }

    /** GPU-Post-Pass; verlangt einen aktuellen GL-Kontext. */
    public static final class GlPass implements AutoCloseable {

        private static final String FRAGMENT = """
                #version 330 core
                uniform sampler2D uSource;
                uniform sampler3D uFrom;
                uniform sampler3D uTo;
                uniform float uBlend;
                out vec4 fragColor;
                vec3 tri(sampler3D lut, vec3 g) {
                    ivec3 i = ivec3(min(floor(g), vec3(30.0)));
                    vec3 f = g - vec3(i);
                    vec3 c00 = mix(texelFetch(lut, i, 0).rgb, texelFetch(lut, i + ivec3(1, 0, 0), 0).rgb, f.x);
                    vec3 c10 = mix(texelFetch(lut, i + ivec3(0, 1, 0), 0).rgb,
                                   texelFetch(lut, i + ivec3(1, 1, 0), 0).rgb, f.x);
                    vec3 c01 = mix(texelFetch(lut, i + ivec3(0, 0, 1), 0).rgb,
                                   texelFetch(lut, i + ivec3(1, 0, 1), 0).rgb, f.x);
                    vec3 c11 = mix(texelFetch(lut, i + ivec3(0, 1, 1), 0).rgb,
                                   texelFetch(lut, i + ivec3(1, 1, 1), 0).rgb, f.x);
                    return mix(mix(c00, c10, f.y), mix(c01, c11, f.y), f.z);
                }
                void main() {
                    vec4 c = texelFetch(uSource, ivec2(gl_FragCoord.xy), 0);
                    vec3 g = clamp(c.rgb, 0.0, 1.0) * 31.0;
                    fragColor = vec4(c.rgb + mix(tri(uFrom, g), tri(uTo, g), uBlend), c.a);
                }
                """;

        private final FullscreenProgram program = new FullscreenProgram(FRAGMENT);
        private final java.util.Map<CubeLut3DPass.Lut, Integer> textures = new java.util.IdentityHashMap<>();

        /** Kompiliert den Shader (verlangt einen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Graduiert die Quelle mit dem aktuellen Blendzustand.
         *
         * @param source    Quelltextur
         * @param width     Breite
         * @param height    Höhe
         * @param targetFbo Ziel
         * @param state     Zonen-Zustand
         */
        public void render(int source, int width, int height, int targetFbo, LutZoneGrading state) {
            int a = textures.computeIfAbsent(state.from(), GlPass::upload);
            int b = textures.computeIfAbsent(state.to(), GlPass::upload);
            ShaderProgram p = program.begin(targetFbo, width, height);
            program.texture(0, "uSource", source);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, a);
            GL13.glActiveTexture(GL13.GL_TEXTURE2);
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, b);
            p.setUniformInt("uFrom", 1);
            p.setUniformInt("uTo", 2);
            p.setUniformFloat("uBlend", state.blend());
            program.draw();
        }

        private static int upload(CubeLut3DPass.Lut lut) {
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, tex);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL30.GL_RGB32F, LUT_SIZE, LUT_SIZE, LUT_SIZE, 0, GL11.GL_RGB,
                    GL11.GL_FLOAT, lut.residual());
            return tex;
        }

        @Override
        public void close() {
            program.close();
            textures.values().forEach(GL11::glDeleteTextures);
        }
    }
}
