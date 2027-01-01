package de.swfdtf.core;

import org.joml.Vector2f;

/**
 * Virtueller Trackball für Trackpads: nach dem Abheben rollt der Zeiger aus ({@code #2470}). Nicht thread-sicher.
 */
public final class TrackballEmulator {

    private static final float STOP_SPEED = 1.0f;
    private static final float HAPTIC_STEP = 60.0f;

    private final float friction;
    private final Vector2f velocity = new Vector2f();
    private boolean touching;
    private float travelled;
    private int pendingTicks;

    /**
     * Erstellt den Trackball.
     *
     * @param friction Anteil der Geschwindigkeit, der je Tick bleibt, in {@code [0, 1)}
     */
    public TrackballEmulator(float friction) {
        this.friction = Math.clamp(friction, 0.0f, 0.999f);
    }

    /**
     * Bewegung bei aufliegendem Finger, einmal je Tick.
     *
     * @param dx Weg X
     * @param dy Weg Y
     * @return Zeigerbewegung
     */
    public Vector2f drag(float dx, float dy) {
        touching = true;
        velocity.set(dx, dy);
        count(velocity.length());
        return new Vector2f(velocity);
    }

    /** Der Finger hebt ab. */
    public void lift() {
        touching = false;
    }

    /**
     * Rollt einen Tick weiter.
     *
     * @return Zeigerbewegung, null bei aufliegendem Finger oder Stillstand
     */
    public Vector2f tick() {
        if (touching) {
            return new Vector2f();
        }
        velocity.mul(friction);
        if (velocity.length() < STOP_SPEED) {
            velocity.zero();
        }
        count(velocity.length());
        return new Vector2f(velocity);
    }

    /**
     * Liefert die seit dem letzten Aufruf fälligen Haptik-Rasten.
     *
     * @return Anzahl
     */
    public int drainHapticTicks() {
        int ticks = pendingTicks;
        pendingTicks = 0;
        return ticks;
    }

    private void count(float distance) {
        travelled += distance;
        pendingTicks += (int) (travelled / HAPTIC_STEP);
        travelled %= HAPTIC_STEP;
    }
}
