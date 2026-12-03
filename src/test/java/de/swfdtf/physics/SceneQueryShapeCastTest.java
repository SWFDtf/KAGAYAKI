package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3637}: {@code sphereCast}, {@code boxCast} und {@code capsuleCast} liefern exakte
 * Time-of-Impact-Distanzen und Normalen; {@code overlapSphere/Box/Aabb} prüfen die exakte Form; im Warm-Loop entstehen
 * keine Heap-Allokationen.
 */
class SceneQueryShapeCastTest {

    /** GJK-Sweeps konvergieren bei glatten Formen bis ≈ 1e-8; für Distanzen/Normalen gelten diese Toleranzen. */
    private static final double EPS = 1e-7;
    private static final double NORMAL_EPS = 1e-5;

    private static PhysicsWorld worldWith(ConvexShape shape, Vec3 position, Quat orientation) {
        PhysicsWorld world = new PhysicsWorld();
        world.createBody(shape, 0.0, position, orientation);
        return world;
    }

    @Test
    void sphereCastAgainstSphereIsExactOnAxisAndOffAxis() {
        PhysicsWorld world = worldWith(new SphereShape(1.0), new Vec3(10, 0, 0), Quat.IDENTITY);
        SceneQuery query = new SceneQuery(world);
        QueryHit hit = new QueryHit();
        assertTrue(query.sphereCast(0, 0, 0, 0.5, 1, 0, 0, 100, -1, hit));
        assertEquals(8.5, hit.distance(), EPS);
        assertEquals(-1.0, hit.normalX(), EPS);
        assertEquals(0.0, hit.normalY(), EPS);
        assertEquals(9.0, hit.pointX(), EPS);
        // Versetzt um h = 1: Mittelpunktabstand R = 1,5 → t = 10 − sqrt(R² − h²).
        assertTrue(query.sphereCast(0, 1, 0, 0.5, 1, 0, 0, 100, -1, hit));
        double t = 10.0 - Math.sqrt(1.5 * 1.5 - 1.0);
        assertEquals(t, hit.distance(), EPS);
        assertEquals((t - 10.0) / 1.5, hit.normalX(), NORMAL_EPS);
        assertEquals(1.0 / 1.5, hit.normalY(), NORMAL_EPS);
        assertEquals(0.0, hit.normalZ(), EPS);
        assertEquals(1.0, Math.sqrt(hit.normalX() * hit.normalX() + hit.normalY() * hit.normalY()), NORMAL_EPS);
        // Auf der Kollider-Oberfläche: Punkt = Mitte + Normale * Radius.
        assertEquals(10.0 + hit.normalX(), hit.pointX(), EPS);
        assertEquals(hit.normalY(), hit.pointY(), EPS);
        // Distanz-Grenze und Fehlschuss.
        assertFalse(query.sphereCast(0, 0, 0, 0.5, 1, 0, 0, 8.4, -1, hit));
        assertFalse(query.sphereCast(0, 3, 0, 0.5, 1, 0, 0, 100, -1, hit));
    }

    @Test
    void sphereCastAgainstBoxFaceAndEdge() {
        PhysicsWorld world = worldWith(new BoxShape(new Vec3(1, 1, 1)), new Vec3(10, 0, 0), Quat.IDENTITY);
        SceneQuery query = new SceneQuery(world);
        QueryHit hit = new QueryHit();
        assertTrue(query.sphereCast(0, 0, 0, 0.5, 1, 0, 0, 100, -1, hit));
        assertEquals(8.5, hit.distance(), EPS);
        assertEquals(-1.0, hit.normalX(), EPS);
        assertEquals(9.0, hit.pointX(), EPS);
        // Kante bei (x = 9, y = 1): (9 − t)² + 0,3² = 0,5² → t = 8,6; Normale (−0,8; 0,6; 0).
        assertTrue(query.sphereCast(0, 1.3, 0, 0.5, 1, 0, 0, 100, -1, hit));
        assertEquals(8.6, hit.distance(), EPS);
        assertEquals(-0.8, hit.normalX(), EPS);
        assertEquals(0.6, hit.normalY(), EPS);
        assertEquals(9.0, hit.pointX(), EPS);
        assertEquals(1.0, hit.pointY(), EPS);
    }

    @Test
    void boxCastAxisAlignedAndRotatedAgainstBox() {
        PhysicsWorld world = worldWith(new BoxShape(new Vec3(1, 1, 1)), new Vec3(10, 0, 0), Quat.IDENTITY);
        SceneQuery query = new SceneQuery(world);
        QueryHit hit = new QueryHit();
        assertTrue(query.boxCast(0, 0, 0, 0.5, 0.5, 0.5, Quat.IDENTITY, 1, 0, 0, 100, -1, hit));
        assertEquals(8.5, hit.distance(), EPS);
        assertEquals(-1.0, hit.normalX(), EPS);
        // Um Z gedreht (45°): vordere Ecke bei x = c + 0,5·√2.
        Quat rot = Quat.fromAxisAngle(Vec3.UNIT_Z, Math.PI / 4);
        assertTrue(query.boxCast(0, 0, 0, 0.5, 0.5, 0.5, rot, 1, 0, 0, 100, -1, hit));
        assertEquals(9.0 - 0.5 * Math.sqrt(2.0), hit.distance(), EPS);
        assertEquals(-1.0, hit.normalX(), EPS);
        assertEquals(0.0, hit.normalY(), EPS);
        assertEquals(9.0, hit.pointX(), EPS);
        assertEquals(0.0, hit.pointY(), EPS);
        // Diagonale Richtung gegen die Box-Unterseite: von unten nach oben auf die Fläche y = −1.
        PhysicsWorld floor = worldWith(new BoxShape(new Vec3(5, 1, 5)), new Vec3(0, 10, 0), Quat.IDENTITY);
        assertTrue(new SceneQuery(floor).boxCast(0, 0, 0, 1, 1, 1, Quat.IDENTITY, 0, 1, 0, 100, -1, hit));
        assertEquals(8.0, hit.distance(), EPS);
        assertEquals(0.0, hit.normalX(), EPS);
        assertEquals(-1.0, hit.normalY(), EPS);
    }

    @Test
    void capsuleCastAgainstSphereAndBox() {
        PhysicsWorld world = worldWith(new SphereShape(1.0), new Vec3(10, 0, 0), Quat.IDENTITY);
        SceneQuery query = new SceneQuery(world);
        QueryHit hit = new QueryHit();
        // Senkrechte Kapsel (Segment y ∈ [−1, 1], r = 0,5): die Segmentmitte trifft zuerst.
        assertTrue(query.capsuleCast(0, -1, 0, 0, 1, 0, 0.5, 1, 0, 0, 100, -1, hit));
        assertEquals(8.5, hit.distance(), EPS);
        assertEquals(-1.0, hit.normalX(), EPS);
        assertEquals(0.0, hit.normalY(), EPS);
        // Kapselende gegen Kugel: Segmentende (0, 1) auf Höhe der Kugelmitte, Kugel versetzt.
        PhysicsWorld high = worldWith(new SphereShape(1.0), new Vec3(10, 2, 0), Quat.IDENTITY);
        assertTrue(new SceneQuery(high).capsuleCast(0, -1, 0, 0, 1, 0, 0.5, 1, 0, 0, 100, -1, hit));
        // Nächster Segmentpunkt zur Kugelmitte (10, 2) ist (x, 1): dy = 1, R = 1,5 → t = 10 − sqrt(1,5² − 1).
        assertEquals(10.0 - Math.sqrt(1.5 * 1.5 - 1.0), hit.distance(), EPS);
        // Waagerechte Kapsel (Segment x ∈ [−1, 1]) gegen Box: Kappe trifft bei t + 1 + 0,5 = 9.
        PhysicsWorld box = worldWith(new BoxShape(new Vec3(1, 1, 1)), new Vec3(10, 0, 0), Quat.IDENTITY);
        assertTrue(new SceneQuery(box).capsuleCast(-1, 0, 0, 1, 0, 0, 0.5, 1, 0, 0, 100, -1, hit));
        assertEquals(7.5, hit.distance(), EPS);
        assertEquals(-1.0, hit.normalX(), EPS);
        assertEquals(9.0, hit.pointX(), EPS);
    }

    @Test
    void castPicksNearestBodyAndStartsInsideReportsZero() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody far = world.createBody(new SphereShape(1), 0, new Vec3(20, 0, 0), Quat.IDENTITY);
        RigidBody near = world.createBody(new SphereShape(1), 0, new Vec3(10, 0, 0), Quat.IDENTITY);
        SceneQuery query = new SceneQuery(world);
        QueryHit hit = new QueryHit();
        assertTrue(query.sphereCast(0, 0, 0, 0.5, 1, 0, 0, 100, -1, hit));
        assertSame(near, hit.body());
        assertTrue(query.sphereCast(10, 0, 0, 0.5, 1, 0, 0, 100, -1, hit));
        assertTrue(hit.startedInside());
        assertEquals(0.0, hit.distance(), 0.0);
        assertSame(far, far);
    }

    @Test
    void overlapQueriesUseExactShapesAndSortById() {
        PhysicsWorld world = new PhysicsWorld();
        // Raute (45° gedrehter Quader): ihre AABB-Ecke bei (1, 1) liegt außerhalb der Form.
        RigidBody diamond = world.createBody(new BoxShape(new Vec3(1, 1, 1)), 0, Vec3.ZERO,
                Quat.fromAxisAngle(Vec3.UNIT_Z, Math.PI / 4));
        RigidBody sphere = world.createBody(new SphereShape(1), 0, new Vec3(10, 0, 0), Quat.IDENTITY);
        RigidBody box = world.createBody(new BoxShape(new Vec3(1, 1, 1)), 0, new Vec3(0, 0, 10), Quat.IDENTITY);
        SceneQuery query = new SceneQuery(world);
        BodyList out = new BodyList(1);
        // Kugel in der AABB-Ecke der Raute: AABB überlappt, Form nicht.
        assertEquals(0, query.overlapSphere(1.2, 1.2, 0, 0.1, -1, out));
        assertEquals(1, query.overlapSphere(0.7, 0.7, 0, 0.1, -1, out));
        assertSame(diamond, out.get(0));
        assertEquals(2, query.overlapSphere(5, 0, 0, 4.5, -1, out));
        assertSame(diamond, out.get(0));
        assertSame(sphere, out.get(1));
        // Box-Überlappung (gedreht) und AABB-Überlappung.
        assertEquals(1, query.overlapBox(0, 0, 9, 0.5, 0.5, 0.5, Quat.IDENTITY, -1, out));
        assertSame(box, out.get(0));
        assertEquals(1, query.overlapBox(10, 0, 0, 0.2, 0.2, 0.2, Quat.fromAxisAngle(Vec3.UNIT_Y, 1.0), -1, out));
        assertSame(sphere, out.get(0));
        assertEquals(3, query.overlapAabb(-2, -2, -2, 12, 2, 12, -1, out));
        assertEquals(0, query.overlapAabb(20, 20, 20, 21, 21, 21, -1, out));
        // Layer-Filter.
        sphere.setCollisionBits(0b10, -1);
        assertEquals(1, query.overlapAabb(-2, -2, -2, 12, 2, 12, 0b10, out));
        assertSame(sphere, out.get(0));
    }

    @Test
    void warmLoopOfAllCastsAndOverlapsAllocatesNothing() {
        Random random = new Random(11);
        PhysicsWorld world = new PhysicsWorld();
        for (int i = 0; i < 300; i++) {
            Vec3 pos = new Vec3(random.nextDouble() * 30, random.nextDouble() * 30, random.nextDouble() * 30);
            Quat rot = Quat.fromAxisAngle(new Vec3(1, 2, 3).normalize(), random.nextDouble() * 3);
            switch (i % 3) {
                case 0 -> world.createBody(new BoxShape(new Vec3(0.5, 0.7, 0.9)), 0, pos, rot);
                case 1 -> world.createBody(new SphereShape(0.8), 0, pos, rot);
                default -> {
                    List<Vec3> pts = new ArrayList<>();
                    for (int p = 0; p < 8; p++) {
                        pts.add(new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()));
                    }
                    world.createBody(new ConvexHullShape(pts), 0, pos, rot);
                }
            }
        }
        SceneQuery query = new SceneQuery(world);
        QueryHit hit = new QueryHit();
        QueryHitList list = new QueryHitList(64);
        BodyList bodies = new BodyList(64);
        Quat castRot = Quat.fromAxisAngle(Vec3.UNIT_Y, 0.7);
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long threadId = Thread.currentThread().threadId();
        long allocated = 0;
        int hits = 0;
        for (int round = 0; round < 6; round++) {
            long before = threads.getThreadAllocatedBytes(threadId);
            for (int i = 0; i < 2_000; i++) {
                double x = (i * 7919 % 300) * 0.1;
                double y = (i * 104729 % 300) * 0.1;
                double z = (i * 1299709 % 300) * 0.1;
                hits += query.sphereCast(x, y, z, 0.4, 1, 0.3, 0.2, 30, -1, hit) ? 1 : 0;
                hits += query.boxCast(x, y, z, 0.3, 0.4, 0.5, castRot, 0.2, 1, 0.3, 30, -1, hit) ? 1 : 0;
                hits += query.capsuleCast(x, y, z, x, y + 0.8, z, 0.3, 0.3, 0.2, 1, 30, -1, hit) ? 1 : 0;
                hits += query.raycastFirst(x, y, z, 1, 0.3, 0.2, 30, -1, hit) ? 1 : 0;
                hits += query.raycastAll(x, y, z, 1, 0.3, 0.2, 30, -1, list);
                hits += query.overlapSphere(x, y, z, 2.0, -1, bodies);
                hits += query.overlapBox(x, y, z, 1, 1, 1, castRot, -1, bodies);
                hits += query.overlapAabb(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1, -1, bodies);
            }
            allocated = threads.getThreadAllocatedBytes(threadId) - before;
            if (round >= 2 && allocated == 0) {
                break;
            }
        }
        System.out.println("#3637 Warm-Loop: " + allocated + " Bytes allokiert, " + hits + " Treffer");
        assertTrue(hits > 0);
        assertEquals(0L, allocated, "Warm-Loop darf nichts allokieren");
    }
}
