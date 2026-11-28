package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Deterministische 3D-Starrkörperwelt ({@code #3622}–{@code #3626}).
 *
 * <p>Ein {@link #step(double)} führt aus: Pose-Historie sichern → Broadphase ({@link BroadphasePairCache}) →
 * Narrowphase ({@link ContactGenerator}, GJK/EPA + Box-Clipping) mit persistenten {@link ContactManifold}s →
 * Schwerkraft → {@link ContactSolver} (PGS mit Warm-Starting) → semi-implizite Positionsintegration. Körper werden in
 * aufsteigender ID-Reihenfolge, Paare und Manifolds nach {@code (idA, idB)} sortiert verarbeitet; identische
 * Eingaben liefern daher bitidentische Posen. Nicht thread-sicher.</p>
 */
public final class PhysicsWorld implements FixedStepSimulation {

    /** Standard-Schwerkraft. */
    public static final Vec3 DEFAULT_GRAVITY = new Vec3(0.0, -9.81, 0.0);

    /** Abstand, bis zu dem spekulative Kontakte erzeugt werden (m). */
    public static final double SPECULATIVE_MARGIN = 0.02;

    private final List<RigidBody> bodies = new ArrayList<>();
    private final Map<Integer, RigidBody> bodiesById = new HashMap<>();
    private final BroadphasePairCache broadphase = new BroadphasePairCache();
    private final TreeMap<Long, ContactManifold> manifolds = new TreeMap<>();
    private final ContactSolver solver;
    private Vec3 gravity = DEFAULT_GRAVITY;
    private int nextId;
    private long stepCount;
    private long warmStartHits;
    private long warmStartCandidates;

    /**
     * Erzeugt eine Welt mit 8 Velocity-Iterationen, Split-Impulse-Baumgarte 0,5 und 0,2 mm Slop.
     */
    public PhysicsWorld() {
        this(new ContactSolver(ContactSolver.DEFAULT_VELOCITY_ITERATIONS, 0.5, 0.0002));
    }

    /**
     * Erzeugt eine Welt mit eigenem Löser.
     *
     * @param solver Kontaktlöser
     */
    public PhysicsWorld(ContactSolver solver) {
        this.solver = solver;
    }

    /**
     * Legt einen Körper an; die ID wird aufsteigend vergeben.
     *
     * @param shape       konvexe Form
     * @param mass        Masse in kg ({@code 0} = statisch)
     * @param position    Startposition
     * @param orientation Startorientierung
     * @return neuer Körper
     */
    public RigidBody createBody(ConvexShape shape, double mass, Vec3 position, Quat orientation) {
        RigidBody body = new RigidBody(nextId++, shape, mass, position, orientation);
        body.setProxyId(broadphase.createProxy(body.worldBounds(), body.id()));
        bodies.add(body);
        bodiesById.put(body.id(), body);
        return body;
    }

    /**
     * Entfernt einen Körper samt Broadphase-Proxy und Manifolds.
     *
     * @param body zu entfernender Körper
     */
    public void removeBody(RigidBody body) {
        if (bodiesById.remove(body.id()) == null) {
            return;
        }
        bodies.remove(body);
        broadphase.destroyProxy(body.proxyId());
        manifolds.values().removeIf(m -> m.bodyA() == body || m.bodyB() == body);
    }

    /**
     * Körper in ID-Reihenfolge.
     *
     * @return unveränderliche Sicht
     */
    public List<RigidBody> bodies() {
        return Collections.unmodifiableList(bodies);
    }

    /**
     * Setzt die Schwerkraft.
     *
     * @param gravity Beschleunigung in m/s²
     */
    public void setGravity(Vec3 gravity) {
        this.gravity = gravity;
    }

    /**
     * Anzahl ausgeführter Schritte.
     *
     * @return Schrittzähler
     */
    public long stepCount() {
        return stepCount;
    }

    /**
     * Liefert das Manifold eines Körperpaars, falls vorhanden.
     *
     * @param a erster Körper
     * @param b zweiter Körper
     * @return Manifold oder {@code null}
     */
    public ContactManifold manifold(RigidBody a, RigidBody b) {
        return manifolds.get(key(Math.min(a.id(), b.id()), Math.max(a.id(), b.id())));
    }

    /**
     * Alle aktiven Manifolds in {@code (idA, idB)}-Reihenfolge.
     *
     * @return Kopie der Manifold-Liste
     */
    public List<ContactManifold> manifolds() {
        return new ArrayList<>(manifolds.values());
    }

    /**
     * Warm-Start-Cache-Trefferrate seit dem letzten {@link #resetStatistics()}.
     *
     * @return Treffer / Kandidaten (1, wenn noch keine Kandidaten)
     */
    public double warmStartHitRate() {
        return warmStartCandidates == 0 ? 1.0 : (double) warmStartHits / (double) warmStartCandidates;
    }

    /**
     * Setzt die Warm-Start-Statistik zurück.
     */
    public void resetStatistics() {
        warmStartHits = 0;
        warmStartCandidates = 0;
    }

    @Override
    public void step(double dt) {
        for (RigidBody b : bodies) {
            b.storePreviousPose();
        }
        collide(dt);
        for (RigidBody b : bodies) {
            b.integrateVelocity(gravity, dt);
        }
        solver.solve(new ArrayList<>(manifolds.values()), dt);
        for (RigidBody b : bodies) {
            b.integratePosition(dt);
        }
        stepCount++;
    }

    private void collide(double dt) {
        for (RigidBody b : bodies) {
            if (!b.isStatic()) {
                Vec3 displacement = b.linearVelocity().scale(dt);
                broadphase.moveProxy(b.proxyId(), b.worldBounds(), displacement);
            }
        }
        DynamicAabbTree tree = broadphase.tree();
        int count = broadphase.updatePairs();
        long[] keys = new long[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            long pair = broadphase.pairAt(i);
            int idA = tree.userData(BroadphasePairCache.proxyA(pair));
            int idB = tree.userData(BroadphasePairCache.proxyB(pair));
            RigidBody a = bodiesById.get(Math.min(idA, idB));
            RigidBody b = bodiesById.get(Math.max(idA, idB));
            if (a.isStatic() && b.isStatic()) {
                continue;
            }
            keys[n++] = key(a.id(), b.id());
        }
        Arrays.sort(keys, 0, n);
        // Manifolds ohne Broadphase-Paar verwerfen.
        Iterator<Map.Entry<Long, ContactManifold>> it = manifolds.entrySet().iterator();
        while (it.hasNext()) {
            if (Arrays.binarySearch(keys, 0, n, it.next().getKey()) < 0) {
                it.remove();
            }
        }
        for (int i = 0; i < n; i++) {
            long k = keys[i];
            RigidBody a = bodiesById.get((int) (k >>> 32));
            RigidBody b = bodiesById.get((int) k);
            ContactGenerator.Result result = ContactGenerator.generate(a, b, SPECULATIVE_MARGIN);
            ContactManifold m = manifolds.get(k);
            if (result.points().isEmpty()) {
                if (m != null && result.complete()) {
                    manifolds.remove(k);
                } else if (m != null) {
                    m.refresh();
                }
                continue;
            }
            if (m == null) {
                m = new ContactManifold(a, b, ContactManifold.DEFAULT_BREAKING_THRESHOLD);
                manifolds.put(k, m);
            }
            m.refresh();
            warmStartHits += m.update(result.points(), result.complete());
            warmStartCandidates += result.points().size();
        }
    }

    private static long key(int idA, int idB) {
        return ((long) idA << 32) | (idB & 0xFFFF_FFFFL);
    }
}
