package de.swfdtf.graphics;

/**
 * Temporaler 2D-GI-Cache ({@code #1605}): akkumuliert Strahlungswerte je Zelle über mehrere Frames. Weicht ein
 * neuer Messwert stark vom gespeicherten Verlauf ab (bewegte Lichtquelle, Verdeckung), wird der Verlauf verworfen,
 * damit kein Nachleuchten entsteht. Kleine Abweichungen, etwa durch Rauschen, werden exponentiell geglättet.
 * Die Klasse ist ein CPU-Modell des Akkumulationsschritts und nicht an eine GPU-Kaskade angebunden.
 */
public final class TemporalGiCache {

    private final int width;
    private final int height;
    private final double blend;
    private final double rejectThreshold;
    private final double[] history;
    private int frames;

    /**
     * Erstellt den Cache.
     *
     * @param width Breite in Zellen (> 0)
     * @param height Höhe in Zellen (> 0)
     * @param blend Glättungsfaktor des neuen Messwerts in (0, 1]
     * @param rejectThreshold Abweichung, ab der der Verlauf verworfen wird (> 0)
     * @throws IllegalArgumentException bei ungültigen Größen oder Parametern
     */
    public TemporalGiCache(int width, int height, double blend, double rejectThreshold) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Größe muss positiv sein");
        }
        if (!(blend > 0 && blend <= 1) || !(rejectThreshold > 0)) {
            throw new IllegalArgumentException("blend in (0,1] und rejectThreshold > 0 erforderlich");
        }
        this.width = width;
        this.height = height;
        this.blend = blend;
        this.rejectThreshold = rejectThreshold;
        this.history = new double[width * height];
    }

    /**
     * Nimmt die Messwerte eines Frames auf. Der erste Aufruf übernimmt die Werte unverändert.
     *
     * @param sample Messwerte, zeilenweise, Länge {@code width * height}
     * @throws IllegalArgumentException bei falscher Länge
     */
    public void accumulate(double[] sample) {
        if (sample == null || sample.length != history.length) {
            throw new IllegalArgumentException("Messwerte müssen Länge width*height haben");
        }
        boolean first = frames == 0;
        for (int i = 0; i < history.length; i++) {
            double diff = sample[i] - history[i];
            if (first || Math.abs(diff) > rejectThreshold) {
                history[i] = sample[i];
            } else {
                history[i] += blend * diff;
            }
        }
        frames++;
    }

    /**
     * Liefert den akkumulierten Wert einer Zelle.
     *
     * @param x Spalte
     * @param y Zeile
     * @return akkumulierte Strahlung der Zelle
     * @throws IndexOutOfBoundsException bei Koordinaten außerhalb des Gitters
     */
    public double value(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            throw new IndexOutOfBoundsException("Zelle (" + x + "," + y + ") außerhalb des Gitters");
        }
        return history[y * width + x];
    }

    /**
     * Anzahl bereits aufgenommener Frames.
     *
     * @return Frame-Anzahl
     */
    public int frameCount() {
        return frames;
    }
}
