package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * 2D-Motion-Matching-Datenbank für Skelett-Transitionen (Ziel {@code #1210}).
 *
 * <p>Jeder Animationsframe ist ein Merkmalsvektor, etwa Geschwindigkeit, Blickrichtung und Trajektorie in der Zukunft.
 * Die Merkmale werden über die Datenbank hinweg normiert (Mittelwert und Standardabweichung) und gewichtet.
 * {@link #query} sucht bei jedem Frame den Frame mit minimalem gewichteten Abstand; es gibt keine Übergangskanten.
 */
public final class MotionMatchingDatabase {

    private final int dimensions;
    private final double[] weights;
    private final List<double[]> raw = new ArrayList<>();
    private final List<String> clips = new ArrayList<>();
    private final List<Integer> frames = new ArrayList<>();
    private double[] mean;
    private double[] scale;
    private double[][] normalized;

    /**
     * Erzeugt eine leere Datenbank.
     *
     * @param dimensions Anzahl der Merkmale je Frame, größer als 0
     * @param weights Gewicht je Merkmal, Länge gleich {@code dimensions}, alle nicht negativ
     * @throws IllegalArgumentException bei ungültigen Angaben
     */
    public MotionMatchingDatabase(int dimensions, double[] weights) {
        if (dimensions <= 0 || weights == null || weights.length != dimensions) {
            throw new IllegalArgumentException("dimensions und weights müssen zusammenpassen");
        }
        for (double w : weights) {
            if (!(w >= 0)) {
                throw new IllegalArgumentException("Gewichte dürfen nicht negativ sein");
            }
        }
        this.dimensions = dimensions;
        this.weights = weights.clone();
    }

    /**
     * Fügt einen Animationsframe hinzu; nach dem Hinzufügen muss {@link #build()} erneut aufgerufen werden.
     *
     * @param clip Name des Clips
     * @param frame Frame-Index innerhalb des Clips
     * @param feature Merkmalsvektor der Länge {@code dimensions}
     * @throws IllegalArgumentException bei falscher Merkmalslänge
     */
    public void addFrame(String clip, int frame, double[] feature) {
        if (feature.length != dimensions) {
            throw new IllegalArgumentException("Merkmalslänge passt nicht zur Datenbank");
        }
        raw.add(feature.clone());
        clips.add(clip);
        frames.add(frame);
    }

    /**
     * Berechnet Normierungsparameter und speichert die normierten Merkmale.
     *
     * @throws IllegalStateException wenn die Datenbank leer ist
     */
    public void build() {
        if (raw.isEmpty()) {
            throw new IllegalStateException("Datenbank ist leer");
        }
        int n = raw.size();
        mean = new double[dimensions];
        scale = new double[dimensions];
        for (double[] f : raw) {
            for (int d = 0; d < dimensions; d++) {
                mean[d] += f[d] / n;
            }
        }
        for (double[] f : raw) {
            for (int d = 0; d < dimensions; d++) {
                double diff = f[d] - mean[d];
                scale[d] += diff * diff / n;
            }
        }
        for (int d = 0; d < dimensions; d++) {
            double std = Math.sqrt(scale[d]);
            scale[d] = std > 1e-12 ? std : 1.0;
        }
        normalized = new double[n][];
        for (int i = 0; i < n; i++) {
            normalized[i] = normalize(raw.get(i));
        }
    }

    /**
     * Sucht den Frame mit minimalem gewichteten Abstand zum Anfragevektor (Brute-Force über alle Frames).
     *
     * @param feature Anfragevektor in Rohwerten
     * @return Index des besten Frames; bei Gleichstand der kleinste Index
     * @throws IllegalStateException wenn {@link #build()} nicht aufgerufen wurde
     */
    public int query(double[] feature) {
        if (normalized == null) {
            throw new IllegalStateException("build() wurde nicht aufgerufen");
        }
        double[] q = normalize(feature);
        int best = 0;
        double bestCost = Double.POSITIVE_INFINITY;
        for (int i = 0; i < normalized.length; i++) {
            double cost = 0;
            for (int d = 0; d < dimensions; d++) {
                double diff = normalized[i][d] - q[d];
                cost += weights[d] * diff * diff;
            }
            if (cost < bestCost) {
                bestCost = cost;
                best = i;
            }
        }
        return best;
    }

    /**
     * Liefert die Anzahl der Frames.
     *
     * @return Frame-Anzahl
     */
    public int size() {
        return raw.size();
    }

    /**
     * Liefert den Clipnamen eines Frames.
     *
     * @param index Frame-Index in der Datenbank
     * @return Clipname
     */
    public String clipOf(int index) {
        return clips.get(index);
    }

    /**
     * Liefert den Clip-internen Frame-Index.
     *
     * @param index Frame-Index in der Datenbank
     * @return Frame innerhalb des Clips
     */
    public int frameOf(int index) {
        return frames.get(index);
    }

    private double[] normalize(double[] f) {
        double[] out = new double[dimensions];
        for (int d = 0; d < dimensions; d++) {
            out[d] = (f[d] - mean[d]) / scale[d];
        }
        return out;
    }
}
