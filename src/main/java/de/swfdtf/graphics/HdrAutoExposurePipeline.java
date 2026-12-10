package de.swfdtf.graphics;

import java.util.Objects;

/**
 * HDR-Tone-Mapping-Pipeline mit Auto-Exposure ({@code #1647}): 64-Bin-Luminanzhistogramm des HDR-Framebuffers,
 * zeitlich geglättete Augen-Adaption und Abbildung auf SDR per AgX ({@link ToneMappingPass}).
 *
 * <p>Die Luminanz (Rec.&nbsp;709) jedes Pixels wird über {@code log2(L)} im Bereich {@code [minEv, maxEv]} in
 * {@value #BINS} Bins einsortiert; Bin 0 nimmt praktisch schwarze Pixel auf und zählt nicht zum Mittelwert. Aus dem
 * Histogramm folgt der Ziel-EV {@code log2(Lavg / 0,18) + Kompensation}. Der aktuelle EV nähert sich dem Ziel
 * exponentiell mit der Rate {@code adaptSpeed} (in {@code 1/s}); der Schritt {@code 1 − e^(−adaptSpeed·dt)} ist exakt
 * und damit unabhängig von der Framerate. Der Belichtungsfaktor {@code 2^(−EV)} skaliert die HDR-Farbe vor dem
 * Tone-Mapping; weil AgX nach oben auf {@code 1} begrenzt ist, kann das Bild nicht übersteuern.</p>
 */
public final class HdrAutoExposurePipeline {

    /** Anzahl der Histogramm-Bins. */
    public static final int BINS = 64;

    private static final double MIDDLE_GRAY = 0.18;
    private static final double LOG2 = Math.log(2.0);

    private final double minEv;
    private final double maxEv;
    private final double adaptSpeed;
    private final double compensationEv;
    private final ToneMappingPass toneMapper;
    private double targetEv;
    private double currentEv;
    private boolean initialized;

    /**
     * Erzeugt die Pipeline mit AgX (ohne Farbtonrestaurierung).
     *
     * @param minEv      untere Grenze der Log2-Luminanz
     * @param maxEv      obere Grenze der Log2-Luminanz
     * @param adaptSpeed Adaptionsrate in {@code 1/s} (größer = schnellere Anpassung)
     * @throws IllegalArgumentException bei ungültigem Bereich oder nicht positiver Rate
     */
    public HdrAutoExposurePipeline(double minEv, double maxEv, double adaptSpeed) {
        this(minEv, maxEv, adaptSpeed, 0.0, new ToneMappingPass(ToneMappingPass.Operator.AGX, false));
    }

    /**
     * Erzeugt die Pipeline mit eigener Konfiguration.
     *
     * @param minEv          untere Grenze der Log2-Luminanz
     * @param maxEv          obere Grenze der Log2-Luminanz
     * @param adaptSpeed     Adaptionsrate in {@code 1/s}
     * @param compensationEv Belichtungskorrektur in EV
     * @param toneMapper     Tone-Mapping-Operator
     * @throws IllegalArgumentException bei ungültigem Bereich oder nicht positiver Rate
     */
    public HdrAutoExposurePipeline(double minEv, double maxEv, double adaptSpeed, double compensationEv,
                                   ToneMappingPass toneMapper) {
        if (!(maxEv > minEv) || !(adaptSpeed > 0.0)) {
            throw new IllegalArgumentException("Ungültige Auto-Exposure-Konfiguration");
        }
        this.minEv = minEv;
        this.maxEv = maxEv;
        this.adaptSpeed = adaptSpeed;
        this.compensationEv = compensationEv;
        this.toneMapper = Objects.requireNonNull(toneMapper, "toneMapper");
    }

    /**
     * Liefert die Rec.-709-Luminanz.
     *
     * @param r Rot (linear)
     * @param g Grün (linear)
     * @param b Blau (linear)
     * @return Luminanz
     */
    public static double luminance(double r, double g, double b) {
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    /**
     * Ordnet eine Luminanz einem Bin zu.
     *
     * @param lum Luminanz (linear)
     * @return Bin {@code 0..63} (0 = praktisch schwarz)
     */
    public int binOf(double lum) {
        if (!(lum > 1e-9)) {
            return 0;
        }
        double t = Math.clamp((Math.log(lum) / LOG2 - minEv) / (maxEv - minEv), 0.0, 1.0);
        return (int) (t * (BINS - 2) + 1.0);
    }

    /**
     * Liefert den Log2-Luminanzwert der Mitte eines Bins.
     *
     * @param bin Bin {@code 1..63}
     * @return {@code log2(L)} der Bin-Mitte
     */
    public double binCenterEv(int bin) {
        return minEv + (bin - 1 + 0.5) / (BINS - 2) * (maxEv - minEv);
    }

    /**
     * Baut das Histogramm aus HDR-Pixeln.
     *
     * @param rgb        linearer HDR-Puffer ({@code r,g,b} oder {@code r,g,b,a} je Pixel)
     * @param stride     Kanäle je Pixel ({@code 3} oder {@code 4})
     * @param pixelCount Anzahl der Pixel
     * @return Histogramm mit {@value #BINS} Zählern
     */
    public int[] buildHistogram(float[] rgb, int stride, int pixelCount) {
        int[] hist = new int[BINS];
        for (int i = 0; i < pixelCount; i++) {
            int o = i * stride;
            hist[binOf(luminance(rgb[o], rgb[o + 1], rgb[o + 2]))]++;
        }
        return hist;
    }

    /**
     * Berechnet den Ziel-EV aus dem Histogramm (ohne Bin 0).
     *
     * @param hist Histogramm mit {@value #BINS} Zählern
     * @return {@code log2(Lavg / 0,18) + Kompensation}; bei komplett schwarzem Bild {@code minEv}
     */
    public double targetEvOf(int[] hist) {
        long total = 0;
        double sum = 0;
        for (int b = 1; b < BINS; b++) {
            total += hist[b];
            sum += (double) hist[b] * binCenterEv(b);
        }
        double avg = total == 0 ? minEv : sum / total;
        return avg - Math.log(MIDDLE_GRAY) / LOG2 + compensationEv;
    }

    /**
     * Führt einen Adaptionsschritt aus. Der erste Aufruf springt direkt auf das Ziel.
     *
     * @param hist Histogramm der aktuellen Szene
     * @param dt   Frame-Zeit in Sekunden
     * @return adaptierter EV
     */
    public double update(int[] hist, double dt) {
        targetEv = targetEvOf(hist);
        if (!initialized) {
            currentEv = targetEv;
            initialized = true;
        } else {
            currentEv += (targetEv - currentEv) * (1.0 - Math.exp(-adaptSpeed * dt));
        }
        return currentEv;
    }

    /**
     * Misst eine Szene und adaptiert die Belichtung.
     *
     * @param rgb        linearer HDR-Puffer
     * @param stride     Kanäle je Pixel
     * @param pixelCount Anzahl der Pixel
     * @param dt         Frame-Zeit in Sekunden
     * @return adaptierter EV
     */
    public double adapt(float[] rgb, int stride, int pixelCount, double dt) {
        return update(buildHistogram(rgb, stride, pixelCount), dt);
    }

    /**
     * Belichtet und bildet einen HDR-Wert per AgX auf SDR ab.
     *
     * @param r Rot (linear, HDR)
     * @param g Grün
     * @param b Blau
     * @return lineares sRGB in {@code [0, 1]}
     */
    public double[] toneMap(double r, double g, double b) {
        double m = exposureMultiplier();
        return toneMapper.map(r * m, g * m, b * m);
    }

    /**
     * Liefert den Ziel-EV der letzten Messung.
     *
     * @return Ziel-EV
     */
    public double targetEv() {
        return targetEv;
    }

    /**
     * Liefert den adaptierten EV.
     *
     * @return aktueller EV
     */
    public double currentEv() {
        return currentEv;
    }

    /**
     * Liefert den Belichtungsfaktor, mit dem die HDR-Farbe multipliziert wird.
     *
     * @return {@code 2^(−EV)}
     */
    public double exposureMultiplier() {
        return Math.pow(2.0, -currentEv);
    }

    /**
     * Liefert die Adaptionsrate.
     *
     * @return {@code adaptSpeed} in {@code 1/s}
     */
    public double adaptSpeed() {
        return adaptSpeed;
    }
}
