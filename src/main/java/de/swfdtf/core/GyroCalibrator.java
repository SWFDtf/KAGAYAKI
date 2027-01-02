package de.swfdtf.core;

import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Misst in Ruhephasen den Nullpunktfehler des Gyroskops und speichert ihn je Controller ({@code #2457}).
 * Nicht thread-sicher.
 */
public final class GyroCalibrator {

    private static final double WINDOW_SECONDS = 1.5;
    private static final double MAX_VARIANCE = 0.002;

    private record Sample(float x, float y, float z, double seconds) {
    }

    private final Deque<Sample> window = new ArrayDeque<>();
    private final Map<String, Vector3f> biases = new HashMap<>();
    private String controller;
    private double duration;

    /** Erstellt den Kalibrator ohne gespeicherte Werte. */
    public GyroCalibrator() {
    }

    /**
     * Verarbeitet eine Messung und liefert die bereinigte Drehrate.
     *
     * @param controllerId UUID des Controllers
     * @param rate         Rohwerte in rad/s
     * @param dtSeconds    Abstand zur vorigen Messung
     * @return Rohwerte abzüglich des bekannten Nullpunktfehlers
     */
    public Vector3f process(String controllerId, Vector3f rate, double dtSeconds) {
        if (!controllerId.equals(controller)) {
            controller = controllerId;
            window.clear();
            duration = 0.0;
        }
        window.add(new Sample(rate.x, rate.y, rate.z, dtSeconds));
        duration += dtSeconds;
        while (duration - window.getFirst().seconds() >= WINDOW_SECONDS) {
            duration -= window.removeFirst().seconds();
        }
        if (duration >= WINDOW_SECONDS - 1e-9) {
            measure();
        }
        return new Vector3f(rate).sub(biases.getOrDefault(controllerId, new Vector3f()));
    }

    /**
     * Liefert den gespeicherten Fehler.
     *
     * @param controllerId UUID
     * @return Nullpunktfehler, null ohne Messung
     */
    public Vector3f bias(String controllerId) {
        return new Vector3f(biases.getOrDefault(controllerId, new Vector3f()));
    }

    private void measure() {
        Vector3f mean = new Vector3f();
        window.forEach(s -> mean.add(s.x(), s.y(), s.z()));
        mean.div(window.size());
        double variance = 0.0;
        for (Sample s : window) {
            variance += mean.distanceSquared(s.x(), s.y(), s.z());
        }
        if (variance / window.size() < MAX_VARIANCE * MAX_VARIANCE) {
            biases.put(controller, mean);
        }
    }
}
