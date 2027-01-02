package de.swfdtf.tools;

import de.swfdtf.tools.MeshletBuilder.BoundingSphere;
import de.swfdtf.tools.MeshletBuilder.Meshlet;
import de.swfdtf.tools.MeshletBuilder.MeshletData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4653}: {@link MeshletBuilder} zerlegt Meshes gierig in Meshlets mit Bounding-Sphere
 * und Normalenkegel, erreicht eine mittlere Dreiecksauslastung über 90 % und speichert/lädt verlustfrei im
 * {@code .kagmesh}-Format.
 */
class MeshletBuilderTest {

    @Test
    void greedyMeshletBuilderExceedsNinetyPercentTriangleUtilizationAndPersistsKagmesh(@TempDir Path tempDir)
            throws Exception {
        // 40x40-Gitter = 3200 Dreiecke, 1681 geteilte Vertices (leicht gewölbte Oberfläche).
        int grid = 40;
        int vertSide = grid + 1;
        float[] positions = new float[vertSide * vertSide * 3];
        for (int z = 0; z < vertSide; z++) {
            for (int x = 0; x < vertSide; x++) {
                int idx = (z * vertSide + x) * 3;
                float fx = (x - grid * 0.5f) * 0.25f;
                float fz = (z - grid * 0.5f) * 0.25f;
                positions[idx] = fx;
                positions[idx + 1] = 0.02f * (fx * fx + fz * fz);
                positions[idx + 2] = fz;
            }
        }
        int[] indices = new int[grid * grid * 6];
        int cursor = 0;
        for (int z = 0; z < grid; z++) {
            for (int x = 0; x < grid; x++) {
                int v00 = z * vertSide + x;
                int v10 = v00 + 1;
                int v01 = v00 + vertSide;
                int v11 = v01 + 1;
                // Gegenuhrzeigersinn von oben (+Y).
                indices[cursor++] = v00;
                indices[cursor++] = v01;
                indices[cursor++] = v10;
                indices[cursor++] = v10;
                indices[cursor++] = v01;
                indices[cursor++] = v11;
            }
        }

        // Standardgrenzen (64 Vertices / 64 Dreiecke).
        MeshletData data64 = MeshletBuilder.build("terrain_patch", positions, indices);
        assertEquals(grid * grid * 2, data64.totalTriangles());
        assertTrue(data64.meanTriangleUtilization() > 0.90,
                "Mittlere Dreiecksauslastung (64/64) muss > 90 % sein, war "
                        + (data64.meanTriangleUtilization() * 100.0) + " %");

        // Große Meshlets (128 Vertices / 124 Dreiecke).
        MeshletData data124 = MeshletBuilder.build("terrain_patch_124", positions, indices, 128, 124);
        assertEquals(grid * grid * 2, data124.totalTriangles());
        assertTrue(data124.meanTriangleUtilization() > 0.90,
                "Mittlere Dreiecksauslastung (128/124) muss > 90 % sein, war "
                        + (data124.meanTriangleUtilization() * 100.0) + " %");

        // Bounding-Spheres müssen alle Meshlet-Vertices umschließen; Normalenkegel cullt von unten, nicht von oben.
        int[] mv = data64.meshletVertices();
        for (Meshlet m : data64.meshlets()) {
            assertTrue(m.vertexCount() <= 64);
            assertTrue(m.triangleCount() <= 64);
            BoundingSphere s = m.bounds();
            for (int i = 0; i < m.vertexCount(); i++) {
                int gv = mv[m.vertexOffset() + i];
                float dx = positions[gv * 3] - s.centerX();
                float dy = positions[gv * 3 + 1] - s.centerY();
                float dz = positions[gv * 3 + 2] - s.centerZ();
                float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                assertTrue(dist <= s.radius() + 1e-4f, "Vertex außerhalb Bounding-Sphere");
            }
            // Kamera weit über der Fläche (+Y): Vorderseite sichtbar -> nicht gecullt.
            assertFalse(m.cone().isBackfacing(s.centerX(), s.centerY() + 100.0f, s.centerZ()));
            // Kamera weit unter der Fläche (-Y): Rückseite -> konservativ gecullt.
            assertTrue(m.cone().isBackfacing(s.centerX(), s.centerY() - 100.0f, s.centerZ()));
        }

        // .kagmesh-Binärdatei schreiben, zurücklesen und Gleichheit prüfen.
        Path file = tempDir.resolve("terrain_patch.kagmesh");
        data64.write(file);
        MeshletData reloaded = MeshletBuilder.read(file);

        assertEquals(data64.name(), reloaded.name());
        assertEquals(data64.maxVertices(), reloaded.maxVertices());
        assertEquals(data64.maxTriangles(), reloaded.maxTriangles());
        assertArrayEquals(data64.positions(), reloaded.positions());
        assertArrayEquals(data64.meshletVertices(), reloaded.meshletVertices());
        assertArrayEquals(data64.meshletTriangles(), reloaded.meshletTriangles());
        assertEquals(data64.meshlets(), reloaded.meshlets());
    }

    @Test
    void rejectsInvalidKagmeshHeader() {
        assertThrows(IllegalArgumentException.class, () -> MeshletBuilder.fromBytes(new byte[]{1, 2, 3, 4}));
    }
}
