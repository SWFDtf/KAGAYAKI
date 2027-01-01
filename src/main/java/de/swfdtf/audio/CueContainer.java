package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Wählt je Abruf eine Variante eines Klangs ({@code #2104}): gemischt ohne Wiederholung, gewichtet,
 * reihum oder nach einer Spielvariablen, mit zufälliger Tonhöhe und Lautstärke.
 */
public final class CueContainer {

    /** Auswahlverfahren. */
    public enum Mode {
        /** Jede Variante einmal, bevor sich eine wiederholt. */
        SHUFFLE_NO_REPEAT,
        /** Zufall nach Gewichten. */
        WEIGHTED_RANDOM,
        /** Der Reihe nach. */
        STEP_SEQUENCE,
        /** Die Variante, deren Schlüssel dem Wert der Variablen entspricht. */
        SWITCH_BY_VARIABLE
    }

    /**
     * Eine Variante.
     *
     * @param asset  Klangdatei
     * @param weight Gewicht für {@link Mode#WEIGHTED_RANDOM}
     * @param key    Wert für {@link Mode#SWITCH_BY_VARIABLE}, sonst {@code null}
     */
    public record Variant(String asset, double weight, String key) {
    }

    /**
     * Ergebnis eines Abrufs.
     *
     * @param asset Klangdatei
     * @param pitch Wiedergabegeschwindigkeit
     * @param gain  Lautstärke
     */
    public record Pick(String asset, float pitch, float gain) {
    }

    private final Mode mode;
    private final List<Variant> variants;
    private final Random random;
    private final List<Variant> bag = new ArrayList<>();
    private String variable;
    private float minPitch = 1f;
    private float maxPitch = 1f;
    private float minGain = 1f;
    private float maxGain = 1f;
    private int step;
    private Variant last;

    /**
     * Erzeugt den Container.
     *
     * @param mode     Verfahren
     * @param variants mindestens eine Variante
     * @param seed     Startwert
     */
    public CueContainer(Mode mode, List<Variant> variants, long seed) {
        if (variants.isEmpty()) {
            throw new IllegalArgumentException("at least one variant required");
        }
        this.mode = mode;
        this.variants = List.copyOf(variants);
        this.random = new Random(seed);
    }

    /**
     * Setzt die Streuung von Tonhöhe und Lautstärke.
     *
     * @param lowPitch  kleinste Geschwindigkeit
     * @param highPitch größte Geschwindigkeit
     * @param lowGain   kleinste Lautstärke
     * @param highGain  größte Lautstärke
     */
    public void setRanges(float lowPitch, float highPitch, float lowGain, float highGain) {
        this.minPitch = lowPitch;
        this.maxPitch = highPitch;
        this.minGain = lowGain;
        this.maxGain = highGain;
    }

    /**
     * Setzt die Variable für {@link Mode#SWITCH_BY_VARIABLE}.
     *
     * @param name Name
     */
    public void setSwitchVariable(String name) {
        this.variable = name;
    }

    /**
     * Wählt die nächste Variante.
     *
     * @param variables Spielvariablen
     * @return Auswahl; bei unbekanntem Schalterwert die erste Variante
     */
    public Pick next(Map<String, String> variables) {
        Variant v = switch (mode) {
            case SHUFFLE_NO_REPEAT -> shuffled();
            case WEIGHTED_RANDOM -> weighted();
            case STEP_SEQUENCE -> variants.get(Math.floorMod(step++, variants.size()));
            case SWITCH_BY_VARIABLE -> variants.stream()
                    .filter(c -> c.key() != null && c.key().equals(variables.get(variable)))
                    .findFirst().orElse(variants.getFirst());
        };
        last = v;
        return new Pick(v.asset(), minPitch + random.nextFloat() * (maxPitch - minPitch),
                minGain + random.nextFloat() * (maxGain - minGain));
    }

    private Variant shuffled() {
        if (bag.isEmpty()) {
            bag.addAll(variants);
            Collections.shuffle(bag, random);
            // Keine direkte Wiederholung über die Runden-Grenze hinweg.
            if (bag.size() > 1 && bag.getLast().equals(last)) {
                Collections.swap(bag, 0, bag.size() - 1);
            }
        }
        return bag.removeLast();
    }

    private Variant weighted() {
        double total = variants.stream().mapToDouble(Variant::weight).sum();
        double r = random.nextDouble() * total;
        for (Variant v : variants) {
            r -= v.weight();
            if (r < 0) {
                return v;
            }
        }
        return variants.getLast();
    }
}
