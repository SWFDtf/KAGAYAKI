package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

/**
 * Generator für geschwindigkeits- und rotationsabhängige spekulative Kontakte ({@code #3654}).
 *
 * <p>Schnell bewegte oder stark rotierende Körper (z. B. ein Propeller mit 120 rad/s) überschreiten innerhalb eines
 * einzelnen Zeitschritts {@code dt} die feste Basis-Margin ({@link PhysicsWorld#SPECULATIVE_MARGIN}). Diese Klasse
 * berechnet die konservative Sweep-Margin {@code (|v| + |ω|·R)·dt} für Broadphase und Narrowphase. Liegt ein
 * Körperpaar außerhalb der Basis-Margin, aber innerhalb der kombinierten Sweep-Margin, bestimmt ein
 * Conservative-Advancement-Pass den ersten Berührungsbruchteil {@code toi ∈ [0, 1)} und erzeugt einen spekulativen
 * Kontaktpunkt mit exakter Abstands-/Geschwindigkeitsgrenze für den {@link ContactSolver} – ganz ohne teures
 * Substepping.</p>
 */
public final class SpeculativeContacts {

    /** Abstand (m), auf dem ein spekulativer Kontakt vor der Oberfläche anhält. */
    public static final double TARGET_DISTANCE = 0.005;

    /** Standard-Obergrenze für die erzeugte Sweep-Margin pro Körper (m). */
    public static final double DEFAULT_MAX_MARGIN = 10.0;

    /** Schwelle der Winkeländerung pro Schritt (rad), ab der die Bogenrichtung als Kontaktnormale dient. */
    private static final double FAST_ROTATION_RAD = 0.05;

    private static final double WINDOW = 0.001;
    private static final int MAX_ITERATIONS = 64;

    private SpeculativeContacts() {
    }

    /**
     * Berechnet den Hüllradius eines Körpers um seinen lokalen Ursprung.
     *
     * @param body Körper
     * @return Radius in Metern
     */
    public static double boundingRadius(RigidBody body) {
        Aabb local = body.shape().worldBounds(Vec3.ZERO, Quat.IDENTITY);
        double x = Math.max(Math.abs(local.minX()), Math.abs(local.maxX()));
        double y = Math.max(Math.abs(local.minY()), Math.abs(local.maxY()));
        double z = Math.max(Math.abs(local.minZ()), Math.abs(local.maxZ()));
        return Math.sqrt(x * x + y * y + z * z);
    }

    /**
     * Konservative zusätzliche Broadphase-Margin aus der Winkelgeschwindigkeit eines Körpers über {@code dt}.
     *
     * @param body Körper
     * @param dt   Zeitschritt in Sekunden
     * @return zusätzliche Margin {@code min(|ω|·R·dt, DEFAULT_MAX_MARGIN)}
     */
    public static double rotationMargin(RigidBody body, double dt) {
        double omega = body.angularVelocity().length();
        if (omega == 0.0 || dt <= 0.0) {
            return 0.0;
        }
        return Math.min(omega * boundingRadius(body) * dt, DEFAULT_MAX_MARGIN);
    }

    /**
     * Geschwindigkeitsabhängige spekulative Margin für ein Körperpaar über {@code dt}.
     *
     * @param a          Körper A
     * @param b          Körper B
     * @param dt         Zeitschritt in Sekunden
     * @param baseMargin feste Mindest-Margin (z. B. {@link PhysicsWorld#SPECULATIVE_MARGIN})
     * @return kombinierte Margin in Metern
     */
    public static double pairMargin(RigidBody a, RigidBody b, double dt, double baseMargin) {
        double speedA = a.linearVelocity().length() + a.angularVelocity().length() * boundingRadius(a);
        double speedB = b.linearVelocity().length() + b.angularVelocity().length() * boundingRadius(b);
        double swept = Math.min((speedA + speedB) * Math.max(dt, 0.0), DEFAULT_MAX_MARGIN * 2.0);
        return Math.max(baseMargin, swept);
    }

    /**
     * Erweiterte Broadphase-Box eines Körpers für spekulative Kontakte (berücksichtigt Translation und Rotation).
     *
     * @param body Körper
     * @param dt   Zeitschritt in Sekunden
     * @return umschließende AABB für die Broadphase
     */
    public static Aabb sweepBounds(RigidBody body, double dt) {
        Aabb start = body.worldBounds();
        Vec3 move = body.linearVelocity().scale(dt);
        Aabb end = new Aabb(start.minX() + move.x(), start.minY() + move.y(), start.minZ() + move.z(),
                start.maxX() + move.x(), start.maxY() + move.y(), start.maxZ() + move.z());
        Aabb union = start.union(end);
        double rot = rotationMargin(body, dt);
        return rot > 0.0 ? union.fatten(rot) : union;
    }

    /**
     * Erzeugt Kontakte für {@code (a, b)} inklusive geschwindigkeits- und rotationsabhängiger spekulativer Kontakte.
     * Liegt das Paar bereits innerhalb von {@code baseMargin}, wird direkt an
     * {@link ContactGenerator#generate(RigidBody, RigidBody, double)} delegiert.
     *
     * @param a          Körper A
     * @param b          Körper B
     * @param dt         Zeitschritt in Sekunden
     * @param baseMargin Basis-Margin in Metern
     * @return Kontakte (inkl. spekulativer Punkte, sofern ein Treffer innerhalb {@code [0, dt)} droht)
     */
    public static ContactGenerator.Result generate(RigidBody a, RigidBody b, double dt, double baseMargin) {
        double margin = pairMargin(a, b, dt, baseMargin);
        if (margin <= baseMargin || dt <= 0.0) {
            return ContactGenerator.generate(a, b, baseMargin);
        }
        if (a.shape() instanceof TerrainShape || b.shape() instanceof TerrainShape
                || a.shape() instanceof CompoundShape || b.shape() instanceof CompoundShape) {
            return ContactGenerator.generate(a, b, baseMargin);
        }
        ContactInfo initial = GjkEpa.collide(a.support(), b.support());
        if (!initial.normal().isFinite()) {
            return new ContactGenerator.Result(java.util.List.of(), true);
        }
        if (initial.separation() <= baseMargin) {
            return ContactGenerator.generate(a, b, baseMargin);
        }
        if (initial.separation() > margin) {
            return new ContactGenerator.Result(java.util.List.of(), true);
        }
        // Conservative Advancement: echten Kontaktzeitpunkt toi in [0, 1) samt Weltpunkten bestimmen.
        Vec3 vA = a.linearVelocity();
        Vec3 vB = b.linearVelocity();
        Vec3 wA = a.angularVelocity();
        Vec3 wB = b.angularVelocity();
        double rotBound = wA.length() * boundingRadius(a) + wB.length() * boundingRadius(b);
        double t = 0.0;
        ContactInfo hitInfo = null;
        Vec3 pA = a.position();
        Vec3 pB = b.position();
        Quat qA = a.orientation();
        Quat qB = b.orientation();
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            pA = a.position().addScaled(vA, t * dt);
            pB = b.position().addScaled(vB, t * dt);
            qA = a.orientation().integrate(wA, t * dt);
            qB = b.orientation().integrate(wB, t * dt);
            ContactInfo info = i == 0 ? initial
                    : GjkEpa.collide(a.shape().transformed(pA, qA), b.shape().transformed(pB, qB));
            if (!info.normal().isFinite()) {
                return new ContactGenerator.Result(java.util.List.of(), true);
            }
            if (info.intersecting() || info.separation() <= TARGET_DISTANCE + WINDOW) {
                hitInfo = info;
                break;
            }
            double closing = vA.sub(vB).dot(info.normal());
            double bound = Math.max(closing, 0.0) + rotBound;
            if (bound <= 0.0) {
                return new ContactGenerator.Result(java.util.List.of(), true);
            }
            t += (info.separation() - TARGET_DISTANCE) / (bound * dt);
            if (t >= 1.0) {
                return new ContactGenerator.Result(java.util.List.of(), true);
            }
        }
        if (hitInfo == null) {
            return new ContactGenerator.Result(java.util.List.of(), true);
        }
        Vec3 localA = qA.inverseRotate(hitInfo.pointA().sub(pA));
        Vec3 localB = qB.inverseRotate(hitInfo.pointB().sub(pB));
        Vec3 worldA0 = a.toWorld(localA);
        Vec3 worldB0 = b.toWorld(localB);
        Vec3 rA0 = worldA0.sub(a.position());
        Vec3 rB0 = worldB0.sub(b.position());
        Vec3 relApproach = a.velocityAt(rA0).sub(b.velocityAt(rB0));
        boolean fastRotation = wA.length() * dt > FAST_ROTATION_RAD || wB.length() * dt > FAST_ROTATION_RAD;
        Vec3 normal;
        double closingSpeed;
        if (fastRotation && relApproach.lengthSquared() > 1e-12) {
            // Bei schneller Rotation entlang der tatsächlichen Tangentialrichtung bremsen,
            // damit der Bogenweg bis zum Aufprall exakt durch sep = toi * dt * |v_rel| begrenzt wird.
            normal = relApproach.normalize();
            closingSpeed = relApproach.length();
        } else {
            normal = hitInfo.normal();
            closingSpeed = relApproach.dot(normal);
        }
        if (closingSpeed <= 0.0) {
            return new ContactGenerator.Result(java.util.List.of(), true);
        }
        double specSep = Math.max(0.0, t * dt * closingSpeed);
        boolean anchorOnB = fastRotation && wB.length() > wA.length();
        Vec3 specPointA = anchorOnB ? worldB0.addScaled(normal, -specSep) : worldA0;
        Vec3 specPointB = anchorOnB ? worldB0 : worldA0.addScaled(normal, specSep);
        ContactPoint point = new ContactPoint(ContactPoint.NO_FEATURE, a, b, specPointA, specPointB, normal);
        point.speculativeSweep = true;
        return new ContactGenerator.Result(java.util.List.of(point), false);
    }
}
