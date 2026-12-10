package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * CDLOD-Quadtree-Terrain (Continuous Distance-Dependent Level of Detail, nach Strugar 2009) mit Vertex-Morphing
 * ({@code #3825}).
 *
 * <p><b>Aufbau:</b> Ein Quadtree über einer {@link TerrainHeightmap}; LOD {@code 0} ist die feinste Stufe (Blätter),
 * LOD {@code lodCount - 1} die Wurzel. Jeder Knoten wird mit demselben regelmäßigen Gitter aus
 * {@code gridDim × gridDim} Quads gezeichnet (GPU-Instancing: ein Mesh, eine Instanz je Knoten, siehe
 * {@link #gridMesh(int)} und {@link #instanceData(List)}); Viertel eines Elternknotens, deren Kind nicht ausgewählt
 * wurde, werden mit einem halb so großen Gitter auf der LOD-Stufe des Elternknotens gezeichnet.</p>
 *
 * <p><b>Auswahl:</b> Jede Stufe {@code l} hat einen Sichtbereich {@code range(l) = lod0Range · 2^l}. Ein Knoten wird
 * verfeinert, wenn seine 3D-Box die Kugel mit Radius {@code range(l - 1)} um die Kamera schneidet.</p>
 *
 * <p><b>Morphing:</b> Im Vertex-Shader ({@link #VERTEX_SHADER_GLSL}, CPU-Referenz {@link #morphVertex}) wird jeder
 * Vertex abhängig vom Kameraabstand {@code d} mit {@code k = clamp((d - morphStart) / (morphEnd - morphStart))} auf
 * das Gitter der nächstgröberen Stufe gezogen ({@code morphed = world0 - fract(grid / 2) · 2 · spacing · k}, in
 * Weltkoordinaten, damit Kantenvertices benachbarter Knoten auch in Float bitgleich sind); die Höhe wird an der
 * gemorphten Position abgetastet. {@code morphEnd(l) = range(l)}, {@code morphStart(l) = range(l-1) +
 * (range(l) - range(l-1)) · morphStartRatio}. Der Konstruktor erzwingt
 * {@code diag(l) <= morphStart(l+1) - range(l)} (3D-Diagonale eines Knotens der Stufe {@code l} inklusive
 * Höhenspanne). Daraus folgt: An einer Grenze zwischen Stufe {@code l} und {@code l+1} ist der feine Knoten vollständig
 * gemorpht ({@code k = 1}) und der grobe noch gar nicht ({@code k = 0}) — die Kanten sind lückenlos und ohne
 * T-Junctions, benachbarte Knoten unterscheiden sich um höchstens eine Stufe, und beim Wechsel der Auswahl ist die
 * Geometrie stetig (kein Aufspringen).</p>
 */
public final class CdlodTerrain {

    /**
     * GLSL-330-Vertex-Shader des instanziierten Terrain-Renderers. Attribut 0: Gitterposition in Quads, Attribut 1
     * (pro Instanz): {@code (x, z, spacing, lod)}. Die Morph-Logik entspricht exakt {@link #morphVertex}.
     */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            layout(location = 0) in vec2 aGrid;
            layout(location = 1) in vec4 aInstance;
            uniform sampler2D uHeightmap;
            uniform vec2 uHeightmapSamples;
            uniform float uSampleSpacing;
            uniform vec3 uCamera;
            uniform vec2 uMorph[16];
            uniform mat4 uViewProjection;
            out float vHeight;
            out vec2 vWorldXZ;

            float sampleHeight(vec2 xz) {
                vec2 uv = (xz / uSampleSpacing + 0.5) / uHeightmapSamples;
                return texture(uHeightmap, uv).r;
            }

            vec2 morphVertex(vec2 grid, vec2 world0, float spacing, float k) {
                vec2 fracPart = fract(grid * 0.5) * 2.0;
                return world0 - fracPart * (spacing * k);
            }

            void main() {
                float spacing = aInstance.z;
                vec2 m = uMorph[int(aInstance.w)];
                vec2 world0 = aInstance.xy + aGrid * spacing;
                float dist = distance(uCamera, vec3(world0.x, sampleHeight(world0), world0.y));
                float k = m.y > m.x ? clamp((dist - m.x) / (m.y - m.x), 0.0, 1.0) : step(m.y, dist);
                vec2 world = morphVertex(aGrid, world0, spacing, k);
                float h = sampleHeight(world);
                vHeight = h;
                vWorldXZ = world;
                gl_Position = uViewProjection * vec4(world.x, h, world.y, 1.0);
            }
            """;

    /**
     * Passender GLSL-330-Fragment-Shader (Höhen-Farbverlauf).
     */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            in float vHeight;
            uniform vec2 uHeightRange;
            out vec4 fragColor;

            void main() {
                float t = clamp((vHeight - uHeightRange.x) / max(uHeightRange.y - uHeightRange.x, 1e-6), 0.0, 1.0);
                fragColor = vec4(mix(vec3(0.20, 0.35, 0.15), vec3(0.85, 0.85, 0.80), t), 1.0);
            }
            """;

    /** Größte unterstützte Stufenanzahl (Größe des Uniform-Arrays {@code uMorph}). */
    public static final int MAX_LODS = 16;

    /** Gleitkomma-Werte je Instanz in {@link #instanceData(List)}. */
    public static final int INSTANCE_FLOATS = 4;

    /**
     * Ein ausgewählter Knoten bzw. Knotenviertel.
     *
     * @param x       Welt-X der Ecke
     * @param z       Welt-Z der Ecke
     * @param size    Kantenlänge
     * @param lod     Stufe (bestimmt Vertex-Abstand und Morph-Bereich)
     * @param quads   Quads je Seite ({@code gridDim} oder {@code gridDim / 2} für Viertel)
     * @param minY    minimale Höhe in der Fläche
     * @param maxY    maximale Höhe in der Fläche
     */
    public record SelectedNode(double x, double z, double size, int lod, int quads, float minY, float maxY) {

        /**
         * Vertex-Abstand.
         *
         * @return {@code size / quads}
         */
        public double spacing() {
            return size / quads;
        }

        /**
         * Ob ein Punkt in der Fläche liegt (Ränder eingeschlossen).
         *
         * @param px Welt X
         * @param pz Welt Z
         * @return {@code true}, wenn enthalten
         */
        public boolean contains(double px, double pz) {
            return px >= x && px <= x + size && pz >= z && pz <= z + size;
        }
    }

    /**
     * Regelmäßiges Gitter-Mesh für das Instancing.
     *
     * @param quads     Quads je Seite
     * @param positions Gitterpositionen {@code (gx, gz)} je Vertex in Quad-Einheiten
     * @param indices   Dreiecksindizes (Diagonale je Quad von {@code (i, j)} nach {@code (i+1, j+1)})
     */
    public record GridMesh(int quads, float[] positions, int[] indices) {

        /**
         * Anzahl Vertices.
         *
         * @return {@code (quads + 1)²}
         */
        public int vertexCount() {
            return positions.length / 2;
        }
    }

    private final TerrainHeightmap heightmap;
    private final int gridDim;
    private final int lodCount;
    private final double leafSize;
    private final double[] ranges;
    private final double[] morphStarts;
    private final float[][] minHeights;
    private final float[][] maxHeights;

    /**
     * Baut den Quadtree über einer Höhenkarte.
     *
     * @param heightmap       Höhenkarte mit {@code gridDim · 2^(lodCount-1) + 1} Samples je Seite
     * @param gridDim         Quads je Knotenseite (Vielfaches von 4)
     * @param lodCount        Anzahl der Stufen ({@code 1..16})
     * @param lod0Range       Sichtbereich der feinsten Stufe
     * @param morphStartRatio Beginn des Morph-Bereichs relativ zwischen zwei Stufen ({@code (0, 1]})
     * @throws IllegalArgumentException bei unpassenden Maßen oder zu kleinen Sichtbereichen
     */
    public CdlodTerrain(TerrainHeightmap heightmap, int gridDim, int lodCount, double lod0Range,
                        double morphStartRatio) {
        this.heightmap = Objects.requireNonNull(heightmap, "heightmap");
        if (gridDim < 4 || gridDim % 4 != 0 || lodCount < 1 || lodCount > MAX_LODS) {
            throw new IllegalArgumentException("gridDim muss Vielfaches von 4 sein, lodCount in 1..16");
        }
        if (!(morphStartRatio > 0.0) || morphStartRatio > 1.0 || !(lod0Range > 0.0)) {
            throw new IllegalArgumentException("morphStartRatio in (0, 1] und lod0Range > 0 erwartet");
        }
        int leavesPerSide = 1 << (lodCount - 1);
        int samples = gridDim * leavesPerSide + 1;
        if (heightmap.samplesX() != samples || heightmap.samplesZ() != samples) {
            throw new IllegalArgumentException("Höhenkarte braucht " + samples + "×" + samples + " Samples");
        }
        this.gridDim = gridDim;
        this.lodCount = lodCount;
        this.leafSize = gridDim * heightmap.spacing();
        this.ranges = new double[lodCount];
        this.morphStarts = new double[lodCount];
        double previous = 0.0;
        for (int l = 0; l < lodCount; l++) {
            ranges[l] = lod0Range * (1L << l);
            morphStarts[l] = previous + (ranges[l] - previous) * morphStartRatio;
            previous = ranges[l];
        }
        this.minHeights = new float[lodCount][];
        this.maxHeights = new float[lodCount][];
        buildMinMax(leavesPerSide);
        float[] all = heightmap.minMax(0, 0, samples - 1, samples - 1);
        double heightSpan = all[1] - all[0];
        for (int l = 0; l + 1 < lodCount; l++) {
            double size = nodeSize(l);
            double diag = Math.sqrt(2.0 * size * size + heightSpan * heightSpan);
            if (diag > morphStarts[l + 1] - ranges[l]) {
                throw new IllegalArgumentException("lod0Range zu klein: Stufe " + l + " braucht Diagonale " + diag
                        + " <= " + (morphStarts[l + 1] - ranges[l]));
            }
        }
    }

    private void buildMinMax(int leavesPerSide) {
        int n = leavesPerSide;
        minHeights[0] = new float[n * n];
        maxHeights[0] = new float[n * n];
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                float[] mm = heightmap.minMax(i * gridDim, j * gridDim, (i + 1) * gridDim, (j + 1) * gridDim);
                minHeights[0][j * n + i] = mm[0];
                maxHeights[0][j * n + i] = mm[1];
            }
        }
        for (int l = 1; l < lodCount; l++) {
            int m = n >> 1;
            minHeights[l] = new float[m * m];
            maxHeights[l] = new float[m * m];
            for (int j = 0; j < m; j++) {
                for (int i = 0; i < m; i++) {
                    float mn = Float.POSITIVE_INFINITY;
                    float mx = Float.NEGATIVE_INFINITY;
                    for (int c = 0; c < 4; c++) {
                        int ci = (2 * j + (c >> 1)) * n + 2 * i + (c & 1);
                        mn = Math.min(mn, minHeights[l - 1][ci]);
                        mx = Math.max(mx, maxHeights[l - 1][ci]);
                    }
                    minHeights[l][j * m + i] = mn;
                    maxHeights[l][j * m + i] = mx;
                }
            }
            n = m;
        }
    }

    /**
     * Höhenkarte.
     *
     * @return Höhenkarte
     */
    public TerrainHeightmap heightmap() {
        return heightmap;
    }

    /**
     * Quads je Knotenseite.
     *
     * @return {@code gridDim}
     */
    public int gridDim() {
        return gridDim;
    }

    /**
     * Anzahl der Stufen.
     *
     * @return Stufen
     */
    public int lodCount() {
        return lodCount;
    }

    /**
     * Kantenlänge eines Knotens einer Stufe.
     *
     * @param lod Stufe
     * @return Größe
     */
    public double nodeSize(int lod) {
        return leafSize * (1L << lod);
    }

    /**
     * Sichtbereich (= Morph-Ende) einer Stufe.
     *
     * @param lod Stufe
     * @return Radius
     */
    public double range(int lod) {
        return ranges[lod];
    }

    /**
     * Morph-Beginn einer Stufe.
     *
     * @param lod Stufe
     * @return Abstand
     */
    public double morphStart(int lod) {
        return morphStarts[lod];
    }

    /**
     * Wählt die zu zeichnenden Knoten für eine Kameraposition (Algorithmus nach CDLOD).
     *
     * @param camX Kamera X
     * @param camY Kamera Y
     * @param camZ Kamera Z
     * @return ausgewählte Knoten (überdecken die Terrainfläche lückenlos und überlappungsfrei)
     */
    public List<SelectedNode> select(double camX, double camY, double camZ) {
        List<SelectedNode> out = new ArrayList<>();
        int top = lodCount - 1;
        if (!selectNode(0, 0, top, camX, camY, camZ, out)) {
            out.add(node(0, 0, top, gridDim));
        }
        return out;
    }

    private SelectedNode node(int ix, int iz, int lod, int quads) {
        double size = nodeSize(lod);
        int perSide = 1 << (lodCount - 1 - lod);
        int i = iz * perSide + ix;
        return new SelectedNode(ix * size, iz * size, size, lod, quads, minHeights[lod][i], maxHeights[lod][i]);
    }

    private boolean selectNode(int ix, int iz, int lod, double cx, double cy, double cz, List<SelectedNode> out) {
        double size = nodeSize(lod);
        int perSide = 1 << (lodCount - 1 - lod);
        int i = iz * perSide + ix;
        double x0 = ix * size;
        double z0 = iz * size;
        float minY = minHeights[lod][i];
        float maxY = maxHeights[lod][i];
        if (!boxIntersectsSphere(x0, minY, z0, x0 + size, maxY, z0 + size, cx, cy, cz, ranges[lod])) {
            return false;
        }
        if (lod == 0 || !boxIntersectsSphere(x0, minY, z0, x0 + size, maxY, z0 + size, cx, cy, cz,
                ranges[lod - 1])) {
            out.add(new SelectedNode(x0, z0, size, lod, gridDim, minY, maxY));
            return true;
        }
        double half = size * 0.5;
        for (int c = 0; c < 4; c++) {
            int cxi = ix * 2 + (c & 1);
            int czi = iz * 2 + (c >> 1);
            if (!selectNode(cxi, czi, lod - 1, cx, cy, cz, out)) {
                SelectedNode child = node(cxi, czi, lod - 1, gridDim / 2);
                out.add(new SelectedNode(child.x(), child.z(), half, lod, gridDim / 2, child.minY(), child.maxY()));
            }
        }
        return true;
    }

    private static boolean boxIntersectsSphere(double x0, double y0, double z0, double x1, double y1, double z1,
                                               double cx, double cy, double cz, double r) {
        double dx = cx < x0 ? x0 - cx : (cx > x1 ? cx - x1 : 0.0);
        double dy = cy < y0 ? y0 - cy : (cy > y1 ? cy - y1 : 0.0);
        double dz = cz < z0 ? z0 - cz : (cz > z1 ? cz - z1 : 0.0);
        return dx * dx + dy * dy + dz * dz <= r * r;
    }

    /**
     * Morph-Faktor wie im Shader.
     *
     * @param distance Abstand Kamera–Vertex
     * @param start    Morph-Beginn
     * @param end      Morph-Ende
     * @return {@code k} in {@code [0, 1]}
     */
    public static double morphFactor(double distance, double start, double end) {
        if (!(end > start)) {
            return distance >= end ? 1.0 : 0.0;
        }
        return Math.max(0.0, Math.min(1.0, (distance - start) / (end - start)));
    }

    /**
     * CPU-Referenz des Vertex-Shaders: gemorphte Weltposition eines Gitter-Vertex.
     *
     * @param node Knoten
     * @param gx   Gitterindex X in {@code [0, quads]}
     * @param gz   Gitterindex Z in {@code [0, quads]}
     * @param camX Kamera X
     * @param camY Kamera Y
     * @param camZ Kamera Z
     * @param out  Ziel {@code {x, y, z}} (Länge 3)
     * @return {@code out}
     */
    public double[] morphVertex(SelectedNode node, int gx, int gz, double camX, double camY, double camZ,
                                double[] out) {
        double spacing = node.spacing();
        double wx0 = node.x() + gx * spacing;
        double wz0 = node.z() + gz * spacing;
        double h0 = heightmap.sample(wx0, wz0);
        double dx = wx0 - camX;
        double dy = h0 - camY;
        double dz = wz0 - camZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double k = morphFactor(dist, morphStarts[node.lod()], ranges[node.lod()]);
        // Verschiebung in Weltkoordinaten ab der exakten Gitterposition: Nachbarknoten mit unterschiedlichem
        // Ursprung erhalten so auch in Float-Arithmetik (GPU) bitgleiche Kantenvertices.
        double wx = wx0 - (gx & 1) * (spacing * k);
        double wz = wz0 - (gz & 1) * (spacing * k);
        out[0] = wx;
        out[1] = heightmap.sample(wx, wz);
        out[2] = wz;
        return out;
    }

    /**
     * Höhe der gezeichneten (gemorphten, triangulierten) Oberfläche an einer Weltposition — CPU-Referenz für
     * Picking und Tests.
     *
     * @param selection Auswahl aus {@link #select}
     * @param camX      Kamera X
     * @param camY      Kamera Y
     * @param camZ      Kamera Z
     * @param x         Welt X
     * @param z         Welt Z
     * @return Höhe oder {@code NaN}, wenn kein Knoten den Punkt überdeckt
     */
    public double surfaceHeight(List<SelectedNode> selection, double camX, double camY, double camZ,
                                double x, double z) {
        double[] a = new double[3];
        double[] b = new double[3];
        double[] c = new double[3];
        double[] d = new double[3];
        for (SelectedNode n : selection) {
            if (!n.contains(x, z)) {
                continue;
            }
            double s = n.spacing();
            int ci = (int) Math.floor((x - n.x()) / s);
            int cj = (int) Math.floor((z - n.z()) / s);
            for (int j = Math.max(0, cj - 1); j <= Math.min(n.quads() - 1, cj + 1); j++) {
                for (int i = Math.max(0, ci - 1); i <= Math.min(n.quads() - 1, ci + 1); i++) {
                    morphVertex(n, i, j, camX, camY, camZ, a);
                    morphVertex(n, i + 1, j, camX, camY, camZ, b);
                    morphVertex(n, i + 1, j + 1, camX, camY, camZ, c);
                    morphVertex(n, i, j + 1, camX, camY, camZ, d);
                    double h = triangleHeight(a, b, c, x, z);
                    if (Double.isNaN(h)) {
                        h = triangleHeight(a, c, d, x, z);
                    }
                    if (!Double.isNaN(h)) {
                        return h;
                    }
                }
            }
        }
        return Double.NaN;
    }

    private static double triangleHeight(double[] p0, double[] p1, double[] p2, double x, double z) {
        double det = (p1[2] - p2[2]) * (p0[0] - p2[0]) + (p2[0] - p1[0]) * (p0[2] - p2[2]);
        if (Math.abs(det) < 1e-12) {
            return Double.NaN;
        }
        double l0 = ((p1[2] - p2[2]) * (x - p2[0]) + (p2[0] - p1[0]) * (z - p2[2])) / det;
        double l1 = ((p2[2] - p0[2]) * (x - p2[0]) + (p0[0] - p2[0]) * (z - p2[2])) / det;
        double l2 = 1.0 - l0 - l1;
        double eps = -1e-9;
        if (l0 < eps || l1 < eps || l2 < eps) {
            return Double.NaN;
        }
        return l0 * p0[1] + l1 * p1[1] + l2 * p2[1];
    }

    /**
     * Erzeugt das gemeinsame Gitter-Mesh für das Instancing.
     *
     * @param quads Quads je Seite ({@code >= 1})
     * @return Mesh mit {@code (quads+1)²} Vertices und {@code 6·quads²} Indizes
     */
    public static GridMesh gridMesh(int quads) {
        if (quads < 1) {
            throw new IllegalArgumentException("quads >= 1 erwartet");
        }
        int v = quads + 1;
        float[] positions = new float[v * v * 2];
        for (int j = 0; j < v; j++) {
            for (int i = 0; i < v; i++) {
                positions[(j * v + i) * 2] = i;
                positions[(j * v + i) * 2 + 1] = j;
            }
        }
        int[] indices = new int[quads * quads * 6];
        int o = 0;
        for (int j = 0; j < quads; j++) {
            for (int i = 0; i < quads; i++) {
                int a = j * v + i;
                int b = a + 1;
                int c = a + v + 1;
                int d = a + v;
                indices[o++] = a;
                indices[o++] = c;
                indices[o++] = b;
                indices[o++] = a;
                indices[o++] = d;
                indices[o++] = c;
            }
        }
        return new GridMesh(quads, positions, indices);
    }

    /**
     * Instanzpuffer für einen instanziierten Draw-Call: je Knoten {@code (x, z, spacing, lod)}.
     *
     * @param nodes Knoten (z. B. nur volle Knoten oder nur Viertel, je Gitter-Mesh ein Draw-Call)
     * @return Puffer der Länge {@code nodes.size() · INSTANCE_FLOATS}
     */
    public static float[] instanceData(List<SelectedNode> nodes) {
        float[] data = new float[nodes.size() * INSTANCE_FLOATS];
        for (int i = 0; i < nodes.size(); i++) {
            SelectedNode n = nodes.get(i);
            data[i * INSTANCE_FLOATS] = (float) n.x();
            data[i * INSTANCE_FLOATS + 1] = (float) n.z();
            data[i * INSTANCE_FLOATS + 2] = (float) n.spacing();
            data[i * INSTANCE_FLOATS + 3] = n.lod();
        }
        return data;
    }

    /**
     * Uniform-Werte {@code uMorph} (je Stufe {@code (morphStart, morphEnd)}).
     *
     * @return Puffer der Länge {@code 2 · lodCount}
     */
    public float[] morphUniforms() {
        float[] data = new float[lodCount * 2];
        for (int l = 0; l < lodCount; l++) {
            data[l * 2] = (float) morphStarts[l];
            data[l * 2 + 1] = (float) ranges[l];
        }
        return data;
    }
}
