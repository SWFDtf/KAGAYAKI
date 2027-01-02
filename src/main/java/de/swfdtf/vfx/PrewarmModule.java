package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Vorsimulation (Warm-Up) für Partikel-Effekte, damit Rauch und Feuer beim Start sofort vollständig erscheinen
 * ({@code #4900}).
 *
 * <p>Simuliert eine {@link VfxWorld} beim Start deterministisch in festen Zeitschritten um die konfigurierte
 * Vorwärmzeit vor, sodass die Partikelzahl und Altersverteilung exakt einem entsprechend lange gelaufenen Effekt
 * entsprechen.</p>
 */
public final class PrewarmModule {

    private final float prewarmSeconds;
    private final float stepDt;

    /**
     * Erzeugt ein Warm-Up-Modul mit fester Schrittweite {@code 1/60 s}.
     *
     * @param prewarmSeconds Vorwärmdauer in Sekunden (&ge; 0)
     */
    public PrewarmModule(float prewarmSeconds) {
        this(prewarmSeconds, 1f / 60f);
    }

    /**
     * Erzeugt ein Warm-Up-Modul mit wählbarer Simulationsschrittweite.
     *
     * @param prewarmSeconds Vorwärmdauer in Sekunden (&ge; 0)
     * @param stepDt feste Schrittweite in Sekunden (&gt; 0)
     * @throws IllegalArgumentException bei ungültigen Zeitwerten
     */
    public PrewarmModule(float prewarmSeconds, float stepDt) {
        if (!(prewarmSeconds >= 0f) || !(stepDt > 0f)) {
            throw new IllegalArgumentException("prewarmSeconds >= 0 und stepDt > 0 erforderlich");
        }
        this.prewarmSeconds = prewarmSeconds;
        this.stepDt = stepDt;
    }

    /**
     * Simuliert alle aktiven Effekte der übergebenen {@link VfxWorld} um die Vorwärmdauer vor.
     *
     * @param world VFX-Welt
     * @return Anzahl der ausgeführten Simulationsschritte
     */
    public int prewarm(VfxWorld world) {
        Objects.requireNonNull(world, "world");
        if (prewarmSeconds <= 0f) {
            return 0;
        }
        // Volle Schritte zählen statt Reste abzuziehen: sonst ist der letzte Schritt um Rundungsfehler kürzer.
        int steps = (int) Math.floor(prewarmSeconds / (double) stepDt + 1e-4);
        for (int i = 0; i < steps; i++) {
            world.update(stepDt);
        }
        double rest = prewarmSeconds - steps * (double) stepDt;
        if (rest > 1e-4 * stepDt) {
            world.update((float) rest);
            steps++;
        }
        return steps;
    }

    /**
     * Liefert die konfigurierte Vorwärmzeit in Sekunden.
     *
     * @return Sekunden
     */
    public float prewarmSeconds() {
        return prewarmSeconds;
    }

    /**
     * Liefert die feste Simulationsschrittweite in Sekunden.
     *
     * @return Sekunden
     */
    public float stepDt() {
        return stepDt;
    }
}
