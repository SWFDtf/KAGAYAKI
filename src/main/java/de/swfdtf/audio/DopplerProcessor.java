package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Doppler-Tonhöhenfaktor aus den Bewegungen von Quelle und Hörer ({@code #2054}). Geschwindigkeiten
 * werden tiefpassgeglättet und unter Schallgeschwindigkeit begrenzt; unmögliche Sprünge (Teleport,
 * Spawn) zählen nicht als Bewegung.
 */
public final class DopplerProcessor {

    /** Erzeugt eine neue Instanz. */
    public DopplerProcessor() {
        // Nichts zu initialisieren.
    }

    /** Schallgeschwindigkeit in Luft in m/s. */
    public static final double SPEED_OF_SOUND = 343.0;

    private static final double MAX_SPEED = 500.0;
    private static final double MACH_CLAMP = 0.9;
    private static final double SMOOTHING_SECONDS = 0.05;

    private final Vector3f lastSource = new Vector3f();
    private final Vector3f lastListener = new Vector3f();
    private final Vector3f sourceVelocity = new Vector3f();
    private final Vector3f listenerVelocity = new Vector3f();
    private boolean primed;

    /**
     * Übernimmt neue Positionen.
     *
     * @param source   Quellposition in m
     * @param listener Hörerposition in m
     * @param dt       vergangene Zeit in s
     * @return Wiedergabegeschwindigkeit (1 = unverändert)
     */
    public float update(Vector3fc source, Vector3fc listener, double dt) {
        if (primed && dt > 0) {
            float blend = (float) (1 - Math.exp(-dt / SMOOTHING_SECONDS));
            smooth(sourceVelocity, lastSource, source, dt, blend);
            smooth(listenerVelocity, lastListener, listener, dt, blend);
        }
        primed = true;
        lastSource.set(source);
        lastListener.set(listener);
        Vector3f toListener = new Vector3f(listener).sub(source);
        if (toListener.lengthSquared() < 1e-8f) {
            return 1f;
        }
        toListener.normalize();
        double limit = SPEED_OF_SOUND * MACH_CLAMP;
        double vs = Math.clamp(sourceVelocity.dot(toListener), -limit, limit);
        double vl = Math.clamp(listenerVelocity.dot(toListener), -limit, limit);
        return (float) ((SPEED_OF_SOUND - vl) / (SPEED_OF_SOUND - vs));
    }

    private static void smooth(Vector3f velocity, Vector3f last, Vector3fc now, double dt, float blend) {
        Vector3f raw = new Vector3f(now).sub(last).div((float) dt);
        if (raw.length() <= MAX_SPEED) {
            velocity.lerp(raw, blend);
        }
    }

    /** Vergisst den Bewegungszustand (z. B. bei Szenenwechsel). */
    public void reset() {
        primed = false;
        sourceVelocity.zero();
        listenerVelocity.zero();
    }
}
