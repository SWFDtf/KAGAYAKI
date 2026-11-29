package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CDLOD-Quadtree-Terrain mit Vertex-Morphing ({@code #3825}). Da headless keine GPU zur Verfügung steht, prüft der
 * Test die CPU-Referenz {@link CdlodTerrain#morphVertex}, die Zeile für Zeile dem Vertex-Shader entspricht.
 */
class CdlodTerrainTest {

    private static final int GRID = 16;
    private static final int LODS = 6;
    private static final double EPS = 1e-6;

    private static TerrainHeightmap rugged() {
        int n = GRID * (1 << (LODS - 1)) + 1;
        TerrainHeightmap hm = new TerrainHeightmap(n, n, 1.0);
        long s = 0x3825L;
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                s = s * 6364136223846793005L + 1442695040888963407L;
                double noise = ((s >>> 40) / (double) (1L << 24) - 0.5) * 4.0;
                hm.setHeight(x, z, (float) (12.0 * Math.sin(x * 0.03) * Math.cos(z * 0.025) + noise));
            }
        }
        return hm;
    }

    @Test
    void neighbouringLodLevelsShareEdgesWithoutGapsOrTJunctions() {
        CdlodTerrain terrain = new CdlodTerrain(rugged(), GRID, LODS, 64.0, 0.66);
        double extent = terrain.nodeSize(LODS - 1);
        int checkedPairs = 0;
        int mixedLodPairs = 0;
        for (int i = 0; i <= 40; i++) {
            double t = i / 40.0;
            double cx = 15.0 + t * 470.0;
            double cz = 30.0 + 420.0 * t * t;
            double cy = 25.0 + 10.0 * Math.sin(t * 7.0);
            List<CdlodTerrain.SelectedNode> sel = terrain.select(cx, cy, cz);
            double area = 0.0;
            for (CdlodTerrain.SelectedNode n : sel) {
                area += n.size() * n.size();
            }
            assertEquals(extent * extent, area, 1e-6, "Auswahl überdeckt das Terrain genau einmal");
            for (CdlodTerrain.SelectedNode a : sel) {
                for (CdlodTerrain.SelectedNode b : sel) {
                    double[] overlap = sharedEdge(a, b);
                    if (overlap == null) {
                        continue;
                    }
                    checkedPairs++;
                    assertTrue(Math.abs(a.lod() - b.lod()) <= 1, "Nachbarn unterscheiden sich um höchstens eine Stufe");
                    if (a.lod() != b.lod()) {
                        mixedLodPairs++;
                    }
                    List<double[]> va = edgeVertices(terrain, a, overlap, cx, cy, cz);
                    List<double[]> vb = edgeVertices(terrain, b, overlap, cx, cy, cz);
                    for (double[] p : va) {
                        assertTrue(containsPoint(vb, p), "T-Junction/Lücke: Vertex " + p[0] + "/" + p[1] + "/"
                                + p[2] + " von LOD " + a.lod() + " fehlt bei LOD " + b.lod());
                    }
                    for (double[] p : vb) {
                        assertTrue(containsPoint(va, p), "T-Junction/Lücke (umgekehrt)");
                    }
                }
            }
        }
        System.out.println("CDLOD: geprüfte Kantenpaare=" + checkedPairs + ", davon LOD-Übergänge=" + mixedLodPairs);
        assertTrue(mixedLodPairs > 100, "genügend LOD-Übergänge geprüft: " + mixedLodPairs);
    }

    /** Gemeinsame Kante: {@code {axis, coordinate, from, to}} mit axis 0 = vertikale Kante (x konstant). */
    private static double[] sharedEdge(CdlodTerrain.SelectedNode a, CdlodTerrain.SelectedNode b) {
        if (a == b) {
            return null;
        }
        if (a.x() + a.size() == b.x()) {
            double lo = Math.max(a.z(), b.z());
            double hi = Math.min(a.z() + a.size(), b.z() + b.size());
            return hi > lo ? new double[] {0, b.x(), lo, hi} : null;
        }
        if (a.z() + a.size() == b.z()) {
            double lo = Math.max(a.x(), b.x());
            double hi = Math.min(a.x() + a.size(), b.x() + b.size());
            return hi > lo ? new double[] {1, b.z(), lo, hi} : null;
        }
        return null;
    }

    private static List<double[]> edgeVertices(CdlodTerrain terrain, CdlodTerrain.SelectedNode n, double[] edge,
                                               double cx, double cy, double cz) {
        List<double[]> out = new ArrayList<>();
        int q = n.quads();
        for (int k = 0; k <= q; k++) {
            int gx;
            int gz;
            double along;
            if (edge[0] == 0) {
                gx = edge[1] == n.x() ? 0 : q;
                gz = k;
                along = n.z() + k * n.spacing();
            } else {
                gz = edge[1] == n.z() ? 0 : q;
                gx = k;
                along = n.x() + k * n.spacing();
            }
            if (along >= edge[2] - EPS && along <= edge[3] + EPS) {
                out.add(terrain.morphVertex(n, gx, gz, cx, cy, cz, new double[3]));
            }
        }
        return out;
    }

    private static boolean containsPoint(List<double[]> points, double[] p) {
        for (double[] o : points) {
            if (Math.abs(o[0] - p[0]) < EPS && Math.abs(o[1] - p[1]) < EPS && Math.abs(o[2] - p[2]) < EPS) {
                return true;
            }
        }
        return false;
    }

    @Test
    void cameraFlightProducesNoVisiblePoppingWhileInstantSwitchingDoes() {
        TerrainHeightmap hm = rugged();
        double smooth = maxHeightJump(new CdlodTerrain(hm, GRID, LODS, 64.0, 0.66));
        double popping = maxHeightJump(new CdlodTerrain(hm, GRID, LODS, 64.0, 1.0));
        System.out.printf("CDLOD Kamerafahrt: max. Höhensprung je 0,1-m-Schritt mit Morphing %.4f m, "
                + "ohne Morph-Bereich %.4f m%n", smooth, popping);
        assertTrue(smooth < 0.25, "Aufspringen trotz Morphing: " + smooth);
        assertTrue(popping > 0.5, "Kontrollfall ohne Morph-Bereich muss springen: " + popping);
        assertTrue(smooth * 4.0 < popping);
    }

    private static double maxHeightJump(CdlodTerrain terrain) {
        double[][] probes = new double[48][];
        long s = 0x3825_0001L;
        for (int i = 0; i < probes.length; i++) {
            s = s * 6364136223846793005L + 1442695040888963407L;
            double px = 60.0 + (s >>> 40) % 260;
            double pz = 60.0 + (s >>> 20) % 260;
            probes[i] = new double[] {px + 0.37, pz + 0.61};
        }
        double[] last = new double[probes.length];
        double maxJump = 0.0;
        int steps = 2000;
        for (int step = 0; step <= steps; step++) {
            double cx = 100.0 + step * 0.1;
            double cy = 30.0;
            double cz = 120.0 + step * 0.05;
            List<CdlodTerrain.SelectedNode> sel = terrain.select(cx, cy, cz);
            for (int i = 0; i < probes.length; i++) {
                double h = terrain.surfaceHeight(sel, cx, cy, cz, probes[i][0], probes[i][1]);
                assertFalse(Double.isNaN(h), "Probe überdeckt");
                if (step > 0) {
                    maxJump = Math.max(maxJump, Math.abs(h - last[i]));
                }
                last[i] = h;
            }
        }
        return maxJump;
    }

    @Test
    void morphingSnapsOddVerticesOntoTheCoarserGridExactly() {
        CdlodTerrain terrain = new CdlodTerrain(rugged(), GRID, LODS, 64.0, 0.66);
        assertEquals(0.0, CdlodTerrain.morphFactor(terrain.morphStart(0), terrain.morphStart(0), terrain.range(0)));
        assertEquals(1.0, CdlodTerrain.morphFactor(terrain.range(0), terrain.morphStart(0), terrain.range(0)));
        assertEquals(0.5, CdlodTerrain.morphFactor(5.0, 0.0, 10.0));
        assertEquals(1.0, CdlodTerrain.morphFactor(10.0, 10.0, 10.0), "ohne Morph-Bereich: Sprungfunktion");
        assertEquals(0.0, CdlodTerrain.morphFactor(9.0, 10.0, 10.0));
        CdlodTerrain.SelectedNode node = new CdlodTerrain.SelectedNode(0.0, 0.0, 16.0, 0, 16, 0f, 0f);
        double[] far = terrain.morphVertex(node, 3, 5, 1e5, 0.0, 1e5, new double[3]);
        assertEquals(2.0, far[0], "ungerade X wird auf gerade Nachbarn gezogen");
        assertEquals(4.0, far[2]);
        assertEquals(terrain.heightmap().height(2, 4), far[1], 0.0);
        double[] near = terrain.morphVertex(node, 3, 5, 3.0, 5.0, 5.0, new double[3]);
        assertEquals(3.0, near[0], "nahe der Kamera unverändert");
        assertEquals(terrain.heightmap().height(3, 5), near[1], 0.0);
        double[] even = terrain.morphVertex(node, 4, 6, 1e5, 0.0, 1e5, new double[3]);
        assertEquals(4.0, even[0]);
        assertEquals(6.0, even[2]);
        assertTrue(CdlodTerrain.VERTEX_SHADER_GLSL.contains("fract(grid * 0.5) * 2.0"));
        assertTrue(CdlodTerrain.VERTEX_SHADER_GLSL.contains("uMorph[" + CdlodTerrain.MAX_LODS + "]"));
        assertEquals(LODS * 2, terrain.morphUniforms().length);
        assertEquals((float) terrain.range(3), terrain.morphUniforms()[7]);
    }

    @Test
    void instancedGridMeshAndInstanceBufferAreConsistent() {
        CdlodTerrain.GridMesh mesh = CdlodTerrain.gridMesh(GRID);
        assertEquals(17 * 17, mesh.vertexCount());
        assertEquals(GRID * GRID * 6, mesh.indices().length);
        int[] idx = mesh.indices();
        float[] p = mesh.positions();
        for (int t = 0; t < idx.length; t += 3) {
            double ax = p[idx[t] * 2];
            double az = p[idx[t] * 2 + 1];
            double bx = p[idx[t + 1] * 2];
            double bz = p[idx[t + 1] * 2 + 1];
            double cx = p[idx[t + 2] * 2];
            double cz = p[idx[t + 2] * 2 + 1];
            double cross = (bx - ax) * (cz - az) - (bz - az) * (cx - ax);
            assertEquals(-1.0, cross, 0.0, "einheitliche Orientierung, nicht degeneriert");
        }
        CdlodTerrain terrain = new CdlodTerrain(rugged(), GRID, LODS, 64.0, 0.66);
        List<CdlodTerrain.SelectedNode> sel = terrain.select(256.0, 30.0, 256.0);
        float[] inst = CdlodTerrain.instanceData(sel);
        assertEquals(sel.size() * CdlodTerrain.INSTANCE_FLOATS, inst.length);
        boolean quarter = false;
        for (int i = 0; i < sel.size(); i++) {
            CdlodTerrain.SelectedNode n = sel.get(i);
            assertEquals((float) n.spacing(), inst[i * 4 + 2]);
            assertEquals(terrain.heightmap().spacing() * (1 << n.lod()), n.spacing(), 0.0);
            quarter |= n.quads() == GRID / 2;
        }
        assertTrue(quarter, "Viertelknoten mit halbem Gitter kommen vor");
        assertThrows(IllegalArgumentException.class, () -> new CdlodTerrain(rugged(), GRID, LODS, 20.0, 0.66),
                "zu kleiner Sichtbereich wird abgelehnt");
        assertThrows(IllegalArgumentException.class, () -> new CdlodTerrain(rugged(), 6, LODS, 64.0, 0.66));
    }
}
