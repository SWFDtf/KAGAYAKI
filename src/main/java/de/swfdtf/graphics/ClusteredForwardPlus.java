package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Clustered-Forward+-Lichtgitter ({@code #1624}).
 *
 * <p>Das Kamera-Frustum wird in {@value #CLUSTERS_X}×{@value #CLUSTERS_Y}×{@value #CLUSTERS_Z} View-Space-Cluster
 * (Froxel) unterteilt: gleichmäßige Kacheln in x/y (NDC) und exponentielle Tiefenscheiben
 * {@code d_k = near · (far/near)^(k/24)}. Jeder Cluster bekommt eine konservative View-Space-AABB. {@link #build()}
 * weist bis zu {@value #MAX_LIGHTS} Punkt- und Spotlichter (Spot über die Hüllkugel) per Kugel-AABB-Test zu und
 * erzeugt eine kompakte Light-Index-List: je Cluster {@code (offset, count)} in eine globale, nach Lichtindex
 * aufsteigende Indexliste — exakt das Layout der SSBOs, die der Fragment-Shader {@link #FRAGMENT_SHADER_GLSL} liest.
 * Die Zuweisung läuft zweiphasig (zählen, Präfixsumme, füllen) und ist im eingeschwungenen Zustand
 * allokationsfrei.</p>
 *
 * <p>Da Lichter außerhalb ihres Radius exakt {@code 0} beitragen und die Zuweisung konservativ ist, liefert
 * {@link #shadeClustered} bitgenau dieselbe Ausleuchtung wie die Brute-Force-Referenz {@link #shadeReference}.</p>
 *
 * <p>Konventionen: View-Space mit Blick entlang {@code -z}; Positionen und Richtungen im View-Space.</p>
 */
public final class ClusteredForwardPlus {

    /** Cluster in x. */
    public static final int CLUSTERS_X = 16;
    /** Cluster in y. */
    public static final int CLUSTERS_Y = 9;
    /** Tiefenscheiben. */
    public static final int CLUSTERS_Z = 24;
    /** Gesamtzahl der Cluster. */
    public static final int CLUSTER_COUNT = CLUSTERS_X * CLUSTERS_Y * CLUSTERS_Z;
    /** Maximale Lichtanzahl je Frame. */
    public static final int MAX_LIGHTS = 1024;

    /** GLSL-4.30-Fragment-Shader: Cluster-Lookup und Akkumulation über die Light-Index-List. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 430 core
            struct Light { vec4 positionRadius; vec4 colorType; vec4 directionCosOuter; vec4 cosInnerPad; };
            layout(std430, binding = 0) readonly buffer Lights { Light lights[]; };
            layout(std430, binding = 1) readonly buffer ClusterGrid { uvec2 offsetCount[]; };
            layout(std430, binding = 2) readonly buffer LightIndices { uint lightIndex[]; };
            uniform vec2 uViewport;
            uniform float uNear;
            uniform float uLogFarOverNear;
            in vec3 vViewPos;
            in vec3 vViewNormal;
            in vec3 vAlbedo;
            out vec4 fragColor;
            const uvec3 GRID = uvec3(16u, 9u, 24u);
            void main() {
                float depth = -vViewPos.z;
                uint slice = uint(clamp(floor(log(depth / uNear) / uLogFarOverNear * float(GRID.z)),
                        0.0, float(GRID.z - 1u)));
                uvec2 tile = uvec2(clamp(gl_FragCoord.xy / uViewport * vec2(GRID.xy), vec2(0.0),
                        vec2(GRID.xy) - 1.0));
                uint cluster = tile.x + GRID.x * (tile.y + GRID.y * slice);
                uvec2 oc = offsetCount[cluster];
                vec3 n = normalize(vViewNormal);
                vec3 sum = vec3(0.0);
                for (uint i = 0u; i < oc.y; ++i) {
                    Light l = lights[lightIndex[oc.x + i]];
                    vec3 toLight = l.positionRadius.xyz - vViewPos;
                    float dist = length(toLight);
                    if (dist >= l.positionRadius.w) {
                        continue;
                    }
                    vec3 ldir = toLight / dist;
                    float x = dist / l.positionRadius.w;
                    float att = (1.0 - x * x) * (1.0 - x * x);
                    if (l.colorType.w > 0.5) {
                        float cd = dot(-ldir, l.directionCosOuter.xyz);
                        att *= smoothstep(l.directionCosOuter.w, l.cosInnerPad.x, cd);
                    }
                    sum += l.colorType.rgb * (att * max(dot(n, ldir), 0.0));
                }
                fragColor = vec4(vAlbedo * sum, 1.0);
            }
            """;

    private final double near;
    private final double far;
    private final double tanHalfFovY;
    private final double aspect;
    private final double logFarOverNear;
    private final double[] aabbs = new double[CLUSTER_COUNT * 6];

    private final double[] px = new double[MAX_LIGHTS];
    private final double[] py = new double[MAX_LIGHTS];
    private final double[] pz = new double[MAX_LIGHTS];
    private final double[] radius = new double[MAX_LIGHTS];
    private final double[] colR = new double[MAX_LIGHTS];
    private final double[] colG = new double[MAX_LIGHTS];
    private final double[] colB = new double[MAX_LIGHTS];
    private final boolean[] spot = new boolean[MAX_LIGHTS];
    private final double[] dirX = new double[MAX_LIGHTS];
    private final double[] dirY = new double[MAX_LIGHTS];
    private final double[] dirZ = new double[MAX_LIGHTS];
    private final double[] cosInner = new double[MAX_LIGHTS];
    private final double[] cosOuter = new double[MAX_LIGHTS];
    private int lightCount;

    private final int[] offsets = new int[CLUSTER_COUNT];
    private final int[] counts = new int[CLUSTER_COUNT];
    private int[] indices = new int[CLUSTER_COUNT * 8];
    private int indexCount;
    private long aabbTests;

    /**
     * Erzeugt das Lichtgitter für eine perspektivische Kamera.
     *
     * @param fovYDegrees vertikales Sichtfeld in Grad
     * @param aspect      Seitenverhältnis Breite/Höhe
     * @param near        Near-Plane (&gt; 0)
     * @param far         Far-Plane (&gt; near)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public ClusteredForwardPlus(double fovYDegrees, double aspect, double near, double far) {
        if (!(near > 0.0) || !(far > near) || !(aspect > 0.0) || !(fovYDegrees > 0.0 && fovYDegrees < 180.0)) {
            throw new IllegalArgumentException("Ungültige Kameraparameter");
        }
        this.near = near;
        this.far = far;
        this.aspect = aspect;
        this.tanHalfFovY = StrictMath.tan(Math.toRadians(fovYDegrees) * 0.5);
        this.logFarOverNear = StrictMath.log(far / near);
        buildClusterBounds();
    }

    private void buildClusterBounds() {
        for (int z = 0; z < CLUSTERS_Z; z++) {
            double d0 = sliceDepth(z);
            double d1 = sliceDepth(z + 1);
            for (int y = 0; y < CLUSTERS_Y; y++) {
                double ny0 = -1.0 + 2.0 * y / CLUSTERS_Y;
                double ny1 = -1.0 + 2.0 * (y + 1) / CLUSTERS_Y;
                for (int x = 0; x < CLUSTERS_X; x++) {
                    double nx0 = -1.0 + 2.0 * x / CLUSTERS_X;
                    double nx1 = -1.0 + 2.0 * (x + 1) / CLUSTERS_X;
                    double sx = tanHalfFovY * aspect;
                    double minX = Math.min(Math.min(nx0 * d0, nx0 * d1), Math.min(nx1 * d0, nx1 * d1)) * sx;
                    double maxX = Math.max(Math.max(nx0 * d0, nx0 * d1), Math.max(nx1 * d0, nx1 * d1)) * sx;
                    double minY = Math.min(Math.min(ny0 * d0, ny0 * d1), Math.min(ny1 * d0, ny1 * d1)) * tanHalfFovY;
                    double maxY = Math.max(Math.max(ny0 * d0, ny0 * d1), Math.max(ny1 * d0, ny1 * d1)) * tanHalfFovY;
                    int base = clusterIndex(x, y, z) * 6;
                    // Relativer Rand deckt Float-Rundung des GPU-Cluster-Lookups ab (bleibt konservativ).
                    double eps = 1e-4 * d1;
                    aabbs[base] = minX - eps;
                    aabbs[base + 1] = minY - eps;
                    aabbs[base + 2] = -d1 - eps;
                    aabbs[base + 3] = maxX + eps;
                    aabbs[base + 4] = maxY + eps;
                    aabbs[base + 5] = -d0 + eps;
                }
            }
        }
    }

    /**
     * Liefert die Near-Plane.
     *
     * @return Near-Plane
     */
    public double near() {
        return near;
    }

    /**
     * Liefert die Far-Plane.
     *
     * @return Far-Plane
     */
    public double far() {
        return far;
    }

    /**
     * Liefert die Tiefe (positiv) der Scheibengrenze {@code k}.
     *
     * @param k Scheibengrenze {@code 0..24}
     * @return Tiefe in View-Space-Einheiten
     */
    public double sliceDepth(int k) {
        if (k <= 0) {
            return near;
        }
        if (k >= CLUSTERS_Z) {
            return far;
        }
        return near * StrictMath.exp(logFarOverNear * k / CLUSTERS_Z);
    }

    /**
     * Liefert den linearen Clusterindex.
     *
     * @param x Kachel x
     * @param y Kachel y
     * @param z Tiefenscheibe
     * @return Index {@code x + 16·(y + 9·z)}
     */
    public static int clusterIndex(int x, int y, int z) {
        return x + CLUSTERS_X * (y + CLUSTERS_Y * z);
    }

    /**
     * Bestimmt den Cluster eines View-Space-Punkts im Frustum (wie der Shader, aber über die exakten
     * Scheibengrenzen).
     *
     * @param vx View-Space x
     * @param vy View-Space y
     * @param vz View-Space z (negativ vor der Kamera)
     * @return Clusterindex oder {@code -1} außerhalb von {@code [near, far]}
     */
    public int clusterOf(double vx, double vy, double vz) {
        double d = -vz;
        if (d < near || d > far) {
            return -1;
        }
        int z = (int) Math.floor(StrictMath.log(d / near) / logFarOverNear * CLUSTERS_Z);
        z = Math.max(0, Math.min(CLUSTERS_Z - 1, z));
        while (z > 0 && d < sliceDepth(z)) {
            z--;
        }
        while (z < CLUSTERS_Z - 1 && d >= sliceDepth(z + 1)) {
            z++;
        }
        double ndcX = vx / (d * tanHalfFovY * aspect);
        double ndcY = vy / (d * tanHalfFovY);
        int x = Math.max(0, Math.min(CLUSTERS_X - 1, (int) Math.floor((ndcX + 1.0) * 0.5 * CLUSTERS_X)));
        int y = Math.max(0, Math.min(CLUSTERS_Y - 1, (int) Math.floor((ndcY + 1.0) * 0.5 * CLUSTERS_Y)));
        return clusterIndex(x, y, z);
    }

    /**
     * Liefert die View-Space-AABB eines Clusters.
     *
     * @param cluster Clusterindex
     * @param out     Ziel {@code {minX, minY, minZ, maxX, maxY, maxZ}}
     * @return {@code out}
     */
    public double[] clusterAabb(int cluster, double[] out) {
        System.arraycopy(aabbs, cluster * 6, out, 0, 6);
        return out;
    }

    /**
     * Entfernt alle Lichter.
     */
    public void clearLights() {
        lightCount = 0;
    }

    /**
     * Fügt ein Punktlicht hinzu.
     *
     * @param x      View-Space x
     * @param y      View-Space y
     * @param z      View-Space z
     * @param range  Reichweite (&gt; 0)
     * @param r      Rot
     * @param g      Grün
     * @param b      Blau
     * @return Lichtindex
     * @throws IllegalStateException bei mehr als {@value #MAX_LIGHTS} Lichtern
     */
    public int addPointLight(double x, double y, double z, double range, double r, double g, double b) {
        return addLight(x, y, z, range, r, g, b, false, 0.0, 0.0, -1.0, 1.0, 1.0);
    }

    /**
     * Fügt ein Spotlicht hinzu (Zuweisung über die Hüllkugel).
     *
     * @param x          View-Space x
     * @param y          View-Space y
     * @param z          View-Space z
     * @param dx         Richtung x
     * @param dy         Richtung y
     * @param dz         Richtung z
     * @param range      Reichweite (&gt; 0)
     * @param innerCos   Kosinus des inneren Kegelwinkels
     * @param outerCos   Kosinus des äußeren Kegelwinkels ({@code < innerCos})
     * @param r          Rot
     * @param g          Grün
     * @param b          Blau
     * @return Lichtindex
     * @throws IllegalStateException bei mehr als {@value #MAX_LIGHTS} Lichtern
     */
    public int addSpotLight(double x, double y, double z, double dx, double dy, double dz, double range,
                            double innerCos, double outerCos, double r, double g, double b) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        return addLight(x, y, z, range, r, g, b, true, dx / len, dy / len, dz / len, innerCos, outerCos);
    }

    private int addLight(double x, double y, double z, double range, double r, double g, double b, boolean isSpot,
                         double dx, double dy, double dz, double inner, double outer) {
        if (lightCount >= MAX_LIGHTS) {
            throw new IllegalStateException("Maximal " + MAX_LIGHTS + " Lichter je Frame");
        }
        if (!(range > 0.0)) {
            throw new IllegalArgumentException("range must be > 0");
        }
        int i = lightCount++;
        px[i] = x;
        py[i] = y;
        pz[i] = z;
        radius[i] = range;
        colR[i] = r;
        colG[i] = g;
        colB[i] = b;
        spot[i] = isSpot;
        dirX[i] = dx;
        dirY[i] = dy;
        dirZ[i] = dz;
        cosInner[i] = inner;
        cosOuter[i] = outer;
        return i;
    }

    /**
     * Liefert die Lichtanzahl.
     *
     * @return Anzahl
     */
    public int lightCount() {
        return lightCount;
    }

    /**
     * Weist alle Lichter den Clustern zu und baut die kompakte Light-Index-List.
     */
    public void build() {
        Arrays.fill(counts, 0);
        aabbTests = 0;
        assign(false);
        int total = 0;
        for (int c = 0; c < CLUSTER_COUNT; c++) {
            offsets[c] = total;
            total += counts[c];
        }
        if (total > indices.length) {
            indices = new int[Math.max(total, indices.length * 2)];
        }
        indexCount = total;
        Arrays.fill(counts, 0);
        assign(true);
    }

    private void assign(boolean fill) {
        for (int i = 0; i < lightCount; i++) {
            double r = radius[i];
            double dMin = -pz[i] - r;
            double dMax = -pz[i] + r;
            if (dMax < near || dMin > far) {
                continue;
            }
            int z0 = sliceOfDepth(Math.max(dMin, near));
            int z1 = sliceOfDepth(Math.min(dMax, far));
            double r2 = r * r;
            for (int z = z0; z <= z1; z++) {
                for (int y = 0; y < CLUSTERS_Y; y++) {
                    for (int x = 0; x < CLUSTERS_X; x++) {
                        int c = clusterIndex(x, y, z);
                        aabbTests++;
                        if (sphereIntersectsAabb(c * 6, px[i], py[i], pz[i], r2)) {
                            if (fill) {
                                indices[offsets[c] + counts[c]] = i;
                            }
                            counts[c]++;
                        }
                    }
                }
            }
        }
    }

    private int sliceOfDepth(double d) {
        int z = (int) Math.floor(StrictMath.log(d / near) / logFarOverNear * CLUSTERS_Z);
        z = Math.max(0, Math.min(CLUSTERS_Z - 1, z));
        while (z > 0 && d < sliceDepth(z)) {
            z--;
        }
        while (z < CLUSTERS_Z - 1 && d >= sliceDepth(z + 1)) {
            z++;
        }
        return z;
    }

    private boolean sphereIntersectsAabb(int base, double cx, double cy, double cz, double r2) {
        double dx = Math.max(aabbs[base] - cx, Math.max(0.0, cx - aabbs[base + 3]));
        double dy = Math.max(aabbs[base + 1] - cy, Math.max(0.0, cy - aabbs[base + 4]));
        double dz = Math.max(aabbs[base + 2] - cz, Math.max(0.0, cz - aabbs[base + 5]));
        return dx * dx + dy * dy + dz * dz <= r2;
    }

    /**
     * Liefert den Offset eines Clusters in der Light-Index-List.
     *
     * @param cluster Clusterindex
     * @return Offset
     */
    public int lightOffset(int cluster) {
        return offsets[cluster];
    }

    /**
     * Liefert die Lichtanzahl eines Clusters.
     *
     * @param cluster Clusterindex
     * @return Anzahl
     */
    public int lightCount(int cluster) {
        return counts[cluster];
    }

    /**
     * Liefert die Länge der kompakten Light-Index-List.
     *
     * @return Einträge
     */
    public int indexListSize() {
        return indexCount;
    }

    /**
     * Liefert einen Eintrag der Light-Index-List.
     *
     * @param i Position
     * @return Lichtindex
     */
    public int lightIndex(int i) {
        if (i < 0 || i >= indexCount) {
            throw new IndexOutOfBoundsException(i);
        }
        return indices[i];
    }

    /**
     * Schreibt die Lichtdaten im GPU-Layout (je Licht 16 Floats: {@code positionRadius}, {@code colorType},
     * {@code directionCosOuter}, {@code cosInnerPad}) — passend zu {@link #FRAGMENT_SHADER_GLSL} und
     * {@link ClusteredForwardPlusRenderer}.
     *
     * @param out Ziel mit mindestens {@code 16 · lightCount()} Einträgen
     */
    public void packLights(float[] out) {
        for (int i = 0; i < lightCount; i++) {
            int o = i * 16;
            out[o] = (float) px[i];
            out[o + 1] = (float) py[i];
            out[o + 2] = (float) pz[i];
            out[o + 3] = (float) radius[i];
            out[o + 4] = (float) colR[i];
            out[o + 5] = (float) colG[i];
            out[o + 6] = (float) colB[i];
            out[o + 7] = spot[i] ? 1f : 0f;
            out[o + 8] = (float) dirX[i];
            out[o + 9] = (float) dirY[i];
            out[o + 10] = (float) dirZ[i];
            out[o + 11] = (float) cosOuter[i];
            out[o + 12] = (float) cosInner[i];
            out[o + 13] = 0f;
            out[o + 14] = 0f;
            out[o + 15] = 0f;
        }
    }

    /**
     * Schreibt das Clustergitter als {@code (offset, count)}-Paare je Cluster.
     *
     * @param out Ziel mit mindestens {@code 2 · CLUSTER_COUNT} Einträgen
     */
    public void packClusterGrid(int[] out) {
        for (int c = 0; c < CLUSTER_COUNT; c++) {
            out[c * 2] = offsets[c];
            out[c * 2 + 1] = counts[c];
        }
    }

    /**
     * Schreibt die kompakte Light-Index-List.
     *
     * @param out Ziel mit mindestens {@link #indexListSize()} Einträgen
     */
    public void packLightIndices(int[] out) {
        System.arraycopy(indices, 0, out, 0, indexCount);
    }

    /**
     * Liefert die Anzahl der Kugel-AABB-Tests des letzten {@link #build()} (beide Phasen).
     *
     * @return Tests
     */
    public long lastAabbTests() {
        return aabbTests;
    }

    /**
     * Schattiert einen View-Space-Punkt über die Lichtliste seines Clusters (CPU-Referenz des Shaders).
     *
     * @param x   Position x
     * @param y   Position y
     * @param z   Position z
     * @param nx  Normale x (normiert)
     * @param ny  Normale y
     * @param nz  Normale z
     * @param out Ziel RGB (wird überschrieben)
     * @return {@code out}
     */
    public double[] shadeClustered(double x, double y, double z, double nx, double ny, double nz, double[] out) {
        out[0] = 0.0;
        out[1] = 0.0;
        out[2] = 0.0;
        int c = clusterOf(x, y, z);
        if (c < 0) {
            return out;
        }
        int end = offsets[c] + counts[c];
        for (int k = offsets[c]; k < end; k++) {
            accumulate(indices[k], x, y, z, nx, ny, nz, out);
        }
        return out;
    }

    /**
     * Schattiert einen View-Space-Punkt per Brute-Force über alle Lichter (Referenz).
     *
     * @param x   Position x
     * @param y   Position y
     * @param z   Position z
     * @param nx  Normale x (normiert)
     * @param ny  Normale y
     * @param nz  Normale z
     * @param out Ziel RGB (wird überschrieben)
     * @return {@code out}
     */
    public double[] shadeReference(double x, double y, double z, double nx, double ny, double nz, double[] out) {
        out[0] = 0.0;
        out[1] = 0.0;
        out[2] = 0.0;
        for (int i = 0; i < lightCount; i++) {
            accumulate(i, x, y, z, nx, ny, nz, out);
        }
        return out;
    }

    private void accumulate(int i, double x, double y, double z, double nx, double ny, double nz, double[] out) {
        double tx = px[i] - x;
        double ty = py[i] - y;
        double tz = pz[i] - z;
        double dist = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (dist >= radius[i] || dist == 0.0) {
            return;
        }
        tx /= dist;
        ty /= dist;
        tz /= dist;
        double q = dist / radius[i];
        double att = (1.0 - q * q) * (1.0 - q * q);
        if (spot[i]) {
            double cd = -(tx * dirX[i] + ty * dirY[i] + tz * dirZ[i]);
            double t = Math.max(0.0, Math.min(1.0, (cd - cosOuter[i]) / (cosInner[i] - cosOuter[i])));
            att *= t * t * (3.0 - 2.0 * t);
        }
        double lambert = Math.max(0.0, nx * tx + ny * ty + nz * tz);
        double f = att * lambert;
        if (f == 0.0) {
            return;
        }
        out[0] += colR[i] * f;
        out[1] += colG[i] * f;
        out[2] += colB[i] * f;
    }
}
