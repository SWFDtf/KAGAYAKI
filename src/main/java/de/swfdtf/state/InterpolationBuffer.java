package de.swfdtf.state;

import java.util.Map;
import java.util.TreeMap;

/**
 * Snapshot-Interpolation für Fremd-Entitäten ({@code #5038}): rendert eine entfernte Größe (Vektor aus
 * {@code double}) mit adaptivem Interpolationsverzug zwischen zwei Snapshots und extrapoliert bei Lücken.
 *
 * <p>Der Verzug passt sich an Snapshot-Intervall und gemessenen Ankunfts-Jitter an
 * ({@code 2 × Intervall + 4 × Jitter}), sodass ein einzelner verlorener Snapshot überbrückt wird. Die Renderzeit
 * läuft stetig (Anpassung höchstens {@value #MAX_SLEW} je Frame-Zeit), Verzugsänderungen erzeugen also keine
 * Sprünge. Bei Datenmangel wird mit der letzten Geschwindigkeit höchstens {@link #MAX_EXTRAPOLATION_SECONDS}
 * extrapoliert; beim Wechsel zurück zur Interpolation wird eine entstandene Abweichung über wenige Frames
 * ausgeblendet. Zeiten sind Sekunden; {@link #sample} muss mit nicht abnehmender lokaler Zeit aufgerufen werden.
 * Nicht thread-sicher.</p>
 */
public final class InterpolationBuffer {

    /** Maximaler relativer Anteil, um den die Renderzeit je Frame von der Echtzeit abweichen darf. */
    public static final double MAX_SLEW = 0.05;

    /** Maximale Extrapolationsdauer in Sekunden; danach wird der letzte Wert gehalten. */
    public static final double MAX_EXTRAPOLATION_SECONDS = 0.25;

    private static final double BLEND_TAU_SECONDS = 0.1;
    private static final double RESYNC_SECONDS = 0.5;
    private static final int CAPACITY = 128;

    private final int dimensions;
    private final TreeMap<Double, double[]> snapshots = new TreeMap<>();
    private final double[] corrections;
    private final double[] lastOutput;
    private double interval;
    private double offset;
    private double jitter;
    private boolean offsetKnown;
    private double lastArrival = Double.NaN;
    private double renderTime;
    private double lastLocal = Double.NaN;
    private boolean extrapolating;
    private boolean hasOutput;
    private long extrapolatedFrames;

    /**
     * Erzeugt den Puffer.
     *
     * @param dimensions      Anzahl der Werte je Snapshot
     * @param initialInterval erwartetes Snapshot-Intervall in Sekunden (z. B. 0,05 bei 20 Hz)
     */
    public InterpolationBuffer(int dimensions, double initialInterval) {
        if (dimensions <= 0 || !(initialInterval > 0)) {
            throw new IllegalArgumentException("dimensions and interval must be positive");
        }
        this.dimensions = dimensions;
        this.interval = initialInterval;
        this.corrections = new double[dimensions];
        this.lastOutput = new double[dimensions];
    }

    /**
     * Nimmt einen empfangenen Snapshot auf; doppelte und ältere Zeitstempel innerhalb des Verlaufs werden
     * ersetzt bzw. einsortiert.
     *
     * @param serverTime  Zeitstempel des Servers in Sekunden
     * @param receiveTime lokale Empfangszeit in Sekunden
     * @param values      Werte (Länge = Dimensionen)
     */
    public void add(double serverTime, double receiveTime, double[] values) {
        if (values.length != dimensions) {
            throw new IllegalArgumentException("expected " + dimensions + " values");
        }
        double sample = receiveTime - serverTime;
        if (!offsetKnown) {
            offset = sample;
            offsetKnown = true;
        } else {
            jitter += (Math.abs(sample - offset) - jitter) / 16.0;
            offset += (sample - offset) / 16.0;
        }
        if (!Double.isNaN(lastArrival) && snapshots.lastKey() < serverTime) {
            double step = serverTime - snapshots.lastKey();
            if (step < 4 * interval) {
                interval += (step - interval) / 16.0;
            }
        }
        lastArrival = receiveTime;
        snapshots.put(serverTime, values.clone());
        while (snapshots.size() > CAPACITY) {
            snapshots.pollFirstEntry();
        }
    }

    /**
     * Aktueller adaptiver Interpolationsverzug.
     *
     * @return Verzug in Sekunden
     */
    public double currentDelay() {
        return Math.max(interval, 2.0 * interval + 4.0 * jitter);
    }

    /**
     * Gibt an, ob der letzte {@link #sample}-Aufruf extrapoliert hat.
     *
     * @return {@code true} bei Extrapolation
     */
    public boolean isExtrapolating() {
        return extrapolating;
    }

    /**
     * Anzahl der Frames, in denen extrapoliert wurde.
     *
     * @return Frame-Zähler
     */
    public long extrapolatedFrames() {
        return extrapolatedFrames;
    }

    /**
     * Berechnet den darzustellenden Wert für die lokale Zeit.
     *
     * @param localTime lokale Zeit in Sekunden (nicht abnehmend)
     * @return darzustellende Werte oder {@code null}, solange noch kein Snapshot vorliegt
     */
    public double[] sample(double localTime) {
        if (snapshots.isEmpty()) {
            return null;
        }
        double target = localTime - offset - currentDelay();
        if (Double.isNaN(lastLocal) || Math.abs(target - renderTime) > RESYNC_SECONDS) {
            renderTime = target;
        } else {
            double dt = Math.max(0.0, localTime - lastLocal);
            double error = target - (renderTime + dt);
            double limit = MAX_SLEW * dt;
            renderTime += dt + Math.max(-limit, Math.min(limit, error));
        }
        double dtLocal = Double.isNaN(lastLocal) ? 0.0 : Math.max(0.0, localTime - lastLocal);
        lastLocal = localTime;

        double[] raw = new double[dimensions];
        boolean nowExtrapolating = evaluate(renderTime, raw);
        if (extrapolating && !nowExtrapolating && hasOutput) {
            for (int i = 0; i < dimensions; i++) {
                corrections[i] = lastOutput[i] - raw[i];
            }
        }
        double decay = Math.exp(-dtLocal / BLEND_TAU_SECONDS);
        for (int i = 0; i < dimensions; i++) {
            corrections[i] *= decay;
            raw[i] += corrections[i];
        }
        extrapolating = nowExtrapolating;
        if (nowExtrapolating) {
            extrapolatedFrames++;
        }
        System.arraycopy(raw, 0, lastOutput, 0, dimensions);
        hasOutput = true;
        return raw;
    }

    private boolean evaluate(double time, double[] out) {
        Map.Entry<Double, double[]> upper = snapshots.ceilingEntry(time);
        Map.Entry<Double, double[]> lower = snapshots.floorEntry(time);
        if (upper == null) {
            Map.Entry<Double, double[]> last = snapshots.lastEntry();
            Map.Entry<Double, double[]> previous = snapshots.lowerEntry(last.getKey());
            double ahead = Math.min(time - last.getKey(), MAX_EXTRAPOLATION_SECONDS);
            for (int i = 0; i < dimensions; i++) {
                double velocity = previous == null ? 0.0
                        : (last.getValue()[i] - previous.getValue()[i]) / (last.getKey() - previous.getKey());
                out[i] = last.getValue()[i] + velocity * ahead;
            }
            return true;
        }
        if (lower == null || lower.getKey().equals(upper.getKey())) {
            System.arraycopy(upper.getValue(), 0, out, 0, dimensions);
            return false;
        }
        double fraction = (time - lower.getKey()) / (upper.getKey() - lower.getKey());
        for (int i = 0; i < dimensions; i++) {
            out[i] = lower.getValue()[i] + (upper.getValue()[i] - lower.getValue()[i]) * fraction;
        }
        return false;
    }
}
