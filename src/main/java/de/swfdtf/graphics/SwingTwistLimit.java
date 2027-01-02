package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Ellipsenförmige Swing-Kegel- und Twist-Gelenkgrenze für Schultern, Hüften und den Full-Body-Solver ({@code #4929}).
 *
 * <p>Zerlegt eine lokale Quaternion eindeutig in Twist (Rotation um die definierte Knochenachse) und Swing
 * (Rotation senkrecht dazu), klemmt den Twist-Winkel in {@code [minTwistRad, maxTwistRad]} und projiziert die
 * beiden Swing-Komponenten bei Überschreitung exakt auf die definierte Ellipse
 * {@code (u / maxSwingURad)² + (v / maxSwingVRad)² = 1}.</p>
 */
public final class SwingTwistLimit {

    private final Vector3f twistAxis;
    private final Vector3f swingAxisU;
    private final Vector3f swingAxisV;
    private final float maxSwingURad;
    private final float maxSwingVRad;
    private final float minTwistRad;
    private final float maxTwistRad;

    /**
     * Erzeugt eine Grenze entlang der lokalen Y-Achse.
     *
     * @param maxSwingURad maximale Swing-Auslenkung um die erste Querachse in Radiant {@code (0, PI)}
     * @param maxSwingVRad maximale Swing-Auslenkung um die zweite Querachse in Radiant {@code (0, PI)}
     * @param minTwistRad minimaler Twist-Winkel in Radiant {@code [-PI, 0]}
     * @param maxTwistRad maximaler Twist-Winkel in Radiant {@code [0, PI]}
     */
    public SwingTwistLimit(float maxSwingURad, float maxSwingVRad, float minTwistRad, float maxTwistRad) {
        this(new Vector3f(0f, 1f, 0f), maxSwingURad, maxSwingVRad, minTwistRad, maxTwistRad);
    }

    /**
     * Erzeugt eine Grenze entlang einer beliebigen lokalen Twist-Achse.
     *
     * @param twistAxis lokale Knochen-/Twist-Achse (wird normiert)
     * @param maxSwingURad maximale Swing-Auslenkung U in Radiant {@code (0, PI)}
     * @param maxSwingVRad maximale Swing-Auslenkung V in Radiant {@code (0, PI)}
     * @param minTwistRad minimaler Twist-Winkel in Radiant
     * @param maxTwistRad maximaler Twist-Winkel in Radiant (&ge; {@code minTwistRad})
     * @throws IllegalArgumentException bei ungültiger Achse oder Winkelgrenzen
     */
    public SwingTwistLimit(Vector3f twistAxis, float maxSwingURad, float maxSwingVRad,
                           float minTwistRad, float maxTwistRad) {
        Objects.requireNonNull(twistAxis, "twistAxis");
        if (twistAxis.lengthSquared() < 1e-8f) {
            throw new IllegalArgumentException("twistAxis darf nicht null sein");
        }
        if (!(maxSwingURad > 0f && maxSwingURad < (float) Math.PI)
                || !(maxSwingVRad > 0f && maxSwingVRad < (float) Math.PI)
                || !(maxTwistRad >= minTwistRad)
                || minTwistRad < (float) -Math.PI || maxTwistRad > (float) Math.PI) {
            throw new IllegalArgumentException("Ungültige Swing/Twist-Grenzen");
        }
        this.twistAxis = new Vector3f(twistAxis).normalize();
        Vector3f ref = Math.abs(this.twistAxis.x) < 0.9f ? new Vector3f(1f, 0f, 0f) : new Vector3f(0f, 0f, 1f);
        this.swingAxisU = ref.cross(this.twistAxis, new Vector3f()).normalize();
        this.swingAxisV = this.twistAxis.cross(this.swingAxisU, new Vector3f()).normalize();
        this.maxSwingURad = maxSwingURad;
        this.maxSwingVRad = maxSwingVRad;
        this.minTwistRad = minTwistRad;
        this.maxTwistRad = maxTwistRad;
    }

    /**
     * Klemmt die übergebene Quaternion in-place auf den zulässigen Swing-Kegel und Twist-Bereich.
     *
     * @param q zu begrenzende Quaternion (wird normiert und überschrieben)
     * @return {@code q}
     */
    public Quaternionf clamp(Quaternionf q) {
        Objects.requireNonNull(q, "q");
        q.normalize();
        if (q.w < 0f) {
            q.set(-q.x, -q.y, -q.z, -q.w);
        }

        Quaternionf twist = extractTwist(q);
        Quaternionf swing = new Quaternionf(q).mul(new Quaternionf(twist).conjugate()).normalize();
        if (swing.w < 0f) {
            swing.set(-swing.x, -swing.y, -swing.z, -swing.w);
        }

        // Twist-Winkel klemmen
        float twistAngle = twistAngle(twist);
        float clampedTwistAngle = Math.max(minTwistRad, Math.min(maxTwistRad, twistAngle));
        Quaternionf clampedTwist = new Quaternionf().fromAxisAngleRad(
                twistAxis.x, twistAxis.y, twistAxis.z, clampedTwistAngle);

        // Swing-Winkel auf Ellipse projizieren
        float sDotU = swing.x * swingAxisU.x + swing.y * swingAxisU.y + swing.z * swingAxisU.z;
        float sDotV = swing.x * swingAxisV.x + swing.y * swingAxisV.y + swing.z * swingAxisV.z;
        float sinHalf = (float) Math.hypot(sDotU, sDotV);
        Quaternionf clampedSwing;
        if (sinHalf < 1e-7f) {
            clampedSwing = new Quaternionf();
        } else {
            float swingAngle = 2f * (float) Math.atan2(sinHalf, swing.w);
            float thetaU = swingAngle * (sDotU / sinHalf);
            float thetaV = swingAngle * (sDotV / sinHalf);
            float ell = (thetaU * thetaU) / (maxSwingURad * maxSwingURad)
                    + (thetaV * thetaV) / (maxSwingVRad * maxSwingVRad);
            if (ell > 1f) {
                float inv = 1f / (float) Math.sqrt(ell);
                thetaU *= inv;
                thetaV *= inv;
            }
            float clampedAngle = (float) Math.hypot(thetaU, thetaV);
            if (clampedAngle < 1e-7f) {
                clampedSwing = new Quaternionf();
            } else {
                float ax = (swingAxisU.x * thetaU + swingAxisV.x * thetaV) / clampedAngle;
                float ay = (swingAxisU.y * thetaU + swingAxisV.y * thetaV) / clampedAngle;
                float az = (swingAxisU.z * thetaU + swingAxisV.z * thetaV) / clampedAngle;
                clampedSwing = new Quaternionf().fromAxisAngleRad(ax, ay, az, clampedAngle);
            }
        }
        return q.set(clampedSwing).mul(clampedTwist).normalize();
    }

    /**
     * Prüft, ob eine Quaternion sowohl den Swing-Kegel als auch die Twist-Grenzen einhält.
     *
     * @param q zu prüfende Quaternion
     * @param tolerance numerische Toleranz (z. B. {@code 1e-3f})
     * @return {@code true}, wenn alle Grenzen eingehalten sind
     */
    public boolean isWithinLimits(Quaternionf q, float tolerance) {
        Quaternionf norm = new Quaternionf(q).normalize();
        if (norm.w < 0f) {
            norm.set(-norm.x, -norm.y, -norm.z, -norm.w);
        }
        Quaternionf twist = extractTwist(norm);
        float twistAngle = twistAngle(twist);
        if (twistAngle < minTwistRad - tolerance || twistAngle > maxTwistRad + tolerance) {
            return false;
        }
        Quaternionf swing = new Quaternionf(norm).mul(new Quaternionf(twist).conjugate()).normalize();
        if (swing.w < 0f) {
            swing.set(-swing.x, -swing.y, -swing.z, -swing.w);
        }
        float sDotU = swing.x * swingAxisU.x + swing.y * swingAxisU.y + swing.z * swingAxisU.z;
        float sDotV = swing.x * swingAxisV.x + swing.y * swingAxisV.y + swing.z * swingAxisV.z;
        float sinHalf = (float) Math.hypot(sDotU, sDotV);
        if (sinHalf < 1e-7f) {
            return true;
        }
        float swingAngle = 2f * (float) Math.atan2(sinHalf, swing.w);
        float thetaU = swingAngle * (sDotU / sinHalf);
        float thetaV = swingAngle * (sDotV / sinHalf);
        float ell = (thetaU * thetaU) / (maxSwingURad * maxSwingURad)
                + (thetaV * thetaV) / (maxSwingVRad * maxSwingVRad);
        return ell <= 1f + tolerance;
    }

    private Quaternionf extractTwist(Quaternionf q) {
        float dot = q.x * twistAxis.x + q.y * twistAxis.y + q.z * twistAxis.z;
        float tx = twistAxis.x * dot;
        float ty = twistAxis.y * dot;
        float tz = twistAxis.z * dot;
        float lenSq = tx * tx + ty * ty + tz * tz + q.w * q.w;
        if (lenSq < 1e-12f) {
            return new Quaternionf();
        }
        float inv = 1f / (float) Math.sqrt(lenSq);
        return new Quaternionf(tx * inv, ty * inv, tz * inv, q.w * inv);
    }

    private float twistAngle(Quaternionf twist) {
        float proj = twist.x * twistAxis.x + twist.y * twistAxis.y + twist.z * twistAxis.z;
        return 2f * (float) Math.atan2(proj, twist.w);
    }
}
