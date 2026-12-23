package de.swfdtf.graphics;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1716}, {@code #1720}, {@code #1721}, {@code #1723}. */
class Ch04A4GeometryTest {

    @Test
    void spriteSwitchesExactlyAtSectorBoundaryInBothDirectionsAndDoesNotFlicker() {
        for (int n : new int[]{8, 16}) {
            double half = 180.0 / n;
            DirectionalSpriteSelector cw = new DirectionalSpriteSelector(n, 3);
            DirectionalSpriteSelector ccw = new DirectionalSpriteSelector(n, 3);
            for (int i = 0; i <= 3600; i++) {
                double a = i / 10.0;
                assertEquals((int) Math.floor((a % 360 + half) / (2 * half) + 1e-9) % n, cw.selectAngle(a), "bei " + a);
                double b = -a;
                double m = ((b % 360) + 360) % 360;
                assertEquals((int) Math.floor((m + half) / (2 * half) + 1e-9) % n, ccw.selectAngle(b), "bei " + b);
            }
            DirectionalSpriteSelector s = new DirectionalSpriteSelector(n, 3);
            assertEquals(0, s.selectAngle(half - 0.001));
            assertEquals(1, s.selectAngle(half));
            for (int i = 0; i < 50; i++) {
                assertEquals(1, s.selectAngle(half + (i % 2 == 0 ? -2.5 : 2.5)), "Zittern darf nicht flackern");
            }
            assertEquals(0, s.selectAngle(half - 3.01));
        }
        assertEquals(4, new DirectionalSpriteSelector(8, 3).select(0, 0, 0, 0, -5));
    }

    @Test
    void planarShadowLiesFlatOnThirtyDegreeRamp() {
        float slope = (float) Math.tan(Math.toRadians(30));
        PlanarShadowProjector.Plane plane = PlanarShadowProjector.planeUnder((x, z) -> x * slope, 2, 0, 0.1f);
        assertEquals(Math.cos(Math.toRadians(30)), plane.normal().y, 1e-5);
        PlanarShadowProjector proj = new PlanarShadowProjector(0.005f);
        float y = 2 * slope;
        float[] figure = {1.5f, y, 0, 2.5f, y, 0, 2.5f, y + 2, 0, 1.5f, y + 2, 0};
        for (Vector3f light : List.of(new Vector3f(0, -1, 0), new Vector3f(1, -1, 0.3f), new Vector3f(-0.4f, -1, -1))) {
            float[] out = proj.project(figure, light, plane);
            assertEquals(figure.length, out.length);
            for (int i = 0; i < out.length; i += 3) {
                assertEquals(0.005f, plane.distance(new Vector3f(out[i], out[i + 1], out[i + 2])), 1e-5);
            }
        }
        assertEquals(0, proj.project(figure, new Vector3f(1, slope, 0), plane).length);
    }

    private static MeshSlicer.Piece plank() {
        Mesh3D cube = Mesh3D.createCube(1);
        float[] p = cube.getPositions().clone();
        for (int i = 0; i < p.length; i += 3) {
            p[i] *= 4;
            p[i + 1] *= 0.2f;
        }
        return MeshSlicer.weld(p, cube.getIndices(), cube.getUvs());
    }

    @Test
    void slicedPlankHalvesAreWatertightWithCapUvs() {
        MeshSlicer.Piece plank = plank();
        assertTrue(plank.isWatertight(), "Ausgangsbrett");
        double[][] planes = {{1, 0, 0, 0.3}, {1, 0.4, 0.7, 0.1}, {0.2, 1, 0, 0}, {1, 0, 0, 0},
            {0.1, -1, 0.5, 0.02}, {1, 10, 0, 0}};
        for (double[] pl : planes) {
            MeshSlicer.Cut cut = MeshSlicer.slice(plank, pl[0], pl[1], pl[2], pl[3]);
            assertNotNull(cut.positive());
            assertNotNull(cut.negative());
            for (MeshSlicer.Piece piece : List.of(cut.positive(), cut.negative())) {
                assertTrue(piece.isWatertight(), "offene Kante bei " + pl[0] + "," + pl[1] + "," + pl[3]);
                assertTrue(piece.triangleCount() > piece.capFirstTriangle(), "Deckel fehlt");
            }
            assertEquals(plank.volume(), cut.positive().volume() + cut.negative().volume(), 1e-9);
        }
        MeshSlicer.Piece half = MeshSlicer.slice(plank, 1, 0, 0, 0).positive();
        Set<String> uv = new java.util.HashSet<>();
        for (int i = half.capFirstTriangle() * 3; i < half.indices().length; i++) {
            uv.add(half.cornerUvs()[i * 2] + ":" + half.cornerUvs()[i * 2 + 1]);
        }
        assertTrue(uv.size() >= 3, "planare Deckel-UVs");
    }

    @Test
    void concaveMeshAndVoronoiShatterStayWatertight() {
        // L-förmiges Prisma.
        double[][] l = {{0, 0}, {3, 0}, {3, 1}, {1, 1}, {1, 3}, {0, 3}};
        float[] pos = new float[36];
        for (int i = 0; i < 6; i++) {
            pos[i * 3] = (float) l[i][0];
            pos[i * 3 + 1] = (float) l[i][1];
            pos[18 + i * 3] = (float) l[i][0];
            pos[18 + i * 3 + 1] = (float) l[i][1];
            pos[18 + i * 3 + 2] = 1;
        }
        java.util.ArrayList<Integer> ix = new java.util.ArrayList<>();
        int[][] caps = {{0, 1, 2}, {0, 2, 3}, {0, 3, 4}, {0, 4, 5}};
        for (int[] c : caps) {
            ix.addAll(List.of(c[0], c[2], c[1], c[0] + 6, c[1] + 6, c[2] + 6));
        }
        for (int i = 0; i < 6; i++) {
            int j = (i + 1) % 6;
            ix.addAll(List.of(i, j, j + 6, i, j + 6, i + 6));
        }
        MeshSlicer.Piece prism = MeshSlicer.weld(pos, ix.stream().mapToInt(Integer::intValue).toArray(), null);
        assertTrue(prism.isWatertight());
        assertEquals(5.0, prism.volume(), 1e-9);
        MeshSlicer.Cut cut = MeshSlicer.slice(prism, 1, 1, 0, 2.5);
        assertTrue(cut.positive().isWatertight());
        assertTrue(cut.negative().isWatertight());
        assertEquals(5.0, cut.positive().volume() + cut.negative().volume(), 1e-9);
        List<MeshSlicer.Piece> shards = MeshSlicer.shatter(plank(), List.of(new double[]{-1.2, 0, 0.1},
                new double[]{0.1, 0.02, -0.2}, new double[]{1.4, -0.03, 0.2}, new double[]{0.5, 0.05, 0.3}));
        assertEquals(4, shards.size());
        assertTrue(shards.stream().allMatch(MeshSlicer.Piece::isWatertight));
        assertEquals(plank().volume(), shards.stream().mapToDouble(MeshSlicer.Piece::volume).sum(), 1e-9);
    }

    @Test
    void virtualShadowTexelStaysBelowOneAndAHalfPixelsUpTo500m() {
        double fov = Math.toRadians(60);
        VirtualShadowMap vsm = new VirtualShadowMap(0.001, 12, 4096);
        for (double d = 1; d <= 500; d *= 1.01) {
            double px = VirtualShadowMap.pixelFootprint(d, fov, 1080);
            int level = vsm.levelFor(px, d, 0);
            assertTrue(vsm.texelSize(level) < 1.5 * px, "Texeldichte bei " + d);
        }
        for (double d = 1; d <= 500; d += 5) {
            vsm.mark(d, 0, VirtualShadowMap.pixelFootprint(d, fov, 1080));
        }
        int pages = vsm.allocate().size();
        assertTrue(pages > 0 && pages <= 100, "nur sichtbare Seiten: " + pages);
        assertEquals(pages, vsm.residentPages());
        VirtualShadowMap tiny = new VirtualShadowMap(0.001, 12, 1);
        tiny.mark(1, 1, 0.001);
        tiny.mark(5, 5, 0.001);
        assertThrows(IllegalStateException.class, tiny::allocate);
    }
}
