package de.swfdtf.net;

import java.util.Objects;

/**
 * Frame-Advantage-Ausgleich für Rollback-Netcode ({@code #5062}): berechnet aus den gleitenden Fenstern des lokalen
 * und entfernten Frame-Vorsprungs die Frame-Advantage-Differenz und verlangsamt den vorauseilenden Peer minimal,
 * um einseitige Rollbacks zu vermeiden.
 *
 * <p>Beide Peers melden sich gegenseitig ihren lokalen Vorsprung ({@code localTick - lastRemoteTick}). Ist
 * {@code (avgLocal - avgRemote) / 2} positiv, läuft der lokale Peer voraus und streckt seine Frame-Dauer leicht
 * (bis {@link Config#maxSlowdownRatio()}) bzw. legt ab {@link Config#stallThresholdTicks()} einen Ausgleichs-Stall
 * ein. Nicht thread-sicher.</p>
 */
public final class TimeSyncNegotiator {

    /**
     * Konfiguration des Frame-Advantage-Ausgleichs.
     *
     * @param windowSize          Größe des gleitenden Mittelwertfensters in Ticks ({@code >= 2})
     * @param deadbandTicks       Totzone in Ticks, innerhalb derer nicht geregelt wird ({@code >= 0})
     * @param proportionalGain    Regelverstärkung je Tick Vorsprung ({@code > 0})
     * @param maxSlowdownRatio    maximale Verlangsamung als Anteil {@code (0, 0.25]} (z. B. 0,06 = 6 %)
     * @param stallThresholdTicks Vorsprungsschwelle in Ticks für einen einzelnen Ausgleichs-Stall ({@code > deadband})
     */
    public record Config(
            int windowSize,
            double deadbandTicks,
            double proportionalGain,
            double maxSlowdownRatio,
            double stallThresholdTicks) {

        /**
         * Validiert alle Konfigurationswerte.
         *
         * @throws IllegalArgumentException bei ungültigen Parametern
         */
        public Config {
            if (windowSize < 2) {
                throw new IllegalArgumentException("windowSize muss >= 2 sein");
            }
            if (!Double.isFinite(deadbandTicks) || deadbandTicks < 0.0) {
                throw new IllegalArgumentException("deadbandTicks muss >= 0 und endlich sein");
            }
            if (!Double.isFinite(proportionalGain) || !(proportionalGain > 0.0)) {
                throw new IllegalArgumentException("proportionalGain muss positiv und endlich sein");
            }
            if (!Double.isFinite(maxSlowdownRatio) || !(maxSlowdownRatio > 0.0) || maxSlowdownRatio > 0.25) {
                throw new IllegalArgumentException("maxSlowdownRatio muss in (0, 0.25] liegen");
            }
            if (!Double.isFinite(stallThresholdTicks) || stallThresholdTicks <= deadbandTicks) {
                throw new IllegalArgumentException("stallThresholdTicks muss größer als deadbandTicks sein");
            }
        }

        /**
         * Standardkonfiguration: Fenster 16 Ticks, Totzone 0,25 Ticks, Verstärkung 0,04, maximale Verlangsamung 8 %,
         * Stall-Schwelle 2,5 Ticks.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(16, 0.25, 0.04, 0.08, 2.5);
        }
    }

    private final Config config;
    private final double[] localWindow;
    private final double[] remoteWindow;
    private int cursor;
    private int count;
    private double localSum;
    private double remoteSum;
    private double lastLocalAdvantage;
    private int stallCooldown;
    private long observations;
    private long slowedFrames;
    private long stalledFrames;

    /**
     * Erzeugt einen Ausgleichsregler mit Standardkonfiguration.
     */
    public TimeSyncNegotiator() {
        this(Config.defaults());
    }

    /**
     * Erzeugt einen Ausgleichsregler mit gegebener Konfiguration.
     *
     * @param config Konfiguration
     */
    public TimeSyncNegotiator(Config config) {
        this.config = Objects.requireNonNull(config, "config");
        this.localWindow = new double[config.windowSize()];
        this.remoteWindow = new double[config.windowSize()];
    }

    /**
     * Zeichnet eine neue Beobachtung von lokalem und entferntem Frame-Vorsprung auf.
     *
     * @param localTick               aktueller lokaler Simulationstick
     * @param lastReceivedRemoteTick  höchster empfangener Tick des Gegners
     * @param reportedRemoteAdvantage vom Gegner gemeldeter lokaler Vorsprung ({@code remoteTick - remoteLastLocal})
     */
    public void recordObservation(long localTick, long lastReceivedRemoteTick, double reportedRemoteAdvantage) {
        if (!Double.isFinite(reportedRemoteAdvantage)) {
            throw new IllegalArgumentException("reportedRemoteAdvantage muss endlich sein");
        }
        double localAdv = (double) (localTick - lastReceivedRemoteTick);
        this.lastLocalAdvantage = localAdv;

        if (count == localWindow.length) {
            localSum -= localWindow[cursor];
            remoteSum -= remoteWindow[cursor];
        } else {
            count++;
        }
        localWindow[cursor] = localAdv;
        remoteWindow[cursor] = reportedRemoteAdvantage;
        localSum += localAdv;
        remoteSum += reportedRemoteAdvantage;
        cursor = (cursor + 1) % localWindow.length;
        if (stallCooldown > 0) {
            stallCooldown--;
        }
        observations++;
    }

    /**
     * Zuletzt berechneter lokaler Vorsprung ({@code localTick - lastRemoteTick}) zum Versand an den Gegner.
     *
     * @return lokaler Vorsprung in Ticks
     */
    public double lastLocalAdvantage() {
        return lastLocalAdvantage;
    }

    /**
     * Gleitender Mittelwert des lokalen Vorsprungs.
     *
     * @return mittlerer lokaler Vorsprung in Ticks
     */
    public double averageLocalAdvantage() {
        return count == 0 ? 0.0 : localSum / count;
    }

    /**
     * Gleitender Mittelwert des gemeldeten entfernten Vorsprungs.
     *
     * @return mittlerer entfernter Vorsprung in Ticks
     */
    public double averageRemoteAdvantage() {
        return count == 0 ? 0.0 : remoteSum / count;
    }

    /**
     * Symmetrische Frame-Advantage-Differenz {@code (avgLocal - avgRemote) / 2}. Positive Werte bedeuten, dass der
     * lokale Peer dem Gegner voraus ist.
     *
     * @return Frame-Advantage-Differenz in Ticks
     */
    public double frameAdvantageDiff() {
        return 0.5 * (averageLocalAdvantage() - averageRemoteAdvantage());
    }

    /**
     * Empfohlener Simulationsraten-Faktor im Bereich {@code [1 - maxSlowdownRatio, 1.0]}. Läuft der lokale Peer
     * voraus, wird ein Wert kleiner als {@code 1.0} zurückgegeben.
     *
     * @return Ratenfaktor
     */
    public double recommendedTickScale() {
        double diff = frameAdvantageDiff();
        if (diff <= config.deadbandTicks()) {
            return 1.0;
        }
        double excess = diff - config.deadbandTicks();
        double slowdown = Math.min(config.maxSlowdownRatio(), excess * config.proportionalGain());
        slowedFrames++;
        return 1.0 - slowdown;
    }

    /**
     * Empfohlene Dauer des nächsten Frames in Millisekunden (leicht verlängert, wenn der lokale Peer voraus ist).
     *
     * @param baseTickMillis normale Tickdauer in Millisekunden ({@code > 0})
     * @return angepasste Tickdauer in Millisekunden
     */
    public double recommendedTickDurationMillis(double baseTickMillis) {
        if (!Double.isFinite(baseTickMillis) || !(baseTickMillis > 0.0)) {
            throw new IllegalArgumentException("baseTickMillis muss positiv und endlich sein");
        }
        return baseTickMillis / recommendedTickScale();
    }

    /**
     * Gibt an, ob der lokale Vorsprung die Stall-Schwelle erreicht hat, kein Stall-Cooldown aktiv ist und daher ein
     * einzelner Ausgleichs-Stall sinnvoll ist. Nach Ausführung eines Stalls muss {@link #recordStall()} aufgerufen
     * werden, damit nicht mehrere Frames in Folge übersteuert werden.
     *
     * @return {@code true}, wenn ein Stall empfohlen wird
     */
    public boolean shouldStallFrame() {
        return stallCooldown == 0 && frameAdvantageDiff() >= config.stallThresholdTicks();
    }

    /**
     * Verbucht einen ausgeführten Ausgleichs-Stall und aktiviert einen Cooldown über eine Fensterlänge, bis das
     * gleitende Fenster und die RTT den Effekt widerspiegeln.
     */
    public void recordStall() {
        stallCooldown = config.windowSize();
        stalledFrames++;
    }

    /**
     * Anzahl bisher verbuchter Ausgleichs-Stalls.
     *
     * @return Anzahl Stalls
     */
    public long stalledFrames() {
        return stalledFrames;
    }

    /**
     * Verbleibende Beobachtungen bis zum nächsten möglichen Ausgleichs-Stall.
     *
     * @return verbleibender Cooldown in Ticks
     */
    public int stallCooldownRemaining() {
        return stallCooldown;
    }

    /**
     * Gesamtzahl aufgezeichneter Beobachtungen.
     *
     * @return Anzahl Beobachtungen
     */
    public long observations() {
        return observations;
    }

    /**
     * Anzahl Frames, für die eine Verlangsamung empfohlen wurde.
     *
     * @return Anzahl verlangsamter Frames
     */
    public long slowedFrames() {
        return slowedFrames;
    }

    /**
     * Aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    /**
     * Setzt Fenster und Zähler zurück.
     */
    public void reset() {
        cursor = 0;
        count = 0;
        localSum = 0.0;
        remoteSum = 0.0;
        lastLocalAdvantage = 0.0;
        stallCooldown = 0;
        observations = 0L;
        slowedFrames = 0L;
        stalledFrames = 0L;
    }
}
