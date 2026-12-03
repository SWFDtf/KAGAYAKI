package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

/**
 * Time of Impact (TOI) zweier bewegter konvexer Körper per Conservative Advancement ({@code #3634}).
 *
 * <p>Die Körper bewegen sich über den Schritt {@code dt} linear (Geschwindigkeit) und rotieren mit konstanter
 * Winkelgeschwindigkeit. Aus dem GJK-Abstand {@code d} und einer oberen Schranke der Annäherungsgeschwindigkeit
 * {@code max(0, v_rel·n) + |ω_A|·R_A + |ω_B|·R_B} ({@code R} = Hüllradius um den Körperursprung) folgt ein
 * sicherer Zeitschritt {@code (d − Zielabstand)/Schranke}, bei dem sich die Körper garantiert nicht berühren. Die
 * Iteration endet, sobald der Abstand im Zielfenster liegt (Treffer), die Annäherung endet oder {@code t ≥ 1}
 * erreicht ist. Liegt der Start bereits innerhalb der spekulativen Reichweite, entfällt der Test (der
 * Kontaktlöser begrenzt die Annäherung). Dadurch kann ein dünnes Hindernis nicht übersprungen werden, egal wie
 * schnell der Körper ist.</p>
 */
public final class ContinuousCollision {

    /** Abstand (m), auf dem der Körper vor dem Hindernis angehalten wird (innerhalb der spekulativen Reichweite). */
    public static final double TARGET_DISTANCE = 0.01;

    private static final double WINDOW = 0.001;
    private static final int MAX_ITERATIONS = 64;

    private ContinuousCollision() {
    }

    /**
     * Berechnet den Time of Impact von {@code moving} gegen {@code other} über einen Schritt.
     *
     * @param moving Körper, dessen Bewegung begrenzt werden soll
     * @param other  Hindernis (darf selbst bewegt sein)
     * @param dt     Schrittweite in Sekunden
     * @return Bruchteil {@code [0, 1)} des Schritts bis zum Treffer, oder {@code 1.0} (kein Treffer)
     */
    public static double timeOfImpact(RigidBody moving, RigidBody other, double dt) {
        Vec3 vMoving = moving.linearVelocity();
        Vec3 vOther = other.linearVelocity();
        Vec3 wMoving = moving.angularVelocity();
        Vec3 wOther = other.angularVelocity();
        double rotationBound = wMoving.length() * boundingRadius(moving) + wOther.length() * boundingRadius(other);
        double t = 0.0;
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            SupportFunction a = moving.shape().transformed(
                    moving.position().addScaled(vMoving, t * dt), moving.orientation().integrate(wMoving, t * dt));
            SupportFunction b = other.shape().transformed(
                    other.position().addScaled(vOther, t * dt), other.orientation().integrate(wOther, t * dt));
            ContactInfo info = GjkEpa.collide(a, b);
            if (info.intersecting() || !info.normal().isFinite()) {
                return i == 0 ? 1.0 : t;
            }
            double distance = info.separation();
            if (i == 0 && distance <= PhysicsWorld.SPECULATIVE_MARGIN) {
                return 1.0; // bereits in spekulativer Reichweite: der Kontaktlöser verhindert das Durchdringen
            }
            if (distance <= TARGET_DISTANCE + WINDOW) {
                return t;
            }
            double closing = vMoving.sub(vOther).dot(info.normal());
            double bound = Math.max(closing, 0.0) + rotationBound;
            if (bound <= 0.0) {
                return 1.0;
            }
            t += (distance - TARGET_DISTANCE) / (bound * dt);
            if (t >= 1.0) {
                return 1.0;
            }
        }
        return t;
    }

    private static double boundingRadius(RigidBody body) {
        Aabb local = body.shape().worldBounds(Vec3.ZERO, Quat.IDENTITY);
        double x = Math.max(Math.abs(local.minX()), Math.abs(local.maxX()));
        double y = Math.max(Math.abs(local.minY()), Math.abs(local.maxY()));
        double z = Math.max(Math.abs(local.minZ()), Math.abs(local.maxZ()));
        return Math.sqrt(x * x + y * y + z * z);
    }
}
