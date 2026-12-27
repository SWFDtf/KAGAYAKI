package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;

import java.util.List;

/**
 * Analytischer SDF-Shader für UI-Kästen ({@code #1913}): abgerundete Rechtecke und Squircles mit Verlauf, gestricheltem
 * Rahmen, Innen- und Schlagschatten. Alle Kästen eines Aufrufs sind Instanzen eines einzigen Draw-Calls.
 */
public final class SdfUiBoxShader implements AutoCloseable {

    /**
     * Ein Kasten. Farben sind {@code r,g,b,a} ohne Premultiplikation, Maße Pixel von oben links.
     *
     * @param x             linke Kante
     * @param y             obere Kante
     * @param width         Breite
     * @param height        Höhe
     * @param fillTop       Füllung oben
     * @param fillBottom    Füllung unten (senkrechter Verlauf)
     * @param radius        Eckenradius
     * @param exponent      Superellipsen-Exponent der Ecken: {@code 2} Kreisbogen, ab {@code 4} Squircle
     * @param border        Rahmenfarbe
     * @param borderWidth   Rahmenbreite ({@code 0} = keiner)
     * @param dash          Strich- und Lückenlänge ({@code 0} = durchgezogen)
     * @param shadow        Farbe des Schlagschattens
     * @param shadowX       Versatz des Schlagschattens
     * @param shadowY       Versatz des Schlagschattens
     * @param shadowBlur    Weichheit des Schlagschattens
     * @param inner         Farbe des Innenschattens
     * @param innerBlur     Weichheit des Innenschattens ({@code 0} = keiner)
     */
    public record Box(float x, float y, float width, float height, float[] fillTop, float[] fillBottom, float radius,
            float exponent, float[] border, float borderWidth, float dash, float[] shadow, float shadowX,
            float shadowY, float shadowBlur, float[] inner, float innerBlur) {
    }

    private static final int VEC4S = 8;

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec4 aRect;
            layout(location = 1) in vec4 aTop;
            layout(location = 2) in vec4 aBottom;
            layout(location = 3) in vec4 aBorder;
            layout(location = 4) in vec4 aShadow;
            layout(location = 5) in vec4 aInner;
            layout(location = 6) in vec4 aShape;
            layout(location = 7) in vec4 aDrop;
            uniform vec2 uViewport;
            out vec2 vPos;
            flat out vec2 vHalf;
            flat out vec4 vTop, vBottom, vBorder, vShadow, vInner, vShape, vDrop;
            void main() {
                vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                vHalf = aRect.zw * 0.5;
                vec2 pad = abs(aDrop.xy) + aDrop.z + 1.0;
                vPos = (corner * 2.0 - 1.0) * (vHalf + pad);
                vec2 p = aRect.xy + vHalf + vPos;
                gl_Position = vec4(p.x / uViewport.x * 2.0 - 1.0, 1.0 - p.y / uViewport.y * 2.0, 0.0, 1.0);
                vTop = aTop;
                vBottom = aBottom;
                vBorder = aBorder;
                vShadow = aShadow;
                vInner = aInner;
                vShape = aShape;
                vDrop = aDrop;
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            in vec2 vPos;
            flat in vec2 vHalf;
            flat in vec4 vTop, vBottom, vBorder, vShadow, vInner, vShape, vDrop;
            out vec4 fragColor;
            float box(vec2 p) {
                float r = min(vShape.x, min(vHalf.x, vHalf.y));
                vec2 q = abs(p) - vHalf + r;
                vec2 c = max(q, 0.0);
                float n = max(vShape.y, 2.0);
                float m = max(c.x, c.y);
                float len = m > 0.0 ? m * pow(pow(c.x / m, n) + pow(c.y / m, n), 1.0 / n) : 0.0;
                return len + min(max(q.x, q.y), 0.0) - r;
            }
            vec4 premul(vec4 c, float a) {
                return vec4(c.rgb, 1.0) * c.a * a;
            }
            vec4 over(vec4 top, vec4 below) {
                return top + below * (1.0 - top.a);
            }
            void main() {
                float d = box(vPos);
                float cover = clamp(0.5 - d, 0.0, 1.0);
                float soft = max(vDrop.z, 0.5);
                float drop = 1.0 - smoothstep(-soft, soft, box(vPos - vDrop.xy));
                vec4 body = premul(mix(vTop, vBottom, clamp(vPos.y / (vHalf.y * 2.0) + 0.5, 0.0, 1.0)), 1.0);
                if (vDrop.w > 0.0) {
                    body = over(premul(vInner, smoothstep(-vDrop.w, 0.0, box(vPos - vec2(0.0, vDrop.w * 0.5)))), body);
                }
                if (vShape.z > 0.0) {
                    float ring = clamp(d + vShape.z + 0.5, 0.0, 1.0);
                    vec2 edge = vHalf - abs(vPos);
                    float s = edge.x < edge.y ? vPos.y + vHalf.y : vPos.x + vHalf.x;
                    if (vShape.w > 0.0 && mod(s, 2.0 * vShape.w) >= vShape.w) {
                        ring = 0.0;
                    }
                    body = over(premul(vBorder, ring), body);
                }
                fragColor = body * cover + premul(vShadow, drop) * (1.0 - cover);
            }
            """;

    private final ShaderProgram program = new ShaderProgram(VERTEX, FRAGMENT);
    private final int vao = GL30.glGenVertexArrays();
    private final int vbo = GL15.glGenBuffers();
    private int drawCalls;

    /** Übersetzt den Shader; verlangt einen aktuellen GL-Kontext. */
    public SdfUiBoxShader() {
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        for (int i = 0; i < VEC4S; i++) {
            GL20.glEnableVertexAttribArray(i);
            GL20.glVertexAttribPointer(i, 4, GL11.GL_FLOAT, false, VEC4S * 16, i * 16L);
            GL33.glVertexAttribDivisor(i, 1);
        }
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Zeichnet alle Kästen in Listenreihenfolge in das gebundene Ziel (Premultiplied Alpha).
     *
     * @param boxes          Kästen
     * @param viewportWidth  Breite des Ziels in Pixeln
     * @param viewportHeight Höhe des Ziels in Pixeln
     */
    public void render(List<Box> boxes, int viewportWidth, int viewportHeight) {
        RenderPipeline2D.flushPendingQuads();
        if (boxes.isEmpty()) {
            return;
        }
        float[] data = new float[boxes.size() * VEC4S * 4];
        int at = 0;
        for (Box b : boxes) {
            float[] shape = {b.radius(), b.exponent(), b.borderWidth(), b.dash()};
            float[] drop = {b.shadowX(), b.shadowY(), b.shadowBlur(), b.innerBlur()};
            float[] rect = {b.x(), b.y(), b.width(), b.height()};
            float[][] attributes = {rect, b.fillTop(), b.fillBottom(), b.border(), b.shadow(), b.inner(), shape, drop};
            for (float[] v : attributes) {
                System.arraycopy(v, 0, data, at, 4);
                at += 4;
            }
        }
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        program.bind();
        program.setUniformVec2("uViewport", viewportWidth, viewportHeight);
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STREAM_DRAW);
        GL31.glDrawArraysInstanced(GL11.GL_TRIANGLE_STRIP, 0, 4, boxes.size());
        drawCalls++;
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glBindVertexArray(0);
        program.unbind();
    }

    /**
     * Zahl der bisher abgesetzten Draw-Calls.
     *
     * @return Zähler
     */
    public int drawCalls() {
        return drawCalls;
    }

    @Override
    public void close() {
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
    }
}
