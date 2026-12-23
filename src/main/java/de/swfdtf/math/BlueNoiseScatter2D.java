package de.swfdtf.math;

import java.util.Arrays;

/**
 * Gleichmäßiges Streuen von Instanzen (Gras, Steine, Partikel-Spawns) mit Blau-Rausch-Verteilung ({@code #1536}).
 *
 * <p>Die Punkte kommen aus dem Bridson-Verfahren von {@link PoissonDiscSampler} mit konstantem Radius. Zwei
 * erzeugte Punkte haben immer einen Abstand von mindestens {@code radius}, Klumpen entstehen nicht.</p>
 */
public final class BlueNoiseScatter2D {

    private BlueNoiseScatter2D() {
    }

    /**
     * Streut bis zu {@code maxPoints} Punkte im Rechteck {@code [0, width) × [0, height)}.
     *
     * @param width     Gebietsbreite (positiv)
     * @param height    Gebietshöhe (positiv)
     * @param radius    konstanter Mindestabstand (positiv)
     * @param seed      Seed; gleiche Eingaben liefern dieselbe Verteilung
     * @param maxPoints Obergrenze der Punktzahl
     * @return Punkte als {@code [x0, y0, x1, y1, …]}, Länge {@code 2·n} mit {@code n ≤ maxPoints}
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public static float[] scatter(float width, float height, float radius, long seed, int maxPoints) {
        float[] xy = new float[2 * Math.max(0, maxPoints)];
        int count = new PoissonDiscSampler(seed, PoissonDiscSampler.DEFAULT_CANDIDATES)
                .sample2D(width, height, radius, radius, (x, y) -> radius, maxPoints, xy, null);
        return Arrays.copyOf(xy, 2 * count);
    }
}
