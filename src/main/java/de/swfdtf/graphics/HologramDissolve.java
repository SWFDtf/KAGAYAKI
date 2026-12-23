package de.swfdtf.graphics;

/**
 * Hologramm-Aufbau ({@code #1770}, CPU-Modell): Ein {@code dissolveProgress} von {@code 0.0} bis {@code 1.0} baut
 * das Hologramm von der Basis (Höhe 0) bis zum Scheitel (Höhe 1) auf. Eine leuchtende Schnittkante wandert mit
 * dem Fortschritt mit. Dazu gehören Fresnel-Randleuchten und Scanlines.
 */
public final class HologramDissolve {

    /** Halbe Breite der leuchtenden Schnittkante in normierter Höhe. */
    public static final double EDGE_WIDTH = 0.06;

    private double progress;

    /**
     * Erzeugt ein Hologramm mit dem gegebenen Aufbaustand.
     *
     * @param progress Fortschritt, geklemmt auf {@code [0, 1]}
     * @throws IllegalArgumentException wenn {@code progress} nicht endlich ist
     */
    public HologramDissolve(double progress) {
        setProgress(progress);
    }

    /**
     * Setzt den Aufbaustand.
     *
     * @param progress Fortschritt, geklemmt auf {@code [0, 1]}
     * @throws IllegalArgumentException wenn {@code progress} nicht endlich ist
     */
    public void setProgress(double progress) {
        if (!Double.isFinite(progress)) {
            throw new IllegalArgumentException("progress must be finite, was: " + progress);
        }
        this.progress = Math.clamp(progress, 0.0, 1.0);
    }

    /**
     * Liefert den Aufbaustand.
     *
     * @return Fortschritt in {@code [0, 1]}
     */
    public double progress() {
        return progress;
    }

    /**
     * Prüft, ob eine Höhe bereits aufgebaut ist. Bei Fortschritt 0 ist nichts sichtbar, bei 1 alles.
     *
     * @param heightFraction normierte Höhe in {@code [0, 1]} (0 = Basis, 1 = Scheitel)
     * @return {@code true}, wenn die Höhe sichtbar ist
     */
    public boolean isVisible(double heightFraction) {
        if (progress >= 1.0) {
            return true;
        }
        return progress > 0.0 && heightFraction < progress;
    }

    /**
     * Liefert die Helligkeit der leuchtenden Schnittkante an einer Höhe: {@code 1} genau an der Front, {@code 0}
     * ausserhalb von {@link #EDGE_WIDTH}.
     *
     * @param heightFraction normierte Höhe in {@code [0, 1]}
     * @return Kantenhelligkeit in {@code [0, 1]}
     */
    public double edgeGlow(double heightFraction) {
        if (progress <= 0.0) {
            return 0.0;
        }
        double distance = Math.abs(heightFraction - progress);
        return distance < EDGE_WIDTH ? 1.0 - distance / EDGE_WIDTH : 0.0;
    }

    /**
     * Berechnet die Fresnel-Randleuchte: {@code 0} bei senkrechter Sicht, {@code 1} bei streifendem Blick.
     *
     * @param nDotV Skalarprodukt von Normale und Blickrichtung
     * @param power Exponent ({@code > 0}), größer heißt schmalere Kante
     * @return Randleuchte in {@code [0, 1]}
     * @throws IllegalArgumentException wenn {@code power} nicht positiv ist
     */
    public static double fresnelRim(double nDotV, double power) {
        if (!(power > 0.0)) {
            throw new IllegalArgumentException("power must be > 0, was: " + power);
        }
        double facing = Math.clamp(Math.abs(nDotV), 0.0, 1.0);
        return Math.pow(1.0 - facing, power);
    }

    /**
     * Berechnet eine wandernde Scanline-Helligkeit.
     *
     * @param heightFraction normierte Höhe in {@code [0, 1]}
     * @param time           Zeit in Sekunden
     * @param frequency      Linien pro Höheneinheit
     * @return Helligkeit in {@code [0, 1]}
     */
    public static double scanline(double heightFraction, double time, double frequency) {
        return 0.5 + 0.5 * Math.sin(2.0 * Math.PI * (heightFraction * frequency - time));
    }
}
