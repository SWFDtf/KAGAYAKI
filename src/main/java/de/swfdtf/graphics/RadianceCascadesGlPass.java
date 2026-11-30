package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

/**
 * Echter OpenGL-Pfad (GL 4.1 Core, Fragment-Shader statt Compute) der 2D-Radiance-Cascades-GI ({@code #1424}).
 *
 * <p>Bildet {@link RadianceCascadesGI} 1:1 auf der GPU ab: gleiche Sondenraster ({@code 2^i}), Richtungen
 * ({@code 4·4^i}), Intervalle und Bilinear-Fix-Merge; der Sonden-Atlas je Kaskade liegt als {@code RGBA16F}-Textur
 * im Layout {@code texel = sonde · seite + (strahl mod seite, strahl / seite)} (Ping-Pong zwischen zwei Texturen).
 * Die Segmentverfolgung ist dieselbe exakte DDA-Zellentraversierung wie in der CPU-Referenz, beschleunigt durch
 * ein per Jump-Flooding (JFA + 1) erzeugtes Distanzfeld: Ist die nächste deckende Zelle mindestens
 * {@link #SKIP_MIN_DISTANCE} Zellen entfernt, springt der Strahl um {@code Distanz − (SKIP_MIN_DISTANCE − 1)}
 * Zellen (Sicherheitsabstand für Zellausdehnung und JFA-Ungenauigkeit), sonst geht er Zelle für Zelle weiter.
 * Mehrfachstreuung wie {@link RadianceCascadesGI#compute(RadianceCascadesGI.Scene, int)}.</p>
 *
 * <p>Alle Methoden verlangen einen aktuellen GL-Kontext.</p>
 */
public final class RadianceCascadesGlPass implements AutoCloseable {

    /** Mindestdistanz (Zellen), ab der das Distanzfeld zum Überspringen genutzt wird. */
    public static final float SKIP_MIN_DISTANCE = 4.0f;

    private static final String FULLSCREEN_VERTEX_GLSL = """
            #version 410 core
            void main() {
                vec2 p = vec2(float((gl_VertexID & 1) << 2), float((gl_VertexID & 2) << 1)) - 1.0;
                gl_Position = vec4(p, 0.0, 1.0);
            }
            """;

    /** GLSL-4.10-Fragment-Shader: Verfolgen und Zusammenführen einer Kaskade (Bilinear-Fix, DDA + Distanzsprung). */
    public static final String CASCADE_FRAGMENT_GLSL = """
            #version 410 core
            uniform sampler2D uScene;
            uniform sampler2D uSdf;
            uniform sampler2D uUpper;
            uniform ivec2 uSize;
            uniform int uCascade;
            uniform int uCascadeCount;
            uniform ivec2 uProbeCount;
            uniform ivec2 uUpperProbeCount;
            uniform float uSkipMin;
            out vec4 fragColor;

            const float TAU = 6.283185307179586;
            const float INF = 1e30;

            vec4 traceSeg(vec2 a, vec2 b) {
                vec2 d = b - a;
                vec2 size = vec2(uSize);
                float tMin = 0.0;
                float tMax = 1.0;
                if (d.x != 0.0) {
                    float ta = -a.x / d.x;
                    float tb = (size.x - a.x) / d.x;
                    tMin = max(tMin, min(ta, tb));
                    tMax = min(tMax, max(ta, tb));
                } else if (a.x < 0.0 || a.x >= size.x) {
                    return vec4(0.0);
                }
                if (d.y != 0.0) {
                    float ta = -a.y / d.y;
                    float tb = (size.y - a.y) / d.y;
                    tMin = max(tMin, min(ta, tb));
                    tMax = min(tMax, max(ta, tb));
                } else if (a.y < 0.0 || a.y >= size.y) {
                    return vec4(0.0);
                }
                if (tMin > tMax) {
                    return vec4(0.0);
                }
                vec2 s = a + d * tMin;
                ivec2 c = clamp(ivec2(floor(s)), ivec2(0), uSize - 1);
                ivec2 st = ivec2(d.x > 0.0 ? 1 : -1, d.y > 0.0 ? 1 : -1);
                vec2 inv = vec2(d.x == 0.0 ? 0.0 : 1.0 / d.x, d.y == 0.0 ? 0.0 : 1.0 / d.y);
                float nextX = d.x == 0.0 ? INF : (float(c.x + (d.x > 0.0 ? 1 : 0)) - a.x) * inv.x;
                float nextY = d.y == 0.0 ? INF : (float(c.y + (d.y > 0.0 ? 1 : 0)) - a.y) * inv.y;
                float deltaX = d.x == 0.0 ? INF : abs(inv.x);
                float deltaY = d.y == 0.0 ? INF : abs(inv.y);
                float invLen = 1.0 / max(length(d), 1e-6);
                float t = tMin;
                for (int i = 0; i < 16384; i++) {
                    vec4 cell = texelFetch(uScene, c, 0);
                    if (cell.a > 0.5) {
                        return vec4(cell.rgb, 1.0);
                    }
                    float dist = texelFetch(uSdf, c, 0).r;
                    if (dist >= uSkipMin) {
                        t += (dist - (uSkipMin - 1.0)) * invLen;
                        if (t > tMax) {
                            return vec4(0.0);
                        }
                        c = clamp(ivec2(floor(a + d * t)), ivec2(0), uSize - 1);
                        nextX = d.x == 0.0 ? INF : (float(c.x + (d.x > 0.0 ? 1 : 0)) - a.x) * inv.x;
                        nextY = d.y == 0.0 ? INF : (float(c.y + (d.y > 0.0 ? 1 : 0)) - a.y) * inv.y;
                        continue;
                    }
                    if (nextX < nextY) {
                        if (nextX > tMax) {
                            return vec4(0.0);
                        }
                        t = nextX;
                        c.x += st.x;
                        if (c.x < 0 || c.x >= uSize.x) {
                            return vec4(0.0);
                        }
                        nextX += deltaX;
                    } else {
                        if (nextY > tMax) {
                            return vec4(0.0);
                        }
                        t = nextY;
                        c.y += st.y;
                        if (c.y < 0 || c.y >= uSize.y) {
                            return vec4(0.0);
                        }
                        nextY += deltaY;
                    }
                }
                return vec4(0.0);
            }

            void main() {
                ivec2 texel = ivec2(gl_FragCoord.xy);
                int side = 2 << uCascade;
                int rays = side * side;
                ivec2 probe = texel / side;
                ivec2 local = texel - probe * side;
                if (probe.x >= uProbeCount.x || probe.y >= uProbeCount.y) {
                    fragColor = vec4(0.0);
                    return;
                }
                int ray = local.y * side + local.x;
                float spacing = float(1 << uCascade);
                vec2 p = (vec2(probe) + 0.5) * spacing;
                float t0 = float((1 << (2 * uCascade)) - 1) / 3.0;
                float t1 = float((1 << (2 * uCascade + 2)) - 1) / 3.0;
                if (uCascade == uCascadeCount - 1) {
                    float ang = (float(ray) + 0.5) * TAU / float(rays);
                    vec2 dir = vec2(cos(ang), sin(ang));
                    fragColor = vec4(traceSeg(p + dir * t0, p + dir * t1).rgb, 1.0);
                    return;
                }
                vec2 g = p / (2.0 * spacing) - 0.5;
                ivec2 q0 = ivec2(floor(g));
                vec2 f = g - vec2(q0);
                int upperSide = side * 2;
                vec3 sum = vec3(0.0);
                for (int k = 0; k < 4; k++) {
                    int sub = ray * 4 + k;
                    float ang = (float(sub) + 0.5) * TAU / float(rays * 4);
                    vec2 dir = vec2(cos(ang), sin(ang));
                    vec2 a = p + dir * t0;
                    for (int n = 0; n < 4; n++) {
                        ivec2 o = ivec2(n & 1, n >> 1);
                        float w = (o.x == 1 ? f.x : 1.0 - f.x) * (o.y == 1 ? f.y : 1.0 - f.y);
                        if (w <= 0.0) {
                            continue;
                        }
                        ivec2 q = clamp(q0 + o, ivec2(0), uUpperProbeCount - 1);
                        vec2 qc = (vec2(q) + 0.5) * 2.0 * spacing;
                        vec4 seg = traceSeg(a, qc + dir * t1);
                        if (seg.a > 0.5) {
                            sum += w * seg.rgb;
                        } else {
                            ivec2 ut = q * upperSide + ivec2(sub % upperSide, sub / upperSide);
                            sum += w * texelFetch(uUpper, ut, 0).rgb;
                        }
                    }
                }
                fragColor = vec4(sum * 0.25, 1.0);
            }
            """;

    private static final String FLUENCE_FRAGMENT_GLSL = """
            #version 410 core
            uniform sampler2D uCascade0;
            out vec4 fragColor;
            void main() {
                ivec2 c = ivec2(gl_FragCoord.xy);
                vec3 sum = vec3(0.0);
                for (int r = 0; r < 4; r++) {
                    sum += texelFetch(uCascade0, c * 2 + ivec2(r & 1, r >> 1), 0).rgb;
                }
                fragColor = vec4(sum * 0.25, 1.0);
            }
            """;

    private static final String RADIATING_FRAGMENT_GLSL = """
            #version 410 core
            uniform sampler2D uBase;
            uniform sampler2D uAlbedo;
            uniform sampler2D uFluence;
            uniform ivec2 uSize;
            uniform int uInit;
            out vec4 fragColor;
            void main() {
                ivec2 c = ivec2(gl_FragCoord.xy);
                vec4 base = texelFetch(uBase, c, 0);
                if (uInit == 1 || base.a < 0.5) {
                    fragColor = base;
                    return;
                }
                vec3 sum = vec3(0.0);
                int n = 0;
                for (int k = 0; k < 4; k++) {
                    ivec2 nc = c + ivec2(k == 0 ? 1 : (k == 1 ? -1 : 0), k == 2 ? 1 : (k == 3 ? -1 : 0));
                    if (nc.x < 0 || nc.y < 0 || nc.x >= uSize.x || nc.y >= uSize.y
                            || texelFetch(uBase, nc, 0).a > 0.5) {
                        continue;
                    }
                    sum += texelFetch(uFluence, nc, 0).rgb;
                    n++;
                }
                vec3 inc = n == 0 ? vec3(0.0) : sum / float(n);
                fragColor = vec4(base.rgb + texelFetch(uAlbedo, c, 0).rgb * inc, 1.0);
            }
            """;

    private static final String JFA_SEED_FRAGMENT_GLSL = """
            #version 410 core
            uniform sampler2D uBase;
            out vec4 fragColor;
            void main() {
                ivec2 c = ivec2(gl_FragCoord.xy);
                fragColor = texelFetch(uBase, c, 0).a > 0.5 ? vec4(vec2(c), 0.0, 1.0) : vec4(-1.0, -1.0, 0.0, 1.0);
            }
            """;

    private static final String JFA_STEP_FRAGMENT_GLSL = """
            #version 410 core
            uniform sampler2D uSeeds;
            uniform ivec2 uSize;
            uniform int uStep;
            out vec4 fragColor;
            void main() {
                ivec2 c = ivec2(gl_FragCoord.xy);
                vec2 best = vec2(-1.0);
                float bestD = 1e30;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        ivec2 nc = c + ivec2(dx, dy) * uStep;
                        if (nc.x < 0 || nc.y < 0 || nc.x >= uSize.x || nc.y >= uSize.y) {
                            continue;
                        }
                        vec2 s = texelFetch(uSeeds, nc, 0).xy;
                        if (s.x < 0.0) {
                            continue;
                        }
                        float d = distance(vec2(c), s);
                        if (d < bestD) {
                            bestD = d;
                            best = s;
                        }
                    }
                }
                fragColor = vec4(best, 0.0, 1.0);
            }
            """;

    private static final String JFA_DISTANCE_FRAGMENT_GLSL = """
            #version 410 core
            uniform sampler2D uSeeds;
            out vec4 fragColor;
            void main() {
                ivec2 c = ivec2(gl_FragCoord.xy);
                vec2 s = texelFetch(uSeeds, c, 0).xy;
                fragColor = vec4(s.x < 0.0 ? 1e6 : distance(vec2(c), s), 0.0, 0.0, 1.0);
            }
            """;

    private final int width;
    private final int height;
    private final int cascadeCount;
    private final int fbo;
    private final int vao;
    private final int baseTex;
    private final int albedoTex;
    private final int radiatingTex;
    private final int fluenceTex;
    private final int sdfTex;
    private final int[] seedTex = new int[2];
    private final int[] cascadeTex = new int[2];
    private final ShaderProgram cascadeProgram;
    private final ShaderProgram fluenceProgram;
    private final ShaderProgram radiatingProgram;
    private final ShaderProgram seedProgram;
    private final ShaderProgram jfaProgram;
    private final ShaderProgram distanceProgram;
    private int lastPasses;

    /**
     * Erzeugt alle Texturen und Shader.
     *
     * @param width        Breite in Pixeln
     * @param height       Höhe in Pixeln
     * @param cascadeCount Kaskaden ({@code 1..8})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public RadianceCascadesGlPass(int width, int height, int cascadeCount) {
        if (width <= 0 || height <= 0 || cascadeCount < 1 || cascadeCount > 8) {
            throw new IllegalArgumentException("Ungültige Parameter " + width + "x" + height + ", " + cascadeCount);
        }
        this.width = width;
        this.height = height;
        this.cascadeCount = cascadeCount;
        int atlasW = 0;
        int atlasH = 0;
        for (int i = 0; i < cascadeCount; i++) {
            int side = 2 << i;
            atlasW = Math.max(atlasW, probes(width, i) * side);
            atlasH = Math.max(atlasH, probes(height, i) * side);
        }
        this.baseTex = texture(width, height, GL30.GL_RGBA32F);
        this.albedoTex = texture(width, height, GL30.GL_RGBA32F);
        this.radiatingTex = texture(width, height, GL30.GL_RGBA32F);
        this.fluenceTex = texture(width, height, GL30.GL_RGBA32F);
        this.sdfTex = texture(width, height, GL30.GL_R32F);
        this.seedTex[0] = texture(width, height, GL30.GL_RG32F);
        this.seedTex[1] = texture(width, height, GL30.GL_RG32F);
        this.cascadeTex[0] = texture(atlasW, atlasH, GL30.GL_RGBA16F);
        this.cascadeTex[1] = texture(atlasW, atlasH, GL30.GL_RGBA16F);
        this.fbo = GL30.glGenFramebuffers();
        this.vao = GL30.glGenVertexArrays();
        this.cascadeProgram = new ShaderProgram(FULLSCREEN_VERTEX_GLSL, CASCADE_FRAGMENT_GLSL);
        this.fluenceProgram = new ShaderProgram(FULLSCREEN_VERTEX_GLSL, FLUENCE_FRAGMENT_GLSL);
        this.radiatingProgram = new ShaderProgram(FULLSCREEN_VERTEX_GLSL, RADIATING_FRAGMENT_GLSL);
        this.seedProgram = new ShaderProgram(FULLSCREEN_VERTEX_GLSL, JFA_SEED_FRAGMENT_GLSL);
        this.jfaProgram = new ShaderProgram(FULLSCREEN_VERTEX_GLSL, JFA_STEP_FRAGMENT_GLSL);
        this.distanceProgram = new ShaderProgram(FULLSCREEN_VERTEX_GLSL, JFA_DISTANCE_FRAGMENT_GLSL);
    }

    private static int probes(int extent, int cascade) {
        int s = RadianceCascadesGI.probeSpacing(cascade);
        return (extent + s - 1) / s;
    }

    /**
     * Lädt eine Szene (Emission + Deckung, Albedo) hoch und baut das Distanzfeld neu auf.
     *
     * @param scene Szene gleicher Größe
     * @throws IllegalArgumentException bei abweichender Größe
     */
    public void uploadScene(RadianceCascadesGI.Scene scene) {
        if (scene.width() != width || scene.height() != height) {
            throw new IllegalArgumentException("Szenengröße passt nicht zum Pass");
        }
        byte[] opaque = scene.opaqueCells();
        float[] emission = scene.emissionValues();
        float[] albedo = scene.albedoValues();
        FloatBuffer base = MemoryUtil.memAllocFloat(width * height * 4);
        FloatBuffer alb = MemoryUtil.memAllocFloat(width * height * 4);
        try {
            for (int c = 0; c < width * height; c++) {
                base.put(emission[c * 3]).put(emission[c * 3 + 1]).put(emission[c * 3 + 2])
                        .put(opaque[c] != 0 ? 1.0f : 0.0f);
                alb.put(albedo[c * 3]).put(albedo[c * 3 + 1]).put(albedo[c * 3 + 2]).put(0.0f);
            }
            base.flip();
            alb.flip();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, baseTex);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL11.GL_RGBA, GL11.GL_FLOAT, base);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, albedoTex);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL11.GL_RGBA, GL11.GL_FLOAT, alb);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        } finally {
            MemoryUtil.memFree(base);
            MemoryUtil.memFree(alb);
        }
        buildDistanceField();
    }

    /**
     * Baut das Distanzfeld der deckenden Zellen per Jump-Flooding (Schritte {@code 2^k … 1}, plus ein
     * zusätzlicher 1er-Schritt) auf.
     */
    public void buildDistanceField() {
        begin();
        int passes = 0;
        draw(seedProgram, seedTex[0], width, height, p -> p.setUniformInt("uBase", bind(0, baseTex)));
        passes++;
        int src = 0;
        int step = Integer.highestOneBit(Math.max(width, height) - 1);
        step = Math.max(step, 1);
        boolean extra = true;
        while (step >= 1) {
            int s = step;
            int from = src;
            draw(jfaProgram, seedTex[1 - src], width, height, p -> {
                p.setUniformInt("uSeeds", bind(0, seedTex[from]));
                uniform2i(p, "uSize", width, height);
                p.setUniformInt("uStep", s);
            });
            src = 1 - src;
            passes++;
            if (step == 1 && extra) {
                extra = false;
                continue;
            }
            step >>= 1;
        }
        int finalSrc = src;
        draw(distanceProgram, sdfTex, width, height, p -> p.setUniformInt("uSeeds", bind(0, seedTex[finalSrc])));
        passes++;
        end();
        lastPasses = passes;
    }

    /**
     * Berechnet die Fluenz wie {@link RadianceCascadesGI#compute(RadianceCascadesGI.Scene, int)} für die zuletzt
     * hochgeladene Szene (Distanzfeld muss aktuell sein).
     *
     * @param bounces zusätzliche Streurunden ({@code 0} = nur direktes Licht)
     * @throws IllegalArgumentException bei negativen Runden
     */
    public void compute(int bounces) {
        if (bounces < 0) {
            throw new IllegalArgumentException("bounces < 0");
        }
        updateRadiating(true);
        for (int round = 0; ; round++) {
            solveCascades();
            if (round == bounces) {
                return;
            }
            updateRadiating(false);
        }
    }

    /**
     * Führt den eigentlichen GI-Pass aus: alle Kaskaden von oben nach unten, dann die Fluenz-Reduktion.
     * Verwendet die aktuelle Strahlungstextur (nach {@link #compute(int)} bzw. {@link #initRadiating()}).
     */
    public void solveCascades() {
        begin();
        int current = 0;
        for (int i = cascadeCount - 1; i >= 0; i--) {
            int side = 2 << i;
            int px = probes(width, i);
            int py = probes(height, i);
            int upper = 1 - current;
            int cascade = i;
            draw(cascadeProgram, cascadeTex[current], px * side, py * side, p -> {
                p.setUniformInt("uScene", bind(0, radiatingTex));
                p.setUniformInt("uSdf", bind(1, sdfTex));
                p.setUniformInt("uUpper", bind(2, cascadeTex[upper]));
                uniform2i(p, "uSize", width, height);
                p.setUniformInt("uCascade", cascade);
                p.setUniformInt("uCascadeCount", cascadeCount);
                uniform2i(p, "uProbeCount", px, py);
                uniform2i(p, "uUpperProbeCount", cascade + 1 < cascadeCount ? probes(width, cascade + 1) : 1,
                        cascade + 1 < cascadeCount ? probes(height, cascade + 1) : 1);
                p.setUniformFloat("uSkipMin", SKIP_MIN_DISTANCE);
            });
            GL11.glFlush();
            current = 1 - current;
        }
        int c0 = 1 - current;
        draw(fluenceProgram, fluenceTex, width, height, p -> p.setUniformInt("uCascade0", bind(0, cascadeTex[c0])));
        end();
        lastPasses = cascadeCount + 1;
    }

    /** Setzt die Strahlungstextur auf die reine Emission (Runde 0). */
    public void initRadiating() {
        updateRadiating(true);
    }

    private void updateRadiating(boolean init) {
        begin();
        draw(radiatingProgram, radiatingTex, width, height, p -> {
            p.setUniformInt("uBase", bind(0, baseTex));
            p.setUniformInt("uAlbedo", bind(1, albedoTex));
            p.setUniformInt("uFluence", bind(2, fluenceTex));
            uniform2i(p, "uSize", width, height);
            p.setUniformInt("uInit", init ? 1 : 0);
        });
        end();
    }

    /**
     * Liefert die Anzahl der Fullscreen-Pässe des letzten Aufrufs von {@link #solveCascades()} bzw.
     * {@link #buildDistanceField()}.
     *
     * @return Pässe
     */
    public int lastPasses() {
        return lastPasses;
    }

    /**
     * Liest die Fluenz zurück (Zeile 0 = Pixelzeile 0).
     *
     * @return RGB-Fluenz je Pixel ({@code width * height * 3})
     */
    public float[] readFluence() {
        FloatBuffer buf = MemoryUtil.memAllocFloat(width * height * 3);
        try {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    fluenceTex, 0);
            GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glReadPixels(0, 0, width, height, GL11.GL_RGB, GL11.GL_FLOAT, buf);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
            float[] out = new float[width * height * 3];
            buf.get(out);
            return out;
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    private interface Uniforms {
        void apply(ShaderProgram program);
    }

    private void begin() {
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glBindVertexArray(vao);
    }

    private void end() {
        GL30.glBindVertexArray(0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    private void draw(ShaderProgram program, int target, int w, int h, Uniforms uniforms) {
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, target, 0);
        GL11.glViewport(0, 0, w, h);
        program.bind();
        uniforms.apply(program);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        program.unbind();
    }

    private static void uniform2i(ShaderProgram program, String name, int x, int y) {
        GL20.glUniform2i(program.getUniformLocation(name), x, y);
    }

    private static int bind(int unit, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        return unit;
    }

    private static int texture(int w, int h, int internalFormat) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, w, h, 0, GL11.GL_RGBA, GL11.GL_FLOAT,
                (FloatBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        return tex;
    }

    @Override
    public void close() {
        cascadeProgram.dispose();
        fluenceProgram.dispose();
        radiatingProgram.dispose();
        seedProgram.dispose();
        jfaProgram.dispose();
        distanceProgram.dispose();
        GL30.glDeleteFramebuffers(fbo);
        GL30.glDeleteVertexArrays(vao);
        GL11.glDeleteTextures(new int[]{baseTex, albedoTex, radiatingTex, fluenceTex, sdfTex, seedTex[0],
            seedTex[1], cascadeTex[0], cascadeTex[1]});
    }
}
