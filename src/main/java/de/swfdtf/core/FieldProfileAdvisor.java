package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Prototyp selbstoptimierender Plattformprofile ({@code #5620}): leitet aus freiwillig geteilten, anonymisierten
 * Leistungsmessungen ähnlicher Geräte ein {@link QualityPreset} für ein unbekanntes Gerät ab.
 *
 * <p>Gespeichert werden nur grob gerundete Gerätemerkmale (GPU-Familie, Speicher und Kerne als Zweierpotenz,
 * CPU-Durchsatz in Halbstufen), das Profil und die gemessene Frame-Zeit; keine Kennungen, Namen oder Zeitstempel.
 * Ohne Zustimmung wird eine Messung verworfen. Die Vorhersage je Profil ist das distanzgewichtete geometrische Mittel
 * der nächsten Nachbarn. Ein Versand oder Empfang über das Netz ist nicht Teil des Prototyps.</p>
 */
public final class FieldProfileAdvisor {

    /** Anteil des Frame-Budgets, den die Vorhersage höchstens belegen darf. */
    public static final double HEADROOM = 0.7;

    private static final int NEIGHBOURS = 3;

    private final List<Sample> samples = new ArrayList<>();

    /** Erzeugt einen Berater ohne Messdaten. */
    public FieldProfileAdvisor() {
    }

    /**
     * Anonymisierte Gerätemerkmale.
     *
     * @param gpuFamily   grobe GPU-Familie
     * @param memoryLog2  Speicher in GiB als gerundeter Zweierlogarithmus
     * @param coresLog2   Kernzahl als gerundeter Zweierlogarithmus
     * @param cpuScoreBin CPU-Durchsatz als Zweierlogarithmus in Halbstufen
     */
    public record Features(String gpuFamily, int memoryLog2, int coresLog2, double cpuScoreBin) {

        /**
         * Anonymisiert die Merkmale eines Geräts.
         *
         * @param profile  gemessene Merkmale
         * @param cpuScore Ergebnis von {@link DeviceTierClassifier#cpuBenchmark()}
         * @return vergröberte Merkmale
         */
        public static Features of(DeviceTierClassifier.Profile profile, double cpuScore) {
            double gib = Math.max(1.0, profile.physicalMemory() / (double) (1L << 30));
            return new Features(family(profile.gpuRenderer()), (int) Math.round(log2(gib)),
                    (int) Math.round(log2(Math.max(1, profile.cpuCores()))),
                    Math.round(log2(Math.max(1.0, cpuScore)) * 2.0) / 2.0);
        }

        private static String family(String renderer) {
            String name = renderer.toLowerCase(Locale.ROOT);
            for (String known : List.of("apple", "nvidia", "geforce", "radeon", "intel", "mali", "adreno")) {
                if (name.contains(known)) {
                    return "geforce".equals(known) ? "nvidia" : known;
                }
            }
            return "other";
        }
    }

    /**
     * Eine Feldmessung.
     *
     * @param features        anonymisierte Gerätemerkmale
     * @param preset          verwendetes Qualitätsprofil
     * @param p95FrameMillis  95. Perzentil der Frame-Zeit
     */
    public record Sample(Features features, QualityPreset preset, double p95FrameMillis) {

        /**
         * Prüft die Messung.
         *
         * @throws IllegalArgumentException bei nicht positiver oder nicht endlicher Frame-Zeit
         */
        public Sample {
            if (!(p95FrameMillis > 0.0 && Double.isFinite(p95FrameMillis))) {
                throw new IllegalArgumentException("Frame-Zeit ungültig: " + p95FrameMillis);
            }
        }
    }

    /**
     * Vorschlag für ein Gerät.
     *
     * @param preset                 vorgeschlagenes Profil
     * @param predictedFrameMillis   vorhergesagte Frame-Zeit
     * @param meetsTargetPrediction  {@code true}, wenn die Vorhersage das Ziel mit Reserve einhält
     */
    public record Suggestion(QualityPreset preset, double predictedFrameMillis, boolean meetsTargetPrediction) {
    }

    /**
     * Nimmt eine Messung auf, sofern der Nutzer zugestimmt hat.
     *
     * @param sample  Messung
     * @param consent Zustimmung zum Teilen
     * @return {@code true}, wenn die Messung gespeichert wurde
     */
    public boolean submit(Sample sample, boolean consent) {
        if (consent) {
            samples.add(sample);
        }
        return consent;
    }

    /**
     * Liefert die Anzahl gespeicherter Messungen.
     *
     * @return Anzahl
     */
    public int sampleCount() {
        return samples.size();
    }

    /**
     * Schlägt das erste (hochwertigste) Profil vor, dessen Vorhersage die Zielbildrate mit Reserve erreicht.
     *
     * @param device     Merkmale des unbekannten Geräts
     * @param targetFps  Zielbildrate, größer 0
     * @param candidates Profile, absteigend nach Qualität
     * @return Vorschlag; ohne passendes Profil das mit der kleinsten Vorhersage; leer ohne Messdaten
     * @throws IllegalArgumentException bei nicht positiver Zielbildrate
     */
    public Optional<Suggestion> suggest(Features device, double targetFps, List<QualityPreset> candidates) {
        if (!(targetFps > 0.0)) {
            throw new IllegalArgumentException("Zielbildrate muss positiv sein: " + targetFps);
        }
        double limit = 1000.0 / targetFps * HEADROOM;
        Suggestion fallback = null;
        for (QualityPreset candidate : candidates) {
            Optional<Double> predicted = predict(device, candidate);
            if (predicted.isEmpty()) {
                continue;
            }
            double millis = predicted.get();
            if (millis <= limit) {
                return Optional.of(new Suggestion(candidate, millis, true));
            }
            if (fallback == null || millis < fallback.predictedFrameMillis()) {
                fallback = new Suggestion(candidate, millis, false);
            }
        }
        return Optional.ofNullable(fallback);
    }

    private Optional<Double> predict(Features device, QualityPreset preset) {
        List<Sample> nearest = samples.stream()
                .filter(sample -> sample.preset().equals(preset))
                .sorted(Comparator.comparingDouble(sample -> distance(device, sample.features())))
                .limit(NEIGHBOURS)
                .toList();
        if (nearest.isEmpty()) {
            return Optional.empty();
        }
        double weighted = 0.0;
        double weights = 0.0;
        for (Sample sample : nearest) {
            double weight = 1.0 / (0.25 + distance(device, sample.features()));
            weighted += weight * Math.log(sample.p95FrameMillis());
            weights += weight;
        }
        return Optional.of(Math.exp(weighted / weights));
    }

    private static double distance(Features a, Features b) {
        double family = a.gpuFamily().equals(b.gpuFamily()) ? 0.0 : 3.0;
        return family + Math.abs(a.memoryLog2() - b.memoryLog2()) * 0.5
                + Math.abs(a.coresLog2() - b.coresLog2()) * 0.5
                + Math.abs(a.cpuScoreBin() - b.cpuScoreBin());
    }

    private static double log2(double value) {
        return Math.log(value) / Math.log(2.0);
    }
}
