package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.List;

/**
 * Vektorpfade für Skill-Tree-Linien und Radial-Diagramme ({@code #1914}). Kurven werden zu Kanten zerlegt, die Fläche
 * aber nicht trianguliert: der Fragment-Shader summiert je Pixel die vorzeichenbehaftete Deckung aller Kanten
 * (analytisches Anti-Aliasing) und wendet die Füllregel an. Selbstschneidungen können so keine Löcher erzeugen.
 * Koordinaten sind Zielpixel von oben links.
 */
public final class VectorPathUiCanvas implements AutoCloseable {

    /** Füllregel. */
    public enum FillRule {
        /** Ungerade Windungszahl ist innen. */
        EVEN_ODD,
        /** Windungszahl ungleich null ist innen. */
        NON_ZERO
    }

    /** Kanten je Zeile der Kantentextur; entspricht {@code 1024} im Shader. */
    private static final int EDGES_PER_ROW = 1024;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uEdges;
            uniform int uCount;
            uniform int uEvenOdd;
            uniform float uHeight;
            uniform vec4 uColor;
            out vec4 fragColor;
            float integral(float u) {
                return u <= 0.0 ? 0.0 : u < 1.0 ? 0.5 * u * u : u - 0.5;
            }
            void main() {
                vec2 pixel = vec2(floor(gl_FragCoord.x), floor(uHeight - gl_FragCoord.y));
                float winding = 0.0;
                for (int i = 0; i < uCount; i++) {
                    vec4 e = texelFetch(uEdges, ivec2(i % 1024, i / 1024), 0) - pixel.xyxy;
                    float y0 = clamp(e.y, 0.0, 1.0);
                    float y1 = clamp(e.w, 0.0, 1.0);
                    if (y0 == y1) {
                        continue;
                    }
                    float slope = (e.z - e.x) / (e.w - e.y);
                    float u0 = 1.0 - (e.x + (y0 - e.y) * slope);
                    float u1 = 1.0 - (e.x + (y1 - e.y) * slope);
                    float right = abs(u1 - u0) < 0.01 ? clamp(0.5 * (u0 + u1), 0.0, 1.0)
                            : (integral(u1) - integral(u0)) / (u1 - u0);
                    winding += (y1 - y0) * right;
                }
                float cover = uEvenOdd != 0 ? 1.0 - abs(mod(winding, 2.0) - 1.0) : min(abs(winding), 1.0);
                fragColor = vec4(uColor.rgb, 1.0) * uColor.a * cover;
            }
            """;

    private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT);
    private final int texture = GL11.glGenTextures();
    private final List<List<double[]>> paths = new ArrayList<>();

    /** Legt Shader und Kantentextur an; verlangt einen aktuellen GL-Kontext. */
    public VectorPathUiCanvas() {
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
    }

    /**
     * Beginnt einen Teilpfad.
     *
     * @param x X
     * @param y Y
     * @return {@code this}
     */
    public VectorPathUiCanvas moveTo(double x, double y) {
        List<double[]> path = new ArrayList<>();
        path.add(new double[] {x, y});
        paths.add(path);
        return this;
    }

    /**
     * Gerade zum Punkt (auch für Polygone); ohne Teilpfad beginnt sie einen.
     *
     * @param x X
     * @param y Y
     * @return {@code this}
     */
    public VectorPathUiCanvas lineTo(double x, double y) {
        if (paths.isEmpty()) {
            return moveTo(x, y);
        }
        paths.getLast().add(new double[] {x, y});
        return this;
    }

    /**
     * Kubische Bézierkurve ab dem letzten Punkt.
     *
     * @param x1 erster Kontrollpunkt
     * @param y1 erster Kontrollpunkt
     * @param x2 zweiter Kontrollpunkt
     * @param y2 zweiter Kontrollpunkt
     * @param x  Endpunkt
     * @param y  Endpunkt
     * @return {@code this}
     */
    public VectorPathUiCanvas cubicTo(double x1, double y1, double x2, double y2, double x, double y) {
        double[] from = paths.getLast().getLast();
        double[] line = BezierTessellator.tessellate(new double[] {from[0], from[1], x1, y1, x2, y2, x, y}, 1.0);
        for (int i = 2; i < line.length; i += 2) {
            lineTo(line[i], line[i + 1]);
        }
        return this;
    }

    /**
     * Kreisbogen; er wird mit dem letzten Punkt durch eine Gerade verbunden.
     *
     * @param cx     Mittelpunkt
     * @param cy     Mittelpunkt
     * @param radius Radius
     * @param start  Startwinkel im Bogenmaß (0 = rechts, positiv = im Uhrzeigersinn)
     * @param sweep  überstrichener Winkel
     * @return {@code this}
     */
    public VectorPathUiCanvas arc(double cx, double cy, double radius, double start, double sweep) {
        double step = 2.0 * Math.acos(Math.max(0.0, 1.0 - BezierTessellator.TOLERANCE_PX / Math.max(radius, 1e-3)));
        int n = (int) Math.max(1.0, Math.ceil(Math.abs(sweep) / step));
        for (int i = 0; i <= n; i++) {
            double a = start + sweep * i / n;
            lineTo(cx + radius * Math.cos(a), cy + radius * Math.sin(a));
        }
        return this;
    }

    /**
     * Schließt den letzten Teilpfad.
     *
     * @return {@code this}
     */
    public VectorPathUiCanvas closePath() {
        double[] first = paths.getLast().getFirst();
        return lineTo(first[0], first[1]);
    }

    /**
     * Füllt alle Teilpfade (offene gelten als geschlossen) und leert den Pfad.
     *
     * @param rule           Füllregel
     * @param rgba           Farbe ohne Premultiplikation
     * @param targetFbo      Ziel
     * @param viewportWidth  Breite des Ziels
     * @param viewportHeight Höhe des Ziels
     */
    public void fill(FillRule rule, float[] rgba, int targetFbo, int viewportWidth, int viewportHeight) {
        List<double[]> edges = new ArrayList<>();
        for (List<double[]> path : paths) {
            for (int i = 0; i < path.size(); i++) {
                double[] a = path.get(i);
                double[] b = path.get((i + 1) % path.size());
                edges.add(new double[] {a[0], a[1], b[0], b[1]});
            }
        }
        paths.clear();
        draw(edges, rule, rgba, targetFbo, viewportWidth, viewportHeight);
    }

    /**
     * Zeichnet alle Teilpfade als Linie mit runden Enden und Ecken und leert den Pfad.
     *
     * @param width          Linienbreite
     * @param rgba           Farbe ohne Premultiplikation
     * @param targetFbo      Ziel
     * @param viewportWidth  Breite des Ziels
     * @param viewportHeight Höhe des Ziels
     */
    public void stroke(double width, float[] rgba, int targetFbo, int viewportWidth, int viewportHeight) {
        List<List<double[]>> lines = new ArrayList<>(paths);
        paths.clear();
        double half = width / 2.0;
        for (List<double[]> line : lines) {
            for (int i = 0; i < line.size(); i++) {
                double[] a = line.get(i);
                // Gleicher Umlaufsinn wie die Segment-Rechtecke, sonst löschen sie sich aus.
                moveTo(a[0] + half, a[1]).arc(a[0], a[1], half, 0.0, -2.0 * Math.PI);
                if (i + 1 == line.size()) {
                    continue;
                }
                double[] b = line.get(i + 1);
                double length = Math.hypot(b[0] - a[0], b[1] - a[1]);
                if (length == 0.0) {
                    continue;
                }
                double nx = -(b[1] - a[1]) / length * half;
                double ny = (b[0] - a[0]) / length * half;
                moveTo(a[0] + nx, a[1] + ny).lineTo(b[0] + nx, b[1] + ny)
                        .lineTo(b[0] - nx, b[1] - ny).lineTo(a[0] - nx, a[1] - ny);
            }
        }
        fill(FillRule.NON_ZERO, rgba, targetFbo, viewportWidth, viewportHeight);
    }

    private void draw(List<double[]> edges, FillRule rule, float[] rgba, int targetFbo, int width, int height) {
        RenderPipeline2D.flushPendingQuads();
        if (edges.isEmpty()) {
            return;
        }
        int rows = (edges.size() + EDGES_PER_ROW - 1) / EDGES_PER_ROW;
        float[] data = new float[rows * EDGES_PER_ROW * 4];
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (int i = 0; i < edges.size(); i++) {
            double[] e = edges.get(i);
            for (int k = 0; k < 4; k++) {
                data[i * 4 + k] = (float) e[k];
            }
            minX = Math.min(minX, e[0]);
            minY = Math.min(minY, e[1]);
            maxX = Math.max(maxX, e[0]);
            maxY = Math.max(maxY, e[1]);
        }
        ShaderProgram program = pass.begin(targetFbo, width, height);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, EDGES_PER_ROW, rows, 0, GL11.GL_RGBA,
                GL11.GL_FLOAT, data);
        program.setUniformInt("uEdges", 0);
        program.setUniformInt("uCount", edges.size());
        program.setUniformInt("uEvenOdd", rule == FillRule.EVEN_ODD ? 1 : 0);
        program.setUniformFloat("uHeight", height);
        program.setUniformVec4("uColor", rgba[0], rgba[1], rgba[2], rgba[3]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        // Nur die Hülle des Pfads rechnen.
        boolean scissored = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        if (!scissored) {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor((int) Math.floor(minX), height - (int) Math.ceil(maxY),
                    (int) Math.ceil(maxX - Math.floor(minX)), (int) Math.ceil(maxY - Math.floor(minY)));
        }
        pass.draw();
        if (!scissored) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
    }

    @Override
    public void close() {
        pass.close();
        GL11.glDeleteTextures(texture);
    }
}
