package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Wendet die {@link XrComfortSettings} auf die künstliche Kamera an ({@code #6031}).
 *
 * <p>Die reale Kopfbewegung bleibt immer unverändert; beeinflusst wird nur das Kamera-Rig der Anwendung.</p>
 */
public final class XrComfort {

    /** Öffnungswinkel ohne Vignette (größer als jedes Augen-Sichtfeld). */
    public static final float OPEN_DEGREES = 89;

    private static final float MOVING_METERS_PER_SECOND = 0.05f;
    private static final float TURNING_RADIANS_PER_SECOND = (float) Math.toRadians(5);
    private static final float SMOOTH_TURN_DEGREES_PER_SECOND = 90;
    private static final float REOPEN_DEGREES_PER_SECOND = 120;

    private final XrComfortSettings settings;
    private Vector3f lastPosition;
    private Quaternionf lastRotation;
    private float aperture = OPEN_DEGREES;
    private float turnDegrees;
    private boolean snapArmed = true;

    /**
     * Erzeugt die Komfortsteuerung.
     *
     * @param settings Einstellungen
     */
    public XrComfort(XrComfortSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    /**
     * Verarbeitet einen Frame.
     *
     * @param rig gewünschte Kamerapose der Anwendung
     * @param shake zusätzlicher Wackel-/Wipp-Versatz (x, y, z) in Metern
     * @param turnStick Drehachse des Sticks, {@code [-1, 1]}, positiv = rechts
     * @param seconds Frame-Dauer (&gt; 0)
     * @return wirksame Kamera und Vignettenöffnung
     */
    public XrComfortFrame update(XrPose rig, Vector3f shake, float turnStick, float seconds) {
        if (!(seconds > 0)) {
            throw new IllegalArgumentException("Frame-Dauer");
        }
        Vector3f position = new Vector3f(rig.px(), rig.py(), rig.pz());
        Quaternionf rotation = new Quaternionf(rig.qx(), rig.qy(), rig.qz(), rig.qw());
        boolean moving = lastPosition != null
                && (position.distance(lastPosition) / seconds > MOVING_METERS_PER_SECOND
                || rotationBetween(lastRotation, rotation) / seconds > TURNING_RADIANS_PER_SECOND);
        lastPosition = new Vector3f(position);
        lastRotation = new Quaternionf(rotation);
        if (settings.snapTurn()) {
            if (snapArmed && Math.abs(turnStick) > 0.7f) {
                turnDegrees -= Math.signum(turnStick) * settings.snapAngleDegrees();
                snapArmed = false;
            } else if (Math.abs(turnStick) < 0.3f) {
                snapArmed = true;
            }
        } else if (Math.abs(turnStick) > 0.1f) {
            turnDegrees -= turnStick * SMOOTH_TURN_DEGREES_PER_SECOND * seconds;
            moving = true;
        }
        if (settings.vignette() && moving) {
            aperture = settings.vignetteHalfAngleDegrees();
        } else {
            aperture = Math.min(OPEN_DEGREES, aperture + REOPEN_DEGREES_PER_SECOND * seconds);
        }
        if (!settings.motionReduction()) {
            position.add(shake);
        }
        if (settings.horizonLock()) {
            Vector3f forward = rotation.transform(new Vector3f(0, 0, -1));
            rotation.rotationY((float) Math.atan2(-forward.x, -forward.z));
        }
        rotation.premul(new Quaternionf().rotationY((float) Math.toRadians(turnDegrees)));
        return new XrComfortFrame(new XrPose(position.x, position.y, position.z,
                rotation.x, rotation.y, rotation.z, rotation.w), aperture);
    }

    /**
     * Koeffizienten der Horizontlinie in Tangens-Koordinaten des Auges: {@code a·tx + b·ty + c = 0}.
     *
     * @param eye Orientierung des Auges in der Welt
     * @return {@code {a, b, c}}
     */
    public static float[] horizonLine(XrPose eye) {
        Quaternionf q = new Quaternionf(eye.qx(), eye.qy(), eye.qz(), eye.qw());
        float a = q.transform(new Vector3f(1, 0, 0)).y;
        float b = q.transform(new Vector3f(0, 1, 0)).y;
        float c = q.transform(new Vector3f(0, 0, -1)).y;
        return new float[] {a, b, c};
    }

    private static float rotationBetween(Quaternionf a, Quaternionf b) {
        float dot = Math.abs(a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w);
        return 2 * (float) Math.acos(Math.min(1, dot));
    }
}
