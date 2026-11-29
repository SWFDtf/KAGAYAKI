package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

/**
 * Starrkörper der {@link PhysicsWorld} mit stabiler ID, konvexer Form und Pose-Historie für die
 * Render-Interpolation ({@code #3622}).
 *
 * <p>Körper mit Masse 0 sind statisch (unendliche Masse, werden nicht integriert). Die ID wird von der Welt
 * aufsteigend vergeben und bestimmt die deterministische Iterationsreihenfolge.</p>
 */
public final class RigidBody {

    private final int id;
    private final ConvexShape shape;
    private final double inverseMass;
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
    private int proxyId = DynamicAabbTree.NULL_NODE;

    RigidBody(int id, ConvexShape shape, double mass, Vec3 position, Quat orientation) {
        if (!(mass >= 0.0) || Double.isInfinite(mass)) {
            throw new IllegalArgumentException("mass must be finite and >= 0");
        }
        this.id = id;
        this.shape = shape;
        this.inverseMass = mass == 0.0 ? 0.0 : 1.0 / mass;
        this.inverseInertiaLocal = mass == 0.0 ? Mat3.ZERO : shape.localInertia(mass).inverse();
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

    void integrateVelocity(Vec3 gravity, double dt) {
        if (!isStatic()) {
            linearVelocity = linearVelocity.addScaled(gravity, dt);
        }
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
