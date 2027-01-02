package de.swfdtf.state;

import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * Visuelle Fehlerglättung nach Server-Reconciliation ({@code #5058}): hält den autoritativen Simulationszustand
 * unverfälscht und verteilt Positionskorrekturen ausschließlich über einen exponentiell abklingenden visuellen
 * Versatz auf mehrere Render-Frames.
 *
 * <p>Bei großen Teleports oberhalb von {@link Config#snapDistance()} wird sofort ohne Nachziehen gesprungen.
 * Nicht thread-sicher.</p>
 */
public final class ErrorSmoother {

    /**
     * Konfiguration der Fehlerglättung.
     *
     * @param halfLifeSeconds Halbwertszeit des exponentiellen Abklingens in Sekunden ({@code > 0})
     * @param snapDistance    Abstandsschwelle in Metern, ab der sofort gesprungen wird ({@code > 0})
     * @param epsilon         Restfehler in Metern, unterhalb dessen der Versatz exakt auf null gesetzt wird
     */
    public record Config(double halfLifeSeconds, double snapDistance, double epsilon) {

        /**
         * Validiert die Konfigurationswerte.
         *
         * @throws IllegalArgumentException bei ungültigen Parametern
         */
        public Config {
            if (!Double.isFinite(halfLifeSeconds) || !(halfLifeSeconds > 0.0)) {
                throw new IllegalArgumentException("halfLifeSeconds muss positiv und endlich sein");
            }
            if (!Double.isFinite(snapDistance) || !(snapDistance > 0.0)) {
                throw new IllegalArgumentException("snapDistance muss positiv und endlich sein");
            }
            if (!Double.isFinite(epsilon) || epsilon < 0.0) {
                throw new IllegalArgumentException("epsilon muss >= 0 und endlich sein");
            }
        }

        /**
         * Standardkonfiguration: Halbwertszeit 22 ms (20-cm-Korrektur klingt in 100 ms auf unter 1 cm ab),
         * Teleport-Schwelle 2,0 m, Restschwelle 0,1 mm.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(0.022, 2.0, 1.0e-4);
        }
    }

    private final Config config;
    private final double decayRate;
    private Vec3 simulatedPosition;
    private Vec3 visualOffset = Vec3.ZERO;

    /**
     * Erzeugt eine Fehlerglättung mit Standardkonfiguration.
     *
     * @param initialPosition Startposition
     */
    public ErrorSmoother(Vec3 initialPosition) {
        this(initialPosition, Config.defaults());
    }

    /**
     * Erzeugt eine Fehlerglättung mit gegebener Konfiguration.
     *
     * @param initialPosition Startposition
     * @param config          Konfiguration
     */
    public ErrorSmoother(Vec3 initialPosition, Config config) {
        this.simulatedPosition = Objects.requireNonNull(initialPosition, "initialPosition");
        this.config = Objects.requireNonNull(config, "config");
        this.decayRate = Math.log(2.0) / config.halfLifeSeconds();
    }

    /**
     * Übernimmt eine korrigierte Simulationsposition nach Reconciliation, ohne die sichtbare Position im selben
     * Frame springen zu lassen. Die Simulationsposition wird sofort exakt übernommen.
     *
     * @param previousPredicted  vorherige vorhergesagte Simulationsposition
     * @param correctedSimulated neue korrigierte Simulationsposition
     */
    public void onReconciliation(Vec3 previousPredicted, Vec3 correctedSimulated) {
        Objects.requireNonNull(previousPredicted, "previousPredicted");
        Objects.requireNonNull(correctedSimulated, "correctedSimulated");
        Vec3 previousVisual = previousPredicted.add(visualOffset);
        this.simulatedPosition = correctedSimulated;
        Vec3 delta = previousVisual.sub(correctedSimulated);
        double dist = delta.length();
        if (dist >= config.snapDistance() || dist <= config.epsilon()) {
            this.visualOffset = Vec3.ZERO;
        } else {
            this.visualOffset = delta;
        }
    }

    /**
     * Aktualisiert die Simulationsposition bei normalem Tick-Fortschritt, ohne den laufenden visuellen
     * Fehlerversatz zu verändern.
     *
     * @param simulatedPosition neue Simulationsposition
     */
    public void setSimulatedPosition(Vec3 simulatedPosition) {
        this.simulatedPosition = Objects.requireNonNull(simulatedPosition, "simulatedPosition");
    }

    /**
     * Lässt den visuellen Versatz über {@code dtSeconds} exponentiell abklingen und liefert die resultierende
     * Darstellungsposition.
     *
     * @param dtSeconds Frame-Dauer in Sekunden ({@code >= 0})
     * @return geglättete Darstellungsposition
     * @throws IllegalArgumentException bei negativer oder nicht endlicher Zeitspanne
     */
    public Vec3 update(double dtSeconds) {
        if (!Double.isFinite(dtSeconds) || dtSeconds < 0.0) {
            throw new IllegalArgumentException("dtSeconds muss >= 0 und endlich sein");
        }
        if (dtSeconds > 0.0 && visualOffset.lengthSquared() > 0.0) {
            double factor = Math.exp(-decayRate * dtSeconds);
            Vec3 next = visualOffset.scale(factor);
            visualOffset = next.length() <= config.epsilon() ? Vec3.ZERO : next;
        }
        return visualPosition();
    }

    /**
     * Setzt Simulations- und Darstellungsposition hart auf {@code position} zurück.
     *
     * @param position neue Position
     */
    public void reset(Vec3 position) {
        this.simulatedPosition = Objects.requireNonNull(position, "position");
        this.visualOffset = Vec3.ZERO;
    }

    /**
     * Unverfälschte autoritative bzw. vorhergesagte Simulationsposition.
     *
     * @return Simulationsposition
     */
    public Vec3 simulatedPosition() {
        return simulatedPosition;
    }

    /**
     * Aktuelle geglättete Darstellungsposition ({@code simulatedPosition + currentOffset}).
     *
     * @return Darstellungsposition
     */
    public Vec3 visualPosition() {
        return simulatedPosition.add(visualOffset);
    }

    /**
     * Aktueller visueller Restversatz.
     *
     * @return Versatzvektor
     */
    public Vec3 currentOffset() {
        return visualOffset;
    }

    /**
     * Aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }
}
