package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Einrasten, proportionales Strecken und Ripple-Verschieben von Keyframes ({@code #1268}). Gesperrte Spuren bleiben
 * stets unverändert ({@code #1269}).
 */
public final class KeyframeEditing {

    private KeyframeEditing() {
    }

    /**
     * Rastet eine Zeit am nächsten Kandidaten ein.
     *
     * @param time       Sekunden
     * @param candidates Zeiten von Nachbar-Keys und Markern
     * @param tolerance  Fangbereich in Sekunden
     * @return Kandidat innerhalb des Fangbereichs, sonst {@code time}
     */
    public static double snap(double time, Collection<Double> candidates, double tolerance) {
        double best = time;
        double distance = tolerance;
        for (double c : candidates) {
            if (Math.abs(c - time) <= distance) {
                best = c;
                distance = Math.abs(c - time);
            }
        }
        return best;
    }

    /**
     * Verschiebt die Auswahl gemeinsam.
     *
     * @param timeline Zeitleiste
     * @param origins  Ausgangszeiten aller Keys
     * @param selected Auswahl
     * @param delta    Sekunden
     * @param ripple   {@code true}: alle Folge-Keys rücken nach
     */
    public static void move(SceneTimeline timeline, Map<SceneTimeline.Keyframe, Double> origins,
            Set<SceneTimeline.Keyframe> selected, double delta, boolean ripple) {
        List<Double> moving = movable(timeline, origins, selected);
        if (moving.isEmpty()) {
            return;
        }
        double min = moving.stream().mapToDouble(Double::doubleValue).min().orElseThrow();
        double max = moving.stream().mapToDouble(Double::doubleValue).max().orElseThrow();
        double safe = Math.max(delta, -min);
        apply(timeline, origins, selected, t -> t + safe, ripple ? safe : 0.0, max);
    }

    /**
     * Skaliert die Abstände der Auswahl um einen festen Drehpunkt.
     *
     * @param timeline Zeitleiste
     * @param origins  Ausgangszeiten aller Keys
     * @param selected Auswahl
     * @param pivot    ruhende Zeit
     * @param factor   Streckfaktor ({@code >= 0})
     * @param ripple   {@code true}: Folge-Keys rücken um die Längenänderung nach
     */
    public static void stretch(SceneTimeline timeline, Map<SceneTimeline.Keyframe, Double> origins,
            Set<SceneTimeline.Keyframe> selected, double pivot, double factor, boolean ripple) {
        List<Double> moving = movable(timeline, origins, selected);
        if (moving.isEmpty()) {
            return;
        }
        double max = moving.stream().mapToDouble(Double::doubleValue).max().orElseThrow();
        double f = Math.max(0.0, factor);
        apply(timeline, origins, selected, t -> Math.max(0.0, pivot + (t - pivot) * f),
                ripple ? (max - pivot) * (f - 1.0) : 0.0, max);
    }

    private interface Mapping {
        double of(double time);
    }

    private static List<Double> movable(SceneTimeline timeline, Map<SceneTimeline.Keyframe, Double> origins,
            Set<SceneTimeline.Keyframe> selected) {
        List<Double> times = new ArrayList<>();
        for (SceneTimeline.Track track : timeline.tracks()) {
            if (!track.isLocked()) {
                track.keys().stream().filter(selected::contains).forEach(k -> times.add(origins.get(k)));
            }
        }
        return times;
    }

    private static void apply(SceneTimeline timeline, Map<SceneTimeline.Keyframe, Double> origins,
            Set<SceneTimeline.Keyframe> selected, Mapping mapping, double shift, double after) {
        for (SceneTimeline.Track track : timeline.tracks()) {
            if (track.isLocked()) {
                continue;
            }
            for (SceneTimeline.Keyframe key : List.copyOf(track.keys())) {
                double origin = origins.get(key);
                if (selected.contains(key)) {
                    track.setTime(key, mapping.of(origin));
                } else {
                    track.setTime(key, origin > after ? origin + shift : origin);
                }
            }
            track.sort();
        }
    }
}
