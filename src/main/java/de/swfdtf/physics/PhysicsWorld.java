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
 *
 * <p><b>Kontakt-Warmstart beim Spawn</b> (P0-Welle 9b): Neu entstandene Manifolds haben keinen Vorframe-Impuls. Damit
 * ein frisch gespawnter Stapel nicht erst über viele Frames „einsackt“, bis sich die Warm-Start-Impulse durch die
 * Kette aufgebaut haben, werden ihre Normalimpulse aus dem getragenen Gewicht geschätzt: Körper werden entlang der
 * Schwerkraft von oben nach unten durchlaufen, jeder Körper verteilt seine Masse plus die auf ihm lastende Masse
 * gleichmäßig auf seine Auflage-Manifolds (Normale steiler als 45° gegen die Schwerkraft), und ein neues Manifold
 * erhält {@code Last · |g| · dt} (auf die Normale projiziert, gleichmäßig auf die Punkte verteilt). Der PGS-Löser
 * korrigiert die Schätzung anschließend wie jeden Warm-Start (akkumuliertes Clamping {@code λ ≥ 0}).</p>
 */
public final class PhysicsWorld implements FixedStepSimulation {

    /** Standard-Schwerkraft. */
    public static final Vec3 DEFAULT_GRAVITY = new Vec3(0.0, -9.81, 0.0);

    /** Abstand, bis zu dem spekulative Kontakte erzeugt werden (m). */
    public static final double SPECULATIVE_MARGIN = 0.02;

    /** Mindest-Kosinus zwischen Kontaktnormale und Gegenschwerkraft, ab dem ein Kontakt als Auflage gilt (45°). */
    private static final double SUPPORT_COSINE = Math.sqrt(0.5);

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
     * Verschiebt den Koordinatenursprung der Welt (Floating-Origin-Rebasing, {@code #3823}): Alle Körper werden um
     * {@code -offset} verschoben (Position und Vorgänger-Pose für die Render-Interpolation), ihre Broadphase-Proxies
     * sofort nachgeführt. Geschwindigkeiten, Orientierungen und Manifolds (lokale Anker) bleiben unverändert.
     *
     * @param offset Verschiebung des Ursprungs in alten Weltkoordinaten
     */
    public void shiftOrigin(Vec3 offset) {
        Vec3 delta = offset.negate();
        for (RigidBody b : bodies) {
            b.translate(delta);
            broadphase.moveProxy(b.proxyId(), b.worldBounds(), Vec3.ZERO);
        }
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
        List<ContactManifold> created = collide(dt);
        if (!created.isEmpty()) {
            estimateSpawnImpulses(created, dt);
        }
        for (RigidBody b : bodies) {
            b.integrateVelocity(gravity, dt);
        }
        solver.solve(new ArrayList<>(manifolds.values()), dt);
        for (RigidBody b : bodies) {
            b.integratePosition(dt);
        }
        stepCount++;
    }

    private List<ContactManifold> collide(double dt) {
        List<ContactManifold> created = new ArrayList<>();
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
                created.add(m);
            }
            m.refresh();
            warmStartHits += m.update(result.points(), result.complete());
            warmStartCandidates += result.points().size();
        }
        return created;
    }

    /**
     * Schätzt die Normalimpulse neu entstandener Manifolds aus dem getragenen Gewicht (siehe Klassendoku).
     *
     * @param created in diesem Schritt neu angelegte Manifolds
     * @param dt      Zeitschritt
     */
    private void estimateSpawnImpulses(List<ContactManifold> created, double dt) {
        double g = gravity.length();
        if (g == 0.0) {
            return;
        }
        Vec3 up = gravity.scale(-1.0 / g);
        // Auflagen je oberem Körper: Manifold, dessen Normale (zum oberen Körper) steil gegen die Schwerkraft zeigt.
        Map<RigidBody, List<ContactManifold>> supports = new HashMap<>();
        for (ContactManifold m : manifolds.values()) {
            if (m.pointCount() == 0) {
                continue;
            }
            double alignment = m.point(0).normal().dot(up);
            RigidBody upper = alignment >= SUPPORT_COSINE ? m.bodyB() : alignment <= -SUPPORT_COSINE ? m.bodyA() : null;
            if (upper != null && !upper.isStatic()) {
                supports.computeIfAbsent(upper, key -> new ArrayList<>()).add(m);
            }
        }
        if (supports.isEmpty()) {
            return;
        }
        List<RigidBody> order = new ArrayList<>(bodies);
        order.sort((x, y) -> {
            int c = Double.compare(y.position().dot(up), x.position().dot(up));
            return c != 0 ? c : Integer.compare(x.id(), y.id());
        });
        Map<RigidBody, Double> load = new HashMap<>();
        Map<ContactManifold, Double> manifoldLoad = new HashMap<>();
        for (RigidBody body : order) {
            List<ContactManifold> below = supports.get(body);
            if (body.isStatic() || below == null) {
                continue;
            }
            double carried = load.getOrDefault(body, 0.0) + 1.0 / body.inverseMass();
            double share = carried / below.size();
            for (ContactManifold m : below) {
                manifoldLoad.merge(m, share, Double::sum);
                RigidBody lower = m.bodyA() == body ? m.bodyB() : m.bodyA();
                if (!lower.isStatic() && lower.position().dot(up) < body.position().dot(up)) {
                    load.merge(lower, share, Double::sum);
                }
            }
        }
        for (ContactManifold m : created) {
            Double carried = manifoldLoad.get(m);
            if (carried == null) {
                continue;
            }
            int count = m.pointCount();
            double cosine = Math.abs(m.point(0).normal().dot(up));
            double perPoint = carried * g * dt / cosine / count;
            for (int i = 0; i < count; i++) {
                m.point(i).normalImpulse = perPoint;
            }
        }
    }

    private static long key(int idA, int idB) {
        return ((long) idA << 32) | (idB & 0xFFFF_FFFFL);
    }
}
