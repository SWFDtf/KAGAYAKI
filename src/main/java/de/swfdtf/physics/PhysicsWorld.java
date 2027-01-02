package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.nio.ByteBuffer;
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
 *
 * <p><b>Sleeping</b> ({@code #3630}): Nach jedem Schritt gruppiert der {@link IslandBuilder} die aktiven Körper über
 * ihre Kontakte; ein Island, dessen Körper alle {@link #setSleepThresholds(double, double, double) Zeit} lang unter
 * den Geschwindigkeitsschwellen blieben, schläft ein. Schlafende Körper werden weder integriert noch gelöst noch in
 * der Narrowphase gegeneinander/gegen Statik geprüft; ein bewegter Körper, der sie berührt, weckt den ganzen
 * Island. Sind alle Körper statisch oder schlafend, kostet {@link #step(double)} nur eine Schleife über die Körper.</p>
 */
public final class PhysicsWorld implements FixedStepSimulation {

    /** Standard-Schwerkraft. */
    public static final Vec3 DEFAULT_GRAVITY = new Vec3(0.0, -9.81, 0.0);

    /** Abstand, bis zu dem spekulative Kontakte erzeugt werden (m). */
    public static final double SPECULATIVE_MARGIN = 0.02;

    /** Mindest-Kosinus zwischen Kontaktnormale und Gegenschwerkraft, ab dem ein Kontakt als Auflage gilt (45°). */
    private static final double SUPPORT_COSINE = Math.sqrt(0.5);

    /** Standardanzahl der gekoppelten Runden zwischen spekulativen Kontakten und Gelenken ({@code #3654}). */
    private static final int COUPLED_SPECULATIVE_PASSES = 6;

    private final List<RigidBody> bodies = new ArrayList<>();
    private final Map<Integer, RigidBody> bodiesById = new HashMap<>();
    private BroadphasePairCache broadphase = new BroadphasePairCache();
    private BroadphaseMode broadphaseMode = BroadphaseMode.BVH;
    private SweepAndPruneBroadphase sap;
    private SpatialHashBroadphase spatialHash;
    private double spatialHashCellSize = 1.0;
    private boolean speculativeContactsEnabled;
    private final TreeMap<Long, ContactManifold> manifolds = new TreeMap<>();
    private final ContactSolver solver;
    private Vec3 gravity = DEFAULT_GRAVITY;
    private final IslandBuilder islandBuilder = new IslandBuilder();
    private boolean sleepingEnabled = true;
    private double sleepLinearThreshold = 0.05;
    private double sleepAngularThreshold = 0.05;
    private double timeToSleep = 0.5;
    private int nextId;
    private int structureVersion;
    private final JointSet joints = new JointSet();
    private long stepCount;
    private long warmStartHits;
    private long warmStartCandidates;
    private LayerMatrix layerMatrix;
    private CollisionPairFilter pairFilter;
    private SolverMode solverMode = SolverMode.SEQUENTIAL_IMPULSE;
    private final XpbdSolver xpbd = new XpbdSolver();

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
        this.broadphase.setPairFilter(this::pairAllowed);
    }

    /**
     * Wählt den Löser-Modus ({@code #3642}); der Wechsel weckt alle Körper und verwirft die persistenten Manifolds.
     *
     * @param mode {@link SolverMode#SEQUENTIAL_IMPULSE} (Standard) oder {@link SolverMode#XPBD}
     */
    public void setSolverMode(SolverMode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("mode must not be null");
        }
        if (mode != solverMode) {
            solverMode = mode;
            manifolds.clear();
            for (RigidBody b : bodies) {
                b.wakeUp();
            }
        }
    }

    /**
     * Aktueller Löser-Modus.
     *
     * @return Modus
     */
    public SolverMode solverMode() {
        return solverMode;
    }

    /**
     * Setzt die Substep-Zahl des {@link SolverMode#XPBD}-Modus (Standard 10).
     *
     * @param substeps Substeps je Schritt, mindestens 1
     */
    public void setXpbdSubsteps(int substeps) {
        xpbd.setSubsteps(substeps);
    }

    /**
     * Setzt die Zahl der Löser-Runden je Substep im XPBD-Modus (Standard 4).
     *
     * @param iterations Runden je Substep, mindestens 1
     */
    public void setXpbdIterations(int iterations) {
        xpbd.setIterations(iterations);
    }

    /**
     * Substep-Zahl des XPBD-Modus.
     *
     * @return Substeps je Schritt
     */
    public int xpbdSubsteps() {
        return xpbd.substeps();
    }

    /**
     * Setzt die Ebenen-Matrix ({@code #3633}); {@code null} = alle Ebenen kollidieren. Wirkt auf neu entstehende
     * Paare, bestehende Paare werden sofort neu bewertet.
     *
     * @param matrix Matrix oder {@code null}
     */
    public void setLayerMatrix(LayerMatrix matrix) {
        this.layerMatrix = matrix;
        refreshCollisionFilter();
    }

    /**
     * Setzt den optionalen Filter-Callback pro Welt ({@code #3633}); {@code null} = kein Filter.
     *
     * @param filter Callback oder {@code null}
     */
    public void setPairFilter(CollisionPairFilter filter) {
        this.pairFilter = filter;
        refreshCollisionFilter();
    }

    /**
     * Aktiver Broadphase-Algorithmus ({@code #3623}, {@code #3652}, {@code #3653}).
     *
     * @return Modus
     */
    public BroadphaseMode broadphaseMode() {
        return broadphaseMode;
    }

    /**
     * Wechselt den Broadphase-Algorithmus und übernimmt alle vorhandenen Körper in die neue Struktur.
     * {@link SceneQuery} und {@link TriggerSystem} arbeiten weiterhin auf dem BVH-Baum ({@link BroadphaseMode#BVH}).
     *
     * @param mode neuer Modus
     */
    public void setBroadphaseMode(BroadphaseMode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("mode must not be null");
        }
        if (mode == broadphaseMode) {
            return;
        }
        broadphaseMode = mode;
        initBroadphase();
    }

    /**
     * Setzt die feste Zellgröße für {@link BroadphaseMode#SPATIAL_HASH} (Standard {@code 1.0}).
     *
     * @param cellSize positive Zellgröße in Metern
     */
    public void setSpatialHashCellSize(double cellSize) {
        if (!(cellSize > 0.0) || !Double.isFinite(cellSize)) {
            throw new IllegalArgumentException("cellSize must be finite and > 0");
        }
        this.spatialHashCellSize = cellSize;
        if (broadphaseMode == BroadphaseMode.SPATIAL_HASH) {
            initBroadphase();
        }
    }

    /**
     * Gibt an, ob geschwindigkeits- und rotationsabhängige spekulative Kontakte ({@code #3654}) aktiv sind.
     *
     * @return {@code true}, wenn aktiv
     */
    public boolean isSpeculativeContactsEnabled() {
        return speculativeContactsEnabled;
    }

    /**
     * Aktiviert oder deaktiviert geschwindigkeits- und rotationsabhängige spekulative Kontakte ({@code #3654};
     * Standard {@code false}).
     *
     * @param enabled {@code true} = aktiv
     */
    public void setSpeculativeContactsEnabled(boolean enabled) {
        this.speculativeContactsEnabled = enabled;
    }

    /**
     * Setzt den Listener für gebrochene Gelenke ({@code #3655}).
     *
     * @param listener Callback oder {@code null}
     */
    public void setJointBreakListener(JointBreakListener listener) {
        joints.setBreakListener(listener);
    }

    private void initBroadphase() {
        sap = null;
        spatialHash = null;
        switch (broadphaseMode) {
            case BVH -> {
                broadphase = new BroadphasePairCache();
                broadphase.setPairFilter(this::pairAllowed);
                for (RigidBody b : bodies) {
                    b.setProxyId(broadphase.createProxy(b.worldBounds(), b.id()));
                }
            }
            case SAP_3D -> {
                sap = new SweepAndPruneBroadphase(SweepAndPruneBroadphase.Mode.SAP_3D);
                sap.setPairFilter(this::pairAllowed);
                for (RigidBody b : bodies) {
                    b.setProxyId(sap.createProxy(b.worldBounds(), b.id()));
                }
            }
            case SAP_1D -> {
                sap = new SweepAndPruneBroadphase(SweepAndPruneBroadphase.Mode.SAP_1D);
                sap.setPairFilter(this::pairAllowed);
                for (RigidBody b : bodies) {
                    b.setProxyId(sap.createProxy(b.worldBounds(), b.id()));
                }
            }
            case SPATIAL_HASH -> {
                spatialHash = new SpatialHashBroadphase(spatialHashCellSize);
                spatialHash.setPairFilter(this::pairAllowed);
                for (RigidBody b : bodies) {
                    b.setProxyId(spatialHash.createProxy(b.worldBounds(), b.id()));
                }
            }
        }
        structureVersion++;
    }

    private int bpCreateProxy(Aabb bounds, int id) {
        return switch (broadphaseMode) {
            case BVH -> broadphase.createProxy(bounds, id);
            case SAP_3D, SAP_1D -> sap.createProxy(bounds, id);
            case SPATIAL_HASH -> spatialHash.createProxy(bounds, id);
        };
    }

    private void bpDestroyProxy(int proxyId) {
        switch (broadphaseMode) {
            case BVH -> broadphase.destroyProxy(proxyId);
            case SAP_3D, SAP_1D -> sap.destroyProxy(proxyId);
            case SPATIAL_HASH -> spatialHash.destroyProxy(proxyId);
        }
    }

    private boolean bpMoveProxy(int proxyId, Aabb bounds, Vec3 displacement) {
        return switch (broadphaseMode) {
            case BVH -> broadphase.moveProxy(proxyId, bounds, displacement);
            case SAP_3D, SAP_1D -> sap.moveProxy(proxyId, bounds, displacement);
            case SPATIAL_HASH -> spatialHash.moveProxy(proxyId, bounds, displacement);
        };
    }

    private int bpUpdatePairs() {
        return switch (broadphaseMode) {
            case BVH -> broadphase.updatePairs();
            case SAP_3D, SAP_1D -> sap.updatePairs();
            case SPATIAL_HASH -> spatialHash.updatePairs();
        };
    }

    private int bpPairCount() {
        return switch (broadphaseMode) {
            case BVH -> broadphase.pairCount();
            case SAP_3D, SAP_1D -> sap.pairCount();
            case SPATIAL_HASH -> spatialHash.pairCount();
        };
    }

    private long bpPairAt(int index) {
        return switch (broadphaseMode) {
            case BVH -> broadphase.pairAt(index);
            case SAP_3D, SAP_1D -> sap.pairAt(index);
            case SPATIAL_HASH -> spatialHash.pairAt(index);
        };
    }

    private int bpUserData(int proxyId) {
        return switch (broadphaseMode) {
            case BVH -> broadphase.tree().userData(proxyId);
            case SAP_3D, SAP_1D -> sap.userData(proxyId);
            case SPATIAL_HASH -> spatialHash.userData(proxyId);
        };
    }

    /**
     * Bewertet alle Paare nach Änderung von Kategorie-/Masken-Bits, Matrix oder Callback neu: nicht mehr erlaubte
     * Paare verschwinden aus der Broadphase, neu erlaubte entstehen im nächsten Schritt.
     */
    public void refreshCollisionFilter() {
        switch (broadphaseMode) {
            case BVH -> {
                broadphase.setPairFilter(this::pairAllowed);
                for (RigidBody b : bodies) {
                    broadphase.requeue(b.proxyId());
                }
            }
            case SAP_3D, SAP_1D -> {
                sap.setPairFilter(this::pairAllowed);
                for (RigidBody b : bodies) {
                    sap.requeue(b.proxyId());
                }
            }
            case SPATIAL_HASH -> spatialHash.setPairFilter(this::pairAllowed);
        }
    }

    /** Anzahl der Broadphase-Paare (für Tests der Filterstufen). */
    int broadphasePairCount() {
        return bpPairCount();
    }

    /** Filterstufen der Broadphase: Bits (beidseitig), Ebenen-Matrix, Callback. */
    private boolean pairAllowed(int idA, int idB) {
        RigidBody a = bodiesById.get(idA);
        RigidBody b = bodiesById.get(idB);
        if (a == null || b == null) {
            return true;
        }
        if ((a.maskBits() & b.categoryBits()) == 0 || (b.maskBits() & a.categoryBits()) == 0) {
            return false;
        }
        if (layerMatrix != null && !layerMatrix.collidesMasks(a.categoryBits(), b.categoryBits())) {
            return false;
        }
        return pairFilter == null || pairFilter.shouldCollide(a, b);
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
        structureVersion++;
        body.setProxyId(bpCreateProxy(body.worldBounds(), body.id()));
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
        body.wakeUp();
        structureVersion++;
        joints.removeBody(body);
        bodies.remove(body);
        bpDestroyProxy(body.proxyId());
        manifolds.values().removeIf(m -> {
            boolean involved = m.bodyA() == body || m.bodyB() == body;
            if (involved) {
                // Die Auflage fällt weg: Nachbarn müssen aufwachen.
                (m.bodyA() == body ? m.bodyB() : m.bodyA()).wakeUp();
            }
            return involved;
        });
    }

    /**
     * Fügt ein Gelenk hinzu ({@code #3639}–{@code #3641}); beide Körper müssen zu dieser Welt gehören. Verbundene
     * Körper kollidieren nur bei {@link Joint#setCollideConnected(boolean) collideConnected}.
     *
     * @param joint Gelenk
     */
    public void addJoint(Joint joint) {
        if (bodiesById.get(joint.bodyA().id()) != joint.bodyA()
                || bodiesById.get(joint.bodyB().id()) != joint.bodyB()) {
            throw new IllegalArgumentException("joint bodies must belong to this world");
        }
        joints.add(joint);
        manifolds.values().removeIf(m -> joints.suppressesContact(m.bodyA(), m.bodyB()));
    }

    /**
     * Entfernt ein Gelenk.
     *
     * @param joint Gelenk
     */
    public void removeJoint(Joint joint) {
        joints.remove(joint);
    }

    /**
     * Alle Gelenke in Einfügereihenfolge.
     *
     * @return unveränderliche Sicht
     */
    public List<Joint> joints() {
        return joints.list();
    }

    /**
     * Setzt die Iterationszahlen des Gelenklösers (Standard 30 Geschwindigkeits-, 10 Positionsiterationen).
     *
     * @param velocityIterations Geschwindigkeitsiterationen (mindestens 1)
     * @param positionIterations Positionsiterationen (mindestens 0)
     */
    public void setJointIterations(int velocityIterations, int positionIterations) {
        joints.setIterations(velocityIterations, positionIterations);
    }

    /**
     * Baut den Broadphase-Baum neu auf (Bulk-Optimierung nach dem Massenladen); Körper, Proxy-IDs und Paare bleiben
     * unverändert, Strahl- und Überlappungsabfragen werden schneller.
     */
    public void rebuildBroadphase() {
        if (broadphaseMode == BroadphaseMode.BVH) {
            broadphase.tree().rebuild();
        }
    }

    /** Broadphase-Tree (paketintern für {@link SceneQuery} und {@link TriggerSystem}). */
    DynamicAabbTree tree() {
        return broadphase.tree();
    }

    /** Zähler, der bei jedem Anlegen/Entfernen eines Körpers steigt (paketintern). */
    int structureVersion() {
        return structureVersion;
    }

    /**
     * Schaltet das Einschlafen ruhender Islands ein oder aus (Standard: ein). Beim Ausschalten werden alle Körper
     * geweckt.
     *
     * @param enabled {@code true} = Sleeping aktiv
     */
    public void setSleepingEnabled(boolean enabled) {
        this.sleepingEnabled = enabled;
        if (!enabled) {
            for (RigidBody b : bodies) {
                b.wakeUp();
            }
        }
    }

    /**
     * Gibt an, ob Sleeping aktiv ist.
     *
     * @return {@code true}, wenn aktiv
     */
    public boolean isSleepingEnabled() {
        return sleepingEnabled;
    }

    /**
     * Setzt die Schwellen, unter denen ein Körper als ruhend gilt, und die nötige Ruhezeit (Standard 0,05 m/s,
     * 0,05 rad/s, 0,5 s).
     *
     * @param linear      lineare Schwelle in m/s
     * @param angular     Winkel-Schwelle in rad/s
     * @param timeSeconds Ruhezeit in Sekunden, bevor ein Island einschläft
     */
    public void setSleepThresholds(double linear, double angular, double timeSeconds) {
        this.sleepLinearThreshold = linear;
        this.sleepAngularThreshold = angular;
        this.timeToSleep = timeSeconds;
    }

    /**
     * Anzahl schlafender Körper.
     *
     * @return Zahl der Körper im Sleep-Zustand
     */
    public int sleepingBodyCount() {
        int count = 0;
        for (RigidBody b : bodies) {
            if (b.isSleeping()) {
                count++;
            }
        }
        return count;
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
            bpMoveProxy(b.proxyId(), b.worldBounds(), Vec3.ZERO);
        }
    }

    /**
     * Schreibt den vollständigen Simulationszustand ({@code #3648}) in einen kompakten Puffer: Posen und
     * Geschwindigkeiten aller Körper, Schlafzustand samt Islands, Kontakt-Manifolds mit Warm-Start-Impulsen, die
     * akkumulierten Gelenk-Lambdas und den Schrittzähler. Formen, Massen, Materialien und Gelenk-Konfiguration gehören
     * nicht dazu. Der Puffer ist auf {@code position 0 .. limit} lesebereit.
     *
     * @return Snapshot (Big-Endian, {@code double} als Rohbits)
     */
    public ByteBuffer snapshot() {
        return PhysicsSnapshot.write(this, warmStartHits, warmStartCandidates);
    }

    /**
     * Stellt einen mit {@link #snapshot()} erzeugten Zustand wieder her ({@code #3648}). Die Welt muss dieselben
     * Körper (gleiche IDs) und Gelenke in gleicher Reihenfolge enthalten. Die Broadphase wird neu aufgebaut; ab dem
     * nächsten {@link #step(double)} läuft die Simulation bitidentisch zum Original weiter.
     *
     * @param snapshot Puffer ab seiner aktuellen Position (wird verbraucht)
     * @throws IllegalArgumentException wenn der Puffer kein Snapshot ist, abgeschnitten ist oder nicht zur Welt passt
     */
    public void restore(ByteBuffer snapshot) {
        PhysicsSnapshot.read(this, snapshot);
    }

    /** Übernimmt den gelesenen Zustand und baut die abgeleitete Broadphase neu auf (paketintern). */
    void restoreState(long steps, long hits, long candidates, List<ContactManifold> restored) {
        stepCount = steps;
        warmStartHits = hits;
        warmStartCandidates = candidates;
        manifolds.clear();
        for (ContactManifold m : restored) {
            manifolds.put(key(m.bodyA().id(), m.bodyB().id()), m);
        }
        initBroadphase();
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
        if (solverMode == SolverMode.XPBD) {
            stepXpbd(dt);
            return;
        }
        boolean anyActive = false;
        for (RigidBody b : bodies) {
            if (b.isActive()) {
                b.storePreviousPose();
                anyActive = true;
            }
        }
        if (!anyActive) {
            stepCount++;
            return;
        }
        List<ContactManifold> created = collide(dt);
        if (!created.isEmpty()) {
            estimateSpawnImpulses(created, dt);
        }
        for (RigidBody b : bodies) {
            if (b.isActive()) {
                b.integrateVelocity(gravity, dt);
            }
        }
        List<ContactManifold> active = new ArrayList<>(manifolds.size());
        for (ContactManifold m : manifolds.values()) {
            if (m.bodyA().isActive() || m.bodyB().isActive()) {
                active.add(m);
            }
        }
        if (speculativeContactsEnabled && !active.isEmpty() && !joints.isEmpty()) {
            solver.solveVelocities(active, dt);
            joints.solveVelocities(dt);
            for (int pass = 0; pass < COUPLED_SPECULATIVE_PASSES; pass++) {
                solver.iterateAll(active);
                joints.solveCoupledVelocities(dt);
            }
            solver.finalizeSolve(active);
        } else {
            solver.solve(active, dt);
            joints.solveVelocities(dt);
        }
        joints.checkBreaks(dt);
        double[] sweep = sweptFractions(dt);
        for (int i = 0; i < bodies.size(); i++) {
            RigidBody b = bodies.get(i);
            if (b.isActive()) {
                b.integratePosition(sweep == null ? dt : dt * sweep[i]);
            }
        }
        joints.solvePositions();
        if (sleepingEnabled) {
            updateSleeping(dt, active);
        }
        stepCount++;
    }

    /** Ein XPBD-Schritt ({@code #3642}): Broadphase einmal je Schritt, Kontakte und Löser je Substep. */
    private void stepXpbd(double dt) {
        for (RigidBody b : bodies) {
            if (!b.isStatic()) {
                b.wakeUp();
                b.storePreviousPose();
                bpMoveProxy(b.proxyId(), b.worldBounds(), b.linearVelocity().scale(dt));
            }
        }
        int count = bpUpdatePairs();
        long[] keys = new long[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            long pair = bpPairAt(i);
            int idA = bpUserData(BroadphasePairCache.proxyA(pair));
            int idB = bpUserData(BroadphasePairCache.proxyB(pair));
            RigidBody a = bodiesById.get(Math.min(idA, idB));
            RigidBody b = bodiesById.get(Math.max(idA, idB));
            if ((a.isStatic() && b.isStatic()) || a.isTrigger() || b.isTrigger() || joints.suppressesContact(a, b)) {
                continue;
            }
            keys[n++] = key(a.id(), b.id());
        }
        Arrays.sort(keys, 0, n);
        List<RigidBody[]> pairs = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            pairs.add(new RigidBody[] {bodiesById.get((int) (keys[i] >>> 32)), bodiesById.get((int) keys[i])});
        }
        xpbd.step(bodies, pairs, joints.list(), gravity, dt);
        stepCount++;
    }

    /**
     * Time of Impact aller {@link CcdMode#SWEPT}-Körper ({@code #3634}), bevor irgendein Körper integriert wird.
     *
     * @return Schrittbruchteil je Körperindex oder {@code null}, wenn kein Körper kontinuierlich geprüft wird
     */
    private double[] sweptFractions(double dt) {
        double[] fractions = null;
        for (int i = 0; i < bodies.size(); i++) {
            RigidBody body = bodies.get(i);
            if (!body.isActive() || body.ccdMode() != CcdMode.SWEPT) {
                continue;
            }
            if (fractions == null) {
                fractions = new double[bodies.size()];
                Arrays.fill(fractions, 1.0);
            }
            Vec3 move = body.linearVelocity().scale(dt);
            Aabb start = body.worldBounds();
            Aabb end = new Aabb(start.minX() + move.x(), start.minY() + move.y(), start.minZ() + move.z(),
                    start.maxX() + move.x(), start.maxY() + move.y(), start.maxZ() + move.z());
            double[] earliest = {1.0};
            if (broadphaseMode == BroadphaseMode.BVH) {
                broadphase.tree().query(start.union(end), proxy -> {
                    RigidBody other = bodiesById.get(broadphase.tree().userData(proxy));
                    if (other != null && other != body && pairAllowed(body.id(), other.id())) {
                        earliest[0] = Math.min(earliest[0], ContinuousCollision.timeOfImpact(body, other, dt));
                    }
                    return true;
                });
            } else {
                Aabb sweepBox = start.union(end);
                for (RigidBody other : bodies) {
                    if (other != body && pairAllowed(body.id(), other.id())
                            && sweepBox.overlaps(other.worldBounds())) {
                        earliest[0] = Math.min(earliest[0], ContinuousCollision.timeOfImpact(body, other, dt));
                    }
                }
            }
            fractions[i] = earliest[0];
        }
        return fractions;
    }

    /** Aktualisiert die Ruhe-Zeitgeber und schickt ruhende Islands schlafen. */
    private void updateSleeping(double dt, List<ContactManifold> activeManifolds) {
        List<RigidBody> active = new ArrayList<>();
        for (RigidBody b : bodies) {
            if (b.isActive()) {
                b.updateSleepTimer(dt, sleepLinearThreshold, sleepAngularThreshold);
                active.add(b);
            }
        }
        joints.keepAwake();
        for (IslandBuilder.Island island : islandBuilder.build(active, activeManifolds)) {
            double minTimer = Double.MAX_VALUE;
            for (RigidBody b : island.bodies()) {
                minTimer = Math.min(minTimer, b.sleepTimer());
            }
            if (minTimer >= timeToSleep) {
                for (RigidBody b : island.bodies()) {
                    b.putToSleep(island.bodies());
                }
            }
        }
    }

    private List<ContactManifold> collide(double dt) {
        List<ContactManifold> created = new ArrayList<>();
        for (RigidBody b : bodies) {
            if (b.isActive()) {
                Aabb bounds = speculativeContactsEnabled ? SpeculativeContacts.sweepBounds(b, dt) : b.worldBounds();
                Vec3 displacement = b.linearVelocity().scale(dt);
                bpMoveProxy(b.proxyId(), bounds, displacement);
            }
        }
        int count = bpUpdatePairs();
        long[] keys = new long[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            long pair = bpPairAt(i);
            int idA = bpUserData(BroadphasePairCache.proxyA(pair));
            int idB = bpUserData(BroadphasePairCache.proxyB(pair));
            RigidBody a = bodiesById.get(Math.min(idA, idB));
            RigidBody b = bodiesById.get(Math.max(idA, idB));
            if ((a.isStatic() && b.isStatic()) || a.isTrigger() || b.isTrigger() || joints.suppressesContact(a, b)) {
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
            if (!a.isActive() && !b.isActive()) {
                continue; // beide statisch/schlafend: Manifold bleibt eingefroren erhalten
            }
            ContactGenerator.Result result = speculativeContactsEnabled
                    ? SpeculativeContacts.generate(a, b, dt, SPECULATIVE_MARGIN)
                    : ContactGenerator.generate(a, b, SPECULATIVE_MARGIN);
            if (!result.points().isEmpty() && (a.isSleeping() || b.isSleeping())) {
                a.wakeUp();
                b.wakeUp();
            }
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
