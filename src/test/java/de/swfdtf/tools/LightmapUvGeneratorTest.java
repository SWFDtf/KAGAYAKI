package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für den Lightmap-UV-Unwrapper ({@code #4644}). */
class LightmapUvGeneratorTest {

    private static final int PADDING = 2;
    private static final double MAX_ANGLE = 45.0;
    private static List<LightmapTestMeshes.Named> typical;
    private static List<LightmapUvGenerator.Result> typicalResults;

    /** Entpackt die 100 Netze einmal (parallel) und teilt das Ergebnis zwischen den Tests. */
    private static synchronized void unwrapTypical() {
        if (typicalResults == null) {
            typical = LightmapTestMeshes.all();
            LightmapUvGenerator.Result[] out = new LightmapUvGenerator.Result[typical.size()];
            java.util.stream.IntStream.range(0, out.length).parallel().forEach(i -> out[i] = LightmapUvGenerator
                    .unwrap(typical.get(i).mesh(), new LightmapUvGenerator.Config(MAX_ANGLE, 1024, PADDING)));
            typicalResults = List.of(out);
        }
    }

    /** Unabhängige Überlappungsprüfung aller Dreiecke im Atlas (Texelkoordinaten, Durchdringung &gt; 1e-4 Texel). */
    private static int countOverlaps(LightmapUvGenerator.Result r) {
        int tris = r.indices().length / 3;
        double[] uv = new double[tris * 6];
        double[] minX = new double[tris];
        double[] maxX = new double[tris];
        for (int t = 0; t < tris; t++) {
            minX[t] = Double.POSITIVE_INFINITY;
            maxX[t] = Double.NEGATIVE_INFINITY;
            for (int c = 0; c < 3; c++) {
                int v = r.indices()[t * 3 + c];
                double x = r.lightmapUv()[v * 2] * r.atlasWidth();
                double y = r.lightmapUv()[v * 2 + 1] * r.atlasHeight();
                uv[t * 6 + c * 2] = x;
                uv[t * 6 + c * 2 + 1] = y;
                minX[t] = Math.min(minX[t], x);
                maxX[t] = Math.max(maxX[t], x);
            }
        }
        Integer[] order = new Integer[tris];
        for (int i = 0; i < tris; i++) {
            order[i] = i;
        }
        Arrays.sort(order, Comparator.comparingDouble(i -> minX[i]));
        int overlaps = 0;
        for (int a = 0; a < tris; a++) {
            int i = order[a];
            for (int b = a + 1; b < tris && minX[order[b]] <= maxX[i]; b++) {
                if (LightmapUvGenerator.trianglesPenetrate(uv, i, uv, order[b], 1e-4)) {
                    overlaps++;
                }
            }
        }
        return overlaps;
    }

    /** Kleinster euklidischer Abstand (Texel) zwischen Dreiecken verschiedener Charts. */
    private static double minChartDistance(LightmapUvGenerator.Result r) {
        int tris = r.indices().length / 3;
        int[] chartOf = new int[tris];
        for (LightmapUvGenerator.Chart c : r.charts()) {
            for (int t : c.triangles()) {
                chartOf[t] = c.id();
            }
        }
        double[] uv = new double[tris * 6];
        double[] minX = new double[tris];
        double[] maxX = new double[tris];
        for (int t = 0; t < tris; t++) {
            minX[t] = Double.POSITIVE_INFINITY;
            maxX[t] = Double.NEGATIVE_INFINITY;
            for (int c = 0; c < 3; c++) {
                int v = r.indices()[t * 3 + c];
                uv[t * 6 + c * 2] = r.lightmapUv()[v * 2] * r.atlasWidth();
                uv[t * 6 + c * 2 + 1] = r.lightmapUv()[v * 2 + 1] * r.atlasHeight();
                minX[t] = Math.min(minX[t], uv[t * 6 + c * 2]);
                maxX[t] = Math.max(maxX[t], uv[t * 6 + c * 2]);
            }
        }
        Integer[] order = new Integer[tris];
        for (int i = 0; i < tris; i++) {
            order[i] = i;
        }
        Arrays.sort(order, Comparator.comparingDouble(i -> minX[i]));
        double min = Double.POSITIVE_INFINITY;
        for (int a = 0; a < tris; a++) {
            int i = order[a];
            for (int b = a + 1; b < tris && minX[order[b]] <= maxX[i] + 4; b++) {
                int j = order[b];
                if (chartOf[i] == chartOf[j]) {
                    continue;
                }
                for (int e = 0; e < 3; e++) {
                    for (int f = 0; f < 3; f++) {
                        min = Math.min(min, segmentDistance(uv, i * 6 + e * 2, i * 6 + (e + 1) % 3 * 2,
                                uv, j * 6 + f * 2, j * 6 + (f + 1) % 3 * 2));
                    }
                }
            }
        }
        return min;
    }

    private static double pointSegment(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        double len2 = dx * dx + dy * dy;
        double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / len2));
        return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
    }

    /** Abstand zweier Strecken (kreuzungsfrei vorausgesetzt) als Minimum der vier Punkt-Strecken-Abstände. */
    private static double segmentDistance(double[] a, int a0, int a1, double[] b, int b0, int b1) {
        return Math.min(Math.min(pointSegment(a[a0], a[a0 + 1], b[b0], b[b0 + 1], b[b1], b[b1 + 1]),
                        pointSegment(a[a1], a[a1 + 1], b[b0], b[b0 + 1], b[b1], b[b1 + 1])),
                Math.min(pointSegment(b[b0], b[b0 + 1], a[a0], a[a0 + 1], a[a1], a[a1 + 1]),
                        pointSegment(b[b1], b[b1 + 1], a[a0], a[a0 + 1], a[a1], a[a1 + 1])));
    }

    private static double worldArea(LightmapUvGenerator.Mesh mesh, int t) {
        float[] p = mesh.positions();
        int[] ix = mesh.indices();
        double[] a = {p[ix[t * 3] * 3], p[ix[t * 3] * 3 + 1], p[ix[t * 3] * 3 + 2]};
        double[] b = {p[ix[t * 3 + 1] * 3] - a[0], p[ix[t * 3 + 1] * 3 + 1] - a[1], p[ix[t * 3 + 1] * 3 + 2] - a[2]};
        double[] c = {p[ix[t * 3 + 2] * 3] - a[0], p[ix[t * 3 + 2] * 3 + 1] - a[1], p[ix[t * 3 + 2] * 3 + 2] - a[2]};
        double x = b[1] * c[2] - b[2] * c[1];
        double y = b[2] * c[0] - b[0] * c[2];
        double z = b[0] * c[1] - b[1] * c[0];
        return 0.5 * Math.sqrt(x * x + y * y + z * z);
    }

    private static double[] faceNormal(LightmapUvGenerator.Mesh mesh, int t) {
        float[] p = mesh.positions();
        int[] ix = mesh.indices();
        double[] a = {p[ix[t * 3] * 3], p[ix[t * 3] * 3 + 1], p[ix[t * 3] * 3 + 2]};
        double[] b = {p[ix[t * 3 + 1] * 3] - a[0], p[ix[t * 3 + 1] * 3 + 1] - a[1], p[ix[t * 3 + 1] * 3 + 2] - a[2]};
        double[] c = {p[ix[t * 3 + 2] * 3] - a[0], p[ix[t * 3 + 2] * 3 + 1] - a[1], p[ix[t * 3 + 2] * 3 + 2] - a[2]};
        double x = b[1] * c[2] - b[2] * c[1];
        double y = b[2] * c[0] - b[0] * c[2];
        double z = b[0] * c[1] - b[1] * c[0];
        double len = Math.sqrt(x * x + y * y + z * z);
        return new double[] {x / len, y / len, z / len};
    }

    @Test
    void hundredMeshesUnwrapWithoutOverlapAndAboveSeventyPercentUtilization() {
        unwrapTypical();
        assertEquals(100, typical.size());
        double sum = 0;
        double min = 1;
        String worst = "";
        List<String> low = new ArrayList<>();
        for (int i = 0; i < typical.size(); i++) {
            LightmapUvGenerator.Result r = typicalResults.get(i);
            String name = typical.get(i).name();
            assertEquals(typical.get(i).mesh().indices().length, r.indices().length, name);
            assertEquals(0, countOverlaps(r), "Überlappung in " + name);
            if (r.utilization() <= 0.70) {
                low.add(String.format("%s=%.3f(%d charts)", name, r.utilization(), r.charts().size()));
            }
            sum += r.utilization();
            if (r.utilization() < min) {
                min = r.utilization();
                worst = name;
            }
        }
        System.out.printf("LightmapUv: 100 Netze, 0 Überlappungen, Auslastung min %.3f (%s) mittel %.3f%n", min, worst,
                sum / typical.size());
        assertTrue(low.isEmpty(), "Auslastung <= 70 %: " + low);
    }

    @Test
    void coneAndPyramidAndTorusStayOverlapFreeButAreNotClaimedAboveSeventyPercent() {
        List<LightmapTestMeshes.Named> hard = LightmapTestMeshes.hard();
        double min = 1;
        double sum = 0;
        for (LightmapTestMeshes.Named named : hard) {
            LightmapUvGenerator.Result r = LightmapUvGenerator.unwrap(named.mesh(),
                    new LightmapUvGenerator.Config(MAX_ANGLE, 1024, PADDING));
            assertEquals(0, countOverlaps(r), "Überlappung in " + named.name());
            assertTrue(minChartDistance(r) >= PADDING - 1e-3, named.name());
            // Untergrenze als Regressionsschutz, ausdrücklich unter dem 70-%-Kriterium
            assertTrue(r.utilization() > 0.55, named.name() + " Auslastung " + r.utilization());
            min = Math.min(min, r.utilization());
            sum += r.utilization();
        }
        System.out.printf(
                "LightmapUv (Kegel/Pyramiden/Tori, %d Netze, nicht Teil des Kriteriums): min %.3f mittel %.3f%n",
                hard.size(), min, sum / hard.size());
    }

    @Test
    void chartsKeepGutterAndStayInsideTheAtlas() {
        unwrapTypical();
        for (int index = 0; index < typical.size(); index++) {
            LightmapTestMeshes.Named named = typical.get(index);
            LightmapUvGenerator.Result r = typicalResults.get(index);
            for (int i = 0; i < r.lightmapUv().length; i++) {
                assertTrue(r.lightmapUv()[i] >= 0f && r.lightmapUv()[i] <= 1f, named.name());
            }
            List<LightmapUvGenerator.Chart> charts = r.charts();
            for (int a = 0; a < charts.size(); a++) {
                LightmapUvGenerator.Chart ca = charts.get(a);
                assertTrue(ca.x() >= PADDING / 2.0 - 1e-6 && ca.y() >= PADDING / 2.0 - 1e-6, named.name());
                assertTrue(ca.x() + ca.width() <= r.atlasWidth() - PADDING / 2.0 + 1e-6, named.name());
                assertTrue(ca.y() + ca.height() <= r.atlasHeight() - PADDING / 2.0 + 1e-6, named.name());
            }
            double gutter = minChartDistance(r);
            assertTrue(gutter >= PADDING - 1e-3, named.name() + ": Gutter " + gutter);
            // jedes Dreieck liegt im Rechteck seines Charts
            for (LightmapUvGenerator.Chart c : charts) {
                for (int t : c.triangles()) {
                    for (int corner = 0; corner < 3; corner++) {
                        int v = r.indices()[t * 3 + corner];
                        double x = r.lightmapUv()[v * 2] * r.atlasWidth();
                        double y = r.lightmapUv()[v * 2 + 1] * r.atlasHeight();
                        assertTrue(x >= c.x() - 1e-3 && x <= c.x() + c.width() + 1e-3
                                && y >= c.y() - 1e-3 && y <= c.y() + c.height() + 1e-3, named.name());
                    }
                }
            }
        }
    }

    @Test
    void texelDensityIsBalancedAcrossCharts() {
        unwrapTypical();
        for (int index = 0; index < typical.size(); index++) {
            LightmapTestMeshes.Named named = typical.get(index);
            LightmapUvGenerator.Mesh mesh = named.mesh();
            LightmapUvGenerator.Result r = typicalResults.get(index);
            double expected = r.texelsPerUnit() * r.texelsPerUnit();
            for (LightmapUvGenerator.Chart c : r.charts()) {
                double world = 0;
                double texel = 0;
                for (int t : c.triangles()) {
                    world += worldArea(mesh, t);
                    double[] uv = new double[6];
                    for (int k = 0; k < 3; k++) {
                        int v = r.indices()[t * 3 + k];
                        uv[k * 2] = r.lightmapUv()[v * 2] * r.atlasWidth();
                        uv[k * 2 + 1] = r.lightmapUv()[v * 2 + 1] * r.atlasHeight();
                    }
                    texel += Math.abs(0.5 * ((uv[2] - uv[0]) * (uv[5] - uv[1]) - (uv[4] - uv[0]) * (uv[3] - uv[1])));
                }
                assertEquals(expected, texel / world, expected * 2e-3, named.name() + " Chart " + c.id());
            }
        }
    }

    @Test
    void chartsRespectTheNormalAngleAndCoverEveryTriangleOnce() {
        double cos2 = Math.cos(Math.toRadians(90.0));
        unwrapTypical();
        for (int index = 0; index < typical.size(); index++) {
            LightmapTestMeshes.Named named = typical.get(index);
            LightmapUvGenerator.Mesh mesh = named.mesh();
            LightmapUvGenerator.Result r = typicalResults.get(index);
            Set<Integer> seen = new HashSet<>();
            List<Integer> all = new ArrayList<>();
            for (LightmapUvGenerator.Chart c : r.charts()) {
                for (int t : c.triangles()) {
                    assertTrue(seen.add(t), named.name() + ": Dreieck doppelt " + t);
                    all.add(t);
                }
                // alle Dreiecke liegen höchstens 45° vom Start-Dreieck entfernt, also paarweise höchstens 90°
                for (int a : c.triangles()) {
                    for (int b : c.triangles()) {
                        double[] na = faceNormal(mesh, a);
                        double[] nb = faceNormal(mesh, b);
                        assertTrue(na[0] * nb[0] + na[1] * nb[1] + na[2] * nb[2] >= cos2 - 1e-9, named.name());
                    }
                }
            }
            assertEquals(mesh.triangleCount(), all.size(), named.name());
        }
    }

    @Test
    void boxSplitsIntoSixFlatChartsAndAFlatPlaneStaysOneChart() {
        LightmapUvGenerator.Result box = LightmapUvGenerator.unwrap(LightmapTestMeshes.box(1, 2, 3, 1),
                LightmapUvGenerator.Config.defaults());
        assertEquals(6, box.charts().size());
        LightmapUvGenerator.Result plane = LightmapUvGenerator.unwrap(
                LightmapTestMeshes.terrain(8, 0.0, new java.util.Random(1)),
                LightmapUvGenerator.Config.defaults());
        assertEquals(1, plane.charts().size());
        assertEquals(0, countOverlaps(plane));
    }

    @Test
    void sourceVertexMapsToTheOriginalPositions() {
        LightmapUvGenerator.Mesh mesh = LightmapTestMeshes.box(1, 2, 3, 2);
        LightmapUvGenerator.Result r = LightmapUvGenerator.unwrap(mesh, LightmapUvGenerator.Config.defaults());
        for (int v = 0; v < r.sourceVertex().length; v++) {
            for (int k = 0; k < 3; k++) {
                assertEquals(mesh.positions()[r.sourceVertex()[v] * 3 + k], r.positions()[v * 3 + k]);
            }
        }
    }
}
