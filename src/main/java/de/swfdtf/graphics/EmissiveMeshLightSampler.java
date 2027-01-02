package de.swfdtf.graphics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Emissive-Mesh-Licht-Sampler auf Basis einer Vose-Alias-Tabelle für Pfadtracing und ReSTIR ({@code #4712}).
 *
 * <p>Gewichtet alle emittierenden Dreiecke eines Meshes nach ihrer abgestrahlten Gesamtleistung
 * {@code Phi_i = pi * A_i * L_i}, baut daraus in {@code O(N)} eine Vose-Alias-Tabelle und sampelt Dreiecke
 * sowie gleichverteilte Punkte auf dem gewählten Dreieck in {@code O(1)} samt exakter Flächen-PDF
 * {@code areaPdf = (Phi_i / Phi_total) / A_i}.</p>
 */
public final class EmissiveMeshLightSampler {

    private static final double LUMA_R = 0.2126;
    private static final double LUMA_G = 0.7152;
    private static final double LUMA_B = 0.0722;

    /**
     * Emittierendes Dreieck im Weltraum mit linearer Strahldichte {@code (er, eg, eb)} in {@code W/(sr·m^2)}.
     *
     * @param x0 Vertex 0 X
     * @param y0 Vertex 0 Y
     * @param z0 Vertex 0 Z
     * @param x1 Vertex 1 X
     * @param y1 Vertex 1 Y
     * @param z1 Vertex 1 Z
     * @param x2 Vertex 2 X
     * @param y2 Vertex 2 Y
     * @param z2 Vertex 2 Z
     * @param er Emissions-Strahldichte Rot ({@code >= 0})
     * @param eg Emissions-Strahldichte Grün ({@code >= 0})
     * @param eb Emissions-Strahldichte Blau ({@code >= 0})
     */
    public record EmissiveTriangle(
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float er, float eg, float eb
    ) {
        /** Prüft nicht-negative Emissionswerte. */
        public EmissiveTriangle {
            if (!Float.isFinite(er) || !Float.isFinite(eg) || !Float.isFinite(eb)
                    || er < 0.0f || eg < 0.0f || eb < 0.0f) {
                throw new IllegalArgumentException("Emissionswerte müssen endlich und >= 0 sein");
            }
        }
    }

    /**
     * Gezogenes Oberflächensample auf einem emittierenden Dreieck.
     *
     * @param triangleIndex Index des gezogenen Dreiecks im Sampler
     * @param posX          Sample-Position X
     * @param posY          Sample-Position Y
     * @param posZ          Sample-Position Z
     * @param normalX       normierte Dreiecksnormale X
     * @param normalY       normierte Dreiecksnormale Y
     * @param normalZ       normierte Dreiecksnormale Z
     * @param er            Strahldichte Rot
     * @param eg            Strahldichte Grün
     * @param eb            Strahldichte Blau
     * @param areaPdf       exakte Wahrscheinlichkeitsdichte je Flächeneinheit ({@code 1 / m^2})
     */
    public record LightSample(
            int triangleIndex,
            double posX, double posY, double posZ,
            double normalX, double normalY, double normalZ,
            float er, float eg, float eb,
            double areaPdf
    ) {
    }

    private final List<EmissiveTriangle> triangles;
    private final double[] areas;
    private final double[] normals;
    private final double[] powers;
    private final double[] probTable;
    private final int[] aliasTable;
    private final double totalPower;
    private final double totalArea;
    private final double[] totalRgbFlux;

    private EmissiveMeshLightSampler(
            List<EmissiveTriangle> triangles,
            double[] areas,
            double[] normals,
            double[] powers,
            double[] probTable,
            int[] aliasTable,
            double totalPower,
            double totalArea,
            double[] totalRgbFlux
    ) {
        this.triangles = triangles;
        this.areas = areas;
        this.normals = normals;
        this.powers = powers;
        this.probTable = probTable;
        this.aliasTable = aliasTable;
        this.totalPower = totalPower;
        this.totalArea = totalArea;
        this.totalRgbFlux = totalRgbFlux;
    }

    /**
     * Baut einen {@code EmissiveMeshLightSampler} aus einer Liste emittierender Dreiecke.
     *
     * <p>Degenerierte Dreiecke (Fläche {@code <= 0}) oder unbeleuchtete Dreiecke (Luminanz {@code <= 0})
     * werden verworfen.</p>
     *
     * @param inputTriangles emittierende Dreiecke
     * @return aufgebauter Sampler mit Vose-Alias-Tabelle
     * @throws IllegalArgumentException wenn kein Dreieck positive Strahlungsleistung besitzt
     */
    public static EmissiveMeshLightSampler build(List<EmissiveTriangle> inputTriangles) {
        Objects.requireNonNull(inputTriangles, "inputTriangles");
        List<EmissiveTriangle> valid = new ArrayList<>();
        List<Double> areaList = new ArrayList<>();
        List<double[]> normalList = new ArrayList<>();
        List<Double> powerList = new ArrayList<>();
        double sumPower = 0.0;
        double sumArea = 0.0;
        double[] rgbFlux = new double[3];

        for (EmissiveTriangle tri : inputTriangles) {
            Objects.requireNonNull(tri, "triangle");
            double e1x = tri.x1() - tri.x0();
            double e1y = tri.y1() - tri.y0();
            double e1z = tri.z1() - tri.z0();
            double e2x = tri.x2() - tri.x0();
            double e2y = tri.y2() - tri.y0();
            double e2z = tri.z2() - tri.z0();

            double nx = e1y * e2z - e1z * e2y;
            double ny = e1z * e2x - e1x * e2z;
            double nz = e1x * e2y - e1y * e2x;
            double crossLen = Math.sqrt(nx * nx + ny * ny + nz * nz);
            double area = 0.5 * crossLen;
            if (area <= 1e-12) {
                continue;
            }
            double luma = LUMA_R * tri.er() + LUMA_G * tri.eg() + LUMA_B * tri.eb();
            double power = Math.PI * area * luma;
            if (power <= 1e-12) {
                continue;
            }

            valid.add(tri);
            areaList.add(area);
            normalList.add(new double[]{nx / crossLen, ny / crossLen, nz / crossLen});
            powerList.add(power);
            sumPower += power;
            sumArea += area;
            rgbFlux[0] += Math.PI * area * tri.er();
            rgbFlux[1] += Math.PI * area * tri.eg();
            rgbFlux[2] += Math.PI * area * tri.eb();
        }

        if (valid.isEmpty() || sumPower <= 0.0) {
            throw new IllegalArgumentException("Mindestens ein emittierendes Dreieck mit positiver Leistung nötig");
        }

        int n = valid.size();
        double[] areas = new double[n];
        double[] normals = new double[n * 3];
        double[] powers = new double[n];
        double[] scaled = new double[n];
        for (int i = 0; i < n; i++) {
            areas[i] = areaList.get(i);
            double[] nm = normalList.get(i);
            normals[i * 3] = nm[0];
            normals[i * 3 + 1] = nm[1];
            normals[i * 3 + 2] = nm[2];
            powers[i] = powerList.get(i);
            scaled[i] = (powers[i] / sumPower) * n;
        }

        // Vose-Alias-Tabellenaufbau in O(N).
        double[] prob = new double[n];
        int[] alias = new int[n];
        Deque<Integer> small = new ArrayDeque<>();
        Deque<Integer> large = new ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            if (scaled[i] < 1.0) {
                small.addLast(i);
            } else {
                large.addLast(i);
            }
        }
        while (!small.isEmpty() && !large.isEmpty()) {
            int s = small.removeFirst();
            int l = large.removeFirst();
            prob[s] = scaled[s];
            alias[s] = l;
            scaled[l] = (scaled[l] + scaled[s]) - 1.0;
            if (scaled[l] < 1.0) {
                small.addLast(l);
            } else {
                large.addLast(l);
            }
        }
        while (!large.isEmpty()) {
            int l = large.removeFirst();
            prob[l] = 1.0;
            alias[l] = l;
        }
        while (!small.isEmpty()) {
            int s = small.removeFirst();
            prob[s] = 1.0;
            alias[s] = s;
        }

        return new EmissiveMeshLightSampler(
                List.copyOf(valid), areas, normals, powers, prob, alias, sumPower, sumArea, rgbFlux);
    }

    /**
     * Baut einen {@code EmissiveMeshLightSampler} aus Positions- und Indexarrays mit einheitlicher Emission.
     *
     * @param positions XYZ-Positionen ({@code vertexCount * 3})
     * @param indices   Dreiecksindizes (durch 3 teilbar)
     * @param er        Strahldichte Rot
     * @param eg        Strahldichte Grün
     * @param eb        Strahldichte Blau
     * @return aufgebauter Sampler
     */
    public static EmissiveMeshLightSampler fromMesh(float[] positions, int[] indices, float er, float eg, float eb) {
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(indices, "indices");
        if (positions.length % 3 != 0 || indices.length % 3 != 0) {
            throw new IllegalArgumentException("Ungültige Mesh-Array-Längen");
        }
        List<EmissiveTriangle> tris = new ArrayList<>(indices.length / 3);
        for (int t = 0; t < indices.length; t += 3) {
            int i0 = indices[t] * 3;
            int i1 = indices[t + 1] * 3;
            int i2 = indices[t + 2] * 3;
            tris.add(new EmissiveTriangle(
                    positions[i0], positions[i0 + 1], positions[i0 + 2],
                    positions[i1], positions[i1 + 1], positions[i1 + 2],
                    positions[i2], positions[i2 + 1], positions[i2 + 2],
                    er, eg, eb));
        }
        return build(tris);
    }

    /**
     * Liefert die Anzahl der aktiven emittierenden Dreiecke.
     *
     * @return Dreiecksanzahl
     */
    public int triangleCount() {
        return triangles.size();
    }

    /**
     * Liefert die gesamte emittierende Oberfläche in {@code m^2}.
     *
     * @return Gesamtfläche
     */
    public double totalArea() {
        return totalArea;
    }

    /**
     * Liefert die gesamte abgestrahlte Luminanz-Leistung {@code sum(pi * A_i * L_i)}.
     *
     * @return Gesamtleistung
     */
    public double totalRadiantPower() {
        return totalPower;
    }

    /**
     * Liefert den gesamten abgestrahlten RGB-Strahlungsfluss {@code [Phi_R, Phi_G, Phi_B]}.
     *
     * @return Kopie des RGB-Fluss-Tripels
     */
    public double[] totalRgbFlux() {
        return totalRgbFlux.clone();
    }

    /**
     * Liefert die analytische Auswahlwahrscheinlichkeit des angegebenen Dreiecks.
     *
     * @param triangleIndex Dreiecksindex
     * @return Auswahlwahrscheinlichkeit in {@code (0, 1]}
     */
    public double triangleProbability(int triangleIndex) {
        return powers[triangleIndex] / totalPower;
    }

    /**
     * Zieht in {@code O(1)} ein Dreieck aus der Alias-Tabelle und einen gleichverteilten Punkt darauf.
     *
     * @param uTriangle Zufallszahl in {@code [0, 1)} für die Dreieckswahl
     * @param u1        Zufallszahl in {@code [0, 1)} für baryzentrische Koordinate 1
     * @param u2        Zufallszahl in {@code [0, 1)} für baryzentrische Koordinate 2
     * @return Oberflächensample samt exakter Flächen-PDF
     */
    public LightSample sample(double uTriangle, double u1, double u2) {
        double ut = clampUnit(uTriangle);
        double scaled = ut * triangles.size();
        int bucket = Math.min(triangles.size() - 1, (int) Math.floor(scaled));
        double frac = scaled - bucket;
        int triIndex = frac < probTable[bucket] ? bucket : aliasTable[bucket];

        double sq = Math.sqrt(clampUnit(u1));
        double b0 = 1.0 - sq;
        double b1 = clampUnit(u2) * sq;
        double b2 = 1.0 - b0 - b1;

        EmissiveTriangle tri = triangles.get(triIndex);
        double px = b0 * tri.x0() + b1 * tri.x1() + b2 * tri.x2();
        double py = b0 * tri.y0() + b1 * tri.y1() + b2 * tri.y2();
        double pz = b0 * tri.z0() + b1 * tri.z1() + b2 * tri.z2();
        double areaPdf = (powers[triIndex] / totalPower) / areas[triIndex];

        return new LightSample(
                triIndex,
                px, py, pz,
                normals[triIndex * 3], normals[triIndex * 3 + 1], normals[triIndex * 3 + 2],
                tri.er(), tri.eg(), tri.eb(),
                areaPdf);
    }

    private static double clampUnit(double value) {
        if (value <= 0.0) {
            return 0.0;
        }
        return value >= 1.0 ? Math.nextDown(1.0) : value;
    }
}
