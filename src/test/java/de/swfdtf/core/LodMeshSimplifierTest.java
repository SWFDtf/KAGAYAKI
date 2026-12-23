package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link LodMeshSimplifier} ({@code #1709}). */
class LodMeshSimplifierTest {

    private static final int ROWS = 12;
    private static final int COLS = 48;

    /** Zylinder mit UV-Naht: Spalte {@code COLS} dupliziert Spalte 0 (gleiche Position, andere UV). */
    private static Mesh cylinder(int materialSplitColumn) {
        int vertsPerRow = COLS + 1;
        float[] positions = new float[(ROWS + 1) * vertsPerRow * 3];
        float[] uvs = new float[(ROWS + 1) * vertsPerRow * 2];
        for (int i = 0; i <= ROWS; i++) {
            for (int j = 0; j <= COLS; j++) {
                int idx = i * vertsPerRow + j;
                double angle = 2 * Math.PI * j / COLS;
                positions[idx * 3] = (float) Math.cos(angle);
                positions[idx * 3 + 1] = i * 0.1f;
                positions[idx * 3 + 2] = (float) Math.sin(angle);
                uvs[idx * 2] = (float) j / COLS;
                uvs[idx * 2 + 1] = (float) i / ROWS;
            }
        }
        int triangles = ROWS * COLS * 2;
        int[] indices = new int[triangles * 3];
        int[] materials = new int[triangles];
        int t = 0;
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < COLS; j++) {
                int a = i * vertsPerRow + j;
                int b = a + 1;
                int c = a + vertsPerRow;
                int d = c + 1;
                int material = j < materialSplitColumn ? 0 : 1;
                indices[t * 3] = a;
                indices[t * 3 + 1] = b;
                indices[t * 3 + 2] = c;
                materials[t++] = material;
                indices[t * 3] = b;
                indices[t * 3 + 1] = d;
                indices[t * 3 + 2] = c;
                materials[t++] = material;
            }
        }
        return new Mesh(positions, uvs, indices, materials);
    }

    @Test
    void reachesQuarterTriangleCountWithoutChangingBoundaryOrCreatingCracks() {
        Mesh input = cylinder(COLS);
        LodMeshSimplifier.Result out = LodMeshSimplifier.simplify(input.positions, input.uvs, input.indices,
                input.materials, 0.25, 1.0);

        int triangles = out.indices().length / 3;
        assertTrue(triangles <= input.materials.length * 0.25 + 1, "Dreiecke: " + triangles);
        assertTrue(triangles >= input.materials.length * 0.20, "Ziel zu aggressiv erreicht: " + triangles);
        assertEquals(boundaryKeys(input.indices, input.positions, input.uvs),
                boundaryKeys(out.indices(), out.positions(), out.uvs()), "Randkanten verändert");
        assertEquals(0, nonManifoldEdges(out.indices()), "Risse oder Nicht-Mannigfaltigkeit");
    }

    @Test
    void outputUvsAreOriginalUvsAndNoTriangleFlipsInUvSpace() {
        Mesh input = cylinder(COLS);
        LodMeshSimplifier.Result out = LodMeshSimplifier.simplify(input.positions, input.uvs, input.indices,
                input.materials, 0.25, 1.0);

        Set<Long> original = new HashSet<>();
        for (int i = 0; i < input.uvs.length; i += 2) {
            original.add(uvKey(input.uvs[i], input.uvs[i + 1]));
        }
        for (int i = 0; i < out.uvs().length; i += 2) {
            assertTrue(original.contains(uvKey(out.uvs()[i], out.uvs()[i + 1])), "interpolierte UV");
        }
        double sign = Math.signum(uvArea(out, 0));
        for (int t = 0; t < out.indices().length / 3; t++) {
            assertEquals(sign, Math.signum(uvArea(out, t)), "UV-Umklappung bei Dreieck " + t);
        }
    }

    @Test
    void materialBoundaryStaysAndBothMaterialsRemain() {
        Mesh input = cylinder(COLS / 2);
        LodMeshSimplifier.Result out = LodMeshSimplifier.simplify(input.positions, input.uvs, input.indices,
                input.materials, 0.25, 1.0);

        Set<Integer> materials = new HashSet<>();
        for (int m : out.materials()) {
            materials.add(m);
        }
        assertEquals(Set.of(0, 1), materials);
        assertEquals(boundaryKeys(input.indices, input.positions, input.uvs),
                boundaryKeys(out.indices(), out.positions(), out.uvs()));
    }

    @Test
    void tightUvLimitStillReducesAndKeepsBoundaryAndNoCracks() {
        Mesh input = cylinder(COLS);
        LodMeshSimplifier.Result out = LodMeshSimplifier.simplify(input.positions, input.uvs, input.indices,
                input.materials, 0.25, 0.05);

        int triangles = out.indices().length / 3;
        System.out.printf("LOD mit maxUvStep 0,05: %d von %d Dreiecken (%.1f %%)%n", triangles,
                input.materials.length, 100.0 * triangles / input.materials.length);
        assertTrue(triangles < input.materials.length * 0.75, "Dreiecke: " + triangles);
        assertEquals(boundaryKeys(input.indices, input.positions, input.uvs),
                boundaryKeys(out.indices(), out.positions(), out.uvs()));
        assertEquals(0, nonManifoldEdges(out.indices()));
    }

    @Test
    void uvLimitZeroKeepsEveryTriangleBecauseNoEdgeHasEqualUv() {
        Mesh input = cylinder(COLS);
        LodMeshSimplifier.Result out = LodMeshSimplifier.simplify(input.positions, input.uvs, input.indices,
                input.materials, 0.25, 0.0);

        assertEquals(input.materials.length, out.indices().length / 3);
    }

    @Test
    void resultIsDeterministic() {
        Mesh input = cylinder(COLS);
        LodMeshSimplifier.Result first = LodMeshSimplifier.simplify(input.positions, input.uvs, input.indices,
                input.materials, 0.25, 1.0);
        LodMeshSimplifier.Result second = LodMeshSimplifier.simplify(input.positions, input.uvs, input.indices,
                input.materials, 0.25, 1.0);

        assertArrayEquals(first.indices(), second.indices());
        assertArrayEquals(first.positions(), second.positions());
        assertArrayEquals(first.uvs(), second.uvs());
    }

    @Test
    void invalidArgumentsAreRejected() {
        Mesh input = cylinder(COLS);
        assertThrows(IllegalArgumentException.class,
                () -> LodMeshSimplifier.simplify(input.positions, input.uvs, input.indices, input.materials, 0.0,
                        1.0));
        assertThrows(IllegalArgumentException.class,
                () -> LodMeshSimplifier.simplify(input.positions, input.uvs, input.indices, input.materials, 0.5,
                        -1.0));
    }

    private static double uvArea(LodMeshSimplifier.Result out, int t) {
        int a = out.indices()[t * 3];
        int b = out.indices()[t * 3 + 1];
        int c = out.indices()[t * 3 + 2];
        float[] uv = out.uvs();
        return (uv[b * 2] - uv[a * 2]) * (uv[c * 2 + 1] - uv[a * 2 + 1])
                - (uv[c * 2] - uv[a * 2]) * (uv[b * 2 + 1] - uv[a * 2 + 1]);
    }

    private static long uvKey(float u, float v) {
        return ((long) Float.floatToRawIntBits(u) << 32) ^ (Float.floatToRawIntBits(v) & 0xFFFFFFFFL);
    }

    /** Randkanten als Mengen von Vertex-Identitäten (Position und UV); Kanten mit genau einem Dreieck. */
    private static Set<String> boundaryKeys(int[] indices, float[] positions, float[] uvs) {
        Map<String, Integer> counts = new HashMap<>();
        for (int t = 0; t < indices.length / 3; t++) {
            for (int c = 0; c < 3; c++) {
                String a = vertexKey(indices[t * 3 + c], positions, uvs);
                String b = vertexKey(indices[t * 3 + (c + 1) % 3], positions, uvs);
                String key = a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
                counts.merge(key, 1, Integer::sum);
            }
        }
        Set<String> boundary = new HashSet<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() == 1) {
                boundary.add(entry.getKey());
            }
        }
        return boundary;
    }

    private static int nonManifoldEdges(int[] indices) {
        Map<Long, Integer> counts = new HashMap<>();
        for (int t = 0; t < indices.length / 3; t++) {
            for (int c = 0; c < 3; c++) {
                int a = indices[t * 3 + c];
                int b = indices[t * 3 + (c + 1) % 3];
                counts.merge(((long) Math.min(a, b) << 32) | Math.max(a, b), 1, Integer::sum);
            }
        }
        int bad = 0;
        for (int count : counts.values()) {
            if (count > 2) {
                bad++;
            }
        }
        return bad;
    }

    private static String vertexKey(int vertex, float[] positions, float[] uvs) {
        return positions[vertex * 3] + "," + positions[vertex * 3 + 1] + "," + positions[vertex * 3 + 2] + ";"
                + uvs[vertex * 2] + "," + uvs[vertex * 2 + 1];
    }

    private record Mesh(float[] positions, float[] uvs, int[] indices, int[] materials) {
    }
}
