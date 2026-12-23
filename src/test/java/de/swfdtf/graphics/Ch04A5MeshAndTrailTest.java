package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch04A5MeshAndTrailTest {

    /** Rotationskörper mit Kopf, Taille und Falten, Außenseite gegen den Uhrzeigersinn. */
    static Mesh3D statue(int rings, int sectors) {
        float[] p = new float[(rings + 1) * sectors * 3];
        for (int r = 0; r <= rings; r++) {
            double h = (double) r / rings;
            double radius = 0.15 + 0.85 * Math.sin(Math.PI * h) * (1 + 0.25 * Math.sin(9 * h));
            for (int s = 0; s < sectors; s++) {
                double a = 2 * Math.PI * s / sectors;
                double fold = 1 + 0.08 * Math.sin(8 * a) * Math.sin(12 * h);
                int i = (r * sectors + s) * 3;
                p[i] = (float) (radius * fold * Math.cos(a));
                p[i + 1] = (float) (4 * h - 2);
                p[i + 2] = (float) (-radius * fold * Math.sin(a));
            }
        }
        int[] idx = new int[rings * sectors * 6];
        int n = 0;
        for (int r = 0; r < rings; r++) {
            for (int s = 0; s < sectors; s++) {
                int a = r * sectors + s;
                int b = r * sectors + (s + 1) % sectors;
                for (int v : new int[] {a, b, b + sectors, a, b + sectors, a + sectors}) {
                    idx[n++] = v;
                }
            }
        }
        return new Mesh3D("statue", p, null, null, idx, null, null);
    }

    @Test
    void meshletsAreSmallAndConeCullingSkipsAboutFortyPercentWithoutLosingFrontFaces() {
        Mesh3D mesh = statue(120, 160);
        MeshletMesh split = MeshletMesh.build(mesh);
        assertEquals(mesh.getIndices().length, split.indices().length);
        float[] p = mesh.getPositions();
        int[] idx = split.indices();
        for (Vec3 eye : new Vec3[] {new Vec3(0, 0, 12), new Vec3(10, 3, -5), new Vec3(-4, -2, 6)}) {
            int culled = 0;
            for (MeshletMesh.Meshlet m : split.meshlets()) {
                assertTrue(m.vertexCount() <= MeshletMesh.MAX_VERTICES);
                if (!m.isBackfacing(eye)) {
                    continue;
                }
                culled++;
                for (int i = m.firstIndex(); i < m.firstIndex() + m.indexCount(); i += 3) {
                    Vec3 a = at(p, idx[i]);
                    Vec3 normal = at(p, idx[i + 1]).sub(a).cross(at(p, idx[i + 2]).sub(a));
                    assertTrue(normal.dot(eye.sub(a)) <= 1e-12, "Vorderseite verworfen");
                }
            }
            double share = (double) culled / split.meshlets().size();
            assertTrue(share >= 0.35, "Anteil " + share);
        }
    }

    private static Vec3 at(float[] p, int i) {
        return new Vec3(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
    }

    @Test
    void bakedCubeEdgesAreCurvedAndDeepGrooveIsOccludedReproducibly() {
        VertexBaker.Baked cube = VertexBaker.bake(Mesh3D.createCube(1), 32, 1, 7);
        for (float c : cube.curvature()) {
            assertTrue(c > 0.7f, "curvature " + c);
        }
        for (float ao : cube.ao()) {
            assertTrue(ao > 0.9f, "ao " + ao);
        }
        // Fuge: Breite 0,1, Tiefe 1; Boden mit Mittelvertex.
        float[][] points = {{-0.05f, 1, 0}, {-0.05f, 0, 0}, {0, 0, 0}, {0.05f, 0, 0}, {0.05f, 1, 0}};
        float[] pos = new float[45];
        float[] normals = new float[45];
        for (int i = 0; i < 5; i++) {
            for (int z = 0; z < 3; z++) {
                int o = (i * 3 + z) * 3;
                pos[o] = points[i][0];
                pos[o + 1] = points[i][1];
                pos[o + 2] = (z - 1) * 3;
                normals[o] = i == 0 ? 1 : i == 4 ? -1 : 0;
                normals[o + 1] = i >= 1 && i <= 3 ? 1 : 0;
            }
        }
        int[] idx = new int[48];
        for (int i = 0; i < 4; i++) {
            for (int z = 0; z < 2; z++) {
                int a = i * 3 + z;
                System.arraycopy(new int[] {a, a + 1, a + 3, a + 1, a + 4, a + 3}, 0, idx, (i * 2 + z) * 6, 6);
            }
        }
        Mesh3D groove = new Mesh3D("groove", pos, normals, null, idx, null, null);
        // Vertices 4, 7, 10 liegen mitten auf dem Fugenboden (nicht an den offenen Stirnseiten).
        VertexBaker.Baked a = VertexBaker.bake(groove, 2000, 10, 11);
        VertexBaker.Baked b = VertexBaker.bake(groove, 2000, 10, 11);
        assertArrayEquals(a.ao(), b.ao());
        assertArrayEquals(a.curvature(), b.curvature());
        for (int v : new int[] {4, 7, 10}) {
            assertTrue(a.ao()[v] < 0.2f, "ao " + v + ": " + Arrays.toString(a.ao()));
        }
        assertTrue(a.curvature()[4] < -0.7f, "Fuge ist konkav");
    }

    @Test
    void footprintsFadeByTimeAndSnowInABoundedRing() {
        FootprintTrail trail = new FootprintTrail(8, 0.3, 0.12, 0.05, 10);
        trail.onFootContact(new Vec3(1, 0, 1), 0);
        assertEquals(-0.05, trail.heightOffset(1, 1), 1e-9);
        float[] normals = trail.bakeNormals(0.75, 0.75, 0.5, 16);
        double tilt = 0;
        for (int i = 0; i < normals.length; i += 3) {
            tilt = Math.max(tilt, Math.abs(normals[i]) + Math.abs(normals[i + 2]));
        }
        assertTrue(tilt > 0.2);
        trail.update(5, 0);
        assertEquals(0.5, trail.alphaOf(0), 1e-9);
        trail.update(5, 0);
        assertEquals(0, trail.heightOffset(1, 1), 1e-12);
        trail.onFootContact(new Vec3(2, 0, 2), 1);
        trail.update(1, 0.025);
        assertEquals(0.5, trail.alphaOf(0), 1e-9);
        for (int i = 0; i < 10_000; i++) {
            trail.onFootContact(new Vec3(i * 0.3, 0, 0), 0);
            trail.update(0.01, 0);
            assertTrue(trail.size() <= trail.capacity());
        }
        assertEquals(8, trail.size());
    }

    @Test
    void pidKeepsP95WithinFivePercentOfBudgetUnderSimulatedLoad() {
        long target = 16_000_000L;
        PidResolutionController pid = new PidResolutionController(target);
        java.util.Random random = new java.util.Random(3);
        long[] delayed = {target, target};
        long[] settled = new long[600];
        for (int frame = 0; frame < 900; frame++) {
            double scale = pid.scale();
            long gpu = (long) ((3e6 + 20e6 * scale * scale) * (1 + 0.015 * random.nextGaussian()));
            pid.update(delayed[frame % 2]);
            delayed[frame % 2] = gpu;
            if (frame >= 300) {
                settled[frame - 300] = gpu;
            }
            assertTrue(scale >= PidResolutionController.MIN_SCALE - 1e-9 && scale <= 1);
        }
        Arrays.sort(settled);
        long p95 = settled[(int) (settled.length * 0.95)];
        assertTrue(Math.abs(p95 - target) <= target * 0.05, "p95 " + p95);
        for (int i = 0; i < 200; i++) {
            pid.update(target * 3);
        }
        assertEquals(PidResolutionController.MIN_SCALE, pid.scale(), 1e-9);
    }
}
