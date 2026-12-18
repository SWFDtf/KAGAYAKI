package de.swfdtf.tools;

import de.swfdtf.tools.SplineRoadTool.Config;
import de.swfdtf.tools.SplineRoadTool.Mesh;
import de.swfdtf.tools.SplineRoadTool.Road;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3847}: Eine 500 m lange Spline-Straße erzeugt ein knickfreies Mesh mit gleichmäßiger Textur-Dichte
 * und sauberer Böschungs-Anpassung ans Terrain; dazu Terrain-Ebnung, Splatmap-Spuren und der Spline-Editor.
 */
class SplineRoadToolTest {

    private static final int N = 1025;
    private static final double SPACING = 0.75;
    private static final double RANGE = 100.0;
    private static final double QUANTUM = RANGE / 65535.0;

    private static TerrainSculptor hills() {
        TerrainSculptor t = new TerrainSculptor(N, N, SPACING, RANGE);
        for (int z = 0; z < N; z++) {
            for (int x = 0; x < N; x++) {
                double wx = x * SPACING;
                double wz = z * SPACING;
                double h = 40.0 + 9.0 * Math.sin(wx * 0.02) + 7.0 * Math.cos(wz * 0.027)
                        + 5.0 * Math.sin((wx + wz) * 0.015);
                t.setHeight16(x, z, (int) Math.round(h / QUANTUM));
            }
        }
        t.rebuildNormals();
        return t;
    }

    private static RoadSplineEditor road500(RoadSplineEditor.Mode mode) {
        double lo = 0.0;
        double hi = 200.0;
        for (int i = 0; i < 60; i++) {
            double mid = 0.5 * (lo + hi);
            if (build(mode, mid).length() < 500.0) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return build(mode, 0.5 * (lo + hi));
    }

    private static RoadSplineEditor build(RoadSplineEditor.Mode mode, double amplitude) {
        RoadSplineEditor e = new RoadSplineEditor(mode);
        for (int k = 0; k <= 6; k++) {
            e.addPoint(40.0 + 80.0 * k, 384.0 + amplitude * Math.sin(k * 0.7));
        }
        return e;
    }

    /** Die ausgelieferten Standardwerte werden geprüft, nicht eine handoptimierte Konfiguration. */
    private static Config testConfig() {
        return Config.countryRoad();
    }

    private static int[] heights(TerrainSculptor t) {
        int[] out = new int[N * N];
        for (int z = 0; z < N; z++) {
            for (int x = 0; x < N; x++) {
                out[z * N + x] = t.height16(x, z);
            }
        }
        return out;
    }

    private static double angleDeg(double[] a, double[] b) {
        double dot = a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
        double la = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        double lb = Math.sqrt(b[0] * b[0] + b[1] * b[1] + b[2] * b[2]);
        return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot / (la * lb)))));
    }

    private static double[] faceNormal(float[] p, int a, int b, int c) {
        double e1x = p[3 * b] - p[3 * a];
        double e1y = p[3 * b + 1] - p[3 * a + 1];
        double e1z = p[3 * b + 2] - p[3 * a + 2];
        double e2x = p[3 * c] - p[3 * a];
        double e2y = p[3 * c + 1] - p[3 * a + 1];
        double e2z = p[3 * c + 2] - p[3 * a + 2];
        return new double[] {e1y * e2z - e1z * e2y, e1z * e2x - e1x * e2z, e1x * e2y - e1y * e2x};
    }

    @Test
    void a500MeterSplineRoadGivesAKinkFreeMeshWithUniformTextureDensityAndCleanEmbankments() {
        RoadSplineEditor editor = road500(RoadSplineEditor.Mode.CATMULL_ROM);
        assertEquals(500.0, editor.length(), 0.01, "Straße ist 500 m lang");
        TerrainSculptor terrain = hills();
        int[] original = heights(terrain);
        Config cfg = testConfig();
        byte[] splat = new byte[4 * N * N];
        for (int i = 0; i < N * N; i++) {
            splat[4 * i] = (byte) 255; // Schicht 0 = Gras überall
        }

        Road road = SplineRoadTool.carve(editor, terrain, 0.0, 0.0, 0.0, cfg, splat);
        Mesh mesh = road.mesh();

        assertEquals(500.0, road.length(), 0.01);
        assertTrue(mesh.rows() >= 251 && mesh.rows() <= 252, "Stationen alle 2 m: " + mesh.rows());
        assertEquals(5, mesh.columns());

        // --- knickfrei: Mittellinie (3D-Richtungswechsel je Station) und Quer-Normalen benachbarter Reihen ---
        int cols = mesh.columns();
        int mid = cols / 2;
        double maxTurn = 0.0;
        double maxVertical = 0.0;
        for (int i = 1; i < mesh.rows() - 1; i++) {
            double[] d0 = dir(mesh, i - 1, i, mid);
            double[] d1 = dir(mesh, i, i + 1, mid);
            maxTurn = Math.max(maxTurn, angleDeg(d0, d1));
            maxVertical = Math.max(maxVertical, Math.abs(Math.toDegrees(Math.atan2(d1[1], Math.hypot(d1[0], d1[2])))
                    - Math.toDegrees(Math.atan2(d0[1], Math.hypot(d0[0], d0[2])))));
        }
        double maxNormalJump = 0.0;
        for (int i = 0; i + 2 < mesh.rows(); i++) {
            for (int j = 0; j + 1 < cols; j++) {
                maxNormalJump = Math.max(maxNormalJump, angleDeg(quadNormal(mesh, i, j), quadNormal(mesh, i + 1, j)));
            }
        }
        System.out.printf("[#3847] Mesh: max. Richtungswechsel %.3f Grad, max. Steigungswechsel %.3f Grad,"
                + " max. Normalensprung %.3f Grad%n", maxTurn, maxVertical, maxNormalJump);
        assertTrue(maxTurn < 1.5, "Richtungswechsel " + maxTurn);
        assertTrue(maxVertical < 1.0, "Steigungswechsel " + maxVertical);
        assertTrue(maxNormalJump < 1.5, "Normalensprung " + maxNormalJump);
        for (int t = 0; t < mesh.indices().length; t += 3) {
            double[] n = faceNormal(mesh.positions(), mesh.indices()[t], mesh.indices()[t + 1], mesh.indices()[t + 2]);
            assertTrue(n[1] > 0.0, "Dreieck " + t / 3 + " zeigt nach unten");
        }

        // --- gleichmäßige Textur-Dichte ---
        double expected = 1.0 / (2.0 * cfg.halfWidth() * cfg.tileLength());
        double minRatio = Double.MAX_VALUE;
        double maxRatio = 0.0;
        double cumulative = 0.0;
        for (int i = 0; i < mesh.rows(); i++) {
            if (i > 0) {
                cumulative += dist3(mesh, (i - 1) * cols + mid, i * cols + mid);
            }
            assertEquals(cumulative / cfg.tileLength(), mesh.uvs()[2 * (i * cols + mid) + 1], 1e-3,
                    "v = Bogenlänge der Mittellinie / Kachellänge, Reihe " + i);
            for (int j = 0; j < cols; j++) {
                assertEquals((double) j / (cols - 1), mesh.uvs()[2 * (i * cols + j)], 1e-6);
            }
            if (i + 1 < mesh.rows()) {
                for (int j = 0; j + 1 < cols; j++) {
                    double ratio = quadDensity(mesh, i, j) / expected;
                    minRatio = Math.min(minRatio, ratio);
                    maxRatio = Math.max(maxRatio, ratio);
                }
            }
        }
        System.out.printf("[#3847] Texel-Dichte relativ zur Sollwert: %.4f bis %.4f%n", minRatio, maxRatio);
        assertTrue(minRatio > 0.95 && maxRatio < 1.05, "Dichte " + minRatio + " .. " + maxRatio);

        // --- Fahrbahn bündig auf dem geebneten Terrain (Mesh liegt surfaceLift über der Heightmap) ---
        PrefabStampTool.Surface ground = PrefabStampTool.terrain(terrain, 0.0, 0.0, 0.0);
        double minGap = Double.MAX_VALUE;
        double maxGap = -Double.MAX_VALUE;
        for (int v = 0; v < mesh.rows() * cols; v++) {
            double x = mesh.positions()[3 * v];
            double z = mesh.positions()[3 * v + 2];
            double terrainY = ground.hitDown(x, z).point().y();
            double gap = mesh.positions()[3 * v + 1] - terrainY;
            minGap = Math.min(minGap, gap);
            maxGap = Math.max(maxGap, gap);
        }
        System.out.printf("[#3847] Mesh minus Terrain (vorzeichenbehaftet): %.2f mm bis %.2f mm (Lift %.0f mm)%n",
                minGap * 1000.0, maxGap * 1000.0, cfg.surfaceLift() * 1000.0);
        assertTrue(minGap >= 0.0, "Terrain ragt durch die Fahrbahn: " + minGap);
        assertTrue(maxGap < 0.02 + cfg.surfaceLift(), "Mesh schwebt über dem Terrain: " + maxGap);

        // --- Böschung: stetiger Übergang, keine Stufen, Neigung höchstens batter + Gefälle ---
        Report report = new Report(road, terrain, original);
        System.out.printf("[#3847] Carving: %d Texel geändert, %d ungeschlossen; Einschnitt %d, Damm %d Texel;"
                + " größter Neigungsüberschuss %.3f Quanten%n", road.report().changedTexels(),
                road.report().unclosedTexels(), report.cut, report.fill, report.maxExcess);
        assertTrue(road.report().changedTexels() > 5000);
        assertEquals(0, road.report().unclosedTexels(), "Böschung erreicht überall das Terrain");
        assertTrue(report.cut > 1000 && report.fill > 1000, "Einschnitt und Damm treten auf");
        assertTrue(report.maxExcess <= 2.5, "Neigungsüberschuss " + report.maxExcess + " Quanten");
        assertEquals(0, report.changedOutsideRect, "außerhalb des Carving-Rechtecks bleibt alles unverändert");

        // --- Splatmap: Straße und Spurrillen gemalt, Summe bleibt 255, weit weg Gras ---
        int half = mesh.rows() / 2;
        double cx = road.stationX()[half];
        double cz = road.stationZ()[half];
        int[] center = splatAt(splat, cx, cz);
        assertEquals(255, center[0] + center[1] + center[2] + center[3]);
        assertTrue(center[3] >= 250, "Straßenschicht in der Mitte: " + Arrays.toString(center));
        int rutTexels = 0;
        for (int i = 0; i < N * N; i++) {
            if ((splat[4 * i + 2] & 0xFF) >= 128) {
                rutTexels++;
            }
        }
        assertTrue(rutTexels > 100, "Spurrillen gemalt: " + rutTexels + " Texel");
        assertArrayEquals(new int[] {255, 0, 0, 0}, splatAt(splat, 760.0, 20.0), "weit entfernt unverändert Gras");
        for (int i = 0; i < N * N; i++) {
            int sum = (splat[4 * i] & 0xFF) + (splat[4 * i + 1] & 0xFF) + (splat[4 * i + 2] & 0xFF)
                    + (splat[4 * i + 3] & 0xFF);
            assertTrue(sum >= 254 && sum <= 256, "Gewichtssumme " + sum + " bei Texel " + i);
        }

        // --- Normalmap wurde mitgeführt ---
        float[] samples = new float[N * N];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = (terrain.height16(i % N, i / N)) / 65535f;
        }
        assertArrayEquals(de.swfdtf.graphics.HeightmapNormals.bake(
                new de.swfdtf.graphics.HeightGrid(N, N, samples, true), SPACING, RANGE)[0], terrain.normals());
    }

    private static double[] dir(Mesh m, int a, int b, int col) {
        int cols = m.columns();
        int va = a * cols + col;
        int vb = b * cols + col;
        float[] p = m.positions();
        return new double[] {p[3 * vb] - p[3 * va], p[3 * vb + 1] - p[3 * va + 1], p[3 * vb + 2] - p[3 * va + 2]};
    }

    private static double dist3(Mesh m, int va, int vb) {
        float[] p = m.positions();
        return Math.sqrt(sq(p[3 * vb] - p[3 * va]) + sq(p[3 * vb + 1] - p[3 * va + 1])
                + sq(p[3 * vb + 2] - p[3 * va + 2]));
    }

    private static double sq(double v) {
        return v * v;
    }

    private static double[] quadNormal(Mesh m, int row, int col) {
        int cols = m.columns();
        int a = row * cols + col;
        return faceNormal(m.positions(), a, a + cols, a + 1);
    }

    /** UV-Fläche geteilt durch Weltfläche eines Quads (zwei Dreiecke). */
    private static double quadDensity(Mesh m, int row, int col) {
        int cols = m.columns();
        int a = row * cols + col;
        int b = a + 1;
        int c = a + cols;
        int d = c + 1;
        double world = 0.5 * (len(faceNormal(m.positions(), a, c, b)) + len(faceNormal(m.positions(), b, c, d)));
        double uv = 0.5 * (Math.abs(cross2(m.uvs(), a, c, b)) + Math.abs(cross2(m.uvs(), b, c, d)));
        return uv / world;
    }

    private static double len(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    private static double cross2(float[] uv, int a, int b, int c) {
        double e1u = uv[2 * b] - uv[2 * a];
        double e1v = uv[2 * b + 1] - uv[2 * a + 1];
        double e2u = uv[2 * c] - uv[2 * a];
        double e2v = uv[2 * c + 1] - uv[2 * a + 1];
        return e1u * e2v - e1v * e2u;
    }

    private static int[] splatAt(byte[] splat, double x, double z) {
        int tx = (int) Math.round(x / SPACING);
        int tz = (int) Math.round(z / SPACING);
        int o = 4 * (tz * N + tx);
        return new int[] {splat[o] & 0xFF, splat[o + 1] & 0xFF, splat[o + 2] & 0xFF, splat[o + 3] & 0xFF};
    }

    /** Auswertung des Carvings gegen den Zustand vor dem Eingriff. */
    private static final class Report {
        int cut;
        int fill;
        int changedOutsideRect;
        double maxExcess;

        Report(Road road, TerrainSculptor after, int[] before) {
            SplineRoadTool.Report r = road.report();
            double bound = (2.0 / 3.0 + 0.12) * SPACING / QUANTUM;
            for (int z = 0; z < N; z++) {
                for (int x = 0; x < N; x++) {
                    int idx = z * N + x;
                    int now = after.height16(x, z);
                    boolean inside = x >= r.x0() && x < r.x0() + r.w() && z >= r.z0() && z < r.z0() + r.h();
                    if (!inside && now != before[idx]) {
                        changedOutsideRect++;
                    }
                    double diff = (now - before[idx]) * QUANTUM;
                    if (diff < -0.5) {
                        cut++;
                    } else if (diff > 0.5) {
                        fill++;
                    }
                    if (x + 1 < N) {
                        maxExcess = Math.max(maxExcess, excess(after, before, idx, idx + 1, x + 1, z, bound));
                    }
                    if (z + 1 < N) {
                        maxExcess = Math.max(maxExcess, excess(after, before, idx, idx + N, x, z + 1, bound));
                    }
                }
            }
        }

        private static double excess(TerrainSculptor after, int[] before, int a, int b, int bx, int bz,
                                     double bound) {
            int ax = a % N;
            int az = a / N;
            double carved = Math.abs(after.height16(bx, bz) - after.height16(ax, az));
            double orig = Math.abs(before[b] - before[a]);
            return carved - Math.max(orig, bound);
        }
    }

    @Test
    void hermiteRoadWithExplicitTangentsAndEditorOperationsWork() {
        RoadSplineEditor e = new RoadSplineEditor(RoadSplineEditor.Mode.HERMITE);
        e.addPoint(100.0, 200.0);
        e.addPoint(250.0, 260.0);
        e.addPoint(400.0, 200.0);
        e.setTangent(1, 150.0, 0.0);
        var spline = e.build();
        double[] p = new double[2];
        spline.point(1.0, p);
        assertArrayEquals(new double[] {250.0, 260.0}, p, 1e-9, "Hermite läuft durch die Stützpunkte");
        spline.derivative(1.0, p);
        assertArrayEquals(new double[] {150.0, 0.0}, p, 1e-9, "eigene Tangente wirkt");

        double before = e.length();
        e.movePoint(1, 250.0, 330.0);
        assertTrue(e.length() > before, "verschobener Punkt verlängert die Kurve");
        e.insertPoint(1, 170.0, 250.0);
        assertEquals(4, e.pointCount());
        e.removePoint(1);
        assertEquals(3, e.pointCount());
        assertEquals(250.0, e.x(1));
        assertThrows(IllegalStateException.class,
                () -> new RoadSplineEditor(RoadSplineEditor.Mode.CATMULL_ROM).setTangent(0, 1.0, 0.0));

        TerrainSculptor terrain = hills();
        Road road = SplineRoadTool.carve(e, terrain, 0.0, 0.0, 0.0, testConfig(), null);
        assertEquals(e.length(), road.length(), 1e-6);
        assertEquals(0, road.report().unclosedTexels());
        assertTrue(road.report().changedTexels() > 1000);
    }

    @Test
    void routesLeavingTheTerrainAreRejected() {
        RoadSplineEditor e = new RoadSplineEditor(RoadSplineEditor.Mode.CATMULL_ROM);
        e.addPoint(10.0, 10.0);
        e.addPoint(2000.0, 10.0);
        assertThrows(IllegalArgumentException.class,
                () -> SplineRoadTool.carve(e, hills(), 0.0, 0.0, 0.0, testConfig(), null));
        assertThrows(IllegalArgumentException.class, () -> SplineRoadTool.carve(e, hills(), 0.0, 0.0, 0.0,
                testConfig(), new byte[3]));
    }
}
