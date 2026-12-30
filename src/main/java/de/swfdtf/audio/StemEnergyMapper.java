package de.swfdtf.audio;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bildet einen Spielwert zwischen 0 und 1 über monotone kubische Kurven auf Lautstärke und
 * Filter-Grenzfrequenz jedes Stems ab ({@code #2060}).
 */
public final class StemEnergyMapper {

    /** Erzeugt eine neue Instanz. */
    public StemEnergyMapper() {
        // Nichts zu initialisieren.
    }

    /**
     * Einstellung eines Stems.
     *
     * @param gain     lineare Lautstärke
     * @param cutoffHz Tiefpass-Grenzfrequenz
     */
    public record StemSetting(float gain, float cutoffHz) {
    }

    private record Curves(DistanceAttenuationCurve gain, DistanceAttenuationCurve cutoff) {
    }

    private final Map<String, Curves> stems = new LinkedHashMap<>();

    /**
     * Definiert die Kurven eines Stems.
     *
     * @param name      Stem
     * @param intensity streng aufsteigende Stützstellen, die erste ist 0
     * @param gains     Lautstärke je Stützstelle
     * @param cutoffs   Grenzfrequenz je Stützstelle
     */
    public void define(String name, double[] intensity, double[] gains, double[] cutoffs) {
        stems.put(name, new Curves(DistanceAttenuationCurve.ofSpline(intensity, gains),
                DistanceAttenuationCurve.ofSpline(intensity, cutoffs)));
    }

    /**
     * Wertet alle Kurven aus.
     *
     * @param intensity Spielwert, wird auf 0–1 begrenzt
     * @return Einstellung je Stem in Definitionsreihenfolge
     */
    public Map<String, StemSetting> evaluate(double intensity) {
        double x = Math.clamp(intensity, 0, 1);
        Map<String, StemSetting> result = new LinkedHashMap<>();
        stems.forEach((name, c) ->
                result.put(name, new StemSetting(c.gain.gainAt(x), c.cutoff.gainAt(x))));
        return result;
    }
}
