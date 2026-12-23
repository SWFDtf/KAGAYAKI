package de.swfdtf.graphics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * Composer-Aim-Controller ({@code #1658}): dreht eine Kamera per Yaw/Pitch so, dass ein Ziel an einer eingestellten
 * Bildschirmposition erscheint. Die Dämpfung ist ein kritisch gedämpfter Alpha-Beta-Filter: Sprünge werden weich
 * ausgeglichen, gleichmäßige Zielbewegung ohne bleibenden Schleppfehler verfolgt.
 */
public final class CameraAimComposer {

    private final double screenX;
    private final double screenY;
    private final double aspect;
    private final double damping;
    private boolean initialized;
    private double yaw;
    private double pitch;
    private double yawRate;
    private double pitchRate;

    /**
     * Erzeugt den Composer.
     *
     * @param screenX Soll-Position horizontal ({@code 0} links, {@code 1} rechts)
     * @param screenY Soll-Position vertikal ({@code 0} oben, {@code 1} unten)
     * @param aspect  Seitenverhältnis Breite/Höhe
     * @param damping Zeitkonstante in Sekunden ({@code 0} = starr)
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public CameraAimComposer(double screenX, double screenY, double aspect, double damping) {
        if (!(screenX > 0.0 && screenX < 1.0) || !(screenY > 0.0 && screenY < 1.0) || !(aspect > 0.0)
                || !(damping >= 0.0)) {
            throw new IllegalArgumentException("Ungültige Composer-Einstellung");
        }
        this.screenX = screenX;
        this.screenY = screenY;
        this.aspect = aspect;
        this.damping = damping;
    }

    /**
     * Übernimmt Yaw/Pitch einer Ausgangsorientierung als Startwert der Dämpfung.
     *
     * @param rotation Orientierung
     */
    public void reset(Quat rotation) {
        Vec3 forward = Objects.requireNonNull(rotation, "rotation").rotate(new Vec3(0.0, 0.0, -1.0));
        yaw = Math.atan2(-forward.x(), -forward.z());
        pitch = Math.asin(Math.max(-1.0, Math.min(1.0, forward.y())));
        yawRate = 0.0;
        pitchRate = 0.0;
        initialized = true;
    }

    /**
     * Führt die Kamera um einen Zeitschritt nach.
     *
     * @param state  Kamerazustand (Position und Sichtfeld bleiben erhalten)
     * @param target Zielpunkt in Weltkoordinaten
     * @param dt     Zeitschritt in Sekunden
     * @return Zustand mit neuer Orientierung
     */
    public VirtualCamera.State update(VirtualCamera.State state, Vec3 target, double dt) {
        if (!initialized) {
            reset(state.rotation());
        }
        Vec3 w = target.sub(state.position());
        if (w.lengthSquared() > 1e-18) {
            w = w.normalize();
            double tanY = Math.tan(Math.toRadians(state.fovDegrees()) * 0.5);
            Vec3 d = new Vec3((2.0 * screenX - 1.0) * tanY * aspect, (1.0 - 2.0 * screenY) * tanY, -1.0).normalize();
            double r = Math.hypot(d.y(), d.z());
            double wantPitch = -Math.acos(Math.max(-1.0, Math.min(1.0, w.y() / r))) - Math.atan2(d.z(), d.y());
            double vz = d.y() * Math.sin(wantPitch) + d.z() * Math.cos(wantPitch);
            double wantYaw = Math.atan2(w.x(), w.z()) - Math.atan2(d.x(), vz);
            follow(wantYaw, wantPitch, dt);
        }
        Quat rotation = Quat.fromAxisAngle(new Vec3(0.0, 1.0, 0.0), yaw)
                .mul(Quat.fromAxisAngle(new Vec3(1.0, 0.0, 0.0), pitch));
        return new VirtualCamera.State(state.position(), rotation, state.fovDegrees(), state.focusDistance(),
                state.aperture());
    }

    private void follow(double wantYaw, double wantPitch, double dt) {
        if (damping <= 0.0) {
            yaw = wantYaw;
            pitch = wantPitch;
            return;
        }
        if (dt <= 0.0) {
            return;
        }
        double r = Math.exp(-dt / damping);
        double alpha = 1.0 - r * r;
        double beta = (1.0 - r) * (1.0 - r);
        double predictedYaw = yaw + yawRate * dt;
        double predictedPitch = pitch + pitchRate * dt;
        double yawError = Math.IEEEremainder(wantYaw - predictedYaw, 2.0 * Math.PI);
        double pitchError = wantPitch - predictedPitch;
        yaw = predictedYaw + alpha * yawError;
        pitch = predictedPitch + alpha * pitchError;
        yawRate += beta / dt * yawError;
        pitchRate += beta / dt * pitchError;
    }
}
