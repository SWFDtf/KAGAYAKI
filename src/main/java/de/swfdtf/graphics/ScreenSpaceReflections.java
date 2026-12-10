package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Objects;

/**
 * Screen-Space-Reflections mit Hi-Z-Raymarching und Temporal-Filter ({@code #1638}).
 *
 * <p>Der Reflexionsstrahl wird im Bildschirmraum parametrisiert: Position {@code (x, y)} in Pixeln und
 * {@code k = 1/z} (linearer Betrachtertiefe {@code z}) sind entlang des Strahls <em>linear</em> in {@code s}; damit
 * ist die Tiefeninterpolation perspektivisch korrekt. Der Marsch läuft durch die Hi-Z-Pyramide der <em>nächsten</em>
 * Tiefe je Zelle (Mip-Kette aus linearer Tiefe, gebaut mit {@link HiZPyramid.Convention#REVERSED_Z}, d. h. die
 * Reduktion nimmt das Minimum): Liegt der Strahl innerhalb einer Zelle vollständig vor der nächsten Fläche, wird die
 * Zelle übersprungen und die Mip-Ebene erhöht; sonst steigt der Marsch eine Ebene ab, bis auf Texelebene entweder
 * die Fläche geschnitten (Treffer exakt am Schnittpunkt von Strahl- und Flächentiefe) oder hinter dünner
 * Geometrie weitergelaufen wird (Dicke {@code thickness}). Weil jeder Schritt exakt zur Zellgrenze führt und
 * der Schnitt analytisch bestimmt wird, entstehen keine Treppenstufen wie bei festen Schrittweiten.</p>
 *
 * <p>Verdeckte Strahlen, Strahlen, die den Bildrand verlassen, und Treffer nahe am Rand werden über
 * {@link #confidence} weich ausgeblendet; {@link #blend} mischt dann auf die lokale IBL-Probe um
 * ({@link BoxProjectedProbes}). {@link #temporal} glättet das Ergebnis über die Zeit (TAA-Resolve mit
 * Nachbarschafts-Clipping).</p>
 *
 * <p>{@link #trace} ist die CPU-Referenz; {@link #TRACE_GLSL} enthält denselben Algorithmus als GLSL 3.30 und
 * {@link GlPass} rendert ihn auf der GPU.</p>
 */
public final class ScreenSpaceReflections {

    /** Standard-Schrittgrenze des Marsches. */
    public static final int DEFAULT_MAX_STEPS = 192;

    /** Standarddicke dünner Geometrie in Weltmetern (Tiefendifferenz, hinter der ein Strahl hindurchläuft). */
    public static final double DEFAULT_THICKNESS = 0.3;

    /** Breite des weichen Bildrand-Ausblendens als Anteil der Bildkante. */
    public static final double EDGE_FADE = 0.1;

    /** Mindestabstand des Marschstarts von der reflektierenden Fläche in Pixeln. */
    public static final double START_OFFSET_PX = 1.5;

    /** Vorschub in Pixeln, mit dem eine Zellgrenze sicher überschritten wird. */
    private static final double CELL_EPS_PX = 0.01;

    /** GLSL-Funktionen {@code ssrSetup} und {@code ssrTrace} (Gegenstück zu {@link #setup} und {@link #trace}). */
    public static final String TRACE_GLSL = """
            uniform sampler2D uHiZ;
            uniform vec2 uSize;
            uniform int uLevels;
            uniform float uThickness;
            uniform int uMaxSteps;
            uniform float uMaxDistance;
            uniform float uNear;
            uniform vec2 uTanHalf;
            vec3 ssrProject(vec3 v) {
                float z = -v.z;
                return vec3((0.5 + 0.5 * v.x / (z * uTanHalf.x)) * uSize.x,
                        (0.5 - 0.5 * v.y / (z * uTanHalf.y)) * uSize.y, 1.0 / z);
            }
            bool ssrSetup(vec3 o, vec3 dir, out vec2 p0, out float k0, out vec2 p1, out float k1) {
                if (o.z >= -uNear) {
                    return false;
                }
                float tEnd = uMaxDistance;
                if (dir.z > 0.0) {
                    float tn = (-uNear - o.z) / dir.z;
                    if (tn <= 0.0) {
                        return false;
                    }
                    tEnd = min(tEnd, tn);
                }
                vec3 a = ssrProject(o);
                vec3 b = ssrProject(o + dir * tEnd);
                p0 = a.xy;
                k0 = a.z;
                vec2 d = b.xy - a.xy;
                float sMax = 1.0;
                if (d.x > 0.0) {
                    sMax = min(sMax, (uSize.x - a.x) / d.x);
                } else if (d.x < 0.0) {
                    sMax = min(sMax, -a.x / d.x);
                }
                if (d.y > 0.0) {
                    sMax = min(sMax, (uSize.y - a.y) / d.y);
                } else if (d.y < 0.0) {
                    sMax = min(sMax, -a.y / d.y);
                }
                sMax = max(sMax, 0.0);
                p1 = a.xy + d * sMax;
                k1 = a.z + (b.z - a.z) * sMax;
                return true;
            }
            bool ssrTrace(vec2 p0, float k0, vec2 p1, float k1, out vec2 hitPx, out float hitDepth,
                          out int steps) {
                vec2 d = p1 - p0;
                float dk = k1 - k0;
                float len = length(d);
                steps = 0;
                if (len < 1e-6) {
                    return false;
                }
                float invLen = 1.0 / len;
                float eps = 0.01 * invLen;
                float s = min(1.0, 1.5 * invLen);
                int level = 0;
                int maxLevel = uLevels - 1;
                for (int i = 0; i < uMaxSteps; i++) {
                    steps = i;
                    if (s >= 1.0) {
                        return false;
                    }
                    vec2 p = p0 + d * s;
                    int c = 1 << level;
                    ivec2 dims = max(ivec2(uSize) >> level, ivec2(1));
                    ivec2 cell = min(ivec2(floor(p / float(c))), dims - 1);
                    vec2 lo = vec2(cell * c);
                    vec2 hi = vec2((cell + 1) * c);
                    if (cell.x == dims.x - 1) {
                        hi.x = uSize.x;
                    }
                    if (cell.y == dims.y - 1) {
                        hi.y = uSize.y;
                    }
                    float tx = d.x > 0.0 ? (hi.x - p0.x) / d.x : (d.x < 0.0 ? (lo.x - p0.x) / d.x : 1e30);
                    float ty = d.y > 0.0 ? (hi.y - p0.y) / d.y : (d.y < 0.0 ? (lo.y - p0.y) / d.y : 1e30);
                    float sExit = max(min(min(tx, ty), 1.0), s);
                    float zIn = 1.0 / (k0 + s * dk);
                    float zOut = 1.0 / (k0 + sExit * dk);
                    float zNear = texelFetch(uHiZ, cell, level).r;
                    if (max(zIn, zOut) <= zNear) {
                        s = sExit + eps;
                        level = min(level + 1, maxLevel);
                        continue;
                    }
                    if (level > 0) {
                        level--;
                        continue;
                    }
                    if (zIn >= zNear) {
                        if (zIn - zNear <= uThickness) {
                            hitPx = p;
                            hitDepth = zIn;
                            return true;
                        }
                        s = sExit + eps;
                        continue;
                    }
                    float sc = clamp((1.0 / zNear - k0) / dk, s, sExit);
                    hitPx = p0 + d * sc;
                    hitDepth = zNear;
                    return true;
                }
                return false;
            }
            """;

    /** Fragment-Shader des Test-/Referenzpasses: je Pixel Hit-Koordinate, Tiefe und Trefferflag. */
    public static final String FRAGMENT_SHADER_GLSL = "#version 330 core\n" + TRACE_GLSL + """
            uniform vec3 uNormal;
            uniform float uFar;
            out vec4 fragColor;
            void main() {
                ivec2 px = ivec2(gl_FragCoord.xy);
                float z = texelFetch(uHiZ, px, 0).r;
                if (z >= uFar) {
                    fragColor = vec4(0.0);
                    return;
                }
                vec2 pc = gl_FragCoord.xy;
                vec3 pos = vec3((pc.x / uSize.x - 0.5) * 2.0 * z * uTanHalf.x,
                        (0.5 - pc.y / uSize.y) * 2.0 * z * uTanHalf.y, -z);
                vec3 r = reflect(normalize(pos), normalize(uNormal));
                vec2 p0;
                vec2 p1;
                float k0;
                float k1;
                vec2 hitPx = vec2(0.0);
                float hitDepth = 0.0;
                int steps;
                if (ssrSetup(pos, r, p0, k0, p1, k1) && ssrTrace(p0, k0, p1, k1, hitPx, hitDepth, steps)) {
                    fragColor = vec4(hitPx, hitDepth, 1.0);
                } else {
                    fragColor = vec4(0.0);
                }
            }
            """;

    private ScreenSpaceReflections() {
    }

    /**
     * Perspektivische Kamera (Blick entlang {@code −z} des Betrachterraums).
     *
     * @param width     Breite in Pixeln
     * @param height    Höhe in Pixeln
     * @param tanHalfY  Tangens des halben vertikalen Sichtfelds
     * @param near      Near-Ebene (positiv)
     */
    public record Camera(int width, int height, double tanHalfY, double near) {

        /**
         * Prüft die Parameter.
         *
         * @throws IllegalArgumentException bei nicht positiven Werten
         */
        public Camera {
            if (width < 1 || height < 1 || !(tanHalfY > 0.0) || !(near > 0.0)) {
                throw new IllegalArgumentException("Ungültige Kamera");
            }
        }

        /**
         * Liefert den Tangens des halben horizontalen Sichtfelds.
         *
         * @return {@code tanHalfY · width / height}
         */
        public double tanHalfX() {
            return tanHalfY * width / (double) height;
        }

        /**
         * Projiziert einen Betrachterraum-Punkt auf den Bildschirm (Zeile 0 oben, Pixelmitte bei {@code +0,5}).
         *
         * @param v Punkt im Betrachterraum ({@code z < 0})
         * @return {@code {x, y, k}} mit {@code k = 1/z_linear}
         */
        public double[] project(Vec3 v) {
            double z = -v.z();
            double px = (0.5 + 0.5 * v.x() / (z * tanHalfX())) * width;
            double py = (0.5 - 0.5 * v.y() / (z * tanHalfY)) * height;
            return new double[]{px, py, 1.0 / z};
        }

        /**
         * Rekonstruiert den Betrachterraum-Punkt eines Pixels bei gegebener linearer Tiefe.
         *
         * @param x     Pixel-X (Mitte {@code +0,5})
         * @param y     Pixel-Y
         * @param depth lineare Tiefe {@code z > 0}
         * @return Punkt im Betrachterraum
         */
        public Vec3 unproject(double x, double y, double depth) {
            return new Vec3((x / width - 0.5) * 2.0 * depth * tanHalfX(), (0.5 - y / height) * 2.0 * depth * tanHalfY,
                    -depth);
        }
    }

    /**
     * Bildschirmraum-Strahl: Start und (am Bildrand geklemmtes) Ende in Pixeln und {@code 1/z}.
     *
     * @param x0 Start-X
     * @param y0 Start-Y
     * @param k0 Start-{@code 1/z}
     * @param x1 End-X
     * @param y1 End-Y
     * @param k1 End-{@code 1/z}
     */
    public record Ray(double x0, double y0, double k0, double x1, double y1, double k1) {
    }

    /**
     * Trefferergebnis.
     *
     * @param hit   {@code true} bei Treffer
     * @param x     Trefferposition X in Pixeln (kontinuierlich)
     * @param y     Trefferposition Y in Pixeln
     * @param depth lineare Tiefe am Treffer
     * @param s     Strahlparameter {@code 0..1} des Treffers
     * @param steps verbrauchte Schleifendurchläufe
     */
    public record Hit(boolean hit, double x, double y, double depth, double s, int steps) {
    }

    /**
     * Erzeugt aus einem Betrachterraum-Strahl den auf den Bildschirm geklemmten Bildschirmraum-Strahl.
     *
     * @param cam         Kamera
     * @param origin      Startpunkt (Betrachterraum, vor der Near-Ebene)
     * @param direction   normierte Richtung
     * @param maxDistance größte Weglänge
     * @return Strahl oder {@code null}, wenn Start hinter der Near-Ebene liegt oder der Strahl sofort endet
     */
    public static Ray setup(Camera cam, Vec3 origin, Vec3 direction, double maxDistance) {
        Objects.requireNonNull(cam, "cam");
        if (origin.z() >= -cam.near()) {
            return null;
        }
        double tEnd = maxDistance;
        if (direction.z() > 0.0) {
            double tn = (-cam.near() - origin.z()) / direction.z();
            if (tn <= 0.0) {
                return null;
            }
            tEnd = Math.min(tEnd, tn);
        }
        double[] a = cam.project(origin);
        double[] b = cam.project(origin.addScaled(direction, tEnd));
        double dx = b[0] - a[0];
        double dy = b[1] - a[1];
        double sMax = 1.0;
        if (dx > 0.0) {
            sMax = Math.min(sMax, (cam.width() - a[0]) / dx);
        } else if (dx < 0.0) {
            sMax = Math.min(sMax, -a[0] / dx);
        }
        if (dy > 0.0) {
            sMax = Math.min(sMax, (cam.height() - a[1]) / dy);
        } else if (dy < 0.0) {
            sMax = Math.min(sMax, -a[1] / dy);
        }
        sMax = Math.max(sMax, 0.0);
        return new Ray(a[0], a[1], a[2], a[0] + dx * sMax, a[1] + dy * sMax, a[2] + (b[2] - a[2]) * sMax);
    }

    /**
     * Marschiert den Strahl durch die Hi-Z-Pyramide der nächsten Tiefe.
     *
     * @param nearest   Pyramide aus linearer Tiefe, gebaut mit {@link HiZPyramid.Convention#REVERSED_Z}
     *                  (Minimum je Zelle)
     * @param ray       Bildschirmraum-Strahl aus {@link #setup}
     * @param thickness Dicke dünner Geometrie (Tiefendifferenz)
     * @param maxSteps  Schrittgrenze
     * @return Treffer oder Fehlschuss
     */
    public static Hit trace(HiZPyramid nearest, Ray ray, double thickness, int maxSteps) {
        Objects.requireNonNull(nearest, "nearest");
        if (ray == null) {
            return new Hit(false, 0.0, 0.0, 0.0, 0.0, 0);
        }
        int width = nearest.width(0);
        int height = nearest.height(0);
        double dx = ray.x1() - ray.x0();
        double dy = ray.y1() - ray.y0();
        double dk = ray.k1() - ray.k0();
        double len = Math.hypot(dx, dy);
        if (len < 1e-6) {
            return new Hit(false, 0.0, 0.0, 0.0, 0.0, 0);
        }
        double invLen = 1.0 / len;
        double eps = CELL_EPS_PX * invLen;
        double s = Math.min(1.0, START_OFFSET_PX * invLen);
        int level = 0;
        int maxLevel = nearest.levels() - 1;
        int steps = 0;
        for (; steps < maxSteps; steps++) {
            if (s >= 1.0) {
                break;
            }
            double px = ray.x0() + dx * s;
            double py = ray.y0() + dy * s;
            int c = 1 << level;
            int wl = nearest.width(level);
            int hl = nearest.height(level);
            int cx = Math.clamp((int) Math.floor(px / c), 0, wl - 1);
            int cy = Math.clamp((int) Math.floor(py / c), 0, hl - 1);
            double hiX = cx == wl - 1 ? width : (cx + 1) * (double) c;
            double hiY = cy == hl - 1 ? height : (cy + 1) * (double) c;
            double tx = dx > 0.0 ? (hiX - ray.x0()) / dx : dx < 0.0 ? (cx * (double) c - ray.x0()) / dx : 1e30;
            double ty = dy > 0.0 ? (hiY - ray.y0()) / dy : dy < 0.0 ? (cy * (double) c - ray.y0()) / dy : 1e30;
            double sExit = Math.max(Math.min(Math.min(tx, ty), 1.0), s);
            double zIn = 1.0 / (ray.k0() + s * dk);
            double zOut = 1.0 / (ray.k0() + sExit * dk);
            double zNear = nearest.get(level, cx, cy);
            if (Math.max(zIn, zOut) <= zNear) {
                s = sExit + eps;
                level = Math.min(level + 1, maxLevel);
                continue;
            }
            if (level > 0) {
                level--;
                continue;
            }
            if (zIn >= zNear) {
                if (zIn - zNear <= thickness) {
                    return new Hit(true, px, py, zIn, s, steps + 1);
                }
                s = sExit + eps;
                continue;
            }
            double sc = Math.clamp((1.0 / zNear - ray.k0()) / dk, s, sExit);
            return new Hit(true, ray.x0() + dx * sc, ray.y0() + dy * sc, zNear, sc, steps + 1);
        }
        return new Hit(false, 0.0, 0.0, 0.0, 0.0, steps);
    }

    /**
     * Vertrauen in einen Treffer: {@code 0} ohne Treffer, sonst weiches Ausblenden zum Bildrand hin
     * ({@code smoothstep} über {@link #EDGE_FADE}) und gegen Ende der Strahllänge (letzte 30 %).
     *
     * @param cam Kamera
     * @param hit Treffer
     * @return Vertrauen {@code 0..1}
     */
    public static double confidence(Camera cam, Hit hit) {
        if (!hit.hit()) {
            return 0.0;
        }
        double u = hit.x() / cam.width();
        double v = hit.y() / cam.height();
        double edge = Math.min(Math.min(u, 1.0 - u), Math.min(v, 1.0 - v));
        double edgeFade = smoothstep(0.0, EDGE_FADE, edge);
        double lengthFade = 1.0 - smoothstep(0.7, 1.0, hit.s());
        return edgeFade * lengthFade;
    }

    private static double smoothstep(double a, double b, double x) {
        double t = Math.clamp((x - a) / (b - a), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * Mischt die SSR-Farbe mit der Probe-Farbe: {@code ssr·c + probe·(1−c)}.
     *
     * @param ssr        SSR-Farbe (RGB)
     * @param confidence Vertrauen {@code 0..1}
     * @param probe      Farbe der lokalen IBL-Probe (RGB, siehe {@link BoxProjectedProbes#reflection})
     * @return gemischte Farbe
     */
    public static double[] blend(double[] ssr, double confidence, double[] probe) {
        double c = Math.clamp(confidence, 0.0, 1.0);
        return new double[]{ssr[0] * c + probe[0] * (1.0 - c), ssr[1] * c + probe[1] * (1.0 - c),
                ssr[2] * c + probe[2] * (1.0 - c)};
    }

    /**
     * Tastet ein RGB-Bild bilinear an einer kontinuierlichen Pixelposition ab (Pixelmitte bei {@code +0,5}).
     *
     * @param rgb    Bild, Zeile 0 zuerst, 3 Floats je Pixel
     * @param width  Breite
     * @param height Höhe
     * @param x      X in Pixeln
     * @param y      Y in Pixeln
     * @return RGB
     */
    public static double[] sampleBilinear(float[] rgb, int width, int height, double x, double y) {
        double fx = Math.clamp(x - 0.5, 0.0, width - 1.0);
        double fy = Math.clamp(y - 0.5, 0.0, height - 1.0);
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        int x1 = Math.min(x0 + 1, width - 1);
        int y1 = Math.min(y0 + 1, height - 1);
        double tx = fx - x0;
        double ty = fy - y0;
        double[] out = new double[3];
        for (int c = 0; c < 3; c++) {
            double top = rgb[(y0 * width + x0) * 3 + c] * (1.0 - tx) + rgb[(y0 * width + x1) * 3 + c] * tx;
            double bottom = rgb[(y1 * width + x0) * 3 + c] * (1.0 - tx) + rgb[(y1 * width + x1) * 3 + c] * tx;
            out[c] = top * (1.0 - ty) + bottom * ty;
        }
        return out;
    }

    /**
     * Temporal-Filter: TAA-Resolve des SSR-Bildes gegen die Historie (Nachbarschafts-Clipping verwirft
     * veraltete Historie, Bewegungsvektoren in Pixeln).
     *
     * @param current  aktuelles SSR-Bild (RGB)
     * @param history  gefilterte Historie oder {@code null} im ersten Bild
     * @param velocity Bewegungsvektoren in Pixeln (2 Floats je Pixel)
     * @param width    Breite
     * @param height   Höhe
     * @return gefiltertes Bild
     */
    public static float[] temporal(float[] current, float[] history, float[] velocity, int width, int height) {
        return TemporalAntiAliasing.resolve(current, history, velocity, width, height,
                new TemporalAntiAliasing.Params(0.80, 0.92, 1.25, 16.0, true));
    }

    /**
     * GPU-Pass: je Pixel Reflexionsstrahl an einer Ebene mit fester Normale, Ausgabe {@code (x, y, tiefe, treffer)}.
     */
    public static final class GlPass implements AutoCloseable {

        private final ShaderProgram program = new ShaderProgram(HiZPyramid.VERTEX_SHADER_GLSL,
                FRAGMENT_SHADER_GLSL);
        private final int vao = GL30.glGenVertexArrays();

        /** Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
            // Initialisierung erfolgt in den Feldern.
        }

        /**
         * Rendert die Treffer in das aktuell gebundene FBO (RGBA32F, Größe der Kamera).
         *
         * @param hizTexture Textur der Nächste-Tiefe-Pyramide ({@link HiZPyramid.GlBuilder#texture()})
         * @param levels     Anzahl der Mips
         * @param cam        Kamera
         * @param normal     Normale der reflektierenden Fläche im Betrachterraum
         * @param thickness  Dicke dünner Geometrie
         * @param maxSteps   Schrittgrenze
         * @param maxDist    größte Strahllänge
         * @param far        Tiefen ab diesem Wert gelten als Himmel (keine Reflexion)
         */
        public void render(int hizTexture, int levels, Camera cam, float[] normal, float thickness, int maxSteps,
                           float maxDist, float far) {
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glViewport(0, 0, cam.width(), cam.height());
            program.bind();
            program.setUniformInt("uHiZ", 0);
            program.setUniformVec2("uSize", cam.width(), cam.height());
            program.setUniformVec2("uTanHalf", (float) cam.tanHalfX(), (float) cam.tanHalfY());
            program.setUniformInt("uLevels", levels);
            program.setUniformFloat("uThickness", thickness);
            program.setUniformInt("uMaxSteps", maxSteps);
            program.setUniformFloat("uMaxDistance", maxDist);
            program.setUniformFloat("uNear", (float) cam.near());
            program.setUniformFloat("uFar", far);
            GL20.glUniform3f(program.getUniformLocation("uNormal"), normal[0], normal[1], normal[2]);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, hizTexture);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            program.unbind();
        }

        @Override
        public void close() {
            program.dispose();
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
