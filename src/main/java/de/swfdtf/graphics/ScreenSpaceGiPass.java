package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Stochastisches Screen-Space-GI mit zeitlichem und räumlichem Entrauschen ({@code #1715}).
 *
 * <p>In Viertelauflösung wird je Pixel und Frame ein kosinusgewichteter Strahl (bis 3 m) gegen den G-Buffer
 * marschiert; der
 * Treffer liefert dessen beleuchtete Farbe. Die Schätzung wird mit dem reprojizierten Verlauf gemittelt
 * (Verwerfen bei Tiefensprung) und in voller Auflösung kantenerhaltend hochgerechnet. Ergebnis: indirektes Licht
 * {@code E/π} (vor Multiplikation mit der Albedo). Verlangt einen aktuellen GL-Kontext.</p>
 */
public final class ScreenSpaceGiPass implements AutoCloseable {

    private static final String TRACE = """
            #version 330 core
            uniform sampler2D uPosition;
            uniform sampler2D uNormal;
            uniform sampler2D uColor;
            uniform sampler2D uHistory;
            uniform mat4 uProj;
            uniform mat4 uReproject;
            uniform int uFrame;
            uniform vec2 uSize;
            out vec4 fragColor;
            float hash(vec3 p) {
                p = fract(p * 0.1031);
                p += dot(p, p.yzx + 33.33);
                return fract((p.x + p.y) * p.z);
            }
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                vec3 p = textureLod(uPosition, uv, 0.0).xyz;
                if (p.z >= 0.0) { fragColor = vec4(0.0); return; }
                vec3 n = normalize(textureLod(uNormal, uv, 0.0).xyz);
                vec3 t = normalize(cross(abs(n.y) < 0.9 ? vec3(0, 1, 0) : vec3(1, 0, 0), n));
                vec3 b = cross(n, t);
                vec3 sum = vec3(0.0);
                {
                    vec3 seed = vec3(gl_FragCoord.xy, float(uFrame));
                    float u = hash(seed);
                    float phi = 6.2831853 * hash(seed + 17.0);
                    vec3 d = sqrt(u) * (cos(phi) * t + sin(phi) * b) + sqrt(1.0 - u) * n;
                    float jitter = hash(seed + 41.0);
                    float prev = 0.0;
                    for (int s = 0; s < 10; s++) {
                        float k = (float(s) + jitter) / 10.0;
                        float len = 0.03 + 2.97 * k * k;
                        vec3 q = p + n * 0.02 + d * len;
                        if (q.z >= -0.05) break;
                        vec4 c = uProj * vec4(q, 1.0);
                        vec2 h = c.xy / c.w * 0.5 + 0.5;
                        if (any(lessThan(h, vec2(0.0))) || any(greaterThan(h, vec2(1.0)))) break;
                        vec3 sp = textureLod(uPosition, h, 0.0).xyz;
                        float behind = sp.z - q.z;
                        if (sp.z < 0.0 && behind > 0.0 && behind < 0.15 + (len - prev)) {
                            if (dot(textureLod(uNormal, h, 0.0).xyz, d) < 0.0) sum += textureLod(uColor, h, 0.0).rgb;
                            break;
                        }
                        prev = len;
                    }
                }
                float weight = 1.0;
                vec4 pc = uReproject * vec4(p, 1.0);
                vec2 old = pc.xy / pc.w * 0.5 + 0.5;
                if (uFrame > 0 && all(greaterThanEqual(old, vec2(0.0))) && all(lessThanEqual(old, vec2(1.0)))) {
                    vec4 h = textureLod(uHistory, old, 0.0);
                    if (abs(h.a - pc.w) < 0.05 * pc.w) {
                        weight = max(1.0 / float(uFrame + 1), 0.05);
                        sum = mix(h.rgb, sum, weight);
                    }
                }
                fragColor = vec4(sum, -p.z);
            }
            """;

    private static final String RESOLVE = """
            #version 330 core
            uniform sampler2D uPosition;
            uniform sampler2D uGi;
            out vec4 fragColor;
            void main() {
                vec2 size = vec2(textureSize(uPosition, 0));
                vec2 uv = gl_FragCoord.xy / size;
                float z = -texelFetch(uPosition, ivec2(gl_FragCoord.xy), 0).z;
                vec2 texel = 1.0 / vec2(textureSize(uGi, 0));
                vec3 sum = vec3(0.0);
                float total = 0.0;
                for (int y = 0; y <= 1; y++) {
                    for (int x = 0; x <= 1; x++) {
                        vec4 s = textureLod(uGi, uv + (vec2(x, y) * 2.0 - 1.0) * texel, 0.0);
                        float w = exp(-abs(s.a - z) * 8.0 / max(z, 0.1)) + 1e-5;
                        sum += s.rgb * w;
                        total += w;
                    }
                }
                fragColor = vec4(z > 0.0 ? sum / total : vec3(0.0), 1.0);
            }
            """;

    private final int width;
    private final int height;
    private final FullscreenProgram trace = new FullscreenProgram(TRACE);
    private final FullscreenProgram resolve = new FullscreenProgram(RESOLVE);
    private final int[] history = new int[2];
    private final int[] historyFbo = new int[2];
    private int frame;

    /**
     * Erzeugt den Pass.
     *
     * @param width  volle Breite
     * @param height volle Höhe
     */
    public ScreenSpaceGiPass(int width, int height) {
        this.width = width;
        this.height = height;
        for (int i = 0; i < 2; i++) {
            history[i] = FullscreenProgram.texture(GL30.GL_RGBA16F, width / 4, height / 4);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            historyFbo[i] = FullscreenProgram.framebuffer(history[i]);
        }
    }

    /**
     * Rechnet einen Frame.
     *
     * @param position   View-Positionen ({@code z < 0}; {@code z >= 0}: Hintergrund)
     * @param normal     View-Normalen
     * @param color      beleuchtete Farbe
     * @param projection Projektion
     * @param reproject  Vorframe-Projektion × Vorframe-View × inverse aktuelle View
     * @param targetFbo  Ziel in voller Auflösung
     */
    public void render(int position, int normal, int color, Matrix4f projection, Matrix4f reproject, int targetFbo) {
        int cur = frame & 1;
        ShaderProgram p = trace.begin(historyFbo[cur], width / 4, height / 4);
        trace.texture(0, "uPosition", position);
        trace.texture(1, "uNormal", normal);
        trace.texture(2, "uColor", color);
        trace.texture(3, "uHistory", history[1 - cur]);
        p.setUniformMat4("uProj", projection);
        p.setUniformMat4("uReproject", reproject);
        p.setUniformInt("uFrame", frame);
        p.setUniformVec2("uSize", width / 4, height / 4);
        trace.draw();
        resolve.begin(targetFbo, width, height);
        resolve.texture(0, "uPosition", position);
        resolve.texture(1, "uGi", history[cur]);
        resolve.draw();
        frame++;
    }

    @Override
    public void close() {
        trace.close();
        resolve.close();
        GL30.glDeleteFramebuffers(historyFbo);
        GL11.glDeleteTextures(history);
    }
}
