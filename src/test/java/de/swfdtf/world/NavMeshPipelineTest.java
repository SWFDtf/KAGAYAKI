package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Recast-Voxel-NavMesh-Pipeline ({@code #4424}).
 */
class NavMeshPipelineTest {

    /**
     * Golden-Hash des 256×256-m-Testlevels. Er wurde auf macOS (ARM64) ermittelt; auf Linux (CI) muss derselbe Wert
     * entstehen, da die Pipeline nur IEEE-754-Grundrechenarten und Ganzzahlen verwendet.
     */
    private static final long GOLDEN_HASH = 0x39F9CC63CCE74646L;

    @Test
    void level256x256ProducesIdenticalPolygonsAcrossRunsThreadsAndGoldenHash() throws Exception {
        Level level = Level.generate();
        PolyMesh mesh = NavMeshBuilder.build(level.verts(), level.tris(), NavMeshConfig.humanoid());
        long hash = mesh.hash();
        System.out.println("NavMesh 256x256: verts=" + mesh.vertexCount() + " polys=" + mesh.polygonCount()
                + " hash=0x" + Long.toHexString(hash));
        assertTrue(mesh.polygonCount() > 100, "zu wenige Polygone: " + mesh.polygonCount());
        assertTrue(mesh.allPolygonsConvex(), "alle Polygone konvex");
        assertTrue(polygonsAtGroundCovering(mesh, 20.0f, 20.0f) > 0, "freie Fläche ist begehbar");
        long s = 0x4424L;
        int checked = 0;
        for (int i = 0; i < 60; i++) {
            s = s * 6364136223846793005L + 1442695040888963407L;
            float px = 8 + (float) ((s >>> 33) % 240);
            float pz = 8 + (float) ((s >>> 13) % 240);
            float size = 1.0f + (float) ((s >>> 50) % 4);
            if (size >= 3.0f) {
                checked++;
                assertEquals(0, polygonsAtGroundCovering(mesh, px + size / 2, pz + size / 2),
                        "Säule bei " + px + "/" + pz + " darf nicht begehbar sein");
            }
        }
        assertTrue(checked > 5);
        assertEquals(1, polygonsAtGroundCovering(mesh, 170.0f, 170.0f), "Boden unter der Plattform begehbar");
        assertTrue(polygonsCovering(mesh, 170.0f, 170.0f, 4.4f, 5.0f) >= 1, "Plattform-Oberseite begehbar");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Long>> futures = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                futures.add(pool.submit(() -> {
                    Level l = Level.generate();
                    return NavMeshBuilder.build(l.verts(), l.tris(), NavMeshConfig.humanoid()).hash();
                }));
            }
            for (Future<Long> f : futures) {
                assertEquals(hash, f.get().longValue(), "Hash in anderem Thread identisch");
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(GOLDEN_HASH, hash, "Golden-Hash (macOS/Linux identisch) 0x" + Long.toHexString(hash));
    }

    private static int polygonsAtGroundCovering(PolyMesh mesh, float x, float z) {
        return polygonsCovering(mesh, x, z, -10.0f, 3.5f);
    }

    private static int polygonsCovering(PolyMesh mesh, float x, float z, float minY, float maxY) {
        int hits = 0;
        for (int p = 0; p < mesh.polygonCount(); p++) {
            int[] poly = mesh.polygon(p);
            boolean inside = true;
            boolean low = true;
            for (int i = 0; i < poly.length && inside; i++) {
                float[] a = mesh.vertexWorld(poly[i]);
                float[] b = mesh.vertexWorld(poly[(i + 1) % poly.length]);
                low &= a[1] >= minY && a[1] <= maxY;
                float cross = (b[0] - a[0]) * (z - a[2]) - (x - a[0]) * (b[2] - a[2]);
                inside = cross <= 0;
            }
            if (inside && low) {
                hits++;
            }
        }
        return hits;
    }

    /** Prozedurales Testlevel: Gelände, Säulen, Mauern, Rampe und begehbare Plattform (zweite Ebene). */
    record Level(float[] verts, int[] tris) {

        static Level generate() {
            List<Float> v = new ArrayList<>();
            List<Integer> t = new ArrayList<>();
            int n = 128;
            float step = 2.0f;
            for (int z = 0; z <= n; z++) {
                for (int x = 0; x <= n; x++) {
                    v.add(x * step);
                    v.add(terrain(x, z));
                    v.add(z * step);
                }
            }
            for (int z = 0; z < n; z++) {
                for (int x = 0; x < n; x++) {
                    int a = z * (n + 1) + x;
                    int b = a + 1;
                    int c = a + n + 1;
                    int d = c + 1;
                    t.add(a);
                    t.add(c);
                    t.add(b);
                    t.add(b);
                    t.add(c);
                    t.add(d);
                }
            }
            long s = 0x4424L;
            for (int i = 0; i < 60; i++) {
                s = s * 6364136223846793005L + 1442695040888963407L;
                float px = 8 + (float) ((s >>> 33) % 240);
                float pz = 8 + (float) ((s >>> 13) % 240);
                float size = 1.0f + (float) ((s >>> 50) % 4);
                box(v, t, px, -2.0f, pz, px + size, 4.0f, pz + size);
            }
            box(v, t, 40, -2, 120, 200, 3.0f, 121);
            box(v, t, 120, -2, 20, 121, 3.0f, 100);
            box(v, t, 150, 4.0f, 150, 190, 4.5f, 190);
            ramp(v, t, 150, 150, 170, 4.5f, 130);
            float[] va = new float[v.size()];
            for (int i = 0; i < va.length; i++) {
                va[i] = v.get(i);
            }
            int[] ta = t.stream().mapToInt(Integer::intValue).toArray();
            return new Level(va, ta);
        }

        private static float terrain(int x, int z) {
            int bump = (x * 7 + z * 13) % 5;
            float hill = x > 64 ? 0.05f * (x - 64) : 0.0f;
            return 0.08f * bump + hill;
        }

        private static void box(List<Float> v, List<Integer> t, float x0, float y0, float z0, float x1, float y1,
                                float z1) {
            int base = v.size() / 3;
            float[][] c = {
                {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1},
                {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}
            };
            for (float[] p : c) {
                v.add(p[0]);
                v.add(p[1]);
                v.add(p[2]);
            }
            int[][] faces = {
                {4, 7, 6, 5}, {0, 1, 2, 3}, {0, 4, 5, 1}, {1, 5, 6, 2}, {2, 6, 7, 3}, {3, 7, 4, 0}
            };
            for (int[] f : faces) {
                t.add(base + f[0]);
                t.add(base + f[1]);
                t.add(base + f[2]);
                t.add(base + f[0]);
                t.add(base + f[2]);
                t.add(base + f[3]);
            }
        }

        private static void ramp(List<Float> v, List<Integer> t, float x0, float x1, float zTop, float yTop,
                                 float zBottom) {
            int base = v.size() / 3;
            float[][] c = {{x0, 2.0f, zBottom}, {x1, 2.0f, zBottom}, {x1, yTop, zTop}, {x0, yTop, zTop}};
            for (float[] p : c) {
                v.add(p[0]);
                v.add(p[1]);
                v.add(p[2]);
            }
            t.add(base);
            t.add(base + 3);
            t.add(base + 2);
            t.add(base);
            t.add(base + 2);
            t.add(base + 1);
        }
    }

    @Test
    void differentGeometryChangesHash() {
        Level level = Level.generate();
        long hash = NavMeshBuilder.build(level.verts(), level.tris(), NavMeshConfig.humanoid()).hash();
        float[] verts = level.verts().clone();
        verts[1] += 3.0f;
        assertNotEquals(hash, NavMeshBuilder.build(verts, level.tris(), NavMeshConfig.humanoid()).hash());
    }
}
