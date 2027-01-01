package de.swfdtf.net;

import java.util.Objects;

/**
 * Dynamisches Input-Delay-Autotuning für Rollback-Netcode ({@code #5061}): schätzt Einweg-Latenz und Jitter aus
 * laufenden RTT-Messungen asymmetrisch (schnelle Reaktion bei steigender RTT, gedämpftes Absenken mit Hysterese
 * bei sinkender RTT) und passt den Input-Delay so an, dass tiefe Rollbacks über {@link Config#maxRollbackTicks()}
 * selten bleiben, ohne lokal unnötige Eingabeverzögerung aufzubauen.
 *
 * <p>Zusätzlich können beobachtete Rollback-Tiefen über {@link #recordObservedRollback(int)} gemeldet werden;
 * überschreitet eine Beobachtung die Zielgrenze, wird der Delay unmittelbar angehoben. Nicht thread-sicher.</p>
 */
public final class AdaptiveInputDelay {

    /**
     * Konfiguration des Autotuners.
     *
     * @param tickDurationMillis    Dauer eines Simulationsticks in ms (z. B. {@code 1000.0 / 60.0})
     * @param minDelayTicks         unterer Grenzwert des Input-Delays in Ticks ({@code >= 0})
     * @param maxDelayTicks         oberer Grenzwert des Input-Delays in Ticks ({@code >= minDelayTicks})
     * @param targetRollbackTicks   angestrebtes normales Rollback-Budget in Ticks (lässt Spielraum bis zur Grenze)
     * @param maxRollbackTicks      Schwellwert tiefer Rollbacks, der unter 1 % gehalten werden soll
     * @param jitterSigma           Sicherheitsfaktor auf die RTT-Varianz (Standard 2,5)
     * @param decreaseCooldownTicks Mindestzahl ruhiger Ticks vor einer schrittweisen Absenkung des Delays
     */
    public record Config(
            double tickDurationMillis,
            int minDelayTicks,
            int maxDelayTicks,
            int targetRollbackTicks,
            int maxRollbackTicks,
            double jitterSigma,
            int decreaseCooldownTicks) {

        /**
         * Validiert alle Konfigurationsparameter.
         *
         * @throws IllegalArgumentException bei ungültigen Grenzen
         */
        public Config {
            if (!Double.isFinite(tickDurationMillis) || !(tickDurationMillis > 0.0)) {
                throw new IllegalArgumentException("tickDurationMillis muss positiv und endlich sein");
            }
            if (minDelayTicks < 0 || maxDelayTicks < minDelayTicks) {
                throw new IllegalArgumentException("Ungültige Delay-Grenzen");
            }
            if (targetRollbackTicks < 0 || maxRollbackTicks < 1 || targetRollbackTicks > maxRollbackTicks) {
                throw new IllegalArgumentException("Ungültige Rollback-Grenzen");
            }
            if (!Double.isFinite(jitterSigma) || jitterSigma < 0.0) {
                throw new IllegalArgumentException("jitterSigma muss >= 0 sein");
            }
            if (decreaseCooldownTicks < 1) {
                throw new IllegalArgumentException("decreaseCooldownTicks muss >= 1 sein");
            }
        }

        /**
         * Standardkonfiguration für 60 Hz: Delay 0..12 Ticks, Ziel-Rollback 3 Ticks, Tief-Rollback-Grenze 6 Ticks,
         * Jitter-Faktor 2,5, Absenk-Hysterese 60 Ticks (1 s).
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(1000.0 / 60.0, 0, 12, 3, 6, 2.5, 60);
        }
    }

    private static final double ALPHA_RTT_UP = 0.40;
    private static final double ALPHA_RTT_DOWN = 0.10;
    private static final double ALPHA_VAR = 0.25;

    private final Config config;
    private int currentDelayTicks;
    private double smoothedRttMillis = Double.NaN;
    private double rttVarianceMillis;
    private double upwardJitterMillis;
    private int calmTicks;
    private long observedFrames;
    private long deepRollbacks;
    private long delayIncreases;
    private long delayDecreases;

    /**
     * Erzeugt einen Autotuner mit Standardkonfiguration.
     */
    public AdaptiveInputDelay() {
        this(Config.defaults());
    }

    /**
     * Erzeugt einen Autotuner mit eigener Konfiguration.
     *
     * @param config Konfiguration
     */
    public AdaptiveInputDelay(Config config) {
        this.config = Objects.requireNonNull(config, "config");
        this.currentDelayTicks = config.minDelayTicks();
    }

    /**
     * Verarbeitet eine neue RTT-Messung in Millisekunden und aktualisiert den empfohlenen Input-Delay.
     *
     * @param rttMillis gemessene Round-Trip-Time in Millisekunden ({@code >= 0})
     * @return aktualisierter Input-Delay in Ticks
     * @throws IllegalArgumentException bei negativer oder nicht endlicher RTT
     */
    public int updateRtt(double rttMillis) {
        if (!Double.isFinite(rttMillis) || rttMillis < 0.0) {
            throw new IllegalArgumentException("rttMillis muss >= 0 und endlich sein");
        }
        if (Double.isNaN(smoothedRttMillis)) {
            smoothedRttMillis = rttMillis;
            rttVarianceMillis = 0.0;
            upwardJitterMillis = 0.0;
        } else {
            double diff = Math.abs(rttMillis - smoothedRttMillis);
            rttVarianceMillis = (1.0 - ALPHA_VAR) * rttVarianceMillis + ALPHA_VAR * diff;
            double upwardDiff = Math.max(0.0, rttMillis - smoothedRttMillis);
            upwardJitterMillis = (1.0 - ALPHA_VAR) * upwardJitterMillis + ALPHA_VAR * upwardDiff;
            double alpha = rttMillis > smoothedRttMillis ? ALPHA_RTT_UP : ALPHA_RTT_DOWN;
            smoothedRttMillis = (1.0 - alpha) * smoothedRttMillis + alpha * rttMillis;
        }

        double effectiveOneWay = 0.5 * Math.max(smoothedRttMillis, rttMillis)
                + config.jitterSigma() * upwardJitterMillis;
        int totalTicksNeeded = (int) Math.ceil(effectiveOneWay / config.tickDurationMillis());
        int targetDelay = clampDelay(totalTicksNeeded - config.targetRollbackTicks());

        if (targetDelay > currentDelayTicks) {
            currentDelayTicks = targetDelay;
            calmTicks = 0;
            delayIncreases++;
        } else if (targetDelay < currentDelayTicks) {
            calmTicks++;
            if (calmTicks >= config.decreaseCooldownTicks()) {
                currentDelayTicks--;
                calmTicks = 0;
                delayDecreases++;
            }
        } else {
            calmTicks = 0;
        }
        return currentDelayTicks;
    }

    /**
     * Meldet die tatsächlich beobachtete Rollback-Tiefe eines Frames. Überschreitet sie
     * {@link Config#maxRollbackTicks()}, wird der Delay sofort erhöht.
     *
     * @param rollbackTicks Anzahl resimulierter Ticks dieses Frames ({@code >= 0})
     * @return aktueller (ggf. angehobener) Input-Delay in Ticks
     */
    public int recordObservedRollback(int rollbackTicks) {
        if (rollbackTicks < 0) {
            throw new IllegalArgumentException("rollbackTicks muss >= 0 sein");
        }
        observedFrames++;
        if (rollbackTicks > config.maxRollbackTicks()) {
            deepRollbacks++;
            calmTicks = 0;
            if (currentDelayTicks < config.maxDelayTicks()) {
                int bump = Math.max(1, rollbackTicks - config.maxRollbackTicks());
                currentDelayTicks = clampDelay(currentDelayTicks + bump);
                delayIncreases++;
            }
        }
        return currentDelayTicks;
    }

    /**
     * Aktuell empfohlener Input-Delay in Ticks.
     *
     * @return Input-Delay in Ticks
     */
    public int currentDelayTicks() {
        return currentDelayTicks;
    }

    /**
     * Geglättete RTT in Millisekunden ({@code 0.0} vor der ersten Messung).
     *
     * @return RTT in ms
     */
    public double smoothedRttMillis() {
        return Double.isNaN(smoothedRttMillis) ? 0.0 : smoothedRttMillis;
    }

    /**
     * Geschätzte RTT-Varianz (Jitter) in Millisekunden.
     *
     * @return Jitter in ms
     */
    public double rttVarianceMillis() {
        return rttVarianceMillis;
    }

    /**
     * Anzahl beobachteter Frames aus {@link #recordObservedRollback(int)}.
     *
     * @return Frame-Anzahl
     */
    public long observedFrames() {
        return observedFrames;
    }

    /**
     * Anzahl beobachteter Frames mit Rollback-Tiefe über {@link Config#maxRollbackTicks()}.
     *
     * @return Anzahl tiefer Rollbacks
     */
    public long deepRollbacks() {
        return deepRollbacks;
    }

    /**
     * Anteil der Frames mit Rollback-Tiefe über {@link Config#maxRollbackTicks()} im Bereich {@code [0.0, 1.0]}.
     *
     * @return Anteil tiefer Rollbacks
     */
    public double deepRollbackRatio() {
        return observedFrames == 0L ? 0.0 : (double) deepRollbacks / observedFrames;
    }

    /**
     * Anzahl bisheriger Delay-Erhöhungen.
     *
     * @return Erhöhungen
     */
    public long delayIncreases() {
        return delayIncreases;
    }

    /**
     * Anzahl bisheriger Delay-Absenkungen.
     *
     * @return Absenkungen
     */
    public long delayDecreases() {
        return delayDecreases;
    }

    /**
     * Aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    private int clampDelay(int value) {
        return Math.max(config.minDelayTicks(), Math.min(config.maxDelayTicks(), value));
    }
}
