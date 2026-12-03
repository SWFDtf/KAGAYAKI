package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.nio.ByteBuffer;
import java.util.List;

/**
 * Starrkörper der {@link PhysicsWorld} mit stabiler ID, konvexer Form und Pose-Historie für die
 * Render-Interpolation ({@code #3622}).
 *
 * <p>Körper mit Masse 0 sind statisch (unendliche Masse, werden nicht integriert). Die ID wird von der Welt
 * aufsteigend vergeben und bestimmt die deterministische Iterationsreihenfolge.</p>
 *
 * <p>Integrator-Parameter ({@code #3628}): semi-impliziter Euler mit {@link #setGravityScale(double) Gravity-Scale},
 * {@link #setLinearDamping(double) linearem} und {@link #setAngularDamping(double) angularem} Damping
 * ({@code v ← v / (1 + dt·d)}) sowie optionaler {@link #setGyroscopic(boolean) gyroskopischer Korrektur}
 * (implizit, ein Newton-Schritt im Körperraum). Ruhende Körper können einschlafen ({@code #3630}, siehe
 * {@link PhysicsWorld#setSleepingEnabled(boolean)}); Setter und {@link #wakeUp()} wecken den ganzen Island.</p>
 */
public final class RigidBody {

    private final int id;
    private final ConvexShape shape;
    private final double inverseMass;
    private final Mat3 inertiaLocal;
    private final Mat3 inverseInertiaLocal;
    private Mat3 inverseInertiaWorld;
    private Vec3 position;
    private Quat orientation;
    private Vec3 previousPosition;
    private Quat previousOrientation;
    private Vec3 linearVelocity = Vec3.ZERO;
    private Vec3 angularVelocity = Vec3.ZERO;
    private Vec3 pseudoLinearVelocity = Vec3.ZERO;
    private Vec3 pseudoAngularVelocity = Vec3.ZERO;
    private double friction = 0.6;
    private double restitution;
    private PhysicsMaterial material;
    private double linearDamping;
    private double angularDamping;
    private double gravityScale = 1.0;
    private boolean gyroscopic;
    private boolean trigger;
    private Vec3 gravityDelta = Vec3.ZERO;
    private boolean sleeping;
    private double sleepTimer;
    private List<RigidBody> sleepGroup;
    private int proxyId = DynamicAabbTree.NULL_NODE;
    private int categoryBits = 1;
    private int maskBits = -1;
    private CcdMode ccdMode = CcdMode.NONE;

    RigidBody(int id, ConvexShape shape, double mass, Vec3 position, Quat orientation) {
        if (!(mass >= 0.0) || Double.isInfinite(mass)) {
            throw new IllegalArgumentException("mass must be finite and >= 0");
        }
        this.id = id;
        this.shape = shape;
        this.inverseMass = mass == 0.0 ? 0.0 : 1.0 / mass;
        this.inertiaLocal = mass == 0.0 ? Mat3.ZERO : shape.localInertia(mass);
        this.inverseInertiaLocal = mass == 0.0 ? Mat3.ZERO : inertiaLocal.inverse();
        this.position = position;
        this.orientation = orientation.normalize();
        this.previousPosition = position;
        this.previousOrientation = this.orientation;
        updateWorldInertia();
    }

    /**
     * Stabile, aufsteigend vergebene Körper-ID.
     *
     * @return ID
     */
    public int id() {
        return id;
    }

    /**
     * Kollisionsform.
     *
     * @return Form
     */
    public ConvexShape shape() {
        return shape;
    }

    /**
     * Kategorie-Bits des Körpers (Standard 1): zu welchen Ebenen er gehört ({@code #3633}).
     *
     * @return 32-Bit-Kategoriemaske
     */
    public int categoryBits() {
        return categoryBits;
    }

    /**
     * Masken-Bits des Körpers (Standard alle gesetzt): mit welchen Kategorien er kollidieren darf ({@code #3633}).
     *
     * @return 32-Bit-Kollisionsmaske
     */
    public int maskBits() {
        return maskBits;
    }

    /**
     * Setzt Kategorie- und Masken-Bits. Ein Paar kollidiert nur, wenn {@code (A.mask & B.category) != 0} und
     * {@code (B.mask & A.category) != 0}. Bestehende Paare werden erst nach
     * {@link PhysicsWorld#refreshCollisionFilter()} neu bewertet.
     *
     * @param categoryBits Kategoriemaske
     * @param maskBits     Kollisionsmaske
     */
    public void setCollisionBits(int categoryBits, int maskBits) {
        this.categoryBits = categoryBits;
        this.maskBits = maskBits;
    }

    /**
     * Modus der kontinuierlichen Kollisionserkennung ({@code #3634}).
     *
     * @return {@link CcdMode#NONE} (Standard) oder {@link CcdMode#SWEPT}
     */
    public CcdMode ccdMode() {
        return ccdMode;
    }

    /**
     * Setzt den CCD-Modus.
     *
     * @param ccdMode neuer Modus
     */
    public void setCcdMode(CcdMode ccdMode) {
        this.ccdMode = ccdMode;
    }

    /**
     * Prüft, ob der Körper statisch ist.
     *
     * @return {@code true} bei Masse 0
     */
    public boolean isStatic() {
        return inverseMass == 0.0;
    }

    /**
     * Inverse Masse.
     *
     * @return {@code 1/m} bzw. 0 für statische Körper
     */
    public double inverseMass() {
        return inverseMass;
    }

    /**
     * Inverser Welt-Trägheitstensor {@code R * I_local⁻¹ * Rᵀ} der aktuellen Orientierung.
     *
     * @return inverser Welt-Tensor
     */
    public Mat3 inverseInertiaWorld() {
        return inverseInertiaWorld;
    }

    /**
     * Aktuelle Position (Ende des letzten Ticks).
     *
     * @return Weltposition
     */
    public Vec3 position() {
        return position;
    }

    /**
     * Setzt die Position (teleportiert, ohne Interpolation).
     *
     * @param position neue Weltposition
     */
    public void setPosition(Vec3 position) {
        wakeUp();
        this.position = position;
        this.previousPosition = position;
    }

    /**
     * Aktuelle Orientierung.
     *
     * @return Weltorientierung
     */
    public Quat orientation() {
        return orientation;
    }

    /**
     * Setzt die Orientierung (teleportiert, ohne Interpolation).
     *
     * @param orientation neue Orientierung
     */
    public void setOrientation(Quat orientation) {
        wakeUp();
        this.orientation = orientation.normalize();
        this.previousOrientation = this.orientation;
        updateWorldInertia();
    }

    /**
     * Position zu Beginn des letzten Ticks.
     *
     * @return vorherige Position
     */
    public Vec3 previousPosition() {
        return previousPosition;
    }

    /**
     * Orientierung zu Beginn des letzten Ticks.
     *
     * @return vorherige Orientierung
     */
    public Quat previousOrientation() {
        return previousOrientation;
    }

    /**
     * Lineare Render-Interpolation {@code prev + (cur - prev) * alpha}.
     *
     * @param alpha Render-Alpha aus {@link FixedStepLoop#alpha()} ({@code 0..1})
     * @return interpolierte Position
     */
    public Vec3 interpolatedPosition(double alpha) {
        return previousPosition.lerp(position, alpha);
    }

    /**
     * Normierte lineare Interpolation der Orientierung.
     *
     * @param alpha Render-Alpha ({@code 0..1})
     * @return interpolierte Orientierung
     */
    public Quat interpolatedOrientation(double alpha) {
        return previousOrientation.nlerp(orientation, alpha);
    }

    /**
     * Lineare Geschwindigkeit.
     *
     * @return Geschwindigkeit in m/s
     */
    public Vec3 linearVelocity() {
        return linearVelocity;
    }

    /**
     * Setzt die lineare Geschwindigkeit (ignoriert für statische Körper).
     *
     * @param v neue Geschwindigkeit
     */
    public void setLinearVelocity(Vec3 v) {
        if (!isStatic()) {
            wakeUp();
            linearVelocity = v;
        }
    }

    /**
     * Winkelgeschwindigkeit im Weltraum.
     *
     * @return Winkelgeschwindigkeit in rad/s
     */
    public Vec3 angularVelocity() {
        return angularVelocity;
    }

    /**
     * Setzt die Winkelgeschwindigkeit (ignoriert für statische Körper).
     *
     * @param w neue Winkelgeschwindigkeit
     */
    public void setAngularVelocity(Vec3 w) {
        if (!isStatic()) {
            wakeUp();
            angularVelocity = w;
        }
    }

    /**
     * Reibungskoeffizient.
     *
     * @return Reibung
     */
    public double friction() {
        return friction;
    }

    /**
     * Setzt den Reibungskoeffizienten.
     *
     * @param friction Reibung (nicht negativ)
     */
    public void setFriction(double friction) {
        this.friction = friction;
    }

    /**
     * Restitution (Rückprallzahl {@code 0..1}); 0 = vollständig inelastisch.
     *
     * @return Restitution
     */
    public double restitution() {
        return restitution;
    }

    /**
     * Setzt die Restitution. Beim Kontakt gilt das Maximum beider Körper.
     *
     * @param restitution Rückprallzahl {@code 0..1}
     */
    public void setRestitution(double restitution) {
        this.restitution = restitution;
    }

    /**
     * Explizites Material ({@code #3651}); {@code null}, solange nur die einfachen Werte
     * {@link #friction()}/{@link #restitution()} gelten.
     *
     * @return Material oder {@code null}
     */
    public PhysicsMaterial material() {
        return material;
    }

    /**
     * Setzt ein Material mit Haft-/Gleitreibung, Restitution, Schwelle und Combine-Modi. Ein gesetztes Material
     * ersetzt für Kontakte die einfachen Werte {@link #setFriction(double)}/{@link #setRestitution(double)};
     * {@code null} stellt diese wieder her.
     *
     * @param material Material oder {@code null}
     */
    public void setMaterial(PhysicsMaterial material) {
        this.material = material;
        wakeUp();
    }

    /**
     * Lineares Damping.
     *
     * @return Dämpfungskoeffizient in 1/s
     */
    public double linearDamping() {
        return linearDamping;
    }

    /**
     * Setzt das lineare Damping ({@code v ← v / (1 + dt·d)}, unbedingt stabil).
     *
     * @param damping Koeffizient in 1/s (nicht negativ)
     */
    public void setLinearDamping(double damping) {
        requireNonNegative(damping);
        this.linearDamping = damping;
    }

    /**
     * Winkel-Damping.
     *
     * @return Dämpfungskoeffizient in 1/s
     */
    public double angularDamping() {
        return angularDamping;
    }

    /**
     * Setzt das Winkel-Damping ({@code ω ← ω / (1 + dt·d)}).
     *
     * @param damping Koeffizient in 1/s (nicht negativ)
     */
    public void setAngularDamping(double damping) {
        requireNonNegative(damping);
        this.angularDamping = damping;
    }

    /**
     * Skalierung der Schwerkraft für diesen Körper.
     *
     * @return Gravity-Scale (Standard 1)
     */
    public double gravityScale() {
        return gravityScale;
    }

    /**
     * Setzt die Gravity-Scale.
     *
     * @param gravityScale Faktor auf die Weltschwerkraft (0 = schwerelos, negativ = Auftrieb)
     */
    public void setGravityScale(double gravityScale) {
        this.gravityScale = gravityScale;
    }

    /**
     * Gibt an, ob die gyroskopische Drehmomentkorrektur aktiv ist.
     *
     * @return {@code true}, wenn aktiv
     */
    public boolean isGyroscopic() {
        return gyroscopic;
    }

    /**
     * Schaltet die gyroskopische Korrektur ({@code ω × Iω}) ein oder aus. Sie ist nur für Körper mit unterschiedlichen
     * Hauptträgheitsmomenten relevant (Tumbling, Rotor-Präzession).
     *
     * @param gyroscopic {@code true} = aktiv
     */
    public void setGyroscopic(boolean gyroscopic) {
        this.gyroscopic = gyroscopic;
    }

    /**
     * Translatorische kinetische Energie plus Rotationsenergie.
     *
     * @return {@code ½·m·|v|² + ½·ωᵀ·I_world·ω} in Joule (0 für statische Körper)
     */
    public double kineticEnergy() {
        if (isStatic()) {
            return 0.0;
        }
        Mat3 inertiaWorld = Mat3.worldTensor(orientation, inertiaLocal);
        return 0.5 * linearVelocity.lengthSquared() / inverseMass
                + 0.5 * angularVelocity.dot(inertiaWorld.transform(angularVelocity));
    }

    /**
     * Gibt an, ob der Körper schläft (nicht integriert, nicht gelöst).
     *
     * @return {@code true} im Sleep-Zustand
     */
    public boolean isSleeping() {
        return sleeping;
    }

    /**
     * Weckt den Körper samt seinem gesamten schlafenden Island.
     */
    public void wakeUp() {
        if (!sleeping) {
            return;
        }
        List<RigidBody> group = sleepGroup;
        for (RigidBody b : group) {
            b.sleeping = false;
            b.sleepTimer = 0.0;
            b.sleepGroup = null;
        }
    }

    private static void requireNonNegative(double damping) {
        if (!(damping >= 0.0)) {
            throw new IllegalArgumentException("damping must be >= 0");
        }
    }

    /**
     * Welt-Stützfunktion der aktuellen Pose.
     *
     * @return Stützfunktion
     */
    public SupportFunction support() {
        return shape.transformed(position, orientation);
    }

    /**
     * Welt-AABB der aktuellen Pose.
     *
     * @return AABB
     */
    public Aabb worldBounds() {
        return shape.worldBounds(position, orientation);
    }

    /**
     * Rechnet einen Weltpunkt in den Körperraum um.
     *
     * @param world Weltpunkt
     * @return lokaler Punkt
     */
    public Vec3 toLocal(Vec3 world) {
        return orientation.inverseRotate(world.sub(position));
    }

    /**
     * Rechnet einen lokalen Punkt in den Weltraum um.
     *
     * @param local lokaler Punkt
     * @return Weltpunkt
     */
    public Vec3 toWorld(Vec3 local) {
        return position.add(orientation.rotate(local));
    }

    /** Größe von {@link #writeState(ByteBuffer)} in Bytes. */
    static final int STATE_BYTES = 8 * 30 + 1 + 4;

    /** Schreibt den veränderlichen Zustand in einen Snapshot ({@code #3648}). */
    void writeState(ByteBuffer out) {
        PhysicsSnapshot.putVec(out, position);
        PhysicsSnapshot.putQuat(out, orientation);
        PhysicsSnapshot.putVec(out, previousPosition);
        PhysicsSnapshot.putQuat(out, previousOrientation);
        PhysicsSnapshot.putVec(out, linearVelocity);
        PhysicsSnapshot.putVec(out, angularVelocity);
        PhysicsSnapshot.putVec(out, pseudoLinearVelocity);
        PhysicsSnapshot.putVec(out, pseudoAngularVelocity);
        PhysicsSnapshot.putVec(out, gravityDelta);
        out.putDouble(sleepTimer);
        out.put((byte) (sleeping ? 1 : 0));
        int leader = -1;
        if (sleeping) {
            leader = id;
            for (RigidBody b : sleepGroup) {
                leader = Math.min(leader, b.id);
            }
        }
        out.putInt(leader);
    }

    /**
     * Liest den Zustand eines Snapshots.
     *
     * @return ID des Island-Anführers, wenn der Körper schläft, sonst {@code -1}
     */
    int readState(ByteBuffer in) {
        position = PhysicsSnapshot.getVec(in);
        orientation = PhysicsSnapshot.getQuat(in);
        previousPosition = PhysicsSnapshot.getVec(in);
        previousOrientation = PhysicsSnapshot.getQuat(in);
        linearVelocity = PhysicsSnapshot.getVec(in);
        angularVelocity = PhysicsSnapshot.getVec(in);
        pseudoLinearVelocity = PhysicsSnapshot.getVec(in);
        pseudoAngularVelocity = PhysicsSnapshot.getVec(in);
        gravityDelta = PhysicsSnapshot.getVec(in);
        sleepTimer = in.getDouble();
        sleeping = in.get() != 0;
        int leader = in.getInt();
        sleepGroup = null;
        updateWorldInertia();
        return sleeping ? leader : -1;
    }

    void setSleepGroup(List<RigidBody> group) {
        sleepGroup = group;
    }

    void translate(Vec3 delta) {
        position = position.add(delta);
        previousPosition = previousPosition.add(delta);
    }

    int proxyId() {
        return proxyId;
    }

    void setProxyId(int proxyId) {
        this.proxyId = proxyId;
    }

    void storePreviousPose() {
        previousPosition = position;
        previousOrientation = orientation;
    }

    /** In diesem Tick zugeführte Gravitationsgeschwindigkeit (für die Halbschritt-Korrektur der Restitution). */
    Vec3 gravityDelta() {
        return gravityDelta;
    }

    boolean isActive() {
        return !sleeping && inverseMass != 0.0;
    }

    double sleepTimer() {
        return sleepTimer;
    }

    /** Aktualisiert den Ruhe-Zeitgeber; {@code true}, wenn der Körper unter beiden Schwellen liegt. */
    boolean updateSleepTimer(double dt, double linearThreshold, double angularThreshold) {
        boolean calm = linearVelocity.lengthSquared() < linearThreshold * linearThreshold
                && angularVelocity.lengthSquared() < angularThreshold * angularThreshold;
        sleepTimer = calm ? sleepTimer + dt : 0.0;
        return calm;
    }

    void putToSleep(List<RigidBody> group) {
        sleeping = true;
        sleepGroup = group;
        linearVelocity = Vec3.ZERO;
        angularVelocity = Vec3.ZERO;
        pseudoLinearVelocity = Vec3.ZERO;
        pseudoAngularVelocity = Vec3.ZERO;
        previousPosition = position;
        previousOrientation = orientation;
    }

    /**
     * Semi-impliziter Euler: erst Geschwindigkeiten (Gravity-Scale, Damping, gyroskopische Korrektur), danach – in
     * {@link #integratePosition(double)} – die Pose mit den neuen Geschwindigkeiten.
     */
    void integrateVelocity(Vec3 gravity, double dt) {
        if (isStatic()) {
            return;
        }
        gravityDelta = gravity.scale(gravityScale * dt);
        linearVelocity = linearVelocity.add(gravityDelta);
        if (linearDamping != 0.0) {
            linearVelocity = linearVelocity.scale(1.0 / (1.0 + dt * linearDamping));
        }
        if (angularDamping != 0.0) {
            angularVelocity = angularVelocity.scale(1.0 / (1.0 + dt * angularDamping));
        }
        if (gyroscopic) {
            applyGyroscopicTorque(dt);
        }
    }

    /**
     * Implizite gyroskopische Korrektur nach Catto (GDC 2015): ein Newton-Schritt auf
     * {@code f(ω') = I·(ω' − ω) + dt·ω' × (I·ω')} im Körperraum.
     */
    private void applyGyroscopicTorque(double dt) {
        Vec3 w = orientation.inverseRotate(angularVelocity);
        Vec3 iw = inertiaLocal.transform(w);
        Vec3 f = w.cross(iw).scale(dt);
        Mat3 jacobian = inertiaLocal.add(Mat3.skew(w).mul(inertiaLocal).add(Mat3.skew(iw).scale(-1.0)).scale(dt));
        Vec3 step = jacobian.inverse().transform(f);
        angularVelocity = orientation.rotate(w.sub(step));
    }

    void integratePosition(double dt) {
        if (isStatic()) {
            return;
        }
        // Split-Impulse: Pseudo-Geschwindigkeiten korrigieren nur die Position, nicht den Impuls.
        position = position.addScaled(linearVelocity.add(pseudoLinearVelocity), dt);
        orientation = orientation.integrate(angularVelocity.add(pseudoAngularVelocity), dt);
        pseudoLinearVelocity = Vec3.ZERO;
        pseudoAngularVelocity = Vec3.ZERO;
        updateWorldInertia();
    }

    void applyImpulse(Vec3 impulse, Vec3 r) {
        if (isStatic()) {
            return;
        }
        linearVelocity = linearVelocity.addScaled(impulse, inverseMass);
        angularVelocity = angularVelocity.add(inverseInertiaWorld.transform(r.cross(impulse)));
    }

    /**
     * Gibt an, ob der Körper ein Trigger-Volume ist: Er löst keine Kontakte auf, meldet Überlappungen aber über
     * das {@link TriggerSystem} ({@code #3638}).
     *
     * @return {@code true} bei Trigger
     */
    public boolean isTrigger() {
        return trigger;
    }

    /**
     * Markiert den Körper als Trigger-Volume ({@code #3638}); bestehende Manifolds verschwinden im nächsten Schritt.
     *
     * @param trigger {@code true} = Trigger
     */
    public void setTrigger(boolean trigger) {
        this.trigger = trigger;
    }

    /** Setzt den Ruhe-Zeitgeber zurück (verhindert das Einschlafen gelenkverbundener Körper). */
    void resetSleepTimer() {
        sleepTimer = 0.0;
    }

    /** Wendet einen reinen Drehimpuls an (Gelenke). */
    void applyAngularImpulse(Vec3 angularImpulse) {
        if (isStatic()) {
            return;
        }
        angularVelocity = angularVelocity.add(inverseInertiaWorld.transform(angularImpulse));
    }

    /** Verschiebt/dreht die Pose direkt (Positionskorrektur der Gelenke, kein Geschwindigkeitseinfluss). */
    void correctPose(Vec3 deltaPosition, Vec3 deltaRotation) {
        if (isStatic()) {
            return;
        }
        position = position.add(deltaPosition);
        orientation = orientation.integrate(deltaRotation, 1.0);
        updateWorldInertia();
    }

    void applyPseudoImpulse(Vec3 impulse, Vec3 r) {
        if (isStatic()) {
            return;
        }
        pseudoLinearVelocity = pseudoLinearVelocity.addScaled(impulse, inverseMass);
        pseudoAngularVelocity = pseudoAngularVelocity.add(inverseInertiaWorld.transform(r.cross(impulse)));
    }

    Vec3 pseudoVelocityAt(Vec3 r) {
        return pseudoLinearVelocity.add(pseudoAngularVelocity.cross(r));
    }

    Vec3 velocityAt(Vec3 r) {
        return linearVelocity.add(angularVelocity.cross(r));
    }

    private void updateWorldInertia() {
        inverseInertiaWorld = Mat3.worldTensor(orientation, inverseInertiaLocal);
    }
}
