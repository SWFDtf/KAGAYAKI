package de.swfdtf.audio;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Lineare dB-Überblendung zwischen den Bus-Pegeln zweier {@code audio_snapshot} ({@code #2105}). */
final class SnapshotFade {

    private Map<String, Double> start = Map.of();
    private Map<String, Double> target = Map.of();
    private double duration;
    private double elapsed;

    void fadeTo(Map<String, Double> gainsDb, double seconds) {
        Set<String> buses = new HashSet<>(target.keySet());
        buses.addAll(start.keySet());
        Map<String, Double> current = new HashMap<>();
        for (String bus : buses) {
            current.put(bus, db(bus));
        }
        start = current;
        target = Map.copyOf(gainsDb);
        duration = Math.max(0.0, seconds);
        elapsed = 0.0;
    }

    void update(double dt) {
        elapsed = Math.min(duration, elapsed + Math.max(0.0, dt));
    }

    /** Linearer Faktor für einen Kanal, inklusive {@code master}. */
    float gain(String channel) {
        double db = db(channel) + ("master".equals(channel) ? 0.0 : db("master"));
        return (float) Math.pow(10.0, db / 20.0);
    }

    Map<String, Double> target() {
        return target;
    }

    private double db(String bus) {
        double from = start.getOrDefault(bus, 0.0);
        double to = target.getOrDefault(bus, 0.0);
        return duration <= 0.0 ? to : from + (to - from) * (elapsed / duration);
    }
}
