package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Notify-Auswertung für überblendete Clips ({@code #4841}), ohne doppelte Auslösung.
 *
 * <p>Alle Clips laufen über eine gemeinsame, kontinuierliche Phase in Umläufen. Ein Notify gilt dabei als Kontakt an
 * seiner normierten Position im Zyklus, sodass etwa ein Fußschritt bei {@code 0.25} in Gehen und Laufen dieselbe Stelle
 * markiert. Ausgelöst wird ausschließlich vom Clip mit dem größten Gewicht; die Phase ist durchgehend monoton, daher
 * wird jeder Kontakt genau einmal passiert und feuert genau einmal, auch beim Wechsel des dominanten Clips und über
 * die Schleifengrenze.</p>
 */
public final class AnimNotifyBlender {

    /** Toleranz in Umläufen, mit der Schrittgrenzen gegen Gleitkommarundung abgegrenzt werden. */
    static final double WINDOW_EPSILON = 1e-9;

    private final Map<String, AnimNotifyTrack> clips;
    private final List<String> names;
    private double phase;

    /**
     * Ein ausgelöster Kontakt.
     *
     * @param clip  Name des dominanten Clips, der den Kontakt ausgelöst hat
     * @param id    Ereignisname
     * @param phase Position des Kontakts in Umläufen, gezählt über den gesamten Ablauf (monoton steigend)
     */
    public record Contact(String clip, String id, double phase) {
    }

    /**
     * Erzeugt den Auswerter.
     *
     * @param clips Clips mit Notify-Spuren in Prioritätsreihenfolge (bei gleichem Gewicht gewinnt der erste)
     * @throws IllegalArgumentException bei leerer Clipliste
     */
    public AnimNotifyBlender(Map<String, AnimNotifyTrack> clips) {
        Objects.requireNonNull(clips, "clips");
        if (clips.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Clip nötig");
        }
        this.clips = new LinkedHashMap<>(clips);
        this.names = List.copyOf(this.clips.keySet());
    }

    /**
     * Schaltet die Phase um {@code dtSeconds} weiter und liefert die dabei passierten Kontakte.
     *
     * <p>Ohne Gewicht über null bleibt die Phase stehen und es werden keine Kontakte geliefert.</p>
     *
     * @param dtSeconds Zeitschritt in Sekunden (endlich und nicht negativ)
     * @param weights   Gewicht je Clipname (fehlende Namen gelten als 0)
     * @return Kontakte in Zeitreihenfolge
     * @throws IllegalArgumentException bei ungültigem Zeitschritt
     */
    public List<Contact> advance(double dtSeconds, Map<String, Float> weights) {
        if (!Double.isFinite(dtSeconds) || dtSeconds < 0.0) {
            throw new IllegalArgumentException("Zeitschritt ungültig: " + dtSeconds);
        }
        String dominant = null;
        float best = 0f;
        for (String name : names) {
            float w = weights.getOrDefault(name, 0f);
            if (w > best) {
                best = w;
                dominant = name;
            }
        }
        if (dominant == null) {
            return List.of();
        }
        AnimNotifyTrack track = clips.get(dominant);
        double d = track.duration();
        double before = phase;
        phase += dtSeconds / d;
        List<Contact> out = new ArrayList<>();
        // Zyklus-Fenster (vorher, nachher] mit fester Toleranz, damit aufeinanderfolgende Schritte sich
        // exakt aneinanderreihen: ein Kontakt auf einer Grenze zählt in genau einem Schritt.
        double windowFrom = (before - WINDOW_EPSILON) * d;
        double windowTo = (phase + WINDOW_EPSILON) * d;
        for (AnimNotifyTrack.Event e : track.firedBetween(windowFrom, windowTo)) {
            double pos = e.time() / d;
            if (pos > before + WINDOW_EPSILON && pos <= phase + WINDOW_EPSILON) {
                out.add(new Contact(dominant, e.id(), pos));
            }
        }
        return out;
    }

    /**
     * Liefert die aktuelle Phase in Umläufen.
     *
     * @return Phase, monoton steigend
     */
    public double phase() {
        return phase;
    }
}
