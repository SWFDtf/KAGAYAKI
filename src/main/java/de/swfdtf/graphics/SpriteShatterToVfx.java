package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * Löst ein Sprite in GPU-Partikel auf ({@code #1518}). Jeder undurchsichtige Pixel wird ein Partikel an seiner
 * Pixelmitte mit seiner Farbe; die Simulation läuft per Transform-Feedback. Bis zum Freigabezeitpunkt zeichnet der
 * Sprite-Pass den Pixel, ab dann das Partikel an exakt derselben Stelle: kein Sprung, keine Lücke. Koordinaten:
 * Pixel, Ursprung oben links.
 */
public final class SpriteShatterToVfx implements AutoCloseable {

    /** Größte Freigabeverzögerung in Sekunden. */
    public static final float MAX_RELEASE = 0.6f;

    private static final float LIFETIME = 1.5f;

    private static final String SPRITE_VERTEX = """
            #version 330 core
            uniform vec4 uRect;
            uniform vec2 uViewport;
            out vec2 vUv;
            void main() {
                vec2 c = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                vUv = c;
                vec2 p = uRect.xy + c * uRect.zw;
                gl_Position = vec4(p.x / uViewport.x * 2.0 - 1.0, 1.0 - p.y / uViewport.y * 2.0, 0.0, 1.0);
            }
            """;

    private static final String SPRITE_FRAGMENT = """
            #version 330 core
            uniform sampler2D uSprite;
            uniform sampler2D uRelease;
            uniform float uTime;
            in vec2 vUv;
            out vec4 fragColor;
            void main() {
                if (uTime >= texture(uRelease, vUv).r) {
                    discard;
                }
                fragColor = texture(uSprite, vUv);
            }
            """;

    private static final String UPDATE_VERTEX = """
            #version 330 core
            layout(location = 0) in vec4 aState;
            layout(location = 1) in float aRelease;
            uniform float uTime;
            uniform float uDt;
            uniform float uGravity;
            out vec4 vState;
            void main() {
                vState = aState;
                if (uTime > aRelease) {
                    float h = min(uDt, uTime - aRelease);
                    vState.w += uGravity * h;
                    vState.xy += vState.zw * h;
                }
            }
            """;

    private static final String UPDATE_FRAGMENT = """
            #version 330 core
            out vec4 fragColor;
            void main() {
                fragColor = vec4(0.0);
            }
            """;

    private static final String DRAW_VERTEX = """
            #version 330 core
            layout(location = 0) in vec4 aState;
            layout(location = 1) in float aRelease;
            layout(location = 2) in vec4 aColor;
            uniform vec2 uOrigin;
            uniform vec2 uViewport;
            uniform float uTime;
            out vec4 vColor;
            void main() {
                vec2 p = uOrigin + aState.xy;
                float age = uTime - aRelease;
                vColor = vec4(aColor.rgb, aColor.a * clamp((%f - age) / %f, 0.0, 1.0));
                gl_Position = age >= 0.0
                        ? vec4(p.x / uViewport.x * 2.0 - 1.0, 1.0 - p.y / uViewport.y * 2.0, 0.0, 1.0)
                        : vec4(2.0, 2.0, 2.0, 1.0);
                gl_PointSize = 1.0;
            }
            """;

    private static final String DRAW_FRAGMENT = """
            #version 330 core
            in vec4 vColor;
            out vec4 fragColor;
            void main() {
                fragColor = vColor;
            }
            """;

    private final int width;
    private final int height;
    private final byte[] rgba;
    private final float[] state;
    private final float[] release;
    private final byte[] colors;
    private final int count;
    private float time;

    private ShaderProgram spriteProgram;
    private ShaderProgram drawProgram;
    private int updateProgram;
    private final int[] buffers = new int[4];
    private final int[] updateVaos = new int[2];
    private final int[] drawVaos = new int[2];
    private int spriteVao;
    private int spriteTexture;
    private int releaseTexture;
    private int current;

    /**
     * Sampelt die Pixel eines Sprites (CPU, noch ohne GL).
     *
     * @param rgba   Straight-RGBA8, Zeile 0 oben
     * @param width  Breite
     * @param height Höhe
     */
    public SpriteShatterToVfx(byte[] rgba, int width, int height) {
        if (width < 1 || height < 1 || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("rgba passt nicht zu " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.rgba = rgba.clone();
        float[] s = new float[width * height * 4];
        float[] r = new float[width * height];
        byte[] c = new byte[width * height * 4];
        int n = 0;
        for (int i = 0; i < width * height; i++) {
            if (rgba[i * 4 + 3] == 0) {
                continue;
            }
            int x = i % width;
            int y = i / width;
            int hash = (i * 0x9E3779B1) >>> 8;
            s[n * 4] = x + 0.5f;
            s[n * 4 + 1] = y + 0.5f;
            s[n * 4 + 2] = ((hash & 0xFF) - 127.5f) * 0.5f;
            s[n * 4 + 3] = -(float) ((hash >> 8) & 0x7F);
            r[n] = releaseTime(x, y);
            System.arraycopy(rgba, i * 4, c, n * 4, 4);
            n++;
        }
        this.count = n;
        this.state = Arrays.copyOf(s, n * 4);
        this.release = Arrays.copyOf(r, n);
        this.colors = Arrays.copyOf(c, n * 4);
    }

    private float releaseTime(int x, int y) {
        return MAX_RELEASE * ((float) x / width * 0.75f + (float) y / height * 0.25f);
    }

    /**
     * Zahl der Partikel (= undurchsichtige Pixel).
     *
     * @return Anzahl
     */
    public int particleCount() {
        return count;
    }

    /**
     * Startzustand {@code x, y, vx, vy} je Partikel.
     *
     * @return Kopie
     */
    public float[] startState() {
        return state.clone();
    }

    /**
     * Partikelfarben RGBA8.
     *
     * @return Kopie
     */
    public byte[] colors() {
        return colors.clone();
    }

    /** Legt Puffer, Texturen und Shader an (GL-Kontext erforderlich). */
    public void initGl() {
        spriteProgram = new ShaderProgram(SPRITE_VERTEX, SPRITE_FRAGMENT);
        drawProgram = new ShaderProgram(String.format(java.util.Locale.ROOT, DRAW_VERTEX, LIFETIME,
                LIFETIME - MAX_RELEASE), DRAW_FRAGMENT);
        updateProgram = linkUpdate();
        for (int i = 0; i < 4; i++) {
            buffers[i] = GL15.glGenBuffers();
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[0]);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, state, GL15.GL_DYNAMIC_COPY);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[1]);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, state, GL15.GL_DYNAMIC_COPY);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[2]);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, release, GL15.GL_STATIC_DRAW);
        ByteBuffer colorData = MemoryUtil.memAlloc(Math.max(1, colors.length));
        colorData.put(colors).flip();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[3]);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, colorData, GL15.GL_STATIC_DRAW);
        MemoryUtil.memFree(colorData);
        for (int i = 0; i < 2; i++) {
            updateVaos[i] = vertexArray(buffers[i], false);
            drawVaos[i] = vertexArray(buffers[i], true);
        }
        spriteVao = GL30.glGenVertexArrays();
        ByteBuffer pixels = MemoryUtil.memAlloc(rgba.length);
        pixels.put(rgba).flip();
        spriteTexture = texture();
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, pixels);
        MemoryUtil.memFree(pixels);
        float[] times = new float[width * height];
        for (int i = 0; i < times.length; i++) {
            times[i] = releaseTime(i % width, i / width);
        }
        releaseTexture = texture();
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R32F, width, height, 0, GL11.GL_RED, GL11.GL_FLOAT,
                times);
    }

    private static int texture() {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        return tex;
    }

    private int vertexArray(int stateBuffer, boolean withColor) {
        int vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, stateBuffer);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, 0, 0L);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[2]);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 1, GL11.GL_FLOAT, false, 0, 0L);
        if (withColor) {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffers[3]);
            GL20.glEnableVertexAttribArray(2);
            GL20.glVertexAttribPointer(2, 4, GL11.GL_UNSIGNED_BYTE, true, 0, 0L);
        }
        GL30.glBindVertexArray(0);
        return vao;
    }

    private static int linkUpdate() {
        int program = GL20.glCreateProgram();
        String[] sources = {UPDATE_VERTEX, UPDATE_FRAGMENT};
        int[] types = {GL20.GL_VERTEX_SHADER, GL20.GL_FRAGMENT_SHADER};
        for (int i = 0; i < 2; i++) {
            int shader = GL20.glCreateShader(types[i]);
            GL20.glShaderSource(shader, sources[i]);
            GL20.glCompileShader(shader);
            GL20.glAttachShader(program, shader);
            GL20.glDeleteShader(shader);
        }
        GL30.glTransformFeedbackVaryings(program, new CharSequence[] {"vState"}, GL30.GL_INTERLEAVED_ATTRIBS);
        GL20.glLinkProgram(program);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != GL11.GL_TRUE) {
            throw new IllegalStateException("Update-Shader: " + GL20.glGetProgramInfoLog(program));
        }
        return program;
    }

    /**
     * Rückt nur die Auflösungsfront vor: freigegebene Pixel werden Partikel, bewegen sich aber noch nicht.
     *
     * @param seconds Sekunden
     */
    public void advanceFront(float seconds) {
        time += seconds;
    }

    /**
     * Schreitet die Auflösung und die GPU-Simulation fort.
     *
     * @param dt Sekunden
     */
    public void step(float dt) {
        time += dt;
        if (count == 0) {
            return;
        }
        GL20.glUseProgram(updateProgram);
        GL20.glUniform1f(GL20.glGetUniformLocation(updateProgram, "uTime"), time);
        GL20.glUniform1f(GL20.glGetUniformLocation(updateProgram, "uDt"), dt);
        GL20.glUniform1f(GL20.glGetUniformLocation(updateProgram, "uGravity"), 300);
        GL30.glBindVertexArray(updateVaos[current]);
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, buffers[1 - current]);
        GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBeginTransformFeedback(GL11.GL_POINTS);
        GL11.glDrawArrays(GL11.GL_POINTS, 0, count);
        GL30.glEndTransformFeedback();
        GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, 0);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
        current = 1 - current;
    }

    /**
     * Zeichnet Restsprite und freigegebene Partikel (mit Alpha-Blending).
     *
     * @param originX   linke Kante in Pixeln
     * @param originY   obere Kante in Pixeln
     * @param viewportW Zielbreite
     * @param viewportH Zielhöhe
     */
    public void render(float originX, float originY, int viewportW, int viewportH) {
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL32.GL_PROGRAM_POINT_SIZE);
        spriteProgram.bind();
        spriteProgram.setUniformInt("uSprite", 0);
        spriteProgram.setUniformInt("uRelease", 1);
        spriteProgram.setUniformFloat("uTime", time);
        spriteProgram.setUniformVec4("uRect", originX, originY, width, height);
        spriteProgram.setUniformVec2("uViewport", viewportW, viewportH);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, releaseTexture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, spriteTexture);
        GL30.glBindVertexArray(spriteVao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        if (count > 0) {
            drawProgram.bind();
            drawProgram.setUniformVec2("uOrigin", originX, originY);
            drawProgram.setUniformVec2("uViewport", viewportW, viewportH);
            drawProgram.setUniformFloat("uTime", time);
            GL11.glPointSize(1);
            GL30.glBindVertexArray(drawVaos[current]);
            GL11.glDrawArrays(GL11.GL_POINTS, 0, count);
        }
        GL30.glBindVertexArray(0);
        drawProgram.unbind();
    }

    @Override
    public void close() {
        if (spriteProgram == null) {
            return;
        }
        spriteProgram.dispose();
        drawProgram.dispose();
        GL20.glDeleteProgram(updateProgram);
        for (int b : buffers) {
            GL15.glDeleteBuffers(b);
        }
        for (int i = 0; i < 2; i++) {
            GL30.glDeleteVertexArrays(updateVaos[i]);
            GL30.glDeleteVertexArrays(drawVaos[i]);
        }
        GL30.glDeleteVertexArrays(spriteVao);
        GL11.glDeleteTextures(spriteTexture);
        GL11.glDeleteTextures(releaseTexture);
    }
}
