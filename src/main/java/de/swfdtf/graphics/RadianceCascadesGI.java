package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * 2D-Global-Illumination über Radiance Cascades ({@code #1424}).
 *
 * <p>Kaskade {@code i} besitzt Sonden im Abstand {@code 2^i} Pixel mit je {@code 4·4^i} Richtungen und tastet
 * das Distanzintervall {@code [(4^i−1)/3, (4^(i+1)−1)/3)} ab: lineare Auflösung halbiert sich, Winkelauflösung
 * vervierfacht sich, Intervalllänge vervierfacht sich (Penumbra-Bedingung). Die Zahl der Strahlen ist damit je
 * Kaskade konstant ({@link #raysPerCascade(int)}). Kaskaden werden von oben nach unten zusammengeführt; jeder
 * Strahl der unteren Kaskade wird mit „Bilinear-Fix“ gegen die vier umliegenden Sonden der oberen Kaskade
 * verfolgt: das Segment läuft vom Intervallbeginn der unteren Sonde bis zum Intervallbeginn der jeweiligen oberen
 * Sonde. Dadurch bilden die Segmente aller Kaskaden zusammenhängende Polygonzüge, die exakt per DDA-Zellen-
 * traversierung gegen die Occluder getestet werden — kein Licht durchdringt eine Wand (keine Light-Leaks).
 * Mehrfachstreuung (Farbbluten) entsteht über {@code bounces}: deckende Zellen strahlen
 * {@code Emission + Albedo · einfallende Fluenz} der Vorrunde ab.</p>
 *
 * <p>Diese Klasse ist die headless CPU-Referenz; {@link #CASCADE_MERGE_COMPUTE_GLSL} ist der äquivalente
 * GPU-Compute-Pass je Kaskade (Sonden-Atlas als {@code rgba16f}-Bild).</p>
 */
public final class RadianceCascadesGI {

    /** Richtungen der Kaskade 0. */
    public static final int BASE_RAYS = 4;

    /** Verzweigungsfaktor der Richtungen je Kaskade. */
    public static final int BRANCHING = 4;

    /** GLSL-4.30-Compute-Shader für das Verfolgen und Zusammenführen einer Kaskade (Bilinear-Fix). */
    public static final String CASCADE_MERGE_COMPUTE_GLSL = """
            #version 430 core
            layout(local_size_x = 8, local_size_y = 8) in;
            layout(rgba16f, binding = 0) uniform readonly image2D uUpper;
            layout(rgba16f, binding = 1) uniform writeonly image2D uCurrent;
            layout(binding = 2) uniform sampler2D uScene;
            uniform ivec2 uSceneSize;
            uniform int uCascade;
            uniform int uCascadeCount;
            uniform ivec2 uProbeCount;
            uniform ivec2 uUpperProbeCount;

            const float TAU = 6.283185307179586;

            vec4 traceSegment(vec2 a, vec2 b) {
                vec2 d = b - a;
                float len = length(d);
                int steps = int(ceil(len * 1.5)) + 1;
                for (int s = 0; s <= steps; s++) {
                    vec2 p = a + d * (float(s) / float(max(steps, 1)));
                    ivec2 c = ivec2(floor(p));
                    if (c.x < 0 || c.y < 0 || c.x >= uSceneSize.x || c.y >= uSceneSize.y) {
                        return vec4(0.0, 0.0, 0.0, 1.0);
                    }
                    vec4 cell = texelFetch(uScene, c, 0);
                    if (cell.a > 0.5) {
                        return vec4(cell.rgb, 0.0);
                    }
                }
                return vec4(0.0, 0.0, 0.0, 1.0);
            }

            void main() {
                ivec2 texel = ivec2(gl_GlobalInvocationID.xy);
                int rays = 4 << (2 * uCascade);
                int side = 2 << uCascade;
                ivec2 probe = texel / side;
                ivec2 local = texel % side;
                int ray = local.y * side + local.x;
                if (probe.x >= uProbeCount.x || probe.y >= uProbeCount.y || ray >= rays) {
                    return;
                }
                float spacing = float(1 << uCascade);
                vec2 p = (vec2(probe) + 0.5) * spacing;
                float tStart = float((1 << (2 * uCascade)) - 1) / 3.0;
                float tEnd = float((1 << (2 * uCascade + 2)) - 1) / 3.0;
                vec3 sum = vec3(0.0);
                if (uCascade == uCascadeCount - 1) {
                    float ang = (float(ray) + 0.5) * TAU / float(rays);
                    vec2 dir = vec2(cos(ang), sin(ang));
                    sum = traceSegment(p + dir * tStart, p + dir * tEnd).rgb;
                } else {
                    vec2 g = p / (2.0 * spacing) - 0.5;
                    ivec2 q0 = ivec2(floor(g));
                    vec2 f = g - vec2(q0);
                    for (int k = 0; k < 4; k++) {
                        int sub = ray * 4 + k;
                        float ang = (float(sub) + 0.5) * TAU / float(rays * 4);
                        vec2 dir = vec2(cos(ang), sin(ang));
                        vec3 acc = vec3(0.0);
                        for (int n = 0; n < 4; n++) {
                            ivec2 o = ivec2(n & 1, n >> 1);
                            float w = (o.x == 1 ? f.x : 1.0 - f.x) * (o.y == 1 ? f.y : 1.0 - f.y);
                            ivec2 q = clamp(q0 + o, ivec2(0), uUpperProbeCount - 1);
                            vec2 qp = (vec2(q) + 0.5) * 2.0 * spacing;
                            vec4 seg = traceSegment(p + dir * tStart, qp + dir * tEnd);
                            int upperSide = side * 2;
                            ivec2 upperTexel = q * upperSide + ivec2(sub % upperSide, sub / upperSide);
                            vec3 upper = imageLoad(uUpper, upperTexel).rgb;
                            acc += w * (seg.rgb + seg.a * upper);
                        }
                        sum += acc;
                    }
                    sum *= 0.25;
                }
                imageStore(uCurrent, texel, vec4(sum, 1.0));
            }
            """;

    /** Szene als Zellraster: deckende Zellen mit Emission und Albedo. */
    public static final class Scene {
        private final int width;
        private final int height;
        private final byte[] opaque;
        private final float[] emission;
        private final float[] albedo;

        /**
         * Erzeugt eine leere Szene.
         *
         * @param width  Breite in Zellen/Pixeln
         * @param height Höhe in Zellen/Pixeln
         * @throws IllegalArgumentException bei nicht positiven Abmessungen
         */
        public Scene(int width, int height) {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Ungültige Szenengröße " + width + "x" + height);
            }
            this.width = width;
            this.height = height;
            this.opaque = new byte[width * height];
            this.emission = new float[width * height * 3];
            this.albedo = new float[width * height * 3];
        }

        /**
         * Liefert die Breite.
         *
         * @return Zellen
         */
        public int width() {
            return width;
        }

        /**
         * Liefert die Höhe.
         *
         * @return Zellen
         */
        public int height() {
            return height;
        }

        /**
         * Füllt ein Rechteck mit einem leuchtenden, deckenden Emitter.
         *
         * @param x0 linke Zelle (inklusive)
         * @param y0 obere Zelle (inklusive)
         * @param x1 rechte Zelle (exklusive)
         * @param y1 untere Zelle (exklusive)
         * @param r  Emission Rot
         * @param g  Emission Grün
         * @param b  Emission Blau
         * @return diese Szene
         */
        public Scene emitter(int x0, int y0, int x1, int y1, float r, float g, float b) {
            return fill(x0, y0, x1, y1, r, g, b, 0.0f, 0.0f, 0.0f);
        }

        /**
         * Füllt ein Rechteck mit einem deckenden, diffus reflektierenden Occluder.
         *
         * @param x0 linke Zelle (inklusive)
         * @param y0 obere Zelle (inklusive)
         * @param x1 rechte Zelle (exklusive)
         * @param y1 untere Zelle (exklusive)
         * @param r  Albedo Rot {@code 0..1}
         * @param g  Albedo Grün {@code 0..1}
         * @param b  Albedo Blau {@code 0..1}
         * @return diese Szene
         */
        public Scene wall(int x0, int y0, int x1, int y1, float r, float g, float b) {
            return fill(x0, y0, x1, y1, 0.0f, 0.0f, 0.0f, r, g, b);
        }

        private Scene fill(int x0, int y0, int x1, int y1, float er, float eg, float eb,
                           float ar, float ag, float ab) {
            for (int y = Math.max(0, y0); y < Math.min(height, y1); y++) {
                for (int x = Math.max(0, x0); x < Math.min(width, x1); x++) {
                    int c = y * width + x;
                    opaque[c] = 1;
                    emission[c * 3] = er;
                    emission[c * 3 + 1] = eg;
                    emission[c * 3 + 2] = eb;
                    albedo[c * 3] = ar;
                    albedo[c * 3 + 1] = ag;
                    albedo[c * 3 + 2] = ab;
                }
            }
            return this;
        }

        /**
         * Prüft, ob eine Zelle deckend ist.
         *
         * @param x Zelle X
         * @param y Zelle Y
         * @return {@code true} für Occluder/Emitter
         */
        public boolean isOpaque(int x, int y) {
            return opaque[y * width + x] != 0;
        }

        // Paketinterne Rohdaten für den GL-Pfad (RadianceCascadesGlPass); nicht verändern.
        byte[] opaqueCells() {
            return opaque;
        }

        float[] emissionValues() {
            return emission;
        }

        float[] albedoValues() {
            return albedo;
        }
    }

    private final int width;
    private final int height;
    private final int cascadeCount;
    private final float[][] radiance;
    private final float[][] dirX;
    private final float[][] dirY;
    private final float[] fluence;
    private final float[] radiating;

    /**
     * Erzeugt einen GI-Löser für ein festes Raster.
     *
     * @param width        Breite in Pixeln
     * @param height       Höhe in Pixeln
     * @param cascadeCount Anzahl der Kaskaden ({@code 1..8})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public RadianceCascadesGI(int width, int height, int cascadeCount) {
        if (width <= 0 || height <= 0 || cascadeCount < 1 || cascadeCount > 8) {
            throw new IllegalArgumentException("Ungültige Parameter " + width + "x" + height + ", " + cascadeCount);
        }
        this.width = width;
        this.height = height;
        this.cascadeCount = cascadeCount;
        this.radiance = new float[cascadeCount][];
        this.dirX = new float[cascadeCount + 1][];
        this.dirY = new float[cascadeCount + 1][];
        for (int i = 0; i <= cascadeCount; i++) {
            int rays = rayCount(i);
            dirX[i] = new float[rays];
            dirY[i] = new float[rays];
            for (int j = 0; j < rays; j++) {
                double angle = (j + 0.5) * 2.0 * Math.PI / rays;
                dirX[i][j] = (float) Math.cos(angle);
                dirY[i][j] = (float) Math.sin(angle);
            }
            if (i < cascadeCount) {
                radiance[i] = new float[probesX(i) * probesY(i) * rays * 3];
            }
        }
        this.fluence = new float[width * height * 3];
        this.radiating = new float[width * height * 3];
    }

    /**
     * Liefert die Kaskadenzahl.
     *
     * @return Anzahl
     */
    public int cascadeCount() {
        return cascadeCount;
    }

    /**
     * Liefert den Sondenabstand einer Kaskade.
     *
     * @param cascade Kaskade
     * @return Abstand in Pixeln ({@code 2^i})
     */
    public static int probeSpacing(int cascade) {
        return 1 << cascade;
    }

    /**
     * Liefert die Richtungsanzahl einer Kaskade.
     *
     * @param cascade Kaskade
     * @return {@code 4 · 4^i}
     */
    public static int rayCount(int cascade) {
        return BASE_RAYS << (2 * cascade);
    }

    /**
     * Liefert den Beginn des Distanzintervalls einer Kaskade.
     *
     * @param cascade Kaskade
     * @return Distanz in Pixeln ({@code (4^i − 1) / 3})
     */
    public static float intervalStart(int cascade) {
        return ((1L << (2 * cascade)) - 1) / 3.0f;
    }

    /**
     * Liefert die Sondenanzahl in X.
     *
     * @param cascade Kaskade
     * @return Anzahl
     */
    public int probesX(int cascade) {
        int s = probeSpacing(cascade);
        return (width + s - 1) / s;
    }

    /**
     * Liefert die Sondenanzahl in Y.
     *
     * @param cascade Kaskade
     * @return Anzahl
     */
    public int probesY(int cascade) {
        int s = probeSpacing(cascade);
        return (height + s - 1) / s;
    }

    /**
     * Liefert die Strahlenzahl (Sonden × Richtungen) einer Kaskade dieses Lösers.
     *
     * @param cascade Kaskade
     * @return Strahlen
     */
    public long raysPerCascade(int cascade) {
        return raysPerCascade(width, height, cascade);
    }

    /**
     * Liefert die Strahlenzahl (Sonden × Richtungen) einer Kaskade für eine beliebige Auflösung, ohne Puffer
     * anzulegen (z. B. zur Budgetplanung für 1920×1080).
     *
     * @param width   Breite in Pixeln
     * @param height  Höhe in Pixeln
     * @param cascade Kaskade
     * @return Strahlen
     */
    public static long raysPerCascade(int width, int height, int cascade) {
        int s = probeSpacing(cascade);
        return (long) ((width + s - 1) / s) * ((height + s - 1) / s) * rayCount(cascade);
    }

    /**
     * Berechnet die Fluenz (über alle Richtungen gemittelte Strahldichte) je Pixel.
     *
     * @param scene   Szene gleicher Größe
     * @param bounces zusätzliche Streurunden ({@code 0} = nur direktes Licht)
     * @return RGB-Fluenz je Pixel ({@code width * height * 3}); der Puffer wird beim nächsten Aufruf überschrieben
     * @throws IllegalArgumentException bei abweichender Szenengröße oder negativen Runden
     */
    public float[] compute(Scene scene, int bounces) {
        if (scene.width != width || scene.height != height) {
            throw new IllegalArgumentException("Szenengröße passt nicht zum Löser");
        }
        if (bounces < 0) {
            throw new IllegalArgumentException("bounces < 0");
        }
        System.arraycopy(scene.emission, 0, radiating, 0, radiating.length);
        for (int round = 0; ; round++) {
            solve(scene.opaque);
            if (round == bounces) {
                return fluence;
            }
            updateRadiating(scene);
        }
    }

    private void updateRadiating(Scene scene) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int c = y * width + x;
                if (scene.opaque[c] == 0) {
                    continue;
                }
                float r = 0.0f;
                float g = 0.0f;
                float b = 0.0f;
                int n = 0;
                for (int k = 0; k < 4; k++) {
                    int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0);
                    int ny = y + (k == 2 ? 1 : k == 3 ? -1 : 0);
                    if (nx < 0 || ny < 0 || nx >= width || ny >= height || scene.opaque[ny * width + nx] != 0) {
                        continue;
                    }
                    int o = (ny * width + nx) * 3;
                    r += fluence[o];
                    g += fluence[o + 1];
                    b += fluence[o + 2];
                    n++;
                }
                float inv = n == 0 ? 0.0f : 1.0f / n;
                radiating[c * 3] = scene.emission[c * 3] + scene.albedo[c * 3] * r * inv;
                radiating[c * 3 + 1] = scene.emission[c * 3 + 1] + scene.albedo[c * 3 + 1] * g * inv;
                radiating[c * 3 + 2] = scene.emission[c * 3 + 2] + scene.albedo[c * 3 + 2] * b * inv;
            }
        }
    }

    private void solve(byte[] opaque) {
        for (int i = cascadeCount - 1; i >= 0; i--) {
            float[] current = radiance[i];
            float[] upper = i + 1 < cascadeCount ? radiance[i + 1] : null;
            int px = probesX(i);
            int py = probesY(i);
            int rays = rayCount(i);
            float spacing = probeSpacing(i);
            float t0 = intervalStart(i);
            float t1 = intervalStart(i + 1);
            int upx = i + 1 < cascadeCount ? probesX(i + 1) : 0;
            int upy = i + 1 < cascadeCount ? probesY(i + 1) : 0;
            float[] subX = dirX[i + 1];
            float[] subY = dirY[i + 1];
            int upperRays = rayCount(i + 1);
            for (int y = 0; y < py; y++) {
                for (int x = 0; x < px; x++) {
                    float cx = (x + 0.5f) * spacing;
                    float cy = (y + 0.5f) * spacing;
                    int base = (y * px + x) * rays * 3;
                    if (upper == null) {
                        for (int j = 0; j < rays; j++) {
                            float dx = dirX[i][j];
                            float dy = dirY[i][j];
                            int hit = trace(opaque, cx + dx * t0, cy + dy * t0, cx + dx * t1, cy + dy * t1);
                            int o = base + j * 3;
                            if (hit >= 0) {
                                current[o] = radiating[hit * 3];
                                current[o + 1] = radiating[hit * 3 + 1];
                                current[o + 2] = radiating[hit * 3 + 2];
                            } else {
                                current[o] = 0.0f;
                                current[o + 1] = 0.0f;
                                current[o + 2] = 0.0f;
                            }
                        }
                        continue;
                    }
                    float gx = cx / (2.0f * spacing) - 0.5f;
                    float gy = cy / (2.0f * spacing) - 0.5f;
                    int qx0 = (int) Math.floor(gx);
                    int qy0 = (int) Math.floor(gy);
                    float fx = gx - qx0;
                    float fy = gy - qy0;
                    for (int j = 0; j < rays; j++) {
                        float r = 0.0f;
                        float g = 0.0f;
                        float b = 0.0f;
                        for (int k = 0; k < BRANCHING; k++) {
                            int sub = j * BRANCHING + k;
                            float dx = subX[sub];
                            float dy = subY[sub];
                            float ax = cx + dx * t0;
                            float ay = cy + dy * t0;
                            for (int n = 0; n < 4; n++) {
                                int ox = n & 1;
                                int oy = n >> 1;
                                float w = (ox == 1 ? fx : 1.0f - fx) * (oy == 1 ? fy : 1.0f - fy);
                                if (w <= 0.0f) {
                                    continue;
                                }
                                int qx = Math.min(Math.max(qx0 + ox, 0), upx - 1);
                                int qy = Math.min(Math.max(qy0 + oy, 0), upy - 1);
                                float qcx = (qx + 0.5f) * 2.0f * spacing;
                                float qcy = (qy + 0.5f) * 2.0f * spacing;
                                int hit = trace(opaque, ax, ay, qcx + dx * t1, qcy + dy * t1);
                                if (hit >= 0) {
                                    r += w * radiating[hit * 3];
                                    g += w * radiating[hit * 3 + 1];
                                    b += w * radiating[hit * 3 + 2];
                                } else {
                                    int u = ((qy * upx + qx) * upperRays + sub) * 3;
                                    r += w * upper[u];
                                    g += w * upper[u + 1];
                                    b += w * upper[u + 2];
                                }
                            }
                        }
                        int o = base + j * 3;
                        current[o] = r / BRANCHING;
                        current[o + 1] = g / BRANCHING;
                        current[o + 2] = b / BRANCHING;
                    }
                }
            }
        }
        float[] c0 = radiance[0];
        int rays0 = rayCount(0);
        Arrays.fill(fluence, 0.0f);
        for (int p = 0; p < width * height; p++) {
            for (int j = 0; j < rays0; j++) {
                int o = (p * rays0 + j) * 3;
                fluence[p * 3] += c0[o];
                fluence[p * 3 + 1] += c0[o + 1];
                fluence[p * 3 + 2] += c0[o + 2];
            }
            fluence[p * 3] /= rays0;
            fluence[p * 3 + 1] /= rays0;
            fluence[p * 3 + 2] /= rays0;
        }
    }

    // Exakte Zellentraversierung (Amanatides-Woo) des Segments a -> b; liefert die erste deckende Zelle oder -1.
    private int trace(byte[] opaque, float ax, float ay, float bx, float by) {
        float dx = bx - ax;
        float dy = by - ay;
        float tMin = 0.0f;
        float tMax = 1.0f;
        if (dx != 0.0f) {
            float ta = (0.0f - ax) / dx;
            float tb = (width - ax) / dx;
            tMin = Math.max(tMin, Math.min(ta, tb));
            tMax = Math.min(tMax, Math.max(ta, tb));
        } else if (ax < 0.0f || ax >= width) {
            return -1;
        }
        if (dy != 0.0f) {
            float ta = (0.0f - ay) / dy;
            float tb = (height - ay) / dy;
            tMin = Math.max(tMin, Math.min(ta, tb));
            tMax = Math.min(tMax, Math.max(ta, tb));
        } else if (ay < 0.0f || ay >= height) {
            return -1;
        }
        if (tMin > tMax) {
            return -1;
        }
        float sx = ax + dx * tMin;
        float sy = ay + dy * tMin;
        int cx = Math.min(Math.max((int) Math.floor(sx), 0), width - 1);
        int cy = Math.min(Math.max((int) Math.floor(sy), 0), height - 1);
        int stepX = dx > 0 ? 1 : -1;
        int stepY = dy > 0 ? 1 : -1;
        float nextX = dx == 0.0f ? Float.POSITIVE_INFINITY : ((cx + (dx > 0 ? 1 : 0)) - ax) / dx;
        float nextY = dy == 0.0f ? Float.POSITIVE_INFINITY : ((cy + (dy > 0 ? 1 : 0)) - ay) / dy;
        float deltaX = dx == 0.0f ? Float.POSITIVE_INFINITY : Math.abs(1.0f / dx);
        float deltaY = dy == 0.0f ? Float.POSITIVE_INFINITY : Math.abs(1.0f / dy);
        while (true) {
            int c = cy * width + cx;
            if (opaque[c] != 0) {
                return c;
            }
            if (nextX < nextY) {
                if (nextX > tMax) {
                    return -1;
                }
                cx += stepX;
                if (cx < 0 || cx >= width) {
                    return -1;
                }
                nextX += deltaX;
            } else {
                if (nextY > tMax) {
                    return -1;
                }
                cy += stepY;
                if (cy < 0 || cy >= height) {
                    return -1;
                }
                nextY += deltaY;
            }
        }
    }
}
