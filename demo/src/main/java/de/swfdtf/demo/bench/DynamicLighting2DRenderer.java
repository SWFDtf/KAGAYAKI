package de.swfdtf.demo.bench;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * OpenGL-3.3-Renderer der Szene {@link BenchDynamicLighting2D} ohne Compute-Shader (läuft auf macOS-OpenGL 4.1):
 * drei Fullscreen-Passes mit getrennter GPU-Zeitmessung per {@code GL_TIME_ELAPSED}.
 *
 * <ol>
 *   <li><b>light_culling</b>: schreibt je 32-Pixel-Kachel eine 64-Bit-Lichtmaske in eine {@code RG32UI}-Textur;</li>
 *   <li><b>shadow_map</b>: berechnet je Licht und Winkel (1024) die Distanz zum nächsten Occluder-Rand in eine
 *       {@code R32F}-Textur (1D-Schattenkarte je Licht);</li>
 *   <li><b>lighting</b>: beleuchtet jedes Pixel mit Normal-Map, Kachelmaske und Schattenkarte.</li>
 * </ol>
 *
 * <p>Alle Methoden verlangen einen aktuellen GL-Kontext (macOS: Hauptthread).</p>
 */
public final class DynamicLighting2DRenderer implements BenchDynamicLighting2D.Backend {

    private static final String FULLSCREEN_VERTEX_SHADER = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader des Light-Culling-Passes (Kreis-gegen-Kachel-Test, 64 Bit als zwei {@code uint}). */
    public static final String CULLING_FRAGMENT_SHADER = """
            #version 330 core
            uniform vec4 uLights[64];
            uniform float uTile;
            out uvec2 oMask;
            void main() {
                vec2 lo = floor(gl_FragCoord.xy) * uTile;
                vec2 hi = lo + uTile;
                uint low = 0u;
                uint high = 0u;
                for (int i = 0; i < 64; i++) {
                    vec3 l = uLights[i].xyz;
                    vec2 d = l.xy - clamp(l.xy, lo, hi);
                    if (dot(d, d) <= l.z * l.z) {
                        if (i < 32) {
                            low |= 1u << uint(i);
                        } else {
                            high |= 1u << uint(i - 32);
                        }
                    }
                }
                oMask = uvec2(low, high);
            }
            """;

    /** Fragment-Shader des Shadow-Map-Passes (Strahl-Segment-Schnitt gegen alle Occluder-Kanten). */
    public static final String SHADOW_FRAGMENT_SHADER = """
            #version 330 core
            uniform vec4 uLights[64];
            uniform vec4 uSegs[128];
            uniform int uSegCount;
            out float oDist;
            const float ANGLES = 1024.0;
            void main() {
                int ai = int(gl_FragCoord.x);
                int li = int(gl_FragCoord.y);
                float angle = (float(ai) + 0.5) / ANGLES * 6.2831853;
                vec2 dir = vec2(cos(angle), sin(angle));
                vec3 light = uLights[li].xyz;
                float best = light.z;
                for (int s = 0; s < uSegCount; s++) {
                    vec2 a = uSegs[s].xy - light.xy;
                    vec2 e = uSegs[s].zw - uSegs[s].xy;
                    float den = dir.x * e.y - dir.y * e.x;
                    if (abs(den) < 1e-6) {
                        continue;
                    }
                    float t = (a.x * e.y - a.y * e.x) / den;
                    float u = (a.x * dir.y - a.y * dir.x) / den;
                    if (t > 0.0 && u >= 0.0 && u <= 1.0 && t < best) {
                        best = t;
                    }
                }
                oDist = best;
            }
            """;

    /** Fragment-Shader der Beleuchtung (Normal-Map, Kachelmaske, Schattenkarte). */
    public static final String LIGHTING_FRAGMENT_SHADER = """
            #version 330 core
            uniform sampler2D uAlbedo;
            uniform sampler2D uNormal;
            uniform usampler2D uTiles;
            uniform sampler2D uShadow;
            uniform vec4 uLights[64];
            uniform vec4 uColors[64];
            uniform int uShadows;
            out vec4 oColor;
            const float TWO_PI = 6.2831853;
            const float ANGLES = 1024.0;
            void main() {
                ivec2 px = ivec2(gl_FragCoord.xy);
                ivec2 tex = px & 255;
                vec3 albedo = texelFetch(uAlbedo, tex, 0).rgb;
                vec3 n = normalize(texelFetch(uNormal, tex, 0).rgb * 2.0 - 1.0);
                uvec2 mask = texelFetch(uTiles, px / 32, 0).rg;
                vec2 frag = gl_FragCoord.xy;
                vec3 color = albedo * 0.05;
                for (int i = 0; i < 64; i++) {
                    uint bit = i < 32 ? (mask.x >> uint(i)) & 1u : (mask.y >> uint(i - 32)) & 1u;
                    if (bit == 0u) {
                        continue;
                    }
                    vec3 l = uLights[i].xyz;
                    vec2 d = l.xy - frag;
                    float dist = length(d);
                    if (dist >= l.z) {
                        continue;
                    }
                    if (uShadows != 0) {
                        float angle = atan(-d.y, -d.x);
                        if (angle < 0.0) {
                            angle += TWO_PI;
                        }
                        int ai = min(int(angle / TWO_PI * ANGLES), 1023);
                        float occluder = texelFetch(uShadow, ivec2(ai, i), 0).r;
                        if (occluder < dist) {
                            continue;
                        }
                    }
                    vec3 ldir = normalize(vec3(d, 28.0));
                    float ndl = max(dot(n, ldir), 0.0);
                    float att = 1.0 - dist / l.z;
                    att *= att;
                    color += albedo * uColors[i].rgb * (uColors[i].a * ndl * att);
                }
                oColor = vec4(min(color, vec3(1.0)), 1.0);
            }
            """;

    private final int vao;
    private final int cullProgram;
    private final int shadowProgram;
    private final int lightingProgram;
    private final int albedoTexture;
    private final int normalTexture;
    private final int tileTexture;
    private final int shadowTexture;
    private final int frameTexture;
    private final int tileFbo;
    private final int shadowFbo;
    private final int frameFbo;
    private final int cullLights;
    private final int shadowLights;
    private final int lightingLights;
    private final int lightingShadows;
    private int drawCalls;
    private boolean shadowsEnabled = true;

    /**
     * Erzeugt den Renderer und lädt Texturen, Kanten und Farben der Szene.
     *
     * @param scene Szene
     */
    public DynamicLighting2DRenderer(BenchDynamicLighting2D scene) {
        vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);

        cullProgram = GlSupport.program(FULLSCREEN_VERTEX_SHADER, CULLING_FRAGMENT_SHADER);
        GL20.glUseProgram(cullProgram);
        GL20.glUniform1f(GL20.glGetUniformLocation(cullProgram, "uTile"), BenchDynamicLighting2D.TILE_SIZE);
        cullLights = GL20.glGetUniformLocation(cullProgram, "uLights");

        shadowProgram = GlSupport.program(FULLSCREEN_VERTEX_SHADER, SHADOW_FRAGMENT_SHADER);
        GL20.glUseProgram(shadowProgram);
        float[] segments = scene.segments();
        float[] padded = new float[BenchDynamicLighting2D.MAX_SEGMENTS * 4];
        System.arraycopy(segments, 0, padded, 0, segments.length);
        GL20.glUniform4fv(GL20.glGetUniformLocation(shadowProgram, "uSegs"), padded);
        GL20.glUniform1i(GL20.glGetUniformLocation(shadowProgram, "uSegCount"), segments.length / 4);
        shadowLights = GL20.glGetUniformLocation(shadowProgram, "uLights");

        lightingProgram = GlSupport.program(FULLSCREEN_VERTEX_SHADER, LIGHTING_FRAGMENT_SHADER);
        GL20.glUseProgram(lightingProgram);
        GL20.glUniform4fv(GL20.glGetUniformLocation(lightingProgram, "uColors"), scene.lightColors());
        GL20.glUniform1i(GL20.glGetUniformLocation(lightingProgram, "uAlbedo"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(lightingProgram, "uNormal"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(lightingProgram, "uTiles"), 2);
        GL20.glUniform1i(GL20.glGetUniformLocation(lightingProgram, "uShadow"), 3);
        lightingLights = GL20.glGetUniformLocation(lightingProgram, "uLights");
        lightingShadows = GL20.glGetUniformLocation(lightingProgram, "uShadows");

        albedoTexture = rgbTexture(BenchDynamicLighting2D.albedoRgb());
        normalTexture = rgbTexture(BenchDynamicLighting2D.normalMapRgb());
        tileTexture = target(GL30.GL_RG32UI, GL30.GL_RG_INTEGER, GL11.GL_UNSIGNED_INT,
                BenchDynamicLighting2D.TILES_X, BenchDynamicLighting2D.TILES_Y);
        shadowTexture = target(GL30.GL_R32F, GL11.GL_RED, GL11.GL_FLOAT, BenchDynamicLighting2D.SHADOW_ANGLES,
                BenchDynamicLighting2D.LIGHT_COUNT);
        frameTexture = target(GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, BenchDynamicLighting2D.WIDTH,
                BenchDynamicLighting2D.HEIGHT);
        tileFbo = framebuffer(tileTexture);
        shadowFbo = framebuffer(shadowTexture);
        frameFbo = framebuffer(frameTexture);
        GlSupport.checkError("DynamicLighting2DRenderer.<init>");
    }

    private static int rgbTexture(byte[] rgb) {
        int id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        ByteBuffer buffer = BufferUtils.createByteBuffer(rgb.length);
        buffer.put(rgb).flip();
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB8, BenchDynamicLighting2D.TEXTURE_SIZE,
                BenchDynamicLighting2D.TEXTURE_SIZE, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, buffer);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        return id;
    }

    private static int target(int internalFormat, int format, int type, int width, int height) {
        int id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, width, height, 0, format, type,
                (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        return id;
    }

    private static int framebuffer(int texture) {
        int id = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, id);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("Framebuffer unvollständig");
        }
        return id;
    }

    /**
     * Schaltet den Schattenwurf in der Beleuchtung ein oder aus (für Vergleiche im Test).
     *
     * @param enabled {@code true} für Schatten
     */
    public void setShadowsEnabled(boolean enabled) {
        this.shadowsEnabled = enabled;
    }

    @Override
    public void renderFrame(float time, float[] lights, BenchDynamicLighting2D.PassSink sink) {
        GL30.glBindVertexArray(vao);
        GL11.glDisable(GL11.GL_BLEND);
        drawCalls = 0;

        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, tileFbo);
        GL11.glViewport(0, 0, BenchDynamicLighting2D.TILES_X, BenchDynamicLighting2D.TILES_Y);
        GL20.glUseProgram(cullProgram);
        GL20.glUniform4fv(cullLights, lights);
        sink.pass(BenchDynamicLighting2D.PASS_LIGHT_CULLING, timedFullscreenDraw());

        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, shadowFbo);
        GL11.glViewport(0, 0, BenchDynamicLighting2D.SHADOW_ANGLES, BenchDynamicLighting2D.LIGHT_COUNT);
        GL20.glUseProgram(shadowProgram);
        GL20.glUniform4fv(shadowLights, lights);
        sink.pass(BenchDynamicLighting2D.PASS_SHADOW_MAP, timedFullscreenDraw());

        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frameFbo);
        GL11.glViewport(0, 0, BenchDynamicLighting2D.WIDTH, BenchDynamicLighting2D.HEIGHT);
        GL20.glUseProgram(lightingProgram);
        GL20.glUniform4fv(lightingLights, lights);
        GL20.glUniform1i(lightingShadows, shadowsEnabled ? 1 : 0);
        bind(0, albedoTexture);
        bind(1, normalTexture);
        bind(2, tileTexture);
        bind(3, shadowTexture);
        sink.pass(BenchDynamicLighting2D.PASS_LIGHTING, timedFullscreenDraw());
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    private static void bind(int unit, int texture) {
        GL20.glActiveTexture(GL20.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
    }

    private long timedFullscreenDraw() {
        int query = GL15.glGenQueries();
        GL15.glBeginQuery(GL33.GL_TIME_ELAPSED, query);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        drawCalls++;
        GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
        long nanos = GL33.glGetQueryObjecti64(query, GL15.GL_QUERY_RESULT);
        GL15.glDeleteQueries(query);
        return nanos;
    }

    @Override
    public int drawCallsLastFrame() {
        return drawCalls;
    }

    /**
     * Liest die Kachelmasken des letzten Frames zurück.
     *
     * @return Masken in der Reihenfolge von {@link LightCulling2D#cull}
     */
    public long[] readTileMasks() {
        int count = BenchDynamicLighting2D.TILES_X * BenchDynamicLighting2D.TILES_Y;
        IntBuffer raw = BufferUtils.createIntBuffer(count * 2);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tileTexture);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL30.GL_RG_INTEGER, GL11.GL_UNSIGNED_INT, raw);
        long[] masks = new long[count];
        for (int i = 0; i < count; i++) {
            masks[i] = (raw.get(i * 2) & 0xFFFFFFFFL) | ((long) raw.get(i * 2 + 1) << 32);
        }
        return masks;
    }

    /**
     * Liest die Schattenkarte des letzten Frames zurück.
     *
     * @return Distanzen in der Reihenfolge von {@link ShadowMap2D#build}
     */
    public float[] readShadowMap() {
        FloatBuffer raw = BufferUtils.createFloatBuffer(BenchDynamicLighting2D.SHADOW_ANGLES
                * BenchDynamicLighting2D.LIGHT_COUNT);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, shadowTexture);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RED, GL11.GL_FLOAT, raw);
        float[] out = new float[raw.remaining()];
        raw.get(out);
        return out;
    }

    /**
     * Liest das beleuchtete Bild des letzten Frames zurück.
     *
     * @return {@code WIDTH * HEIGHT * 4} Bytes RGBA, Zeile 0 = unten
     */
    public byte[] readFrame() {
        ByteBuffer pixels = BufferUtils.createByteBuffer(BenchDynamicLighting2D.WIDTH
                * BenchDynamicLighting2D.HEIGHT * 4);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, frameFbo);
        GL11.glReadPixels(0, 0, BenchDynamicLighting2D.WIDTH, BenchDynamicLighting2D.HEIGHT, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, pixels);
        byte[] out = new byte[pixels.remaining()];
        pixels.get(out);
        return out;
    }

    @Override
    public void close() {
        GL30.glDeleteFramebuffers(tileFbo);
        GL30.glDeleteFramebuffers(shadowFbo);
        GL30.glDeleteFramebuffers(frameFbo);
        GL11.glDeleteTextures(new int[] {albedoTexture, normalTexture, tileTexture, shadowTexture, frameTexture});
        GL20.glDeleteProgram(cullProgram);
        GL20.glDeleteProgram(shadowProgram);
        GL20.glDeleteProgram(lightingProgram);
        GL30.glDeleteVertexArrays(vao);
    }
}
