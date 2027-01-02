package de.swfdtf.world;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 18: NavMesh und hierarchische Wegsuche ({@code #4461}–{@code #4466}). */
final class Ch18NavMeshTest {

    /** Ebenes Raster aus Quadraten der Kantenlänge 1, Polygon {@code z * w + x}. */
    private static NavMeshQuery grid(int w, int d) {
        float[] verts = new float[(w + 1) * (d + 1) * 3];
        for (int z = 0; z <= d; z++) {
            for (int x = 0; x <= w; x++) {
                int i = (z * (w + 1) + x) * 3;
                verts[i] = x;
                verts[i + 2] = z;
            }
        }
        int[][] polys = new int[w * d][];
        for (int z = 0; z < d; z++) {
            for (int x = 0; x < w; x++) {
                int a = z * (w + 1) + x;
                polys[z * w + x] = new int[] {a, a + 1, a + w + 2, a + w + 1};
            }
        }
        return NavMeshQuery.fromPolygons(verts, polys);
    }

    private static boolean visits(NavMeshQuery mesh, NavMeshQuery.PathResult path, NavArea area) {
        return Arrays.stream(path.polygons()).anyMatch(p -> mesh.area(p) == area);
    }

    @Test
    void civiliansAvoidHazardsAndVehiclesPreferRoadsOverMud() {
        NavMeshQuery mesh = grid(9, 5);
        for (int x = 2; x < 7; x++) {
            mesh.setArea(2 * 9 + x, NavArea.MUD);
            mesh.setArea(4 * 9 + x, NavArea.ROAD);
        }
        mesh.setArea(1 * 9 + 4, NavArea.HAZARD);
        Vec3 from = new Vec3(0.5, 0, 2.5);
        Vec3 to = new Vec3(8.5, 0, 2.5);
        NavMeshQuery.PathResult direct = mesh.findPath(from, to, 0);
        assertTrue(visits(mesh, direct, NavArea.MUD));
        NavQueryFilter vehicle = NavQueryFilter.DEFAULT.withCost(NavArea.MUD, 3.5).exclude(NavArea.HAZARD);
        NavMeshQuery.PathResult driven = mesh.findPath(from, to, 0, vehicle);
        assertFalse(visits(mesh, driven, NavArea.MUD), "the detour is cheaper than 3.5 times mud");
        NavQueryFilter civilian = NavQueryFilter.DEFAULT.exclude(NavArea.HAZARD);
        for (int x = 0; x < 9; x++) {
            mesh.setArea(3 * 9 + x, x == 4 ? NavArea.HAZARD : mesh.area(3 * 9 + x));
        }
        NavMeshQuery.PathResult walked = mesh.findPath(from, new Vec3(4.5, 0, 0.5), 0, civilian);
        assertTrue(walked.found());
        assertFalse(visits(mesh, walked, NavArea.HAZARD));
        assertFalse(mesh.findPath(from, new Vec3(4.5, 0, 1.5), 0, civilian).found(), "goal inside the hazard");
    }

    @Test
    void bossCannotUseAOnePointTwoMetreDoorThatHumansPass() {
        List<float[]> quads = List.of(new float[] {0, 0, 10, 10}, new float[] {10, 4.4f, 10.4f, 5.6f},
                new float[] {10.4f, 0, 20, 10});
        float[] verts = new float[quads.size() * 12];
        int[] tris = new int[quads.size() * 6];
        for (int i = 0; i < quads.size(); i++) {
            float[] q = quads.get(i);
            float[] v = {q[0], 0, q[1], q[2], 0, q[1], q[2], 0, q[3], q[0], 0, q[3]};
            System.arraycopy(v, 0, verts, i * 12, 12);
            int b = i * 4;
            System.arraycopy(new int[] {b, b + 2, b + 1, b, b + 3, b + 2}, 0, tris, i * 6, 6);
        }
        NavMeshLayers layers = new NavMeshLayers(verts, tris, 0.1f, 0.2f);
        Vec3 left = new Vec3(3, 0, 5);
        Vec3 right = new Vec3(17, 0, 5);
        assertTrue(layers.findPath(NavAgentProfile.HUMAN, left, right).found());
        assertTrue(layers.findPath(NavAgentProfile.SMALL, left, right).found());
        assertFalse(layers.findPath(NavAgentProfile.LARGE, left, right).found());
        assertTrue(layers.findPath(NavAgentProfile.LARGE, left, new Vec3(6, 0, 5)).found());
    }

    @Test
    void tippedCartBlocksTheAlleyImmediatelyAndRemovalRestoresIt() {
        NavMeshQuery alley = grid(12, 2);
        NavMeshCarver carver = new NavMeshCarver(alley);
        Vec3 from = new Vec3(0.5, 0, 1);
        Vec3 to = new Vec3(11.5, 0, 1);
        assertTrue(carver.query().findPath(from, to, 0).found());
        int cart = carver.addBox(6, 0, 1, 0.6, 1.5, 0.2);
        assertFalse(carver.query().findPath(from, to, 0).found(), "cart spans the alley");
        assertTrue(carver.query().findPath(from, new Vec3(4, 0, 1), 0).found());
        carver.remove(cart);
        assertSame(alley, carver.query());
        assertTrue(carver.query().findPath(from, to, 0).found());

        carver.addCylinder(6, 0, 1, 0.5);
        NavMeshQuery.PathResult around = carver.query().findPath(from, to, 0);
        assertTrue(around.found(), "a barrel in the middle leaves a way around");
        NavMeshIndex index = new NavMeshIndex(carver.query());
        assertTrue(index.raycast(from, to, NavQueryFilter.DEFAULT).hit());
        assertEquals(0.5, index.closestPoint(6, 0, 1).sub(new Vec3(6, 0, 1)).length(), 0.05);
    }

    @Test
    void raycastStopsAtWallsAndNearestPolyProjectsOutsidePoints() {
        NavMeshQuery mesh = grid(10, 10);
        mesh.setArea(5 * 10 + 5, NavArea.HAZARD);
        NavMeshIndex index = new NavMeshIndex(mesh);
        assertFalse(index.raycast(new Vec3(0.5, 0, 0.5), new Vec3(9.5, 0, 3.5), NavQueryFilter.DEFAULT).hit());
        NavMeshIndex.RayHit out = index.raycast(new Vec3(0.5, 0, 0.5), new Vec3(14.5, 0, 0.5),
                NavQueryFilter.DEFAULT);
        assertTrue(out.hit());
        assertEquals(10, out.point().x(), 1e-6);
        NavMeshIndex.RayHit blocked = index.raycast(new Vec3(0.5, 0, 5.5), new Vec3(9.5, 0, 5.5),
                NavQueryFilter.DEFAULT.exclude(NavArea.HAZARD));
        assertEquals(5, blocked.point().x(), 1e-6);
        assertEquals(3 * 10 + 9, index.findNearestPoly(25, 0, 3.5));
        assertEquals(0, index.findNearestPoly(-40, 0, -40));
        assertEquals(new Vec3(10, 0, 3.5), index.closestPoint(25, 0, 3.5));
    }

    @Test
    void tenThousandNearestPolyQueriesOnFiftyThousandPolygonsStayUnderFourMilliseconds() {
        NavMeshIndex index = new NavMeshIndex(grid(250, 200));
        Random random = new Random(7);
        double[] xs = new double[10_000];
        double[] zs = new double[10_000];
        for (int i = 0; i < xs.length; i++) {
            xs[i] = random.nextDouble() * 250;
            zs[i] = random.nextDouble() * 200;
        }
        long best = Long.MAX_VALUE;
        long sum = 0;
        for (int round = 0; round < 40; round++) {
            long begin = System.nanoTime();
            for (int i = 0; i < xs.length; i++) {
                sum += index.findNearestPoly(xs[i], 0, zs[i]);
            }
            best = Math.min(best, System.nanoTime() - begin);
        }
        assertTrue(sum > 0);
        assertTrue(best < 4_000_000, "10,000 queries took " + best / 1_000_000.0 + " ms");
    }

    @Test
    void bridgeCollapseUpdatesExactlyTwoBordersFastAndInvalidatesLongPaths() {
        int size = 128;
        boolean[] walkable = new boolean[size * size];
        Arrays.fill(walkable, true);
        for (int y = 0; y < size; y++) {
            walkable[y * size + 40] = y == 8 || y == 104; // Fluss mit zwei Brücken
        }
        // Brücke über die Cluster-Grenzen x = 31|32 und 47|48 bei y = 8, sonst Wasser.
        for (int y = 0; y < size; y++) {
            for (int x = 30; x < 50; x++) {
                walkable[y * size + x] = y == 8 || y == 104;
            }
        }
        HpaStarPathfinder finder = new HpaStarPathfinder(size, size, walkable, 16);
        HpaStarPathfinder.PathResult before = finder.findPath(2, 8, 100, 8);
        assertTrue(finder.isValid(before));
        int[] span = new int[20];
        for (int x = 30; x < 50; x++) {
            span[x - 30] = 8 * size + x;
        }
        int changed = 0;
        long best = Long.MAX_VALUE;
        for (int round = 0; round < 60; round++) {
            finder.setWalkable(span, true);
            long begin = System.nanoTime();
            changed = finder.setWalkable(span, false);
            best = Math.min(best, System.nanoTime() - begin);
        }
        assertEquals(2, changed);
        assertTrue(best < 500_000, "update took " + best / 1_000_000.0 + " ms");
        assertFalse(finder.isValid(before));
        HpaStarPathfinder.PathResult after = finder.findPath(2, 8, 100, 8);
        assertTrue(after.found(), "the other bridge remains");
        assertTrue(finder.isValid(after));
        for (int cell : span) {
            walkable[cell] = false;
        }
        HpaStarPathfinder rebuilt = new HpaStarPathfinder(size, size, walkable, 16);
        assertArrayEquals(rebuilt.findPath(2, 8, 100, 8).cells(), after.cells(), "same as a full rebuild");
        assertEquals(rebuilt.portalCount(), finder.portalCount());
    }
}
