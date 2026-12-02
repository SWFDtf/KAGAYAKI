package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Dynamische Sidechain-Routing-Matrix zwischen Bussen ({@code #2038}). Jede Route koppelt einen RMS- oder
 * Peak-Detektor auf einem Quellbus mit einer Gain-Reduction im Zielbus: entweder als Breitband-Kompressor oder
 * als dynamisches EQ-Band (nur der Frequenzbereich {@code eqLowHz … eqHighHz} wird abgesenkt). Ratio, Attack und
 * Release gelten für die Gain-Reduction in dB. Die Matrix wirkt als Vorstufe auf die Bus-Eingangspuffer vor
 * {@link AudioBusMatrix#process}; Routen werden in Einfügereihenfolge abgearbeitet und lesen ihre Quelle im
 * aktuellen Zustand der Puffer.
 */
public final class SidechainRoutingMatrix {

    /** Pegeldetektor der Quelle. */
    public enum Detector {
        /** Gleitender Effektivwert (10 ms). */
        RMS,
        /** Spitzenwert mit 20 ms Abklingen. */
        PEAK
    }

    /**
     * Eine Sidechain-Route.
     *
     * @param id          eindeutige Kennung
     * @param sourceBus   Bus, dessen Pegel erfasst wird
     * @param targetBus   Bus, der abgesenkt wird
     * @param detector    Detektor
     * @param thresholdDb Schwelle in dBFS
     * @param ratio       Ratio ({@code >= 1})
     * @param attackMs    Attack der Gain-Reduction in ms ({@code > 0})
     * @param releaseMs   Release der Gain-Reduction in ms ({@code > 0})
     * @param eqLowHz     untere Bandgrenze in Hz oder {@code 0} für Breitband
     * @param eqHighHz    obere Bandgrenze in Hz oder {@code 0} für Breitband
     */
    public record Route(String id, String sourceBus, String targetBus, Detector detector, double thresholdDb,
                        double ratio, double attackMs, double releaseMs, double eqLowHz, double eqHighHz) {
        /** Prüft die Parameter. */
        public Route {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(sourceBus, "sourceBus");
            Objects.requireNonNull(targetBus, "targetBus");
            Objects.requireNonNull(detector, "detector");
            if (ratio < 1.0 || !(attackMs > 0.0) || !(releaseMs > 0.0)) {
                throw new IllegalArgumentException("ratio must be >= 1 and times > 0");
            }
            if (eqHighHz != 0.0 && !(eqLowHz > 0.0 && eqHighHz > eqLowHz)) {
                throw new IllegalArgumentException("eq band needs 0 < low < high");
            }
        }

        /**
         * Breitband-Kompressor-Route.
         *
         * @param id          Kennung
         * @param sourceBus   Quellbus
         * @param targetBus   Zielbus
         * @param detector    Detektor
         * @param thresholdDb Schwelle in dBFS
         * @param ratio       Ratio
         * @param attackMs    Attack in ms
         * @param releaseMs   Release in ms
         * @return Route
         */
        public static Route compressor(String id, String sourceBus, String targetBus, Detector detector,
                                       double thresholdDb, double ratio, double attackMs, double releaseMs) {
            return new Route(id, sourceBus, targetBus, detector, thresholdDb, ratio, attackMs, releaseMs, 0, 0);
        }

        /**
         * Dynamische-EQ-Route für ein Frequenzband.
         *
         * @param id          Kennung
         * @param sourceBus   Quellbus
         * @param targetBus   Zielbus
         * @param detector    Detektor
         * @param thresholdDb Schwelle in dBFS
         * @param ratio       Ratio
         * @param attackMs    Attack in ms
         * @param releaseMs   Release in ms
         * @param lowHz       untere Bandgrenze in Hz
         * @param highHz      obere Bandgrenze in Hz
         * @return Route
         */
        public static Route dynamicEq(String id, String sourceBus, String targetBus, Detector detector,
                                      double thresholdDb, double ratio, double attackMs, double releaseMs,
                                      double lowHz, double highHz) {
            return new Route(id, sourceBus, targetBus, detector, thresholdDb, ratio, attackMs, releaseMs,
                    lowHz, highHz);
        }
    }

    private static final double RMS_SECONDS = 0.010;
    private static final double PEAK_RELEASE_SECONDS = 0.020;
    /** Das Band wird kaskadiert (2 Stufen); jede Stufe braucht dafür die Güte eines um diesen Faktor weiteren Bands. */
    private static final double CASCADE_Q_FACTOR = 0.6436;

    private final float sampleRate;
    private final List<State> routes = new ArrayList<>();
    private float[] bandScratch = new float[0];
    private float[] reductionScratch = new float[0];

    /**
     * Erzeugt eine leere Matrix.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public SidechainRoutingMatrix(float sampleRate) {
        if (!(sampleRate > 0f)) {
            throw new IllegalArgumentException("sampleRate must be > 0");
        }
        this.sampleRate = sampleRate;
    }

    /**
     * Fügt eine Route hinzu.
     *
     * @param route Route (Kennung muss neu sein)
     */
    public void addRoute(Route route) {
        for (State s : routes) {
            if (s.route.id().equals(route.id())) {
                throw new IllegalArgumentException("duplicate route id: " + route.id());
            }
        }
        routes.add(new State(route, sampleRate));
    }

    /**
     * Liefert die zuletzt berechnete Gain-Reduction einer Route.
     *
     * @param routeId Kennung
     * @return Gain-Reduction in dB ({@code >= 0})
     */
    public double gainReductionDb(String routeId) {
        for (State s : routes) {
            if (s.route.id().equals(routeId)) {
                return s.reductionDb;
            }
        }
        throw new IllegalArgumentException("unknown route: " + routeId);
    }

    /**
     * Wendet alle Routen auf einen Block an. Fehlende Quell- oder Zielbusse werden übersprungen (Stille).
     *
     * @param busBuffers Busname → Mono-Puffer; Zielpuffer werden in place verändert
     * @param frames     Anzahl Frames
     */
    public void process(Map<String, float[]> busBuffers, int frames) {
        if (reductionScratch.length < frames) {
            reductionScratch = new float[frames];
            bandScratch = new float[frames];
        }
        for (State s : routes) {
            float[] source = busBuffers.get(s.route.sourceBus());
            float[] target = busBuffers.get(s.route.targetBus());
            if (target == null) {
                continue;
            }
            for (int i = 0; i < frames; i++) {
                reductionScratch[i] = (float) s.step(source == null ? 0.0 : source[i]);
            }
            if (s.bandFilter == null) {
                for (int i = 0; i < frames; i++) {
                    target[i] *= (float) Math.pow(10.0, -reductionScratch[i] / 20.0);
                }
            } else {
                s.bandFilter.process(target, bandScratch, frames);
                for (int i = 0; i < frames; i++) {
                    double gain = Math.pow(10.0, -reductionScratch[i] / 20.0);
                    target[i] += (float) ((gain - 1.0) * bandScratch[i]);
                }
            }
        }
    }

    private static final class State {
        private final Route route;
        private final double rmsCoeff;
        private final double peakDecay;
        private final double attackCoeff;
        private final double releaseCoeff;
        private final StateVariableFilter bandFilter;
        private double meanSquare;
        private double peak;
        private double reductionDb;

        State(Route route, float sampleRate) {
            this.route = route;
            this.rmsCoeff = 1.0 - Math.exp(-1.0 / (RMS_SECONDS * sampleRate));
            this.peakDecay = Math.exp(-1.0 / (PEAK_RELEASE_SECONDS * sampleRate));
            this.attackCoeff = 1.0 - Math.exp(-1.0 / (route.attackMs() * 0.001 * sampleRate));
            this.releaseCoeff = 1.0 - Math.exp(-1.0 / (route.releaseMs() * 0.001 * sampleRate));
            if (route.eqHighHz() > 0.0) {
                double center = Math.sqrt(route.eqLowHz() * route.eqHighHz());
                double q = center / (route.eqHighHz() - route.eqLowHz()) * CASCADE_Q_FACTOR;
                bandFilter = new StateVariableFilter(sampleRate, StateVariableFilter.Mode.BANDPASS,
                        StateVariableFilter.Slope.DB_24, (float) center, (float) q, 0f);
            } else {
                bandFilter = null;
            }
        }

        double step(double sample) {
            double levelDb;
            if (route.detector() == Detector.RMS) {
                meanSquare += rmsCoeff * (sample * sample - meanSquare);
                levelDb = 10.0 * Math.log10(meanSquare + 1e-20) + 3.0103;
            } else {
                peak = Math.max(Math.abs(sample), peak * peakDecay);
                levelDb = 20.0 * Math.log10(peak + 1e-10);
            }
            double over = levelDb - route.thresholdDb();
            double target = over > 0.0 ? over * (1.0 - 1.0 / route.ratio()) : 0.0;
            reductionDb += (target - reductionDb) * (target > reductionDb ? attackCoeff : releaseCoeff);
            return reductionDb;
        }
    }
}
