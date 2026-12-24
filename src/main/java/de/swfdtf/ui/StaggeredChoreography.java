package de.swfdtf.ui;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Gestaffelte Ein- und Ausblendung der Kinder eines Containers ({@code #1867}). Die Verzögerung je Kind ist
 * höchstens {@code stagger}; reicht der Gesamtdeckel nicht, wird sie gestaucht, sodass die letzte Verzögerung plus
 * Dauer nie über {@code cap} liegt. Eingaben werden nie gesperrt.
 */
public final class StaggeredChoreography {

    /**
     * Zeitwerte in Millisekunden.
     *
     * @param staggerMillis  Wunschversatz je Kind
     * @param durationMillis Blenddauer je Kind
     * @param capMillis      Gesamtdeckel
     */
    public record Timing(double staggerMillis, double durationMillis, double capMillis) {
        /** Standard: {@code stagger 35ms}, Dauer 150 ms, Deckel 280 ms. */
        public static final Timing DEFAULT = new Timing(35.0, 150.0, 280.0);

        /** Prüft die Werte. */
        public Timing {
            if (!(staggerMillis >= 0.0) || !(durationMillis >= 0.0) || !(capMillis >= durationMillis)) {
                throw new IllegalArgumentException("Ungültige Staffelung: " + staggerMillis + "/"
                        + durationMillis + "/" + capMillis);
            }
        }

        /**
         * Liest deklarative Eigenschaften {@code stagger}, {@code duration}, {@code cap} (z. B. {@code 35ms}).
         *
         * @param props Eigenschaften
         * @return Zeitwerte
         */
        public static Timing parse(Map<String, String> props) {
            return new Timing(millis(props.get("stagger"), DEFAULT.staggerMillis),
                    millis(props.get("duration"), DEFAULT.durationMillis),
                    millis(props.get("cap"), DEFAULT.capMillis));
        }

        private static double millis(String value, double fallback) {
            if (value == null || value.isBlank()) {
                return fallback;
            }
            String v = value.trim();
            if (v.endsWith("ms")) {
                return Double.parseDouble(v.substring(0, v.length() - 2).trim());
            }
            if (v.endsWith("s")) {
                return Double.parseDouble(v.substring(0, v.length() - 1).trim()) * 1000.0;
            }
            return Double.parseDouble(v);
        }
    }

    private final UiNode container;
    private final Timing timing;
    private boolean exiting;
    private boolean reduceMotion;
    private double elapsedMillis;
    private List<UiNode> items;
    private float[] startAlpha;

    /**
     * Bindet die Choreografie an einen Container; sie startet beim ersten {@link #update(double)} mit dem
     * Einblenden.
     *
     * @param container Container
     * @param timing    Zeitwerte
     */
    public StaggeredChoreography(UiNode container, Timing timing) {
        this.container = Objects.requireNonNull(container, "container");
        this.timing = Objects.requireNonNull(timing, "timing");
    }

    /**
     * Bei reduzierter Bewegung blenden alle Kinder gleichzeitig (ohne Versatz).
     *
     * @param reduce {@code true} ohne Versatz
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
    }

    /** Startet das Einblenden vom angezeigten Wert aus. */
    public void enter() {
        start(false);
    }

    /** Startet das Ausblenden vom angezeigten Wert aus. */
    public void exit() {
        start(true);
    }

    private void start(boolean out) {
        boolean first = items == null;
        exiting = out;
        elapsedMillis = 0.0;
        items = List.copyOf(container.getChildren());
        startAlpha = new float[items.size()];
        for (int i = 0; i < items.size(); i++) {
            startAlpha[i] = first && !out ? 0.0f : items.get(i).getAlpha();
            items.get(i).setAlpha(startAlpha[i]);
        }
    }

    /**
     * Startverzögerung eines Kindes.
     *
     * @param index Position
     * @param count Anzahl der Kinder
     * @return Verzögerung in Millisekunden
     */
    public double delayMillis(int index, int count) {
        if (count <= 1 || reduceMotion) {
            return 0.0;
        }
        return index * Math.min(timing.staggerMillis(), (timing.capMillis() - timing.durationMillis()) / (count - 1));
    }

    /**
     * Zeit, bis die letzte Animation fertig ist; nie größer als der Deckel.
     *
     * @param count Anzahl der Kinder
     * @return Millisekunden
     */
    public double totalMillis(int count) {
        return count == 0 ? 0.0 : Math.min(timing.capMillis(), delayMillis(count - 1, count) + timing.durationMillis());
    }

    /**
     * Ist die laufende Choreografie abgeschlossen?
     *
     * @return {@code true} nach der Gesamtzeit
     */
    public boolean isFinished() {
        return items != null && elapsedMillis >= totalMillis(items.size());
    }

    /**
     * Schreibt die Deckkraft fort.
     *
     * @param dt Sekunden
     */
    public void update(double dt) {
        if (items == null) {
            enter();
        }
        if (elapsedMillis > timing.capMillis()) {
            return;
        }
        elapsedMillis += Math.max(0.0, dt) * 1000.0;
        float goal = exiting ? 0.0f : 1.0f;
        for (int i = 0; i < items.size(); i++) {
            double local = elapsedMillis - delayMillis(i, items.size());
            double t = timing.durationMillis() <= 0.0 ? (local >= 0.0 ? 1.0 : 0.0)
                    : Math.clamp(local / timing.durationMillis(), 0.0, 1.0);
            // Rundung der Frame-Summe darf das letzte Kind nicht knapp unter dem Ziel lassen.
            if (elapsedMillis >= totalMillis(items.size()) - 1.0e-6) {
                t = 1.0;
            }
            float eased = (float) (1.0 - (1.0 - t) * (1.0 - t));
            items.get(i).setAlpha(startAlpha[i] + (goal - startAlpha[i]) * eased);
        }
    }
}
