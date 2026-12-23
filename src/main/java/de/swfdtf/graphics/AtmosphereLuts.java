package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;

/**
 * Atmosphären-LUTs nach Bruneton/Hillaire ({@code #1652}): Transmittance und Multi-Scattering werden einmal
 * berechnet (sonnenstandsunabhängig parametrisiert); bei Änderung des Sonnenwinkels werden nur Sky-View und Aerial
 * Perspective neu gerendert (Fragment-Pässe, OpenGL 4.1). Längen in Kilometern, Sonnenstärke 1.
 *
 * <p>Sky-View-Koordinaten: {@code u = Azimut zur Sonne / π}, {@code v = 0,5 + 0,5·sign(e)·√(|e|/(π/2))} mit der
 * Blickhöhe {@code e}. Aerial Perspective ist ein Atlas aus {@value #SLICES} Entfernungsscheiben nebeneinander
 * (bis {@value #AERIAL_KM} km), Alpha enthält die mittlere Transmittanz.</p>
 */
public final class AtmosphereLuts implements AutoCloseable {

    /** Breite der Transmittance-LUT. */
    public static final int TRANSMITTANCE_WIDTH = 256;
    /** Höhe der Transmittance-LUT. */
    public static final int TRANSMITTANCE_HEIGHT = 64;
    /** Kantenlänge der Multi-Scattering-LUT. */
    public static final int MULTI_SIZE = 32;
    /** Breite der Sky-View-LUT. */
    public static final int SKY_WIDTH = 96;
    /** Höhe der Sky-View-LUT. */
    public static final int SKY_HEIGHT = 64;
    /** Kantenlänge einer Aerial-Perspective-Scheibe. */
    public static final int AERIAL_SIZE = 32;
    /** Zahl der Entfernungsscheiben. */
    public static final int SLICES = 16;
    /** Reichweite der Aerial Perspective in Kilometern. */
    public static final int AERIAL_KM = 32;

    private static final String VERTEX = """
            #version 330 core
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String COMMON = """
            #version 330 core
            const float PI = 3.14159265358979;
            const float RG = 6360.0;
            const float RT = 6460.0;
            const vec3 BETA_R = vec3(0.005802, 0.013558, 0.033100);
            const float BETA_M = 0.003996;
            const float ABS_M = 0.000440;
            const vec3 ABS_O = vec3(0.000650, 0.001881, 0.000085);
            uniform sampler2D uTransmittance;
            uniform sampler2D uMulti;
            out vec4 color;
            void medium(float h, out vec3 rayleigh, out float mie, out vec3 extinction) {
                float dr = exp(-h / 8.0);
                float dm = exp(-h / 1.2);
                rayleigh = BETA_R * dr;
                mie = BETA_M * dm;
                extinction = rayleigh + vec3(mie + ABS_M * dm) + ABS_O * max(0.0, 1.0 - abs(h - 25.0) / 15.0);
            }
            float toTop(float r, float mu) {
                return max(0.0, -r * mu + sqrt(max(0.0, r * r * (mu * mu - 1.0) + RT * RT)));
            }
            bool hitsGround(float r, float mu) {
                return mu < 0.0 && r * r * (mu * mu - 1.0) + RG * RG >= 0.0;
            }
            vec3 transmittance(float r, float mu) {
                if (hitsGround(r, mu)) {
                    return vec3(0.0);
                }
                float H = sqrt(RT * RT - RG * RG);
                float rho = sqrt(max(0.0, r * r - RG * RG));
                float dMin = RT - r;
                float x = (toTop(r, mu) - dMin) / (rho + H - dMin);
                vec2 uv = vec2(x, rho / H);
                vec2 size = vec2(textureSize(uTransmittance, 0));
                return texture(uTransmittance, uv * (size - 1.0) / size + 0.5 / size).rgb;
            }
            vec3 multi(float r, float sunMu) {
                vec2 uv = vec2(sunMu * 0.5 + 0.5, clamp((r - RG) / (RT - RG), 0.0, 1.0));
                return texture(uMulti, uv * (31.0 / 32.0) + 0.5 / 32.0).rgb;
            }
            float rayLength(vec3 p, vec3 dir) {
                float r = length(p);
                float mu = dot(p, dir) / r;
                if (hitsGround(r, mu)) {
                    return max(0.0, -r * mu - sqrt(r * r * (mu * mu - 1.0) + RG * RG));
                }
                return toTop(r, mu);
            }
            vec4 inscatter(vec3 origin, vec3 dir, vec3 sun, float tMax, int steps) {
                float length_ = min(tMax, rayLength(origin, dir));
                float cosTheta = dot(dir, sun);
                float phaseR = 3.0 / (16.0 * PI) * (1.0 + cosTheta * cosTheta);
                float g = 0.8;
                float phaseM = 3.0 / (8.0 * PI) * (1.0 - g * g) * (1.0 + cosTheta * cosTheta)
                        / ((2.0 + g * g) * pow(1.0 + g * g - 2.0 * g * cosTheta, 1.5));
                vec3 through = vec3(1.0);
                vec3 sum = vec3(0.0);
                float previous = 0.0;
                for (int i = 1; i <= steps; ++i) {
                    float f = float(i) / float(steps);
                    float t = length_ * f * f;
                    float dt = t - previous;
                    vec3 p = origin + dir * (previous + 0.5 * dt);
                    previous = t;
                    float r = max(length(p), RG + 0.001);
                    vec3 rayleigh;
                    float mie;
                    vec3 extinction;
                    medium(r - RG, rayleigh, mie, extinction);
                    float sunMu = dot(p, sun) / r;
                    vec3 source = transmittance(r, sunMu) * (rayleigh * phaseR + vec3(mie * phaseM))
                            + multi(r, sunMu) * (rayleigh + vec3(mie));
                    vec3 step_ = exp(-extinction * dt);
                    sum += through * source * (1.0 - step_) / max(extinction, vec3(1.0e-7));
                    through *= step_;
                }
                return vec4(sum, dot(through, vec3(1.0 / 3.0)));
            }
            vec3 skyDirection(vec2 uv) {
                float azimuth = uv.x * PI;
                float s = uv.y * 2.0 - 1.0;
                float elevation = sign(s) * s * s * PI * 0.5;
                return vec3(cos(elevation) * cos(azimuth), sin(elevation), cos(elevation) * sin(azimuth));
            }
            """;

    private static final String TRANSMITTANCE_MAIN = """
            void main() {
                vec2 uv = (gl_FragCoord.xy - 0.5) / vec2(255.0, 63.0);
                float H = sqrt(RT * RT - RG * RG);
                float rho = H * uv.y;
                float r = sqrt(rho * rho + RG * RG);
                float d = (RT - r) + uv.x * (rho + H - (RT - r));
                float mu = d == 0.0 ? 1.0 : clamp((H * H - rho * rho - d * d) / (2.0 * r * d), -1.0, 1.0);
                vec3 optical = vec3(0.0);
                for (int i = 0; i < 80; ++i) {
                    float t = d * (float(i) + 0.5) / 80.0;
                    vec3 rayleigh;
                    float mie;
                    vec3 extinction;
                    medium(sqrt(r * r + t * t + 2.0 * r * mu * t) - RG, rayleigh, mie, extinction);
                    optical += extinction * d / 80.0;
                }
                color = vec4(exp(-optical), 1.0);
            }
            """;

    private static final String MULTI_MAIN = """
            void main() {
                vec2 uv = (gl_FragCoord.xy - 0.5) / 31.0;
                float sunMu = uv.x * 2.0 - 1.0;
                float r = RG + max(0.001, uv.y * (RT - RG - 0.001));
                vec3 sun = vec3(sqrt(1.0 - sunMu * sunMu), sunMu, 0.0);
                vec3 second = vec3(0.0);
                vec3 transfer = vec3(0.0);
                for (int k = 0; k < 64; ++k) {
                    float y = 1.0 - 2.0 * (float(k) + 0.5) / 64.0;
                    float phi = 2.39996323 * float(k);
                    vec3 dir = vec3(sqrt(1.0 - y * y) * cos(phi), y, sqrt(1.0 - y * y) * sin(phi));
                    vec3 p = vec3(0.0, r, 0.0);
                    float len = rayLength(p, dir);
                    vec3 through = vec3(1.0);
                    for (int i = 0; i < 20; ++i) {
                        float dt = len / 20.0;
                        vec3 q = p + dir * (dt * (float(i) + 0.5));
                        float qr = max(length(q), RG + 0.001);
                        vec3 rayleigh;
                        float mie;
                        vec3 extinction;
                        medium(qr - RG, rayleigh, mie, extinction);
                        vec3 scattering = rayleigh + vec3(mie);
                        vec3 step_ = exp(-extinction * dt);
                        vec3 weight = through * scattering * (1.0 - step_) / max(extinction, vec3(1.0e-7));
                        second += weight * transmittance(qr, dot(q, sun) / qr) / (4.0 * PI);
                        transfer += weight;
                        through *= step_;
                    }
                }
                color = vec4(second / 64.0 / (1.0 - transfer / 64.0), 1.0);
            }
            """;

    private static final String SKY_MAIN = """
            uniform vec3 uSun;
            void main() {
                vec2 uv = (gl_FragCoord.xy - 0.5) / vec2(95.0, 63.0);
                color = inscatter(vec3(0.0, RG + 0.2, 0.0), skyDirection(uv), uSun, 1.0e9, 14);
            }
            """;

    private static final String AERIAL_MAIN = """
            uniform vec3 uSun;
            void main() {
                ivec2 pixel = ivec2(gl_FragCoord.xy);
                int slice = pixel.x / 32;
                vec2 uv = vec2(float(pixel.x - slice * 32), float(pixel.y)) / 31.0;
                color = inscatter(vec3(0.0, RG + 0.2, 0.0), skyDirection(uv), uSun, float(slice + 1) * 2.0, 3);
            }
            """;

    private final int vao;
    private final int transmittance;
    private final int multi;
    private final int sky;
    private final int aerial;
    private final int skyFbo;
    private final int aerialFbo;
    private final int skyProgram;
    private final int aerialProgram;

    /**
     * Kompiliert die Pässe und berechnet Transmittance- und Multi-Scattering-LUT; braucht einen GL-Kontext.
     */
    public AtmosphereLuts() {
        vao = GL30.glGenVertexArrays();
        transmittance = texture(TRANSMITTANCE_WIDTH, TRANSMITTANCE_HEIGHT);
        multi = texture(MULTI_SIZE, MULTI_SIZE);
        sky = texture(SKY_WIDTH, SKY_HEIGHT);
        aerial = texture(AERIAL_SIZE * SLICES, AERIAL_SIZE);
        skyFbo = framebuffer(sky);
        aerialFbo = framebuffer(aerial);
        skyProgram = program(SKY_MAIN);
        aerialProgram = program(AERIAL_MAIN);
        int transmittanceFbo = framebuffer(transmittance);
        int multiFbo = framebuffer(multi);
        int transmittanceProgram = program(TRANSMITTANCE_MAIN);
        int multiProgram = program(MULTI_MAIN);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        int previous = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        GL30.glBindVertexArray(vao);
        pass(transmittanceProgram, transmittanceFbo, TRANSMITTANCE_WIDTH, TRANSMITTANCE_HEIGHT, 0, 0);
        pass(multiProgram, multiFbo, MULTI_SIZE, MULTI_SIZE, transmittance, 0);
        restore(previous, viewport);
        GL30.glDeleteFramebuffers(transmittanceFbo);
        GL30.glDeleteFramebuffers(multiFbo);
        GL20.glDeleteProgram(transmittanceProgram);
        GL20.glDeleteProgram(multiProgram);
    }

    /**
     * Aktualisiert Sky-View und Aerial Perspective für einen Sonnenwinkel.
     *
     * @param sunElevationDegrees Sonnenhöhe über dem Horizont
     */
    public void update(double sunElevationDegrees) {
        float x = (float) Math.cos(Math.toRadians(sunElevationDegrees));
        float y = (float) Math.sin(Math.toRadians(sunElevationDegrees));
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        int previous = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        GL30.glBindVertexArray(vao);
        GL20.glUseProgram(skyProgram);
        GL20.glUniform3f(GL20.glGetUniformLocation(skyProgram, "uSun"), x, y, 0f);
        pass(skyProgram, skyFbo, SKY_WIDTH, SKY_HEIGHT, transmittance, multi);
        GL20.glUseProgram(aerialProgram);
        GL20.glUniform3f(GL20.glGetUniformLocation(aerialProgram, "uSun"), x, y, 0f);
        pass(aerialProgram, aerialFbo, AERIAL_SIZE * SLICES, AERIAL_SIZE, transmittance, multi);
        restore(previous, viewport);
    }

    /**
     * Transmittance-LUT.
     *
     * @return Textur-ID
     */
    public int transmittanceTexture() {
        return transmittance;
    }

    /**
     * Multi-Scattering-LUT.
     *
     * @return Textur-ID
     */
    public int multiScatteringTexture() {
        return multi;
    }

    /**
     * Sky-View-LUT.
     *
     * @return Textur-ID
     */
    public int skyViewTexture() {
        return sky;
    }

    /**
     * Aerial-Perspective-Atlas.
     *
     * @return Textur-ID
     */
    public int aerialPerspectiveTexture() {
        return aerial;
    }

    @Override
    public void close() {
        GL30.glDeleteVertexArrays(vao);
        GL30.glDeleteFramebuffers(skyFbo);
        GL30.glDeleteFramebuffers(aerialFbo);
        GL11.glDeleteTextures(new int[] {transmittance, multi, sky, aerial});
        GL20.glDeleteProgram(skyProgram);
        GL20.glDeleteProgram(aerialProgram);
    }

    private static void pass(int program, int fbo, int width, int height, int first, int second) {
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uTransmittance"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uMulti"), 1);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, second);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, first);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    private static void restore(int fbo, int[] viewport) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    private static int texture(int width, int height) {
        int id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, width, height, 0, GL11.GL_RGBA, GL11.GL_FLOAT,
                (ByteBuffer) null);
        return id;
    }

    private static int framebuffer(int texture) {
        int previous = GL11.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        int id = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, id);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, previous);
        return id;
    }

    private static int program(String main) {
        ShaderProgram shader = new ShaderProgram(VERTEX, COMMON + main);
        return shader.getProgramId();
    }
}
