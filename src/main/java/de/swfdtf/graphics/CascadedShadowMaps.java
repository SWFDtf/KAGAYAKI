package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

/**
 * Cascaded Shadow Maps mit stabilisiertem Texel-Snapping ({@code #1626}).
 *
 * <p>Das Kamera-Frustum wird in {@value #CASCADE_COUNT} Kaskaden geteilt; die Grenzen mischen logarithmische und
 * lineare Teilung ({@link #computeSplits}, „Practical Split Scheme“ mit {@code λ}). Jede Kaskade wird von der
 * Hüllkugel ihres Frustum-Abschnitts umschlossen. Deren Radius hängt nur von Sichtfeld, Seitenverhältnis und den
 * Grenzen ab (nicht von der Kameraausrichtung) und wird zusätzlich auf {@code 1/16} Einheit aufgerundet — so bleibt
 * die Texelgröße {@code 2r/Auflösung} unter Drehung konstant. Der Kugelmittelpunkt wird im Licht-Raum auf ganze
 * Texel gerastet; damit liegen alle Texelzentren der Shadow-Map an festen Weltpositionen, und Kameraschwenks
 * verschieben das Raster nur um ganze Texel (kein Kantenflimmern).</p>
 *
 * <p>Der Licht-Raum ist eine feste Orthonormalbasis aus Lichtrichtung und Welt-Hoch-Achse. Die CPU-Referenz
 * rendert die Shadow-Maps über eine {@link CasterScene} (Tiefe des ersten Treffers je Texelzentrum, wie die
 * Rasterisierung an Pixelzentren) und beantwortet Schattenabfragen wie der Shader {@link #FRAGMENT_SHADER_GLSL}.</p>
 */
public final class CascadedShadowMaps {

    /** Anzahl der Kaskaden. */
    public static final int CASCADE_COUNT = 4;

    /** Raster für die Radius-Aufrundung (Einheiten). */
    public static final double RADIUS_QUANTUM = 1.0 / 16.0;

    /** GLSL-330-Fragment-Shader-Auszug: Kaskadenwahl über die View-Tiefe und Tiefenvergleich. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2DArray uShadowMaps;
            uniform mat4 uLightViewProj[4];
            uniform vec4 uSplitFar;
            uniform float uBias;
            in vec3 vWorldPos;
            in float vViewDepth;
            out vec4 fragColor;
            float shadowFactor() {
                int cascade = 3;
                for (int i = 0; i < 4; ++i) {
                    if (vViewDepth < uSplitFar[i]) { cascade = i; break; }
                }
                vec4 ls = uLightViewProj[cascade] * vec4(vWorldPos, 1.0);
                vec3 uvz = ls.xyz * 0.5 + 0.5;
                float occluder = texture(uShadowMaps, vec3(uvz.xy, float(cascade))).r;
                return uvz.z - uBias > occluder ? 0.0 : 1.0;
            }
            void main() {
                fragColor = vec4(vec3(shadowFactor()), 1.0);
            }
            """;

    /** Szene der Schattenwerfer für die CPU-Referenz. */
    @FunctionalInterface
    public interface CasterScene {

        /**
         * Liefert die Strecke bis zum ersten Treffer entlang eines Strahls.
         *
         * @param origin    Startpunkt (Welt)
         * @param direction normierte Richtung (Lichtrichtung)
         * @param maxT      maximale Strecke
         * @return Strecke oder {@code Double.POSITIVE_INFINITY} ohne Treffer
         */
        double firstHit(Vec3 origin, Vec3 direction, double maxT);
    }

    /**
     * Zustand einer Kaskade nach {@link #update}.
     *
     * @param splitNear  View-Tiefe des Abschnittsbeginns
     * @param splitFar   View-Tiefe des Abschnittsendes
     * @param radius     Radius der (aufgerundeten) Hüllkugel
     * @param texelSize  Weltgröße eines Texels
     * @param originU    Licht-Raum-u der linken Kante
     * @param originV    Licht-Raum-v der unteren Kante
     * @param depthNear  Licht-Raum-Tiefe der nahen Ebene
     * @param depthRange Tiefenumfang
     */
    public record Cascade(double splitNear, double splitFar, double radius, double texelSize, double originU,
                          double originV, double depthNear, double depthRange) {
    }

    private final int resolution;
    private final double lambda;
    private final double casterMargin;
    private boolean texelSnapping = true;
    private final Cascade[] cascades = new Cascade[CASCADE_COUNT];
    private final float[][] maps;
    private double blendOverlap;
    private Vec3 lightDir = new Vec3(0, -1, 0);
    private Vec3 lightRight = Vec3.UNIT_X;
    private Vec3 lightUp = Vec3.UNIT_Z;

    /**
     * Erzeugt das CSM-System.
     *
     * @param resolution   Shadow-Map-Auflösung je Kaskade (gerade, &gt; 0)
     * @param lambda       Mischfaktor log/linear {@code 0..1} ({@code 1} = rein logarithmisch)
     * @param casterMargin Verlängerung der Tiefe Richtung Licht für Werfer außerhalb der Hüllkugel
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public CascadedShadowMaps(int resolution, double lambda, double casterMargin) {
        if (resolution <= 0 || (resolution & 1) != 0 || lambda < 0.0 || lambda > 1.0 || casterMargin < 0.0) {
            throw new IllegalArgumentException("Ungültige CSM-Parameter");
        }
        this.resolution = resolution;
        this.lambda = lambda;
        this.casterMargin = casterMargin;
        this.maps = new float[CASCADE_COUNT][resolution * resolution];
    }

    /**
     * Schaltet die Stabilisierung per Texel-Snapping um (Standard: an; aus nur für Vergleichsmessungen).
     *
     * @param enabled {@code true} für Snapping
     * @return dieses System
     */
    public CascadedShadowMaps texelSnapping(boolean enabled) {
        this.texelSnapping = enabled;
        return this;
    }

    /**
     * Erweitert jede Kaskade ab der zweiten um einen Anteil ihres Beginns nach vorn, damit sie das Überblendband
     * vor der Grenze abdeckt ({@code #1666}); Standard {@code 0}.
     *
     * @param fraction Anteil {@code 0..<1}
     * @return dieses System
     */
    public CascadedShadowMaps blendOverlap(double fraction) {
        if (!(fraction >= 0.0 && fraction < 1.0)) {
            throw new IllegalArgumentException("Anteil in [0, 1) erwartet: " + fraction);
        }
        this.blendOverlap = fraction;
        return this;
    }

    /**
     * Weich gefilterte Sichtbarkeit (bilineare Tiefenvergleiche) eines Punkts in einer Kaskade.
     *
     * @param cascade  Kaskade
     * @param worldPos Weltposition
     * @param bias     Tiefen-Bias
     * @return {@code 0} verschattet bis {@code 1} beleuchtet, {@code -1} außerhalb der Map
     */
    double visibility(int cascade, Vec3 worldPos, double bias) {
        Cascade c = cascades[cascade];
        double x = (worldPos.dot(lightRight) - c.originU()) / c.texelSize() - 0.5;
        double y = (worldPos.dot(lightUp) - c.originV()) / c.texelSize() - 0.5;
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        if (x0 < 0 || y0 < 0 || x0 + 1 >= resolution || y0 + 1 >= resolution) {
            return -1.0;
        }
        double receiver = (worldPos.dot(lightDir) - c.depthNear() - bias) / c.depthRange();
        double fx = x - x0;
        double fy = y - y0;
        double sum = 0.0;
        for (int i = 0; i < 4; i++) {
            int dx = i & 1;
            int dy = i >> 1;
            double w = (dx == 0 ? 1 - fx : fx) * (dy == 0 ? 1 - fy : fy);
            sum += receiver > maps[cascade][(y0 + dy) * resolution + x0 + dx] ? 0.0 : w;
        }
        return sum;
    }

    /**
     * Tiefenkarte einer Kaskade ({@code y · Auflösung + x}).
     *
     * @param cascade Kaskade
     * @return Kopie der normierten Tiefen
     */
    public float[] depthMap(int cascade) {
        return maps[cascade].clone();
    }

    /**
     * Spaltenweise Matrix von Weltkoordinaten nach {@code (u, v, Tiefe)} in {@code 0..1} einer Kaskade.
     *
     * @param cascade Kaskade
     * @return 16 Floats
     */
    public float[] lightMatrix(int cascade) {
        Cascade c = cascades[cascade];
        double uv = c.texelSize() * resolution;
        Vec3[] axes = {lightRight.scale(1.0 / uv), lightUp.scale(1.0 / uv), lightDir.scale(1.0 / c.depthRange())};
        float[] m = new float[16];
        for (int row = 0; row < 3; row++) {
            m[row] = (float) axes[row].x();
            m[4 + row] = (float) axes[row].y();
            m[8 + row] = (float) axes[row].z();
        }
        m[12] = (float) (-c.originU() / uv);
        m[13] = (float) (-c.originV() / uv);
        m[14] = (float) (-c.depthNear() / c.depthRange());
        m[15] = 1f;
        return m;
    }

    /**
     * Berechnet die Kaskadengrenzen nach dem Practical Split Scheme.
     *
     * @param near   Near-Plane
     * @param far    Far-Plane
     * @param count  Kaskadenanzahl
     * @param lambda Mischfaktor ({@code 1} = logarithmisch, {@code 0} = linear)
     * @return {@code count + 1} Grenzen, beginnend mit {@code near}, endend mit {@code far}
     */
    public static double[] computeSplits(double near, double far, int count, double lambda) {
        double[] s = new double[count + 1];
        s[0] = near;
        s[count] = far;
        for (int i = 1; i < count; i++) {
            double p = (double) i / count;
            double log = near * StrictMath.pow(far / near, p);
            double lin = near + (far - near) * p;
            s[i] = lambda * log + (1.0 - lambda) * lin;
        }
        return s;
    }

    /**
     * Berechnet alle Kaskaden für eine Kameraposition und rendert die Shadow-Maps der CPU-Referenz.
     *
     * @param cameraPos   Kameraposition (Welt)
     * @param forward     Blickrichtung (normiert)
     * @param fovYDegrees vertikales Sichtfeld
     * @param aspect      Seitenverhältnis
     * @param near        Near-Plane
     * @param far         Far-Plane
     * @param lightDirection Richtung, in die das Licht scheint (normiert)
     * @param scene       Schattenwerfer ({@code null} = Maps nicht rendern)
     */
    public void update(Vec3 cameraPos, Vec3 forward, double fovYDegrees, double aspect, double near, double far,
                       Vec3 lightDirection, CasterScene scene) {
        setLight(lightDirection);
        double[] splits = computeSplits(near, far, CASCADE_COUNT, lambda);
        double tanHalf = StrictMath.tan(Math.toRadians(fovYDegrees) * 0.5);
        double k2 = tanHalf * tanHalf * (1.0 + aspect * aspect);
        for (int i = 0; i < CASCADE_COUNT; i++) {
            double n = i == 0 ? splits[i] : splits[i] * (1.0 - blendOverlap);
            double f = splits[i + 1];
            double c = Math.min(f, 0.5 * (f + n) * (1.0 + k2));
            double r = Math.sqrt((f - c) * (f - c) + f * f * k2);
            r = Math.ceil(r / RADIUS_QUANTUM) * RADIUS_QUANTUM;
            double texel = 2.0 * r / resolution;
            Vec3 center = cameraPos.addScaled(forward, c);
            double cu = center.dot(lightRight);
            double cv = center.dot(lightUp);
            double cd = center.dot(lightDir);
            double originU;
            double originV;
            if (texelSnapping) {
                originU = (Math.floor(cu / texel) - resolution / 2) * texel;
                originV = (Math.floor(cv / texel) - resolution / 2) * texel;
            } else {
                originU = cu - r;
                originV = cv - r;
            }
            double depthNear = cd - r - casterMargin;
            cascades[i] = new Cascade(splits[i], f, r, texel, originU, originV, depthNear, 2.0 * r + casterMargin);
            if (scene != null) {
                renderCascade(i, scene);
            }
        }
    }

    private void setLight(Vec3 dir) {
        lightDir = dir.normalize();
        Vec3 up = Math.abs(lightDir.y()) > 0.99 ? Vec3.UNIT_Z : Vec3.UNIT_Y;
        lightRight = up.cross(lightDir).normalize();
        lightUp = lightDir.cross(lightRight).normalize();
    }

    private void renderCascade(int i, CasterScene scene) {
        Cascade c = cascades[i];
        float[] map = maps[i];
        for (int y = 0; y < resolution; y++) {
            double v = c.originV() + (y + 0.5) * c.texelSize();
            for (int x = 0; x < resolution; x++) {
                double u = c.originU() + (x + 0.5) * c.texelSize();
                Vec3 origin = lightRight.scale(u).add(lightUp.scale(v)).addScaled(lightDir, c.depthNear());
                double t = scene.firstHit(origin, lightDir, c.depthRange());
                map[y * resolution + x] = (float) Math.min(1.0, t / c.depthRange());
            }
        }
    }

    /**
     * Wählt die Kaskade für eine View-Tiefe.
     *
     * @param viewDepth positive View-Tiefe
     * @return Kaskadenindex oder {@code -1} jenseits der letzten Grenze
     */
    public int selectCascade(double viewDepth) {
        for (int i = 0; i < CASCADE_COUNT; i++) {
            if (viewDepth < cascades[i].splitFar()) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Liefert eine Kaskade.
     *
     * @param i Index
     * @return Zustand nach dem letzten {@link #update}
     */
    public Cascade cascade(int i) {
        return cascades[i];
    }

    /**
     * Liefert die Auflösung je Kaskade.
     *
     * @return Texel je Kante
     */
    public int resolution() {
        return resolution;
    }

    /**
     * Liefert den Texelindex eines Weltpunkts in einer Kaskade.
     *
     * @param cascade  Kaskade
     * @param worldPos Weltposition
     * @return {@code y · Auflösung + x} oder {@code -1} außerhalb der Map
     */
    public int texelOf(int cascade, Vec3 worldPos) {
        Cascade c = cascades[cascade];
        int x = (int) Math.floor((worldPos.dot(lightRight) - c.originU()) / c.texelSize());
        int y = (int) Math.floor((worldPos.dot(lightUp) - c.originV()) / c.texelSize());
        if (x < 0 || y < 0 || x >= resolution || y >= resolution) {
            return -1;
        }
        return y * resolution + x;
    }

    /**
     * Beantwortet eine Schattenabfrage wie der Shader (Kaskadenwahl, Texel-Lookup, Tiefenvergleich).
     *
     * @param worldPos  Empfängerposition
     * @param viewDepth View-Tiefe des Empfängers
     * @param bias      Tiefen-Bias (Welteinheiten)
     * @return {@code 1} = verschattet, {@code 0} = beleuchtet, {@code -1} = außerhalb aller Kaskaden
     */
    public int shadowed(Vec3 worldPos, double viewDepth, double bias) {
        int i = selectCascade(viewDepth);
        if (i < 0) {
            return -1;
        }
        int texel = texelOf(i, worldPos);
        if (texel < 0) {
            return -1;
        }
        Cascade c = cascades[i];
        double receiver = (worldPos.dot(lightDir) - c.depthNear() - bias) / c.depthRange();
        return receiver > maps[i][texel] ? 1 : 0;
    }
}
