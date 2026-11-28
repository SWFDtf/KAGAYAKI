package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Persistentes Contact-Manifold-Caching ({@code #3626}).
 */
class ContactManifoldTest {

    /**
     * Akzeptanz {@code #3626}: stabile 4-Punkt-Manifolds auf ruhenden Boxen und Warm-Start-Cache-Trefferrate &gt; 95 %.
     */
    @Test
    void restingBoxesKeepStableFourPointManifoldsWithHighWarmStartHitRate() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody ground = world.createBody(new BoxShape(new Vec3(10, 0.5, 10)), 0.0, new Vec3(0, -0.5, 0),
                Quat.IDENTITY);
        List<RigidBody> boxes = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            boxes.add(world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0,
                    new Vec3(-4 + 2 * i, 0.5, 0.3 * i), Quat.fromAxisAngle(Vec3.UNIT_Y, 0.2 * i)));
        }
        for (int t = 0; t < 60; t++) {
            world.step(1.0 / 60.0);
        }
        world.resetStatistics();
        List<Set<Integer>> featureSets = new ArrayList<>();
        for (RigidBody b : boxes) {
            featureSets.add(features(world.manifold(ground, b)));
        }
        for (int t = 0; t < 300; t++) {
            world.step(1.0 / 60.0);
            for (int i = 0; i < boxes.size(); i++) {
                ContactManifold m = world.manifold(ground, boxes.get(i));
                assertEquals(4, m.pointCount(), "4-point manifold at tick " + t);
                assertEquals(featureSets.get(i), features(m), "stable feature ids");
                for (int k = 0; k < 4; k++) {
                    assertTrue(m.point(k).warmStarted());
                    assertTrue(m.point(k).normalImpulse() >= 0.0);
                }
            }
        }
        double hitRate = world.warmStartHitRate();
        System.out.printf("[#3626] Warm-Start-Trefferrate im Ruhezustand: %.2f %%%n", hitRate * 100);
        assertTrue(hitRate > 0.95, "hit rate " + hitRate);
        // Die vier Punkte spannen die gesamte Bodenfläche der Box auf (1 m²).
        ContactManifold m = world.manifold(ground, boxes.get(2));
        assertEquals(1.0, quadArea(m), 1e-3);
    }

    @Test
    void driftedPointsAreInvalidatedAutomatically() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody a = world.createBody(new BoxShape(new Vec3(5, 0.5, 5)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        RigidBody b = world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, new Vec3(0, 0.499, 0),
                Quat.IDENTITY);
        ContactManifold m = new ContactManifold(a, b, 0.02);
        ContactGenerator.Result r = ContactGenerator.generate(a, b, PhysicsWorld.SPECULATIVE_MARGIN);
        assertTrue(r.complete());
        assertEquals(0, m.update(r.points(), true));
        assertEquals(4, m.pointCount());
        // Tangentiale Drift > Schwelle verwirft alle Punkte.
        b.setPosition(new Vec3(0.05, 0.499, 0));
        assertEquals(4, m.refresh());
        assertEquals(0, m.pointCount());
        // Normale Drift (Abheben) > Schwelle verwirft ebenfalls.
        b.setPosition(new Vec3(0, 0.499, 0));
        m.update(ContactGenerator.generate(a, b, PhysicsWorld.SPECULATIVE_MARGIN).points(), true);
        b.setPosition(new Vec3(0, 0.6, 0));
        assertEquals(4, m.refresh());
        // Kleine Drift bleibt erhalten und wird wieder getroffen.
        b.setPosition(new Vec3(0, 0.499, 0));
        m.update(ContactGenerator.generate(a, b, PhysicsWorld.SPECULATIVE_MARGIN).points(), true);
        b.setPosition(new Vec3(0.001, 0.4995, 0));
        assertEquals(0, m.refresh());
        assertEquals(4, m.update(ContactGenerator.generate(a, b, PhysicsWorld.SPECULATIVE_MARGIN).points(), true));
    }

    @Test
    void reductionKeepsMaximumAreaQuad() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody a = world.createBody(new BoxShape(new Vec3(5, 0.5, 5)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        RigidBody b = world.createBody(new BoxShape(new Vec3(1, 1, 1)), 1.0, new Vec3(0, 1, 0), Quat.IDENTITY);
        Vec3 n = Vec3.UNIT_Y;
        List<ContactPoint> candidates = new ArrayList<>();
        double[][] xz = {{0.1, 0.1}, {1, 1}, {-1, 1}, {0.2, -0.3}, {-1, -1}, {1, -1}, {0, 0.9}};
        for (int i = 0; i < xz.length; i++) {
            Vec3 p = new Vec3(xz[i][0], 0, xz[i][1]);
            candidates.add(new ContactPoint(i, a, b, p, p.add(new Vec3(0, -0.001 * (i == 3 ? 2 : 1), 0)), n));
        }
        List<ContactPoint> reduced = ContactManifold.reduce(candidates);
        assertEquals(4, reduced.size());
        Set<Integer> ids = new HashSet<>();
        for (ContactPoint p : reduced) {
            ids.add(p.featureId());
        }
        // Tiefster Punkt (id 3) bleibt erhalten; die übrigen drei maximieren die Fläche.
        assertTrue(ids.contains(3));
        assertFalse(ids.contains(0));
        assertFalse(ids.contains(6));
    }

    private static Set<Integer> features(ContactManifold m) {
        Set<Integer> ids = new HashSet<>();
        for (int k = 0; k < m.pointCount(); k++) {
            ids.add(m.point(k).featureId());
        }
        return ids;
    }

    private static double quadArea(ContactManifold m) {
        Vec3 c = Vec3.ZERO;
        for (int k = 0; k < 4; k++) {
            c = c.add(m.point(k).worldA());
        }
        c = c.scale(0.25);
        List<Vec3> pts = new ArrayList<>();
        for (int k = 0; k < 4; k++) {
            pts.add(m.point(k).worldA());
        }
        final Vec3 center = c;
        pts.sort((p, q) -> Double.compare(Math.atan2(p.z() - center.z(), p.x() - center.x()),
                Math.atan2(q.z() - center.z(), q.x() - center.x())));
        double area = 0;
        for (int k = 0; k < 4; k++) {
            Vec3 p = pts.get(k);
            Vec3 q = pts.get((k + 1) % 4);
            area += p.x() * q.z() - q.x() * p.z();
        }
        return Math.abs(area) * 0.5;
    }
}
