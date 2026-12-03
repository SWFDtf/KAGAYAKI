package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3633}: Paare mit {@code (A.mask & B.cat) == 0} werden bereits in der Broadphase
 * verworfen und erzeugen keine Contacts; {@link LayerMatrix} ist symmetrisch; der Welt-Callback ist optional.
 */
class CollisionLayerFilterTest {

    private static PhysicsWorld world() {
        PhysicsWorld w = new PhysicsWorld();
        w.setGravity(Vec3.ZERO);
        return w;
    }

    private static RigidBody box(PhysicsWorld w, double x, int category, int mask) {
        RigidBody b = w.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, new Vec3(x, 0, 0), Quat.IDENTITY);
        b.setCollisionBits(category, mask);
        return b;
    }

    @Test
    void maskedPairsNeverReachBroadphaseOrNarrowphase() {
        PhysicsWorld w = world();
        RigidBody a = box(w, 0.0, 1, 2);
        RigidBody b = box(w, 0.8, 2, 1);
        RigidBody c = box(w, 0.4, 4, -1);
        w.step(1.0 / 60.0);
        // A-C: (A.mask & C.cat) == 0; B-C: (B.mask & C.cat) == 0; nur A-B bleibt
        assertEquals(1, w.broadphasePairCount());
        assertTrue(w.manifold(a, b) != null && w.manifold(a, b).pointCount() > 0);
        assertEquals(null, w.manifold(a, c));
        assertEquals(null, w.manifold(b, c));
        assertEquals(1, w.manifolds().size());
    }

    @Test
    void oneSidedMaskIsEnoughToDropThePair() {
        PhysicsWorld w = world();
        RigidBody a = box(w, 0.0, 1, 2);      // A.mask & B.cat == 0
        RigidBody b = box(w, 0.8, 4, -1);     // B.mask & A.cat != 0
        w.step(1.0 / 60.0);
        assertEquals(0, w.broadphasePairCount());
        assertEquals(null, w.manifold(a, b));
        // symmetrisch auch umgekehrt vergeben
        PhysicsWorld w2 = world();
        RigidBody a2 = box(w2, 0.0, 4, -1);
        RigidBody b2 = box(w2, 0.8, 1, 2);
        w2.step(1.0 / 60.0);
        assertEquals(0, w2.broadphasePairCount());
        assertEquals(null, w2.manifold(a2, b2));
    }

    @Test
    void defaultsCollideAndOverlappingBodiesPassThroughWhenFiltered() {
        PhysicsWorld w = world();
        RigidBody a = box(w, 0.0, 1, -1);
        RigidBody b = box(w, 0.9, 1, -1);
        w.step(1.0 / 60.0);
        assertEquals(1, w.broadphasePairCount());
        assertTrue(w.manifold(a, b) != null && w.manifold(a, b).pointCount() > 0);

        PhysicsWorld f = world();
        RigidBody fa = box(f, 0.0, 1, 2);
        RigidBody fb = box(f, 0.9, 2, 1 << 5);
        fb.setLinearVelocity(new Vec3(-1, 0, 0));
        for (int i = 0; i < 30; i++) {
            f.step(1.0 / 60.0);
        }
        assertEquals(-1.0, fb.linearVelocity().x(), 1.0e-12, "keine Impulse durch gefiltertes Paar");
        assertEquals(0.0, fa.linearVelocity().length(), 1.0e-12);
        assertEquals(0, f.manifolds().size());
    }

    @Test
    void runtimeChangeOfBitsAndRefresh() {
        PhysicsWorld w = world();
        RigidBody a = box(w, 0.0, 1, -1);
        RigidBody b = box(w, 0.8, 1, -1);
        w.step(1.0 / 60.0);
        assertEquals(1, w.broadphasePairCount());
        a.setCollisionBits(1, 0);
        w.refreshCollisionFilter();
        assertEquals(0, w.broadphasePairCount());
        w.step(1.0 / 60.0);
        assertEquals(null, w.manifold(a, b));
        a.setCollisionBits(1, -1);
        w.refreshCollisionFilter();
        w.step(1.0 / 60.0);
        assertEquals(1, w.broadphasePairCount());
        assertTrue(w.manifold(a, b) != null);
    }

    @Test
    void layerMatrixIsSymmetricAndFiltersPairs() {
        LayerMatrix m = new LayerMatrix();
        assertTrue(m.collides(3, 7));
        m.setCollides(3, 7, false);
        assertFalse(m.collides(3, 7));
        assertFalse(m.collides(7, 3));
        assertTrue(m.collides(3, 3));
        m.setCollides(7, 3, true);
        assertTrue(m.collides(3, 7));
        assertThrows(IllegalArgumentException.class, () -> m.setCollides(32, 0, true));
        assertTrue(m.collidesMasks(1 << 3 | 1 << 4, 1 << 7));
        m.setCollides(3, 7, false);
        m.setCollides(4, 7, false);
        assertFalse(m.collidesMasks(1 << 3 | 1 << 4, 1 << 7));

        PhysicsWorld w = world();
        w.setLayerMatrix(m);
        RigidBody a = box(w, 0.0, 1 << 3, -1);
        RigidBody b = box(w, 0.8, 1 << 7, -1);
        RigidBody c = box(w, 0.4, 1 << 9, -1);
        w.step(1.0 / 60.0);
        assertEquals(null, w.manifold(a, b));
        assertTrue(w.manifold(a, c) != null);
        assertTrue(w.manifold(b, c) != null);
        assertEquals(2, w.broadphasePairCount());
    }

    @Test
    void customCallbackFiltersPerWorld() {
        PhysicsWorld w = world();
        RigidBody a = box(w, 0.0, 1, -1);
        RigidBody b = box(w, 0.8, 1, -1);
        RigidBody c = box(w, 0.4, 1, -1);
        w.setPairFilter((x, y) -> x != c && y != c);
        w.step(1.0 / 60.0);
        assertEquals(1, w.broadphasePairCount());
        assertTrue(w.manifold(a, b) != null);
        assertEquals(null, w.manifold(a, c));
        w.setPairFilter(null);
        w.step(1.0 / 60.0);
        assertEquals(3, w.broadphasePairCount());
    }
}
