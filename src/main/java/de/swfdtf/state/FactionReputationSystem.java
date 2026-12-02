package de.swfdtf.state;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Fraktionsruf- und Gesinnungs-System ({@code #4048}): Ruf je Fraktion im Bereich {@value #MIN}..{@value #MAX},
 * diskrete {@link Tier}s, frei setzbare Schwellenwerte und eine Interferenz-Matrix. Eine Rufänderung bei Fraktion
 * {@code A} wirkt mit dem Faktor {@code matrix[A][B]} (gerundet) direkt — nicht kaskadierend — auf jede Fraktion
 * {@code B}; ein negativer Faktor modelliert Erzrivalen. Jeder Stufenwechsel meldet {@link ReputationTierChanged},
 * jedes Überschreiten eines Schwellenwerts {@link ReputationThresholdCrossed}.
 */
public final class FactionReputationSystem {

    /** Untergrenze des Rufs. */
    public static final int MIN = -1000;
    /** Obergrenze des Rufs. */
    public static final int MAX = 1000;

    /** Rufstufe mit inklusiver Untergrenze. */
    public enum Tier {
        /** Feindselig: {@code -1000..-301}. */
        HOSTILE(MIN),
        /** Neutral: {@code -300..299}. */
        NEUTRAL(-300),
        /** Freundlich: {@code 300..799}. */
        FRIENDLY(300),
        /** Ehrfürchtig: {@code 800..1000}. */
        EXALTED(800);

        private final int lowerBound;

        Tier(int lowerBound) {
            this.lowerBound = lowerBound;
        }

        /**
         * Liefert die inklusive Untergrenze.
         *
         * @return Untergrenze
         */
        public int lowerBound() {
            return lowerBound;
        }

        /**
         * Ordnet einen Rufwert seiner Stufe zu.
         *
         * @param value Rufwert
         * @return Stufe
         */
        public static Tier of(int value) {
            Tier[] all = values();
            for (int i = all.length - 1; i > 0; i--) {
                if (value >= all[i].lowerBound) {
                    return all[i];
                }
            }
            return HOSTILE;
        }
    }

    /** Ereignis des Rufsystems. */
    public sealed interface ReputationEvent {
    }

    /**
     * Rufwert geändert.
     *
     * @param faction Fraktion
     * @param from    alter Wert
     * @param to      neuer Wert
     * @param source  auslösende Fraktion ({@code faction} selbst oder Interferenz-Quelle)
     */
    public record ReputationChanged(String faction, int from, int to, String source) implements ReputationEvent {
    }

    /**
     * Stufenwechsel.
     *
     * @param faction Fraktion
     * @param from    alte Stufe
     * @param to      neue Stufe
     */
    public record ReputationTierChanged(String faction, Tier from, Tier to) implements ReputationEvent {
    }

    /**
     * Schwellenwert überschritten.
     *
     * @param faction   Fraktion
     * @param threshold Schwellenwert
     * @param upward    {@code true} beim Aufstieg ({@code < t} nach {@code >= t})
     */
    public record ReputationThresholdCrossed(String faction, int threshold, boolean upward)
            implements ReputationEvent {
    }

    private final Map<String, Integer> reputation = new LinkedHashMap<>();
    private final Map<String, Map<String, Double>> interference = new LinkedHashMap<>();
    private final Map<String, TreeSet<Integer>> thresholds = new LinkedHashMap<>();
    private final List<Consumer<ReputationEvent>> listeners = new CopyOnWriteArrayList<>();

    /** Erzeugt ein leeres Rufsystem ohne Fraktionen. */
    public FactionReputationSystem() {
    }

    /**
     * Registriert eine Fraktion.
     *
     * @param faction Fraktion
     * @param initial Startwert (wird auf den Bereich begrenzt)
     */
    public void registerFaction(String faction, int initial) {
        Objects.requireNonNull(faction, "faction");
        if (reputation.putIfAbsent(faction, clamp(initial)) != null) {
            throw new IllegalArgumentException("Fraktion bereits registriert: " + faction);
        }
    }

    /**
     * Setzt einen Eintrag der Interferenz-Matrix.
     *
     * @param source Fraktion, deren Ruf sich ändert
     * @param target beeinflusste Fraktion ({@code != source})
     * @param factor Faktor (z. B. {@code -0.5} für Erzrivalen)
     */
    public void setInterference(String source, String target, double factor) {
        require(source);
        require(target);
        if (source.equals(target) || !Double.isFinite(factor)) {
            throw new IllegalArgumentException("Ungültiger Matrix-Eintrag " + source + " -> " + target);
        }
        interference.computeIfAbsent(source, k -> new LinkedHashMap<>()).put(target, factor);
    }

    /**
     * Fügt einen Schwellenwert hinzu.
     *
     * @param faction   Fraktion
     * @param threshold Schwellenwert
     */
    public void addThreshold(String faction, int threshold) {
        require(faction);
        thresholds.computeIfAbsent(faction, k -> new TreeSet<>()).add(threshold);
    }

    /**
     * Registriert einen Listener.
     *
     * @param listener Listener
     */
    public void addListener(Consumer<ReputationEvent> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Liefert den Ruf.
     *
     * @param faction Fraktion
     * @return Rufwert
     */
    public int reputation(String faction) {
        return require(faction);
    }

    /**
     * Liefert die Stufe.
     *
     * @param faction Fraktion
     * @return Stufe
     */
    public Tier tier(String faction) {
        return Tier.of(require(faction));
    }

    /**
     * Ändert den Ruf einer Fraktion und wendet die Interferenz-Matrix auf alle beeinflussten Fraktionen an.
     *
     * @param faction Fraktion
     * @param delta   Änderung
     */
    public void change(String faction, int delta) {
        require(faction);
        List<Map.Entry<String, Double>> effects = new ArrayList<>(
                interference.getOrDefault(faction, Map.of()).entrySet());
        apply(faction, delta, faction);
        for (Map.Entry<String, Double> e : effects) {
            apply(e.getKey(), (int) Math.round(delta * e.getValue()), faction);
        }
    }

    private void apply(String faction, int delta, String source) {
        int from = reputation.get(faction);
        int to = clamp((long) from + delta);
        if (from == to) {
            return;
        }
        reputation.put(faction, to);
        emit(new ReputationChanged(faction, from, to, source));
        for (int t : thresholds.getOrDefault(faction, new TreeSet<>())) {
            if (from < t && to >= t) {
                emit(new ReputationThresholdCrossed(faction, t, true));
            } else if (from >= t && to < t) {
                emit(new ReputationThresholdCrossed(faction, t, false));
            }
        }
        Tier oldTier = Tier.of(from);
        Tier newTier = Tier.of(to);
        if (oldTier != newTier) {
            emit(new ReputationTierChanged(faction, oldTier, newTier));
        }
    }

    private void emit(ReputationEvent event) {
        for (Consumer<ReputationEvent> l : listeners) {
            l.accept(event);
        }
    }

    private int require(String faction) {
        Integer value = reputation.get(faction);
        if (value == null) {
            throw new IllegalArgumentException("Unbekannte Fraktion: " + faction);
        }
        return value;
    }

    private static int clamp(long value) {
        return (int) Math.max(MIN, Math.min(MAX, value));
    }
}
