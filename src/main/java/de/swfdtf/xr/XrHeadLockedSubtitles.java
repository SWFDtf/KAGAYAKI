package de.swfdtf.xr;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Kopfgebundene Untertitel mit verzögerter, geglätteter Nachführung ({@code #6055}).
 *
 * <p>Die Blickrichtung der Untertitel folgt dem Kopf exponentiell geglättet und mit begrenzter
 * Winkelgeschwindigkeit, sodass schnelle Kopfbewegungen weder zu ruckartigen Sprüngen noch zu Kippen
 * des Horizonts führen. Innerhalb der Totzone bleibt die Ausrichtung ruhig stehen.</p>
 */
public final class XrHeadLockedSubtitles {

    private final float distanceMeters;
    private final float verticalOffsetMeters;
    private final float smoothingSeconds;
    private final float maxDegreesPerSecond;
    private final float deadzoneRadians;

    private Vector3f currentForward;
    private XrPose currentPose;
    private boolean catchingUp;
    private float lastErrorDegrees;

    /**
     * Erzeugt die geglättete Untertitel-Nachführung.
     *
     * @param distanceMeters       Abstand vor dem Kopf in Metern (&gt; 0)
     * @param verticalOffsetMeters vertikaler Versatz gegenüber der Blickmitte in Metern
     * @param smoothingSeconds     Zeitkonstante der Glättung in Sekunden (&gt; 0)
     * @param maxDegreesPerSecond  maximale Nachführgeschwindigkeit in Grad/Sekunde (&gt; 0)
     * @param deadzoneDegrees      Totzone in Grad (&ge; 0), in der keine Nachführung startet
     */
    public XrHeadLockedSubtitles(float distanceMeters, float verticalOffsetMeters, float smoothingSeconds,
                                 float maxDegreesPerSecond, float deadzoneDegrees) {
        if (!(distanceMeters > 0.0f) || !(smoothingSeconds > 0.0f) || !(maxDegreesPerSecond > 0.0f)) {
            throw new IllegalArgumentException("Abstand, Glättung und Winkelgeschwindigkeit müssen positiv sein");
        }
        if (!(deadzoneDegrees >= 0.0f) || !Float.isFinite(verticalOffsetMeters)) {
            throw new IllegalArgumentException("Ungültige Totzone oder vertikaler Versatz");
        }
        this.distanceMeters = distanceMeters;
        this.verticalOffsetMeters = verticalOffsetMeters;
        this.smoothingSeconds = smoothingSeconds;
        this.maxDegreesPerSecond = maxDegreesPerSecond;
        this.deadzoneRadians = (float) Math.toRadians(deadzoneDegrees);
    }

    /**
     * Aktualisiert die Untertitelpose für einen Frame.
     *
     * @param head    aktuelle Kopfpose
     * @param seconds Frame-Dauer in Sekunden (&gt; 0)
     * @return geglättete, waagerecht ausgerichtete Untertitelpose
     */
    public XrPose update(XrPose head, float seconds) {
        Objects.requireNonNull(head, "head");
        if (!(seconds > 0.0f) || !Float.isFinite(seconds)) {
            throw new IllegalArgumentException("Frame-Dauer muss positiv und endlich sein");
        }
        Quaternionf headRot = new Quaternionf(head.qx(), head.qy(), head.qz(), head.qw());
        Vector3f targetForward = headRot.transform(new Vector3f(0.0f, 0.0f, -1.0f)).normalize();

        if (currentForward == null) {
            currentForward = new Vector3f(targetForward);
            catchingUp = false;
        } else {
            float angle = currentForward.angle(targetForward);
            if (angle > deadzoneRadians) {
                catchingUp = true;
            }
            if (catchingUp) {
                if (angle < 1e-4f) {
                    currentForward.set(targetForward);
                    catchingUp = false;
                } else {
                    float smoothStep = angle * (float) (1.0 - Math.exp(-seconds / smoothingSeconds));
                    float maxStep = (float) Math.toRadians(maxDegreesPerSecond) * seconds;
                    float step = Math.min(angle, Math.min(smoothStep, maxStep));
                    Vector3f axis = currentForward.cross(targetForward, new Vector3f());
                    if (axis.lengthSquared() < 1e-10f) {
                        axis.set(Math.abs(currentForward.y) > 0.9f ? 1.0f : 0.0f,
                                Math.abs(currentForward.y) > 0.9f ? 0.0f : 1.0f, 0.0f);
                    }
                    axis.normalize();
                    new Quaternionf().rotationAxis(step, axis).transform(currentForward).normalize();
                    if (currentForward.angle(targetForward) < 0.002f) {
                        catchingUp = false;
                    }
                }
            }
        }

        lastErrorDegrees = (float) Math.toDegrees(currentForward.angle(targetForward));
        Vector3f pos = new Vector3f(head.px(), head.py(), head.pz())
                .fma(distanceMeters, currentForward)
                .add(0.0f, verticalOffsetMeters, 0.0f);
        Quaternionf panelRot = uprightFacingBack(currentForward);
        currentPose = new XrPose(pos.x, pos.y, pos.z, panelRot.x, panelRot.y, panelRot.z, panelRot.w);
        return currentPose;
    }

    /**
     * Setzt die Nachführung zurück, sodass das nächste {@link #update(XrPose, float)} direkt einrastet.
     */
    public void reset() {
        currentForward = null;
        currentPose = null;
        catchingUp = false;
        lastErrorDegrees = 0.0f;
    }

    /**
     * Liefert die zuletzt berechnete Untertitelpose oder {@code null} vor dem ersten Update.
     *
     * @return Untertitelpose oder {@code null}
     */
    public XrPose currentPose() {
        return currentPose;
    }

    /**
     * Liefert die aktuelle Winkelabweichung zur Ziel-Blickrichtung in Grad.
     *
     * @return Abweichung in Grad
     */
    public float lastErrorDegrees() {
        return lastErrorDegrees;
    }

    /**
     * Liefert den konfigurierten Abstand in Metern.
     *
     * @return Abstand in Metern
     */
    public float distanceMeters() {
        return distanceMeters;
    }

    private static Quaternionf uprightFacingBack(Vector3f forward) {
        Vector3f normal = forward.negate(new Vector3f()).normalize();
        Vector3f worldUp = Math.abs(normal.y) > 0.99f
                ? new Vector3f(0.0f, 0.0f, -1.0f)
                : new Vector3f(0.0f, 1.0f, 0.0f);
        Vector3f right = worldUp.cross(normal, new Vector3f()).normalize();
        Vector3f up = normal.cross(right, new Vector3f()).normalize();
        return new Matrix3f(right, up, normal).getNormalizedRotation(new Quaternionf());
    }
}
