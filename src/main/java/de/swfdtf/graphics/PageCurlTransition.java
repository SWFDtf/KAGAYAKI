package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * 3D-Page-Curl-Übergang ({@code #1517}): Die alte Szene wird über einen Zylinder von rechts nach links umgeschlagen
 * und gibt die neue Szene mit Schlagschatten frei. Die Rückseite zeigt gespiegeltes Pergament (oder eine eigene
 * Textur). Das umgeschlagene Blatt liegt {@code 2r} über der flachen Seite, daher kein Z-Fighting. Das Ziel-FBO
 * braucht einen Tiefenpuffer.
 */
public final class PageCurlTransition implements AutoCloseable {

    private static final int GRID_X = 128;

    private static final String BACKGROUND_VERTEX = """
            #version 330 core
            out vec2 vUv;
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                vUv = p;
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String BACKGROUND_FRAGMENT = """
            #version 330 core
            uniform sampler2D uNext;
            uniform float uFold;
            uniform float uRadius;
            uniform float uShadow;
            in vec2 vUv;
            out vec4 fragColor;
            void main() {
                vec4 c = texture(uNext, vUv);
                float d = vUv.x - (uFold + uRadius);
                float shade = uShadow * (1.0 - smoothstep(0.0, 0.12, max(d, 0.0)));
                fragColor = vec4(c.rgb * (1.0 - shade), c.a);
            }
            """;

    private static final String PAGE_VERTEX = """
            #version 330 core
            layout(location = 0) in vec2 aUv;
            uniform float uFold;
            uniform float uRadius;
            out vec2 vUv;
            out float vTheta;
            void main() {
                float d = aUv.x - uFold;
                float x = aUv.x;
                float h = 0.0;
                float theta = 0.0;
                if (d > 0.0) {
                    float arc = 3.14159265 * uRadius;
                    theta = min(d / uRadius, 3.14159265);
                    x = d < arc ? uFold + uRadius * sin(theta) : uFold - (d - arc);
                    h = uRadius * (1.0 - cos(theta));
                }
                vUv = aUv;
                vTheta = theta;
                gl_Position = vec4(x * 2.0 - 1.0, aUv.y * 2.0 - 1.0, 0.5 - h, 1.0);
            }
            """;

    private static final String PAGE_FRAGMENT = """
            #version 330 core
            uniform sampler2D uPage;
            uniform sampler2D uBack;
            uniform bool uHasBack;
            in vec2 vUv;
            in float vTheta;
            out vec4 fragColor;
            void main() {
                float light = 0.75 + 0.25 * abs(cos(vTheta));
                if (gl_FrontFacing) {
                    fragColor = vec4(texture(uPage, vUv).rgb * light, 1.0);
                } else {
                    vec3 parchment = vec3(0.93, 0.87, 0.72);
                    vec3 back = uHasBack ? texture(uBack, vec2(1.0 - vUv.x, vUv.y)).rgb
                            : mix(parchment, texture(uPage, vUv).rgb * parchment, 0.25);
                    fragColor = vec4(back * light, 1.0);
                }
            }
            """;

    /**
     * Verformte Lage eines Seitenpunkts.
     *
     * @param x      Bildschirm-x in Seitenbreiten
     * @param height Höhe über der flachen Seite
     * @param theta  Biegewinkel
     */
    public record CurlPoint(float x, float height, float theta) {
    }

    private final float radius;
    private final ShaderProgram background;
    private final ShaderProgram page;
    private final int emptyVao;
    private final int vao;
    private final int vbo;

    /**
     * Erzeugt Shader und Gitter (GL-Kontext erforderlich).
     *
     * @param radius Zylinderradius in Seitenbreiten ({@code 0..0.5})
     */
    public PageCurlTransition(float radius) {
        if (!(radius > 0) || radius > 0.5f) {
            throw new IllegalArgumentException("radius muss in (0, 0.5] liegen");
        }
        this.radius = radius;
        this.background = new ShaderProgram(BACKGROUND_VERTEX, BACKGROUND_FRAGMENT);
        this.page = new ShaderProgram(PAGE_VERTEX, PAGE_FRAGMENT);
        this.emptyVao = GL30.glGenVertexArrays();
        this.vao = GL30.glGenVertexArrays();
        this.vbo = GL15.glGenBuffers();
        float[] uv = new float[(GRID_X + 1) * 4];
        for (int i = 0; i <= GRID_X; i++) {
            float u = (float) i / GRID_X;
            uv[i * 4] = u;
            uv[i * 4 + 1] = 1;
            uv[i * 4 + 2] = u;
            uv[i * 4 + 3] = 0;
        }
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, uv, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 8, 0L);
        GL30.glBindVertexArray(0);
    }

    /**
     * Faltlinie zu einem Fortschritt: 1 bei 0, {@code -radius} bei 1 (Seite vollständig weg).
     *
     * @param progress {@code 0..1}
     * @param radius   Zylinderradius
     * @return Faltlinie in Seitenbreiten
     */
    public static float foldAt(float progress, float radius) {
        return 1 - Math.clamp(progress, 0, 1) * (1 + radius);
    }

    /**
     * CPU-Referenz der Vertex-Verformung.
     *
     * @param u      Seitenkoordinate {@code 0..1}
     * @param fold   Faltlinie
     * @param radius Zylinderradius
     * @return verformter Punkt
     */
    public static CurlPoint curl(float u, float fold, float radius) {
        float d = u - fold;
        if (d <= 0) {
            return new CurlPoint(u, 0, 0);
        }
        float arc = (float) Math.PI * radius;
        float theta = (float) Math.min(d / radius, Math.PI);
        float x = d < arc ? fold + radius * (float) Math.sin(theta) : fold - (d - arc);
        return new CurlPoint(x, radius * (1 - (float) Math.cos(theta)), theta);
    }

    /**
     * Zeichnet den Übergang in den aktuellen Framebuffer (ganzer Viewport).
     *
     * @param pageTexture alte Szene
     * @param nextTexture neue Szene
     * @param backTexture Rückseiten-Textur oder {@code 0} für Pergament
     * @param progress    {@code 0..1}
     */
    public void render(int pageTexture, int nextTexture, int backTexture, float progress) {
        float fold = foldAt(progress, radius);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        background.bind();
        background.setUniformInt("uNext", 0);
        background.setUniformFloat("uFold", fold);
        background.setUniformFloat("uRadius", radius);
        background.setUniformFloat("uShadow", progress > 0 && progress < 1 ? 0.55f : 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, nextTexture);
        GL30.glBindVertexArray(emptyVao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);

        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        page.bind();
        page.setUniformInt("uPage", 0);
        page.setUniformInt("uBack", 1);
        page.setUniformInt("uHasBack", backTexture != 0 ? 1 : 0);
        page.setUniformFloat("uFold", fold);
        page.setUniformFloat("uRadius", radius);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, backTexture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, pageTexture);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, (GRID_X + 1) * 2);
        GL30.glBindVertexArray(0);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        page.unbind();
    }

    @Override
    public void close() {
        background.dispose();
        page.dispose();
        GL30.glDeleteVertexArrays(emptyVao);
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
    }
}
