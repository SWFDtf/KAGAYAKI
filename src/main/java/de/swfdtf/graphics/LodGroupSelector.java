package de.swfdtf.graphics;

/**
 * LODGroup-Auswahl nach Bildschirmhöhen-Anteil ({@code #1655}): unabhängig von Auflösung und Weltgröße. Stufe
 * {@code i} gilt, solange {@code screenHeightRatio * qualityBias >= threshold[i]}; darunter wird nicht gezeichnet.
 */
public final class LodGroupSelector {

    private final double[] thresholds;
    private double qualityBias = 1.0;

    /**
     * Erzeugt die Gruppe.
     *
     * @param thresholds streng fallende Schwellen (Anteil der Bildschirmhöhe) je LOD-Stufe
     */
    public LodGroupSelector(double... thresholds) {
        this.thresholds = thresholds.clone();
        for (int i = 0; i < this.thresholds.length; i++) {
            if (!(this.thresholds[i] >= 0.0) || i > 0 && this.thresholds[i] >= this.thresholds[i - 1]) {
                throw new IllegalArgumentException("Schwellen müssen streng fallend und >= 0 sein");
            }
        }
        if (this.thresholds.length == 0) {
            throw new IllegalArgumentException("Mindestens eine Schwelle");
        }
    }

    /**
     * Setzt den Qualitäts-Bias ({@code > 1} hält feine Stufen länger).
     *
     * @param bias Multiplikator {@code > 0}
     */
    public void setQualityBias(double bias) {
        if (!(bias > 0.0)) {
            throw new IllegalArgumentException("Bias muss positiv sein");
        }
        this.qualityBias = bias;
    }

    /**
     * Anteil der Bildschirmhöhe, den ein Objekt einnimmt.
     *
     * @param worldHeight Objekthöhe in Welteinheiten
     * @param distance    Abstand zur Kamera
     * @param fovDegrees  vertikales Sichtfeld
     * @return {@code screenHeightRatio}
     */
    public static double screenHeightRatio(double worldHeight, double distance, double fovDegrees) {
        return worldHeight / (2.0 * Math.max(distance, 1e-9) * Math.tan(Math.toRadians(fovDegrees) * 0.5));
    }

    /**
     * Wählt die Stufe.
     *
     * @param screenHeightRatio Anteil der Bildschirmhöhe
     * @return LOD-Index oder {@code -1}, wenn ausgeblendet
     */
    public int select(double screenHeightRatio) {
        double ratio = screenHeightRatio * qualityBias;
        for (int i = 0; i < thresholds.length; i++) {
            if (ratio >= thresholds[i]) {
                return i;
            }
        }
        return -1;
    }
}
