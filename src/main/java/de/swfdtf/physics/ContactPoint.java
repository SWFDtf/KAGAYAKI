package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

/**
 * Einzelner Kontaktpunkt eines {@link ContactManifold} inklusive akkumulierter Impulse für Warm-Starting
 * ({@code #3625}, {@code #3626}).
 */
public final class ContactPoint {

    /** Feature-ID für Punkte ohne topologische Kennung (Abgleich nur über Nähe). */
    public static final int NO_FEATURE = -1;

    private final int featureId;
    private final Vec3 localA;
    private final Vec3 localB;
    private Vec3 worldA;
    private Vec3 worldB;
    private Vec3 normal;
    private double separation;
    double normalImpulse;
    double tangentImpulse1;
    double tangentImpulse2;
    private boolean warmStarted;

    // Solver-Temporärdaten (pro Tick neu berechnet).
    Vec3 rA;
    Vec3 rB;
    Vec3 tangent1;
    Vec3 tangent2;
    double normalMass;
    double tangentMass1;
    double tangentMass2;
    double bias;
    double positionBias;
    double pseudoImpulse;
    double restitution;
    double restitutionThreshold;
    double preSolveNormalVelocity;
    boolean bounce;
    double gravityNormalDelta;
    /** Kennzeichnet einen per Sweep-Margin erzeugten spekulativen Kontakt ({@code #3654}). */
    boolean speculativeSweep;

    /**
     * Erzeugt einen Kontaktpunkt.
     *
     * @param featureId Feature-ID (oder {@link #NO_FEATURE})
     * @param bodyA     Körper A
     * @param bodyB     Körper B
     * @param worldA    Weltpunkt auf A
     * @param worldB    Weltpunkt auf B
     * @param normal    Einheitsnormale von A nach B
     */
    public ContactPoint(int featureId, RigidBody bodyA, RigidBody bodyB, Vec3 worldA, Vec3 worldB, Vec3 normal) {
        this.featureId = featureId;
        this.localA = bodyA.toLocal(worldA);
        this.localB = bodyB.toLocal(worldB);
        this.worldA = worldA;
        this.worldB = worldB;
        this.normal = normal;
        this.separation = worldB.sub(worldA).dot(normal);
    }

    /** Wiederherstellung aus einem Snapshot ({@code #3648}): übernimmt alle persistenten Werte unverändert. */
    ContactPoint(int featureId, Vec3 localA, Vec3 localB, Vec3 worldA, Vec3 worldB, Vec3 normal, double separation,
            double normalImpulse, double tangentImpulse1, double tangentImpulse2, boolean warmStarted) {
        this.featureId = featureId;
        this.localA = localA;
        this.localB = localB;
        this.worldA = worldA;
        this.worldB = worldB;
        this.normal = normal;
        this.separation = separation;
        this.normalImpulse = normalImpulse;
        this.tangentImpulse1 = tangentImpulse1;
        this.tangentImpulse2 = tangentImpulse2;
        this.warmStarted = warmStarted;
    }

    /**
     * Feature-ID (stabile topologische Kennung, z. B. Referenzfläche + Clip-Kante/Ecke).
     *
     * @return Feature-ID
     */
    public int featureId() {
        return featureId;
    }

    /**
     * Weltpunkt auf A.
     *
     * @return Weltpunkt
     */
    public Vec3 worldA() {
        return worldA;
    }

    /**
     * Weltpunkt auf B.
     *
     * @return Weltpunkt
     */
    public Vec3 worldB() {
        return worldB;
    }

    /**
     * Kontaktnormale von A nach B.
     *
     * @return Einheitsnormale
     */
    public Vec3 normal() {
        return normal;
    }

    /**
     * Abstand entlang der Normalen (negativ = Durchdringung).
     *
     * @return Separation
     */
    public double separation() {
        return separation;
    }

    /**
     * Akkumulierter Normalimpuls (immer {@code >= 0}).
     *
     * @return Normalimpuls
     */
    public double normalImpulse() {
        return normalImpulse;
    }

    /**
     * Prüft, ob der Punkt im aktuellen Tick aus dem Cache warm gestartet wurde.
     *
     * @return {@code true} bei Cache-Treffer
     */
    public boolean warmStarted() {
        return warmStarted;
    }

    /** Lokaler Anker auf Körper A (XPBD, paketintern). */
    Vec3 localA() {
        return localA;
    }

    /** Lokaler Anker auf Körper B (XPBD, paketintern). */
    Vec3 localB() {
        return localB;
    }

    void inheritFrom(ContactPoint old) {
        normalImpulse = old.normalImpulse;
        tangentImpulse1 = old.tangentImpulse1;
        tangentImpulse2 = old.tangentImpulse2;
        warmStarted = true;
    }

    /**
     * Berechnet die Weltpunkte aus den lokalen Ankern neu und liefert die Drift.
     *
     * @param a Körper A
     * @param b Körper B
     * @return tangentiale Drift (Abstand der Anker senkrecht zur Normalen)
     */
    double refresh(RigidBody a, RigidBody b) {
        worldA = a.toWorld(localA);
        worldB = b.toWorld(localB);
        Vec3 d = worldB.sub(worldA);
        separation = d.dot(normal);
        return d.sub(normal.scale(separation)).length();
    }
}
