package de.swfdtf.graphics;

import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.Random;

/**
 * Volumetrische Wolken per Raymarching mit Worley/Perlin-Dichte und Wetterkarte ({@code #1712}).
 *
 * <p>Zwei Schichten, Vorwärtsstreuung (Silberrand) und Powder-Effekt. Je Frame wird nur eines der 4×4 Subpixel des
 * Wolkenpuffers (halbe Bildauflösung) marschiert; die übrigen werden aus dem Verlauf reprojiziert. Eine
 * Schattenkarte liefert die Transmission zur Sonne am Boden. Verlangt einen aktuellen GL-Kontext.</p>
 */
public final class VolumetricCloudPass implements AutoCloseable {

    /** Kantenlänge der Bodenschattenkarte in Texeln. */
    public static final int SHADOW_SIZE = 256;
    /** Von der Schattenkarte abgedeckte Weltbreite. */
    public static final float SHADOW_EXTENT = 8000;

    private static final int[] ORDER = {0, 10, 2, 8, 5, 15, 7, 13, 1, 11, 3, 9, 4, 14, 6, 12};

    private static final String DENSITY = """
            uniform sampler3D uNoise;
            uniform sampler2D uWeather;
            uniform vec2 uWind;
            float density(vec3 p) {
                float layer = 0.0;
                float a = (p.y - 1500.0) / 700.0;
                float b = (p.y - 2600.0) / 400.0;
                if (a > 0.0 && a < 1.0) layer = 4.0 * a * (1.0 - a);
                else if (b > 0.0 && b < 1.0) layer = 2.0 * b * (1.0 - b);
                else return 0.0;
                vec2 q = p.xz + uWind;
                float cover = textureLod(uWeather, q / 12000.0, 0.0).r;
                float n = textureLod(uNoise, vec3(q.x, p.y, q.y) / 2500.0, 0.0).r;
                return clamp((n - (1.0 - cover)) * 2.0, 0.0, 1.0) * layer;
            }
            """;

    private static final String MARCH = "#version 330 core\n" + DENSITY + """
            uniform vec3 uForward;
            uniform vec3 uRight;
            uniform vec3 uUp;
            uniform vec3 uCamera;
            uniform vec3 uSun;
            uniform vec2 uTan;
            uniform vec2 uCloudSize;
            uniform ivec2 uOffset;
            out vec4 fragColor;
            float hg(float c, float g) { return (1.0 - g * g) / (12.566 * pow(1.0 + g * g - 2.0 * g * c, 1.5)); }
            void main() {
                vec2 px = vec2(ivec2(gl_FragCoord.xy) * 4 + uOffset) + 0.5;
                vec2 ndc = px / uCloudSize * 2.0 - 1.0;
                vec3 d = normalize(uForward + ndc.x * uTan.x * uRight + ndc.y * uTan.y * uUp);
                fragColor = vec4(0.0, 0.0, 0.0, 1.0);
                if (d.y < 0.02) return;
                float t0 = (1500.0 - uCamera.y) / d.y;
                float t1 = min((3000.0 - uCamera.y) / d.y, t0 + 6000.0);
                float step = (t1 - t0) / 40.0;
                float c = dot(d, uSun);
                float phase = mix(hg(c, 0.3), hg(c, 0.85), 0.3) * 12.566;
                float trans = 1.0;
                vec3 light = vec3(0.0);
                for (int i = 0; i < 40 && trans > 0.02; i++) {
                    vec3 p = uCamera + d * (t0 + (float(i) + 0.5) * step);
                    float rho = density(p);
                    if (rho <= 0.0) continue;
                    float optical = 0.0;
                    for (int j = 1; j <= 4; j++) optical += density(p + uSun * float(j) * 120.0) * 120.0;
                    float powder = 1.0 - exp(-rho * 4.0);
                    vec3 radiance = vec3(1.0, 0.95, 0.85) * exp(-optical * 0.006) * phase * (0.5 + powder)
                            + vec3(0.25, 0.3, 0.4);
                    float seg = exp(-rho * step * 0.006);
                    light += trans * (1.0 - seg) * radiance;
                    trans *= seg;
                }
                fragColor = vec4(light, trans);
            }
            """;

    private static final String RESOLVE = """
            #version 330 core
            uniform sampler2D uSparse;
            uniform sampler2D uHistory;
            uniform ivec2 uOffset;
            uniform int uValid;
            uniform vec3 uForward;
            uniform vec3 uRight;
            uniform vec3 uUp;
            uniform vec3 uCamera;
            uniform vec3 uPrevForward;
            uniform vec3 uPrevRight;
            uniform vec3 uPrevUp;
            uniform vec3 uPrevCamera;
            uniform vec2 uWindDelta;
            uniform vec2 uTan;
            uniform vec2 uCloudSize;
            out vec4 fragColor;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                if (p % 4 == uOffset) { fragColor = texelFetch(uSparse, p / 4, 0); return; }
                if (uValid == 1) {
                    vec2 ndc = gl_FragCoord.xy / uCloudSize * 2.0 - 1.0;
                    vec3 d = normalize(uForward + ndc.x * uTan.x * uRight + ndc.y * uTan.y * uUp);
                    vec3 world = uCamera + d * max((1850.0 - uCamera.y) / max(d.y, 0.02), 0.0);
                    world.xz += uWindDelta;
                    vec3 v = world - uPrevCamera;
                    float z = dot(v, uPrevForward);
                    vec2 uv = vec2(dot(v, uPrevRight) / uTan.x, dot(v, uPrevUp) / uTan.y) / z * 0.5 + 0.5;
                    if (z > 0.0 && all(greaterThanEqual(uv, vec2(0.0))) && all(lessThanEqual(uv, vec2(1.0)))) {
                        fragColor = textureLod(uHistory, uv, 0.0);
                        return;
                    }
                }
                fragColor = texture(uSparse, (gl_FragCoord.xy - vec2(uOffset)) / uCloudSize);
            }
            """;

    private static final String SHADOW = "#version 330 core\n" + DENSITY + """
            uniform vec3 uSun;
            out vec4 fragColor;
            void main() {
                vec2 g = (gl_FragCoord.xy / 256.0 - 0.5) * 8000.0;
                vec3 ground = vec3(g.x, 0.0, g.y);
                float optical = 0.0;
                float step = 1500.0 / 24.0 / uSun.y;
                for (int i = 0; i < 24; i++) {
                    float h = 1500.0 + (float(i) + 0.5) * 1500.0 / 24.0;
                    optical += density(ground + uSun * (h / uSun.y)) * step;
                }
                fragColor = vec4(exp(-optical * 0.0025));
            }
            """;

    private static final String COMPOSITE = """
            #version 330 core
            uniform sampler2D uClouds;
            uniform vec2 uSize;
            out vec4 fragColor;
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                vec4 c = texture(uClouds, uv);
                vec3 sky = mix(vec3(0.6, 0.72, 0.9), vec3(0.2, 0.4, 0.8), uv.y);
                fragColor = vec4(sky * c.a + c.rgb, 1.0);
            }
            """;

    /**
     * Kamerabasis eines Frames.
     *
     * @param position   Position
     * @param forward    Blickrichtung (normiert)
     * @param right      rechts (normiert)
     * @param up         oben (normiert)
     * @param tanHalfFovY {@code tan(fov/2)} vertikal
     */
    public record View(Vector3f position, Vector3f forward, Vector3f right, Vector3f up, float tanHalfFovY) {
    }

    private final int width;
    private final int height;
    private final int cloudWidth;
    private final int cloudHeight;
    private final FullscreenProgram march = new FullscreenProgram(MARCH);
    private final FullscreenProgram resolve = new FullscreenProgram(RESOLVE);
    private final FullscreenProgram shadow = new FullscreenProgram(SHADOW);
    private final FullscreenProgram composite = new FullscreenProgram(COMPOSITE);
    private final int noise;
    private final int weather;
    private final int sparse;
    private final int sparseFbo;
    private final int[] history = new int[2];
    private final int[] historyFbo = new int[2];
    private final int shadowTexture;
    private final int shadowFbo;
    private View previous;
    private float previousWindX;
    private float previousWindZ;
    private int frame;

    /**
     * Erzeugt Rauschtexturen und Puffer.
     *
     * @param width  Bildbreite
     * @param height Bildhöhe
     * @param seed   Zufalls-Seed
     */
    public VolumetricCloudPass(int width, int height, long seed) {
        this.width = width;
        this.height = height;
        this.cloudWidth = width / 2;
        this.cloudHeight = height / 2;
        this.noise = noise3d(64, seed);
        this.weather = weatherMap(128, seed + 1);
        this.sparse = linear((cloudWidth + 3) / 4, (cloudHeight + 3) / 4);
        this.sparseFbo = FullscreenProgram.framebuffer(sparse);
        for (int i = 0; i < 2; i++) {
            history[i] = linear(cloudWidth, cloudHeight);
            historyFbo[i] = FullscreenProgram.framebuffer(history[i]);
        }
        this.shadowTexture = linear(SHADOW_SIZE, SHADOW_SIZE);
        this.shadowFbo = FullscreenProgram.framebuffer(shadowTexture);
    }

    private static int linear(int w, int h) {
        int t = FullscreenProgram.texture(GL30.GL_RGBA16F, w, h);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        return t;
    }

    /**
     * Rechnet Wolken, Bodenschatten und das Himmelsbild eines Frames.
     *
     * @param view      Kamera
     * @param sun       Richtung zur Sonne ({@code y > 0})
     * @param windX     bisher zurückgelegte Windstrecke X
     * @param windZ     bisher zurückgelegte Windstrecke Z
     * @param targetFbo Ziel in Bildauflösung
     */
    public void render(View view, Vector3f sun, float windX, float windZ, int targetFbo) {
        Vector3f s = new Vector3f(sun).normalize();
        float tanY = view.tanHalfFovY();
        float tanX = tanY * width / height;
        int slot = ORDER[frame % 16];
        ShaderProgram p = march.begin(sparseFbo, (cloudWidth + 3) / 4, (cloudHeight + 3) / 4);
        bindNoise(p, windX, windZ);
        camera(p, view, "uForward", "uRight", "uUp", "uCamera");
        PassGl.uniform(p.getProgramId(), "uSun", s.x, s.y, s.z);
        p.setUniformVec2("uTan", tanX, tanY);
        p.setUniformVec2("uCloudSize", cloudWidth, cloudHeight);
        org.lwjgl.opengl.GL20.glUniform2i(p.getUniformLocation("uOffset"), slot % 4, slot / 4);
        march.draw();
        int cur = frame & 1;
        ShaderProgram r = resolve.begin(historyFbo[cur], cloudWidth, cloudHeight);
        resolve.texture(0, "uSparse", sparse);
        resolve.texture(1, "uHistory", history[1 - cur]);
        org.lwjgl.opengl.GL20.glUniform2i(r.getUniformLocation("uOffset"), slot % 4, slot / 4);
        r.setUniformInt("uValid", previous == null ? 0 : 1);
        camera(r, view, "uForward", "uRight", "uUp", "uCamera");
        View old = previous == null ? view : previous;
        camera(r, old, "uPrevForward", "uPrevRight", "uPrevUp", "uPrevCamera");
        r.setUniformVec2("uWindDelta", windX - previousWindX, windZ - previousWindZ);
        r.setUniformVec2("uTan", tanX, tanY);
        r.setUniformVec2("uCloudSize", cloudWidth, cloudHeight);
        resolve.draw();
        ShaderProgram sh = shadow.begin(shadowFbo, SHADOW_SIZE, SHADOW_SIZE);
        bindNoise(sh, windX, windZ);
        PassGl.uniform(sh.getProgramId(), "uSun", s.x, s.y, s.z);
        shadow.draw();
        ShaderProgram c = composite.begin(targetFbo, width, height);
        composite.texture(0, "uClouds", history[cur]);
        c.setUniformVec2("uSize", width, height);
        composite.draw();
        previous = view;
        previousWindX = windX;
        previousWindZ = windZ;
        frame++;
    }

    /**
     * Wolkenpuffer des letzten Frames ({@code rgb} Streulicht, {@code a} Transmission).
     *
     * @return Textur-ID
     */
    public int cloudTexture() {
        return history[frame - 1 & 1];
    }

    /**
     * Wolkenschattenkarte am Boden ({@code r} = Sonnentransmission).
     *
     * @return Textur-ID
     */
    public int shadowTexture() {
        return shadowTexture;
    }

    private void bindNoise(ShaderProgram p, float windX, float windZ) {
        GL13.glActiveTexture(GL13.GL_TEXTURE2);
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, noise);
        p.setUniformInt("uNoise", 2);
        GL13.glActiveTexture(GL13.GL_TEXTURE3);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, weather);
        p.setUniformInt("uWeather", 3);
        p.setUniformVec2("uWind", windX, windZ);
    }

    private static void camera(ShaderProgram p, View v, String f, String r, String u, String c) {
        PassGl.uniform(p.getProgramId(), f, v.forward().x, v.forward().y, v.forward().z);
        PassGl.uniform(p.getProgramId(), r, v.right().x, v.right().y, v.right().z);
        PassGl.uniform(p.getProgramId(), u, v.up().x, v.up().y, v.up().z);
        PassGl.uniform(p.getProgramId(), c, v.position().x, v.position().y, v.position().z);
    }

    private static float lattice(float[] v, int n, float x, float y, float z) {
        int x0 = (int) x;
        int y0 = (int) y;
        int z0 = (int) z;
        float fx = x - x0;
        float fy = y - y0;
        float fz = z - z0;
        float out = 0;
        for (int c = 0; c < 8; c++) {
            int xi = (x0 + (c & 1)) % n;
            int yi = (y0 + (c >> 1 & 1)) % n;
            int zi = (z0 + (c >> 2)) % n;
            out += v[xi + n * (yi + n * zi)] * ((c & 1) == 1 ? fx : 1 - fx) * ((c >> 1 & 1) == 1 ? fy : 1 - fy)
                    * (c >> 2 == 1 ? fz : 1 - fz);
        }
        return out;
    }

    private static int noise3d(int size, long seed) {
        Random rnd = new Random(seed);
        int cells = 8;
        float[] values = new float[cells * cells * cells];
        float[] points = new float[cells * cells * cells * 3];
        for (int i = 0; i < values.length; i++) {
            values[i] = rnd.nextFloat();
        }
        for (int i = 0; i < points.length; i++) {
            points[i] = rnd.nextFloat();
        }
        ByteBuffer data = BufferUtils.createByteBuffer(size * size * size);
        for (int z = 0; z < size; z++) {
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    float px = (float) x * cells / size;
                    float py = (float) y * cells / size;
                    float pz = (float) z * cells / size;
                    float best = 1;
                    for (int c = 0; c < 27; c++) {
                        int cx = (int) px + c % 3 - 1;
                        int cy = (int) py + c / 3 % 3 - 1;
                        int cz = (int) pz + c / 9 - 1;
                        int i = (Math.floorMod(cx, cells) + cells * (Math.floorMod(cy, cells)
                                + cells * Math.floorMod(cz, cells))) * 3;
                        float dx = cx + points[i] - px;
                        float dy = cy + points[i + 1] - py;
                        float dz = cz + points[i + 2] - pz;
                        best = Math.min(best, dx * dx + dy * dy + dz * dz);
                    }
                    float n = 0.5f * lattice(values, cells, px, py, pz) + 0.5f * (1 - (float) Math.sqrt(best));
                    data.put((byte) Math.round(Math.max(0, Math.min(1, n)) * 255));
                }
            }
        }
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL12.GL_TEXTURE_3D, tex);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL30.GL_R8, size, size, size, 0, GL11.GL_RED,
                GL11.GL_UNSIGNED_BYTE, data.flip());
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        return tex;
    }

    private static int weatherMap(int size, long seed) {
        Random rnd = new Random(seed);
        int cells = 8;
        float[] values = new float[cells * cells * cells];
        for (int i = 0; i < values.length; i++) {
            values[i] = rnd.nextFloat();
        }
        ByteBuffer data = BufferUtils.createByteBuffer(size * size);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float n = lattice(values, cells, (float) x * cells / size, (float) y * cells / size, 0);
                data.put((byte) Math.round((0.25f + 0.6f * n) * 255));
            }
        }
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R8, size, size, 0, GL11.GL_RED, GL11.GL_UNSIGNED_BYTE,
                data.flip());
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        return tex;
    }

    @Override
    public void close() {
        march.close();
        resolve.close();
        shadow.close();
        composite.close();
        GL30.glDeleteFramebuffers(new int[] {sparseFbo, historyFbo[0], historyFbo[1], shadowFbo});
        GL11.glDeleteTextures(new int[] {noise, weather, sparse, history[0], history[1], shadowTexture});
    }
}
