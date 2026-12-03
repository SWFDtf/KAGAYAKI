package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

/**
 * Fluenter Builder für Starrkörper ({@code #3644}). Zielobjekt des {@code .vjava}-Compiler-Lowerings
 * ({@link PhysicsBodyCompiler}); kann auch direkt im Code benutzt werden und erzeugt über
 * {@link #spawn(PhysicsWorld, Vec3, Quat)} beliebig viele Körper.
 */
public final class PhysicsBodyBuilder {

    private ConvexShape shape;
    private double mass;
    private double friction = Double.NaN;
    private double restitution = Double.NaN;
    private double linearDamping;
    private double angularDamping;
    private double gravityScale = 1.0;
    private boolean ccd;
    private boolean trigger;

    /** Erzeugt einen Builder ohne Form (statisch, Reibung/Restitution aus den Standardwerten des Körpers). */
    public PhysicsBodyBuilder() {
    }

    /**
     * Setzt eine beliebige konvexe Form.
     *
     * @param shape Form
     * @return {@code this}
     */
    public PhysicsBodyBuilder shape(ConvexShape shape) {
        this.shape = java.util.Objects.requireNonNull(shape, "shape");
        return this;
    }

    /**
     * Quader über seine <b>vollen</b> Kantenlängen.
     *
     * @param size Kantenlängen in x, y, z
     * @return {@code this}
     */
    public PhysicsBodyBuilder box(Vec3 size) {
        return shape(new BoxShape(size.scale(0.5)));
    }

    /**
     * Kugel.
     *
     * @param radius Radius
     * @return {@code this}
     */
    public PhysicsBodyBuilder sphere(double radius) {
        return shape(new SphereShape(radius));
    }

    /**
     * Kapsel entlang Y über Gesamthöhe und Radius.
     *
     * @param radius Radius
     * @param height Gesamthöhe inklusive Halbkugeln (mindestens {@code 2 * radius})
     * @return {@code this}
     */
    public PhysicsBodyBuilder capsule(double radius, double height) {
        return shape(new CapsuleShape(height * 0.5 - radius, radius));
    }

    /**
     * Masse; {@code 0} (Standard) = statischer Körper.
     *
     * @param mass Masse in kg
     * @return {@code this}
     */
    public PhysicsBodyBuilder mass(double mass) {
        this.mass = mass;
        return this;
    }

    /**
     * Reibungskoeffizient.
     *
     * @param friction Reibung (nicht negativ)
     * @return {@code this}
     */
    public PhysicsBodyBuilder friction(double friction) {
        this.friction = friction;
        return this;
    }

    /**
     * Restitution.
     *
     * @param restitution Restitution (nicht negativ)
     * @return {@code this}
     */
    public PhysicsBodyBuilder restitution(double restitution) {
        this.restitution = restitution;
        return this;
    }

    /**
     * Lineare Dämpfung.
     *
     * @param damping Dämpfung (nicht negativ)
     * @return {@code this}
     */
    public PhysicsBodyBuilder linearDamping(double damping) {
        this.linearDamping = damping;
        return this;
    }

    /**
     * Winkeldämpfung.
     *
     * @param damping Dämpfung (nicht negativ)
     * @return {@code this}
     */
    public PhysicsBodyBuilder angularDamping(double damping) {
        this.angularDamping = damping;
        return this;
    }

    /**
     * Schwerkraft-Skalierung.
     *
     * @param scale Faktor
     * @return {@code this}
     */
    public PhysicsBodyBuilder gravityScale(double scale) {
        this.gravityScale = scale;
        return this;
    }

    /**
     * Kontinuierliche Kollisionserkennung ({@link CcdMode#SWEPT}).
     *
     * @param enabled {@code true} = Swept-CCD
     * @return {@code this}
     */
    public PhysicsBodyBuilder ccd(boolean enabled) {
        this.ccd = enabled;
        return this;
    }

    /**
     * Trigger-Volume (keine Kontaktauflösung, nur Überlappungsereignisse).
     *
     * @param trigger {@code true} = Trigger
     * @return {@code this}
     */
    public PhysicsBodyBuilder trigger(boolean trigger) {
        this.trigger = trigger;
        return this;
    }

    /**
     * Form.
     *
     * @return Form oder {@code null}, wenn noch keine gesetzt ist
     */
    public ConvexShape shape() {
        return shape;
    }

    /**
     * Masse.
     *
     * @return Masse in kg ({@code 0} = statisch)
     */
    public double mass() {
        return mass;
    }

    /**
     * Ob ein Trigger erzeugt wird.
     *
     * @return {@code true} bei Trigger
     */
    public boolean isTrigger() {
        return trigger;
    }

    /**
     * Erzeugt einen Körper in der Welt.
     *
     * @param world       Zielwelt
     * @param position    Startposition
     * @param orientation Startorientierung
     * @return neuer Körper
     * @throws IllegalStateException wenn keine Form gesetzt wurde
     */
    public RigidBody spawn(PhysicsWorld world, Vec3 position, Quat orientation) {
        if (shape == null) {
            throw new IllegalStateException("no collider shape set");
        }
        RigidBody body = world.createBody(shape, mass, position, orientation);
        if (!Double.isNaN(friction)) {
            body.setFriction(friction);
        }
        if (!Double.isNaN(restitution)) {
            body.setRestitution(restitution);
        }
        body.setLinearDamping(linearDamping);
        body.setAngularDamping(angularDamping);
        body.setGravityScale(gravityScale);
        body.setCcdMode(ccd ? CcdMode.SWEPT : CcdMode.NONE);
        body.setTrigger(trigger);
        return body;
    }
}
