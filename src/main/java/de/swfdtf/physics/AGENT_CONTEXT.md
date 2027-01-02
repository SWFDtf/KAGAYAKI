# Package `de.swfdtf.physics` — AGENT_CONTEXT

## Zweck des Pakets
Deterministischer 3D-Physik-Kern für KAGAYAKI v2.x (P0-Welle 2, `#3622`–`#3626`): ein Fixed-Timestep-Accumulator-Loop
mit ganzzahligem Nanosekunden-Akkumulator, Substep-Cap und Render-Alpha-Interpolation; eine inkrementelle
Dynamic-AABB-Tree-Broadphase (Fat-AABBs, SAH-Einfügen, AVL-artige Rotationen) mit persistentem Pair-Cache; eine
GJK/EPA-Narrowphase für beliebige konvexe Stützfunktionen plus Box-Flächen-Clipping mit Feature-IDs; persistente
4-Punkt-Contact-Manifolds mit Warm-Start-Cache und Drift-Invalidierung sowie ein Sequential-Impulse-/PGS-Löser
(Normal-Block pro Manifold, Box-Reibung, Split-Impulse-Positionskorrektur). Reines Java, `double`-Genauigkeit,
bitidentisch reproduzierbar (feste Iterationsreihenfolge über stabile Body-IDs, FMA-freie Mathematik aus
`de.swfdtf.math`). Nicht thread-sicher; eine `PhysicsWorld` wird von genau einem Thread fortgeschrieben.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.math` (`Vec3`, `Quat`, `Mat3`)
- `de.swfdtf.parser` (nur `PhysicsBodyCompiler`: `VJavaAst`, `VJavaPhysicsAst`, `VJavaPhysicsDslParser`; `#3644`)
- Externe Bibliotheken: keine (nur `java.base`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `FixedStepSimulation` | `@FunctionalInterface` | Vertrag einer festschrittigen Simulation (`step(double fixedDelta)`) (`#3622`). |
| `FixedStepLoop` | `final class` | Accumulator-Loop: Nanosekunden-Akkumulator, `fixedDelta` (Standard 1/60 s), Max-Substep-Cap mit verworfener Zeit, `alpha()` für Render-Interpolation (`#3622`). |
| `PhysicsWorld` | `final class` | Starrkörperwelt (`FixedStepSimulation`): Broadphase → Narrowphase → Manifolds → Solver → Integration, Iteration in Body-ID-Reihenfolge, Warm-Start-Statistik (`#3622`–`#3626`); `shiftOrigin` für Floating-Origin-Rebasing (`#3823`). |
| `RigidBody` | `final class` | Starrkörper mit stabiler ID, Form, Masse/Trägheit (`R·I⁻¹·Rᵀ`), Pose, Pose-Historie und Interpolation (`#3622`). |
| `Aabb` | `record` | Achsenparallele 3D-Box (Überlappung, Vereinigung, Fatten, Oberfläche für SAH) (`#3623`). |
| `DynamicAabbTree` | `final class` | Inkrementeller BVH in Struct-of-Arrays mit Fat-Margin, Bewegungsvorhersage, SAH-Einfügen, Rotationen, allokationsfreien Abfragen (`#3623`). |
| `DynamicAabbTree.ProxyCallback` | `@FunctionalInterface` | Treffer-Callback für Baumabfragen (`#3623`). |
| `BroadphasePairCache` | `final class` | Broadphase mit Move-Buffer und persistentem Pair-Cache (primitive Hashmenge + deterministische Paarliste) (`#3623`). |
| `BroadphaseMode` | `enum` | Auswahl des Broadphase-Algorithmus der `PhysicsWorld` (`BVH`, `SAP_3D`, `SAP_1D`, `SPATIAL_HASH`) (`#3623`, `#3652`, `#3653`). |
| `SweepAndPruneBroadphase` | `final class` | Zeitkohärente 1D-/3D-Sweep-and-Prune-Broadphase mit Insertion-Sort auf Endpunkt-Listen und O(1)-Paarmenge (`#3652`). |
| `SweepAndPruneBroadphase.Mode` | `enum` | `SAP_1D` / `SAP_3D`. |
| `SpatialHashBroadphase` | `final class` | Deterministisches Spatial-Hashing-Gitter mit fester Zellgröße, exakter Zellprüfung gegen Hash-Kollisions-Verluste (5 Nachbarn 2D / 14 in 3D) und separater Behandlung übergroßer Proxies (`#3653`). |
| `SpeculativeContacts` | `final class` | Geschwindigkeits- und rotationsabhängige spekulative Margin sowie Conservative-Advancement-Kontaktgenerator (z. B. 120-rad/s-Propeller gegen 5-cm-Stab ohne Substepping) (`#3654`). |
| `SupportFunction` | `@FunctionalInterface` | Welt-Stützfunktion einer konvexen Menge (`#3624`). |
| `ConvexShape` | `interface` | Konvexe Form über lokale Stützfunktion, Trägheit, Welt-Transformation und exakte Welt-AABB (`#3624`). |
| `BoxShape` | `record` | Quader mit Flächen-Indizes/-Ecken für Clipping und Feature-IDs (`#3624`, `#3626`). |
| `ConvexHullShape` | `final class` | Konvexe Hülle einer Punktwolke (nur Stützfunktion; Trägheit über AABB angenähert) (`#3624`). |
| `ContactInfo` | `record` | GJK/EPA-Ergebnis: Durchdringung/Abstand, Normale A→B, Welt-Kontaktpunkte (`#3624`). |
| `GjkEpa` | `final class` | GJK (Voronoi-Simplex, baryzentrische Zeugenpunkte) und EPA (inkl. Simplex-Aufblasen bei degenerierten Fällen) (`#3624`). |
| `ContactGenerator` | `final class` | Kontakterzeugung: GJK/EPA, Box-Box-Flächen-Clipping (Sutherland-Hodgman, Feature-IDs, Referenz-Hysterese) bzw. EPA-Einzelpunkt (`#3624`, `#3626`). |
| `ContactGenerator.Result` | `record` | Kontaktpunkte plus Flag, ob der Satz vollständig ist (ersetzt Cache) (`#3626`). |
| `ContactPoint` | `final class` | Kontaktpunkt mit lokalen Ankern, Feature-ID, akkumulierten Normal-/Tangentialimpulsen und Warm-Start-Flag (`#3625`, `#3626`). |
| `ContactManifold` | `final class` | Persistentes Manifold (≤ 4 Punkte): Feature-ID-/Nähe-Abgleich, Warm-Start-Übernahme, Drift-Invalidierung, Max-Area-Reduktion (`#3626`). |
| `ContactSolver` | `final class` | Sequential-Impulse-/PGS-Löser: Warm-Start, Normal-Block pro Manifold (`λ ≥ 0`), Box-Reibung, Split-Impulse-Baumgarte (`#3625`). |
| `SphereShape` | `record` | Kugel (Stützfunktion `r·d/|d|`, Trägheit `2/5·m·r²`) (`#3628`). |
| `ObbSat` | `final class` | `#3631`: 15-Achsen-SAT für OBBs (6 Flächen + 9 Kanten-Kanten), Sutherland-Hodgman-Clipping auf ≤ 4 Kontaktpunkte, Flächenpräferenz; eigenständig, nicht in `ContactGenerator` verdrahtet. |
| `ObbSat.Contact` / `ObbSat.Result` | `record` / `record` | Kontaktpunkt mit Tiefe; Ergebnis (Achse 0..14, Tiefe, Normale A→B, Kontakte). |
| `IslandBuilder` | `final class` | `#3630`: Union-Find über Kontakt-Manifolds, Statik verbindet nie; liefert `Island(bodies, manifolds)`. |
| `Body2D` | `final class` | `#3629`: 2D-Körper (`x, y, angle`, skalare Trägheit `I_z`, Kreis/Box, Reibung, Restitution). |
| `PhysicsWorld2D` | `final class` | `#3629`: 2D-Engine (`FixedStepSimulation`): Spatial-Hash-Broadphase, Kreis-/Box-SAT mit ≤ 2-Punkt-Manifold, Warm-Start-Hashtabelle, Sequential Impulses (Standard 2 Iterationen), kein Sleeping. |
| `SceneQuery` | `final class` | `#3636`/`#3637`: Raycasts (`raycastFirst/All/Any`, Early-Exit über `DynamicAabbTree.raycast`, Layer-Maske via `LayerSource` = `categoryBits`, exakte Normalen/UVs für Quader/Kugel analytisch, `TerrainShape` per Dreiecks-Raycast (Möller-Trumbore, `#3838`), sonst GJK-Strahl), Shape-Casts (`sphereCast`/`boxCast`/`capsuleCast`, exakte TOI-Distanz + Normale) und `overlapSphere/Box/Aabb` ohne Heap-Allokation (Quader/Kugel/`ConvexHullShape`). |
| `SceneQuery.LayerSource` | `@FunctionalInterface` | Layer-Bits eines Körpers (Standard `RigidBody::categoryBits`). |
| `QueryHit` | `final class` | `#3636`/`#3637`: wiederverwendbares Trefferergebnis (Körper, Distanz, Punkt, Normale, UV, `startedInside`). |
| `QueryHitList` | `final class` | `#3636`: wiederverwendbare, nach Distanz sortierte Trefferliste für `raycastAll`. |
| `BodyList` | `final class` | `#3637`: wiederverwendbare Körperliste (aufsteigende ID) für `overlap*`. |
| `ConvexSupport` | `abstract class` (paketintern) | `#3636`/`#3637`: allokationsfreie Welt-Stützfunktionen (`Box`, `Sphere`, `Capsule`, `Hull`, `Generic`). |
| `GjkRay` | `final class` (paketintern) | `#3636`/`#3637`: allokationsfreier GJK-Strahl-/Sweep-Test (van den Bergen) gegen die Minkowski-Differenz; liefert TOI, Normale, Kontaktpunkt. |
| `TriggerSystem` | `final class` | `#3638`: Trigger-Lebenszyklus (`Enter → Stay* → Exit`) über Double-Buffer-Paarmengen; Body-/Trigger-Despawn feuert genau ein `Exit`. |
| `TriggerListener` | `interface` | `#3638`: `onTriggerEnter/Stay/Exit(trigger, other)` (Default-Methoden). |
| `Joint` | `sealed abstract class` | `#3639`–`#3641`, `#3655`, `#3656`: Basis der Gelenke (Punktbedingung, Warm-Start, Positionskorrektur, `collideConnected`, Bruch-Hook). |
| `JointBreakListener` | `@FunctionalInterface` | `#3655`: `onJointBreak(joint, force, torque)` beim Überschreiten der Bruchschwelle. |
| `HingeJoint` | `final class` | `#3639`: Scharnier mit Winkel-Limits (spekulativ + NGS), Restitution und Motor (`targetVelocity`, `maxMotorTorque`). |
| `BallSocketJoint` | `final class` | `#3640`: Kugelgelenk (3 DOF) mit optionalem Swing-Kegel-Limit. |
| `SliderJoint` | `final class` | `#3641`: Schubgelenk entlang lokaler Achse (Standard X) mit Linear-Limits und Linear-Motor, sperrt Rotation und Quer-Translation. |
| `FixedJoint` | `final class` | `#3655`: 6-DOF-Weld-Gelenk mit optionaler `linearCompliance`/`angularCompliance` sowie `breakForce`/`breakTorque` und Bruch-Event über `JointBreakListener`. |
| `DistanceJoint` | `final class` | `#3656`: Abstands-, Feder-Dämpfer- (mittelpunktgedämpfter semi-impliziter Euler mit implizitem Fallback für steife/überdämpfte Federn) und reiner Seil-Modus (`minDistance = 0`). |
| `JointSet` | `final class` (paketintern) | `#3639`–`#3641`, `#3655`, `#3656`: Gelenkverwaltung der `PhysicsWorld` (Iterationen, kollisionsfreie Paare, Schlaf-Sperre, gekoppelte Spekulativ-Runden, Bruchprüfung). |
| `CapsuleShape` | `record` | `#3632`: Kapsel entlang lokal Y (`halfHeight`, `radius`), Stützfunktion und Zylinder-/Halbkugel-Trägheit; `halfHeight 0` = Kugel. |
| `AnalyticCollision` | `final class` | `#3632`: geschlossene Narrowphase `sphereSphere`, `sphereCapsule`, `capsuleCapsule`, `sphereBox`, `capsuleBox` (exakter Segment-Segment- und Strecke-OBB-Abstand, parallel/kollinear/entartet ohne Singularität) → `ContactInfo`; `closestSegmentSegment` → `SegmentPoints`. Eigenständig, nicht in `ContactGenerator` verdrahtet. |
| `LayerMatrix` | `final class` | `#3633`: symmetrische 32×32-Ebenenmatrix (`setCollides`, `collides`, `collidesMasks`). |
| `CollisionPairFilter` | `@FunctionalInterface` | `#3633`: optionaler Welt-Callback `shouldCollide(a, b)`. |
| `CcdMode` | `enum` | `#3634`: `NONE` / `SWEPT` (`RigidBody.setCcdMode`). |
| `ContinuousCollision` | `final class` | `#3634`: Time of Impact per Conservative Advancement (GJK-Abstand, Schranke `v_rel·n + ω·R`); Zielabstand 1 cm, entfällt bei Start innerhalb der spekulativen Reichweite. |
| `CompoundShape` | `final class` | `#3635`: Sub-Collider (`Child`: Form, Lage, Masse) unter einem Körper; Gesamtmasse, Schwerpunkt und voller Trägheitstensor (Parallel-Axis, inkl. Deviationsmomente); Körperraum = Schwerpunkt; Kontakte kindweise in `ContactGenerator.generateCompound`, `localSupport` = Hülle (nur AABB/Radius). |
| `CombineMode` | `enum` | `#3651`: Combine-Modus `AVERAGE`/`MIN`/`MAX`/`MULTIPLY` mit Priorität bei unterschiedlichen Modi (`AVERAGE < MIN < MULTIPLY < MAX`). |
| `PhysicsMaterial` | `record` | `#3651`: `staticFriction`, `dynamicFriction`, `restitution`, `restitutionThreshold`, Combine-Modi; `combine(a, b)` → `Combined`, `criticalSlideAngle(μs) = atan(μs)`. `RigidBody.setMaterial` ersetzt für Kontakte die einfachen Werte `friction`/`restitution` (ohne Material: geometrisches Mittel, Maximum, Schwelle 1 m/s wie bisher). Der Löser nutzt einen kreisförmigen Coulomb-Kegel; Haft-/Gleit-Regime je Manifold nach Tangentialgeschwindigkeit (> 1 cm/s = gleitend). |
| `PhysicsMaterial.Combined` | `record` | Kontaktwerte zweier verschmolzener Materialien. |
| `PhysicsSnapshot` | `final class` (paketintern) | `#3648`: binäres Snapshot-Format (Kopf, Körper, Manifolds, Gelenk-Lambdas); `PhysicsWorld.snapshot()` / `restore(ByteBuffer)`. Konfiguration (Formen, Massen, Material, Grenzen) wird nicht gesichert, die Broadphase beim Restore neu aufgebaut. |
| `SolverMode` | `enum` | `#3642`: `SEQUENTIAL_IMPULSE` (Standard) / `XPBD`; `PhysicsWorld.setSolverMode`, `setXpbdSubsteps` (Standard 10), `setXpbdIterations` (Standard 4). |
| `XpbdSolver` | `final class` (paketintern) | `#3642`: XPBD nach Müller et al. 2020 – Substeps `h = dt/n`, Kontakte je Substep neu erzeugt (Erkennungsabstand 2 cm), positionsbasierte Normalkorrektur, Kugelgelenke mit `α/h²`, Geschwindigkeit aus Positionsdifferenz, Coulomb-Reibung und Restitution auf Geschwindigkeitsebene. Scharnier/Schub werden über `Joint.solvePosition()` hart projiziert (Motoren/Limits-Geschwindigkeit entfallen). Keine positionsbasierte Haftreibung (destabilisierte Stapel); kein Sleeping im XPBD-Modus. `BallSocketJoint.setCompliance(alpha)`. |
| `CharacterController` | `final class` | `#3643`: Kapsel-Sweeps über `SceneQuery.capsuleCast`, Collide-and-Slide (`maxIterations`), `maxSlopeAngle`, `skinWidth`, Schrägen-Projektion mit erhaltener Geschwindigkeit, Gravitations-Stopp an begehbaren Flächen, steile Wände nur horizontal, Crease-Gleiten an spitzen Ecken, Boden-Snap. `move(Vec3)`/`update(Vec3, dt)`. Sweeps sehen keine `TerrainShape`-Körper. |
| `PhysicsBodyBuilder` | `final class` | `#3644`: fluenter Körper-Builder (`box(size)` = volle Kantenlängen, `sphere`, `capsule(radius, height)`, `mass`, `friction`, …, `spawn(world, pos, rot)`). |
| `PhysicsBodyCompiler` | `final class` | `#3644`: Lowering `@Rigidbody`/`@BoxCollider`/`@SphereCollider`/`@CapsuleCollider`/`@Trigger` (parser: `VJavaPhysicsDslParser`) auf `PhysicsBodyBuilder`; `compile(ScriptFileAst)` / `compileSource(file, text)`. |
| `TerrainShape` | `sealed abstract class` | `#3645`/`#3646`: statische, nicht konvexe Dreiecks-Kollider (Hüllbox als `ConvexShape`, Masse muss 0 sein): `query(Aabb, visitor)`, `vertex`, `neighbor`. `ContactGenerator.generate` leitet Paare mit Terrain an `TerrainContacts`. |
| `TriangleMeshShape` | `final class` | `#3646`: Midpoint-Split-BVH (Blätter ≤ 4), Kantenadjazenz mit Vertex-Welding. |
| `HeightfieldShape` | `final class` | `#3645`: reguläres Raster, 4 Byte/Vertex (`float`), arithmetische Nachbarn, Zellbereichs-Abfrage mit Höhenspanne, `heightAt`/`normalAt` (baryzentrisch), optional geglättete Kontaktnormalen; `#3839` (P1-Welle 30): `setHoleCells(HoleCells)` — Loch-Zellen werden von `query`, `heightAt` (NaN) und `neighbor` (−1) ausgelassen, Rays/Sweeps/Kontakte gehen hindurch. `SceneQuery` testet Shape-Casts/Überlappungen gegen `TerrainShape` dreiecksweise (`ConvexSupport.Triangle`) statt gegen die konvexe Hülle (Charakter-Collider, Kamera). |
| `TerrainContacts` | `final class` (paketintern) | `#3645`/`#3646`: GJK/EPA je Dreieck, Internal-Edge-Normal-Welding (nur Normalen im Kegel konvexer Kanten zulässig, sonst Flächennormale), Kontaktseite nach Körpermittelpunkt, Quader-Eckkontakte auf der Auflagefläche. |
| `QuickHull` | `final class` | `#3647`: 3D-QuickHull (Start-Tetraeder, Konfliktlisten, Horizont), Epsilon-Coplanar-Merging zu Polygonen, kollineare Ecken entfallen; `build(List<Vec3>)`, `build(double[], n, relEps)`. `ConvexHullShape.quickHull(cloud)`. |
| `HullMesh` | `final class` | `#3647`: Half-Edge-Hülle (`origin/next/twin/face`), `isClosed`, `isConvex(tol)`, `eulerCharacteristic()`. |

## Öffentliche API-Signaturen

### `FixedStepSimulation` & `FixedStepLoop`
```java
@FunctionalInterface
public interface FixedStepSimulation {
    void step(double fixedDelta);
}

public final class FixedStepLoop {
    public static final double DEFAULT_FIXED_DELTA = 1.0 / 60.0;
    public static final int DEFAULT_MAX_SUBSTEPS = 8;
    public FixedStepLoop(FixedStepSimulation simulation)
    public FixedStepLoop(FixedStepSimulation simulation, double fixedDelta, int maxSubSteps)
    public int advance(double frameDeltaSeconds)
    public int advanceNanos(long frameDeltaNanos)
    public double alpha()                          // [0, 1)
    public double fixedDelta()
    public int maxSubSteps()
    public long tickCount()
    public long droppedNanos()                     // durch Substep-Cap verworfene Zeit
    public long accumulatorNanos()
}
```

### `PhysicsWorld`
```java
public final class PhysicsWorld implements FixedStepSimulation {
    public static final Vec3 DEFAULT_GRAVITY;      // (0, -9.81, 0)
    public static final double SPECULATIVE_MARGIN = 0.02;
    public PhysicsWorld()                          // 8 Iterationen, Baumgarte 0.5, Slop 0.2 mm
    public PhysicsWorld(ContactSolver solver)
    public RigidBody createBody(ConvexShape shape, double mass, Vec3 position, Quat orientation)  // mass 0 = statisch
    public void removeBody(RigidBody body)
    public List<RigidBody> bodies()                // aufsteigende ID
    public void setGravity(Vec3 gravity)
    public long stepCount()
    public ContactManifold manifold(RigidBody a, RigidBody b)
    public List<ContactManifold> manifolds()
    public double warmStartHitRate()
    public void resetStatistics()
    public void step(double dt)
    public void shiftOrigin(Vec3 offset)            // P0-Welle 15 (#3823): Floating-Origin-Rebasing aller Körper
    public BroadphaseMode broadphaseMode()          // #3652/#3653: aktiver Broadphase-Modus
    public void setBroadphaseMode(BroadphaseMode mode)
    public void setSpatialHashCellSize(double cellSize)
    public boolean isSpeculativeContactsEnabled()   // #3654: geschwindigkeits-/rotationsabhängige Margin
    public void setSpeculativeContactsEnabled(boolean enabled)
    public void setJointBreakListener(JointBreakListener listener)  // #3655
    public ByteBuffer snapshot()                    // #3648: Zustand (Posen, Geschwindigkeiten, Schlaf, Manifolds, Gelenk-Lambdas)
    public void restore(ByteBuffer snapshot)        // #3648: bitidentische Wiederherstellung in dieselbe/gleich aufgebaute Welt
}
```

### `RigidBody`
```java
public final class RigidBody {
    public int id()
    public ConvexShape shape()
    public boolean isStatic()
    public double inverseMass()
    public Mat3 inverseInertiaWorld()
    public Vec3 position()
    public void setPosition(Vec3 position)
    public Quat orientation()
    public void setOrientation(Quat orientation)
    public Vec3 previousPosition()
    public Quat previousOrientation()
    public Vec3 interpolatedPosition(double alpha)
    public Quat interpolatedOrientation(double alpha)
    public Vec3 linearVelocity()
    public void setLinearVelocity(Vec3 v)
    public Vec3 angularVelocity()
    public void setAngularVelocity(Vec3 w)
    public double friction()
    public void setFriction(double friction)
    public PhysicsMaterial material(); public void setMaterial(PhysicsMaterial material)   // #3651
    public SupportFunction support()
    public Aabb worldBounds()
    public Vec3 toLocal(Vec3 world)
    public Vec3 toWorld(Vec3 local)
}
```

### `Aabb`
```java
public record Aabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
    public static Aabb ofCenter(Vec3 center, Vec3 half)
    public boolean overlaps(Aabb o)
    public boolean contains(Aabb o)
    public Aabb union(Aabb o)
    public Aabb fatten(double margin)
    public double surfaceArea()
    public Vec3 center()
}
```

### `DynamicAabbTree` & `DynamicAabbTree.ProxyCallback`
```java
public final class DynamicAabbTree {
    public static final int NULL_NODE = -1;
    public static final double DEFAULT_MARGIN = 0.1;
    @FunctionalInterface
    public interface ProxyCallback { boolean hit(int proxyId); }
    public DynamicAabbTree()
    public DynamicAabbTree(double margin)
    public int createProxy(Aabb aabb, int userData)
    public void destroyProxy(int proxyId)
    public boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement)   // true = umgehängt
    public Aabb fatAabb(int proxyId)
    public int userData(int proxyId)
    public boolean fatOverlaps(int proxyA, int proxyB)
    public void query(Aabb aabb, ProxyCallback callback)
    public void queryFat(int proxyId, ProxyCallback callback)
    public int proxyCount()
    public int height()
    public void validate()
}
```

### `BroadphasePairCache`
```java
public final class BroadphasePairCache {
    public BroadphasePairCache()
    public BroadphasePairCache(DynamicAabbTree tree)
    public static long pairKey(int proxyA, int proxyB)
    public static int proxyA(long key)
    public static int proxyB(long key)
    public DynamicAabbTree tree()
    public int createProxy(Aabb aabb, int userData)
    public void destroyProxy(int proxyId)
    public boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement)
    public int updatePairs()
    public int pairCount()
    public long pairAt(int index)
    public boolean containsPair(int proxyA, int proxyB)
}
```

### `SupportFunction`, `ConvexShape`, `BoxShape` & `ConvexHullShape`
```java
@FunctionalInterface
public interface SupportFunction { Vec3 support(Vec3 direction); }

public interface ConvexShape {
    Vec3 localSupport(Vec3 direction);
    Mat3 localInertia(double mass);
    default SupportFunction transformed(Vec3 position, Quat orientation)
    default Aabb worldBounds(Vec3 position, Quat orientation)
}

public record BoxShape(Vec3 halfExtents) implements ConvexShape {
    public static final int FACE_COUNT = 6;
    public static Vec3 faceNormal(int face)        // face = 2 * achse + (negativ ? 1 : 0)
    public Vec3[] faceVertices(int face)           // CCW um die Außennormale
}

public final class ConvexHullShape implements ConvexShape {
    public ConvexHullShape(List<Vec3> points)
    public List<Vec3> points()
}
```

### `ContactInfo` & `GjkEpa`
```java
public record ContactInfo(boolean intersecting, double separation, Vec3 normal, Vec3 pointA, Vec3 pointB) {
    public double depth()
}

public final class GjkEpa {
    public static ContactInfo collide(SupportFunction a, SupportFunction b)
}
```

### `ContactGenerator` & `ContactGenerator.Result`
```java
public final class ContactGenerator {
    public record Result(List<ContactPoint> points, boolean complete) { }
    public static Result generate(RigidBody a, RigidBody b, double speculativeMargin)
}
```

### `ContactPoint` & `ContactManifold`
```java
public final class ContactPoint {
    public static final int NO_FEATURE = -1;
    public ContactPoint(int featureId, RigidBody bodyA, RigidBody bodyB, Vec3 worldA, Vec3 worldB, Vec3 normal)
    public int featureId()
    public Vec3 worldA()
    public Vec3 worldB()
    public Vec3 normal()
    public double separation()
    public double normalImpulse()
    public boolean warmStarted()
}

public final class ContactManifold {
    public static final int MAX_POINTS = 4;
    public static final double DEFAULT_BREAKING_THRESHOLD = 0.02;
    public ContactManifold(RigidBody bodyA, RigidBody bodyB, double breakingThreshold)
    public RigidBody bodyA()
    public RigidBody bodyB()
    public int pointCount()
    public ContactPoint point(int index)
    public void clear()
    public int refresh()                                         // verworfene (gedriftete) Punkte
    public int update(List<ContactPoint> fresh, boolean replaceAll)  // Warm-Start-Treffer
    public static List<ContactPoint> reduce(List<ContactPoint> candidates)
}
```

### `ContactSolver`
```java
public final class ContactSolver {
    public static final int DEFAULT_VELOCITY_ITERATIONS = 8;
    public ContactSolver(int velocityIterations, double baumgarte, double linearSlop)
    public int velocityIterations()
    public void setVelocityIterations(int velocityIterations)
    public void solve(List<ContactManifold> manifolds, double dt)
}
```

### `SceneQuery`, `QueryHit`, `QueryHitList`, `BodyList`
```java
public final class SceneQuery {
    public SceneQuery(PhysicsWorld world)
    public void setLayerSource(LayerSource source)                       // Standard: RigidBody::categoryBits
    public boolean raycastFirst(double ox, oy, oz, dx, dy, dz, double maxDistance, int layerMask, QueryHit out)
    public boolean raycastFirst(Vec3 origin, Vec3 direction, double maxDistance, int layerMask, QueryHit out)
    public boolean raycastAny(double ox, oy, oz, dx, dy, dz, double maxDistance, int layerMask)
    public int raycastAll(double ox, oy, oz, dx, dy, dz, double maxDistance, int layerMask, QueryHitList out)
    public boolean raycastFirstLinear(...)                               // lineare Referenzsuche (Tests)
    public boolean sphereCast(double cx, cy, cz, double radius, double dx, dy, dz, double maxDistance, int layerMask, QueryHit out)
    public boolean boxCast(double cx, cy, cz, double hx, hy, hz, Quat orientation, double dx, dy, dz, double maxDistance, int layerMask, QueryHit out)
    public boolean capsuleCast(double x0, y0, z0, x1, y1, z1, double radius, double dx, dy, dz, double maxDistance, int layerMask, QueryHit out)
    public int overlapSphere(double cx, cy, cz, double radius, int layerMask, BodyList out)
    public int overlapBox(double cx, cy, cz, double hx, hy, hz, Quat orientation, int layerMask, BodyList out)
    public int overlapAabb(double minX, minY, minZ, maxX, maxY, maxZ, int layerMask, BodyList out)
}
public final class QueryHit { body(); distance(); pointX/Y/Z(); normalX/Y/Z(); u(); v(); startedInside(); point(); normal(); copyFrom(QueryHit) }
public final class QueryHitList { QueryHitList(int capacity); size(); get(int); clear() }
public final class BodyList { BodyList(int capacity); size(); get(int); clear() }
```
Zusätzlich `DynamicAabbTree.raycast(ox, oy, oz, dx, dy, dz, maxT, ex, ey, ez, RayCallback)` (und mit eigenem `RayCursor` für parallele Abfragen), `DynamicAabbTree.rebuild()` / `PhysicsWorld.rebuildBroadphase()` (Bulk-Neuaufbau, Proxy-IDs bleiben) (nahe Kinder zuerst, Callback liefert
die neue Distanz-Obergrenze, negativ = Abbruch; `ex/ey/ez` weiten die Knotenboxen für Shape-Sweeps auf).

### `TriggerSystem` & `TriggerListener`
```java
public final class TriggerSystem {
    public TriggerSystem(PhysicsWorld world, TriggerListener listener)
    public void update()            // nach jedem PhysicsWorld.step aufrufen
    public int overlapCount()
}
public interface TriggerListener { default void onTriggerEnter/onTriggerStay/onTriggerExit(RigidBody trigger, RigidBody other) }
// RigidBody: boolean isTrigger(); void setTrigger(boolean)  – Trigger erzeugen keine Kontakte.
```

### Gelenke (Hinge, Ball-Socket, Slider, Fixed, Distance)
```java
// PhysicsWorld: addJoint(Joint) / removeJoint(Joint) / joints() / setJointIterations(int velocity, int position)  (Standard 30/10)
public abstract sealed class Joint { RigidBody bodyA(); RigidBody bodyB(); boolean isCollideConnected(); void setCollideConnected(boolean) }
@FunctionalInterface
public interface JointBreakListener { void onJointBreak(Joint joint, double force, double torque); }
public final class HingeJoint extends Joint {
    HingeJoint(RigidBody a, RigidBody b, Vec3 pivotA, Vec3 pivotB, Vec3 axisA, Vec3 axisB)
    void setLimits(double minAngle, double maxAngle); void disableLimit(); void setLimitRestitution(double e)
    void setMotor(double targetVelocity, double maxMotorTorque); void disableMotor()
    double angle(); double angularSpeed()
}
public final class BallSocketJoint extends Joint {
    BallSocketJoint(RigidBody a, RigidBody b, Vec3 pivotA, Vec3 pivotB)
    void setConeLimit(Vec3 axisA, Vec3 axisB, double maxAngle); void disableConeLimit()
    double pivotError(); double coneAngle()
}
public final class SliderJoint extends Joint {
    SliderJoint(RigidBody a, RigidBody b, Vec3 anchorA, Vec3 anchorB)               // Achse = lokale X-Achse von A
    SliderJoint(RigidBody a, RigidBody b, Vec3 anchorA, Vec3 anchorB, Vec3 axisA)
    void setLimits(double minDistance, double maxDistance); void disableLimit()
    void setMotor(double targetSpeed, double maxMotorForce); void disableMotor()
    double translation(); double speed(); double lateralError(); double rotationError()
}
public final class FixedJoint extends Joint {
    FixedJoint(RigidBody a, RigidBody b, Vec3 worldAnchor)
    FixedJoint(RigidBody a, RigidBody b, Vec3 localAnchorA, Vec3 localAnchorB)
    void setLinearCompliance(double compliance); void setAngularCompliance(double compliance)
    void setBreakForce(double breakForce); void setBreakTorque(double breakTorque)
    boolean isBroken(); double lastForce(); double lastTorque(); double linearError(); double angularError()
}
public final class DistanceJoint extends Joint {
    DistanceJoint(RigidBody a, RigidBody b, Vec3 localAnchorA, Vec3 localAnchorB)
    DistanceJoint(RigidBody a, RigidBody b, Vec3 localAnchorA, Vec3 localAnchorB, double length)
    void setLength(double length); void setLimits(double minDistance, double maxDistance); void setRopeMode(double maxLength)
    void setSpring(double frequencyHz, double dampingRatio)
    double length(); double minDistance(); double maxDistance(); double currentDistance()
}
```

## Architektur-Hinweise
- **Determinismus (`#3622`)**: Der Akkumulator rechnet in ganzzahligen Nanosekunden, die Simulation erhält immer
  denselben `double`-Schritt. Körper werden nach ID, Paare/Manifolds nach `(idA, idB)` sortiert verarbeitet; Hashmengen
  dienen nur der Mitgliedschaftsprüfung. Trigonometrie über `StrictMath`.
- **Kontaktpfad**: GJK/EPA liefert die Normale; für Box-Box-Paare mit Flächenausrichtung ≥ 0,9 ersetzt ein geclippter
  Punktsatz (Feature-IDs) den Cache, sonst wird ein EPA-Punkt persistent ins Manifold gemischt (Bullet-Stil).
  Clip-Ebenen haben eine Toleranz von 1 µm, damit exakt fluchtende Kanten keine Rundungs-Schnittpunkte erzeugen.
- **Solver (`#3625`)**: Die Normalzeilen eines Manifolds werden lokal bis zur Konvergenz gelöst (keine
  Reihenfolge-induzierte Rotation – Voraussetzung für hohe Stapel); Positionsfehler werden per Split-Impulse
  (Pseudo-Geschwindigkeiten) ohne Energiezufuhr abgebaut.
- **Spawn-Warmstart (P0-Welle 9b, `#3625`)**: Neu entstandene Manifolds erhalten in `step` geschätzte Normalimpulse
  aus dem getragenen Gewicht (Körper entlang der Schwerkraft von oben nach unten, Last gleichmäßig auf
  Auflage-Manifolds mit Normale steiler als 45°, `Last · |g| · dt`). Dadurch sackt ein frisch gespawnter Stapel nicht
  mehr ein (20er-Turm: Drift ab Spawn ≈ 0 mm über 600 Ticks). Seitlich versetzte Türme (±10 mm) bleiben instabil.
- **2D-Nutzung (`#3629`)**: eigener Pfad `PhysicsWorld2D`/`Body2D` (5.000 aktive Bodies: Step-Median ≈ 2,7 ms auf Apple M3);
  statische Kollider werden per AABB gegen alle dynamischen geprüft (für wenige große Boden-/Wandkörper gedacht).
- **Integrator (`#3628`)**: semi-impliziter Euler mit Gravity-Scale, Damping `v/(1+dt·d)`, impliziter gyroskopischer
  Korrektur (Catto); Restitution (`RigidBody.setRestitution`, Maximum beider Körper, Schwelle 1 m/s) reflektiert die
  Vollschritt-Geschwindigkeit (`v − Δg/2`), ohne spekulatives Abbremsen und ohne Positionskorrektur beim Aufprall. Die
  erhaltene Energie ist die Leapfrog-Energie `½m(v+g·dt/2)²+mgh`; die naive Energie driftet verfahrensbedingt um O(dt).
- **Sleeping (`#3630`)**: Standard an (0,05 m/s, 0,05 rad/s, 0,5 s); schlafende Islands werden nicht integriert/gelöst und
  per Setter, `wakeUp()`, Kontakt mit bewegtem Körper oder `removeBody` der Auflage geweckt; sind alle Körper
  schlafend/statisch, ist `step` O(Körper).
- **Layer & Filter (`#3633`)**: `RigidBody.setCollisionBits(category, mask)`; ein Paar entsteht in der Broadphase nur, wenn
  `(A.mask & B.cat) != 0` und `(B.mask & A.cat) != 0`, danach prüfen `LayerMatrix` (`PhysicsWorld.setLayerMatrix`) und
  `CollisionPairFilter` (`setPairFilter`). Filter hängt als `BroadphasePairCache.ProxyPairFilter` am Pair-Cache; nach
  Änderungen an Bits `PhysicsWorld.refreshCollisionFilter()` aufrufen.
- **CCD (`#3634`)**: `PhysicsWorld.step` bestimmt vor jeder Integration den TOI aller `SWEPT`-Körper (Sweep-AABB gegen den
  Baum) und integriert deren Position mit `dt·toi`; der Kontaktlöser übernimmt im Folgeschritt (spekulativer Kontakt).
- **Compound (`#3635`)**: `createBody(compound, mass, comPosition, orientation)`; `mass` skaliert den Tensor
  (`mass/totalMass`). Kindpaare werden als statische Pseudo-Körper in Weltlage per GJK/Box-Clipping geprüft.
- **Abfragen (`#3636`/`#3637`)**: `SceneQuery` nutzt den Broadphase-Tree der Welt (fette Boxen = Stand des letzten Schritts,
  exakte Formtests mit der aktuellen Pose). Quader/Kugel-Strahlen sind analytisch, alle übrigen konvexen Formen und alle
  Shape-Casts laufen über `GjkRay`. Normale zeigt vom getroffenen Körper zur Abfrage; Start im Inneren ⇒ Distanz 0.
- **Trigger (`#3638`)**: `RigidBody.setTrigger(true)`; `PhysicsWorld.collide` erzeugt für Trigger keine Manifolds.
- **Gelenke (`#3639`–`#3641`)**: Nach den Kontakten löst `JointSet` die Geschwindigkeitszeilen (wechselnde Richtung, Warm-Start),
  nach der Positionsintegration korrigiert ein NGS-Durchgang die Pose direkt. Limits sind spekulativ (`bias = max(C,0)/dt`).
  Verbundene Körper kollidieren nicht (außer `collideConnected`) und schlafen nicht, solange beide dynamisch sind.

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
