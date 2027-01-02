package de.swfdtf.assets;

import de.swfdtf.audio.LoudnessMeter;
import de.swfdtf.audio.TruePeakDetector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Erstellt einen Lautheitsbericht über mehrere Audio-Assets ({@code #5669}): misst pro Track integrierte
 * Lautheit (LUFS, ITU-R BS.1770-4), Lautheitsbereich (LRA in LU nach EBU Tech 3342) und True Peak (dBTP) und
 * markiert Ausreißer (insbesondere True Peak über {@value #DEFAULT_MAX_TRUE_PEAK_DBTP} dBTP) als Warnung.
 */
public final class AudioLoudnessReport {

    /** Standard-Warnschwelle für True Peak in dBTP. */
    public static final double DEFAULT_MAX_TRUE_PEAK_DBTP = -1.0;

    private static final double ABSOLUTE_GATE_LUFS = -70.0;
    private static final double LRA_RELATIVE_GATE_LU = -20.0;

    /**
     * Eingangsdaten eines einzelnen Audio-Tracks.
     *
     * @param path relativer Asset-Pfad
     * @param interleaved interleavte Samples in {@code [-1, 1]}
     * @param channels Kanalzahl (&ge; 1)
     * @param sampleRate Abtastrate in Hz (&ge; 8000)
     */
    public record TrackInput(String path, float[] interleaved, int channels, int sampleRate) {

        /**
         * Prüft Pflichtangaben und kopiert die Samples.
         *
         * @param path Pfad
         * @param interleaved Samples
         * @param channels Kanalzahl
         * @param sampleRate Abtastrate
         */
        public TrackInput {
            Objects.requireNonNull(path, "path");
            Objects.requireNonNull(interleaved, "interleaved");
            if (channels < 1 || sampleRate < 8000) {
                throw new IllegalArgumentException("Ungültiges Audioformat für " + path);
            }
            if (interleaved.length % channels != 0) {
                throw new IllegalArgumentException("Sampleanzahl nicht durch Kanalzahl teilbar: " + path);
            }
            interleaved = interleaved.clone();
        }

        /**
         * Liefert eine Kopie der interleavten Samples.
         *
         * @return Samples
         */
        @Override
        public float[] interleaved() {
            return interleaved.clone();
        }
    }

    /**
     * Messergebnis für einen einzelnen Track.
     *
     * @param path relativer Asset-Pfad
     * @param integratedLufs gegatete integrierte Lautheit in LUFS
     * @param loudnessRangeLu Lautheitsbereich in LU (0.0 bei Tracks kürzer als 3 s)
     * @param truePeakDbtp maximaler True Peak in dBTP
     * @param truePeakWarning {@code true}, wenn {@code truePeakDbtp} über dem Schwellenwert liegt
     * @param warnings lesbare Warnmeldungen für diesen Track
     */
    public record TrackReport(
            String path,
            double integratedLufs,
            double loudnessRangeLu,
            double truePeakDbtp,
            boolean truePeakWarning,
            List<String> warnings
    ) {

        /**
         * Kopiert die Warnliste unveränderlich.
         *
         * @param path Pfad
         * @param integratedLufs integrierte Lautheit
         * @param loudnessRangeLu Lautheitsbereich
         * @param truePeakDbtp True Peak
         * @param truePeakWarning True-Peak-Warnung aktiv
         * @param warnings Warnungen
         */
        public TrackReport {
            Objects.requireNonNull(path, "path");
            warnings = List.copyOf(Objects.requireNonNull(warnings, "warnings"));
        }
    }

    /**
     * Gesamtbericht über alle geprüften Audio-Assets.
     *
     * @param maxTruePeakDbtp verwendete True-Peak-Warnschwelle in dBTP
     * @param tracks Einzelergebnisse in Eingabereihenfolge
     */
    public record Report(double maxTruePeakDbtp, List<TrackReport> tracks) {

        /**
         * Kopiert die Trackliste unveränderlich.
         *
         * @param maxTruePeakDbtp Schwellenwert
         * @param tracks Einzelergebnisse
         */
        public Report {
            tracks = List.copyOf(Objects.requireNonNull(tracks, "tracks"));
        }

        /**
         * Liefert alle Tracks mit mindestens einer Warnung.
         *
         * @return Warnungs-Tracks
         */
        public List<TrackReport> warningTracks() {
            return tracks.stream().filter(t -> !t.warnings().isEmpty()).toList();
        }

        /**
         * Prüft, ob mindestens eine Warnung aufgetreten ist.
         *
         * @return {@code true} bei mindestens einer Warnung
         */
        public boolean hasWarnings() {
            return tracks.stream().anyMatch(t -> !t.warnings().isEmpty());
        }

        /**
         * Formatiert den Bericht als lesbaren Text.
         *
         * @return mehrzeiliger Textbericht
         */
        public String toText() {
            StringBuilder sb = new StringBuilder();
            sb.append(String.format(Locale.ROOT, "Loudness Report (max True Peak: %.1f dBTP)%n", maxTruePeakDbtp));
            for (TrackReport track : tracks) {
                String status = track.warnings().isEmpty() ? "OK" : "WARN";
                sb.append(String.format(Locale.ROOT,
                        "[%s] %s | I=%s LUFS | LRA=%.1f LU | TP=%s dBTP%n",
                        status, track.path(), fmt(track.integratedLufs()),
                        track.loudnessRangeLu(), fmt(track.truePeakDbtp())));
                for (String warning : track.warnings()) {
                    sb.append("  - ").append(warning).append('\n');
                }
            }
            return sb.toString();
        }

        private static String fmt(double value) {
            return Double.isFinite(value) ? String.format(Locale.ROOT, "%.2f", value) : "-inf";
        }
    }

    private AudioLoudnessReport() {
    }

    /**
     * Erzeugt einen Bericht mit der Standard-True-Peak-Schwelle von {@value #DEFAULT_MAX_TRUE_PEAK_DBTP} dBTP.
     *
     * @param tracks zu prüfende Tracks
     * @return Bericht
     */
    public static Report analyze(List<TrackInput> tracks) {
        return analyze(tracks, DEFAULT_MAX_TRUE_PEAK_DBTP);
    }

    /**
     * Erzeugt einen Bericht mit expliziter True-Peak-Schwelle.
     *
     * @param tracks zu prüfende Tracks
     * @param maxTruePeakDbtp maximale zulässige True-Peak-Grenze in dBTP
     * @return Bericht
     */
    public static Report analyze(List<TrackInput> tracks, double maxTruePeakDbtp) {
        Objects.requireNonNull(tracks, "tracks");
        List<TrackReport> results = new ArrayList<>(tracks.size());
        for (TrackInput track : tracks) {
            results.add(analyzeTrack(track, maxTruePeakDbtp));
        }
        return new Report(maxTruePeakDbtp, results);
    }

    /**
     * Misst einen einzelnen Track.
     *
     * @param track Eingangsdaten
     * @param maxTruePeakDbtp maximale zulässige True-Peak-Grenze in dBTP
     * @return Einzelergebnis
     */
    public static TrackReport analyzeTrack(TrackInput track, double maxTruePeakDbtp) {
        Objects.requireNonNull(track, "track");
        int channels = track.channels();
        int sampleRate = track.sampleRate();
        int totalFrames = track.interleaved.length / channels;
        float[][] planar = deinterleave(track.interleaved, channels, totalFrames);

        LoudnessMeter meter = new LoudnessMeter(sampleRate, channels);
        int stepFrames = sampleRate / 10;
        List<Double> shortTermValues = new ArrayList<>();
        int offset = 0;
        while (offset < totalFrames) {
            int chunk = Math.min(stepFrames, totalFrames - offset);
            meter.processPlanar(planar, offset, chunk);
            offset += chunk;
            double st = meter.shortTermLufs();
            if (Double.isFinite(st)) {
                shortTermValues.add(st);
            }
        }
        double integrated = meter.integratedLufs();
        double lra = computeLoudnessRange(shortTermValues);
        double truePeak = TruePeakDetector.measureDbtp(planar);

        List<String> warnings = new ArrayList<>();
        boolean tpWarning = Double.isFinite(truePeak) && truePeak > maxTruePeakDbtp;
        if (tpWarning) {
            warnings.add(String.format(Locale.ROOT,
                    "TRUE_PEAK_EXCEEDED: %.2f dBTP > %.1f dBTP", truePeak, maxTruePeakDbtp));
        }
        return new TrackReport(track.path(), integrated, lra, truePeak, tpWarning, warnings);
    }

    private static double computeLoudnessRange(List<Double> shortTermLufs) {
        double powerSum = 0.0;
        int absCount = 0;
        for (double value : shortTermLufs) {
            if (value > ABSOLUTE_GATE_LUFS) {
                powerSum += Math.pow(10.0, value / 10.0);
                absCount++;
            }
        }
        if (absCount < 2) {
            return 0.0;
        }
        double relativeGate = 10.0 * Math.log10(powerSum / absCount) + LRA_RELATIVE_GATE_LU;
        double[] filtered = new double[absCount];
        int n = 0;
        for (double value : shortTermLufs) {
            if (value > ABSOLUTE_GATE_LUFS && value > relativeGate) {
                filtered[n++] = value;
            }
        }
        if (n < 2) {
            return 0.0;
        }
        Arrays.sort(filtered, 0, n);
        double p10 = percentile(filtered, n, 0.10);
        double p95 = percentile(filtered, n, 0.95);
        return Math.max(0.0, p95 - p10);
    }

    private static double percentile(double[] sorted, int length, double fraction) {
        double index = fraction * (length - 1);
        int lo = (int) Math.floor(index);
        int hi = Math.min(length - 1, lo + 1);
        double t = index - lo;
        return sorted[lo] * (1.0 - t) + sorted[hi] * t;
    }

    private static float[][] deinterleave(float[] interleaved, int channels, int frames) {
        float[][] planar = new float[channels][frames];
        for (int f = 0; f < frames; f++) {
            for (int c = 0; c < channels; c++) {
                planar[c][f] = interleaved[f * channels + c];
            }
        }
        return planar;
    }
}
