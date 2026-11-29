package de.swfdtf.audio;

import java.util.Objects;

/**
 * Frequenzabhängige Material-Transmissionskurve für die Audio-Okklusion ({@code #2026}).
 *
 * <p>Die Schalldämmmaße (Transmission Loss, dB) gelten für die Referenzdicke und die Oktavbänder
 * {@link #BAND_CENTERS_HZ}. Andere Dicken werden über das Massengesetz ({@code +20·log10(d/d_ref)})
 * skaliert. Die Presets sind typische Laborwerte (Größenordnung nach gängigen Bauakustik-Tabellen).</p>
 *
 * @param name                Materialname
 * @param transmissionLossDb  Dämmmaß pro Oktavband bei Referenzdicke (7 Werte)
 * @param referenceThicknessM Referenzdicke in Metern
 */
public record AcousticMaterial(String name, double[] transmissionLossDb, double referenceThicknessM) {

    /** Oktavband-Mittenfrequenzen in Hz. */
    private static final double[] BANDS = {125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0};

    /** Oktavband-Mittenfrequenzen in Hz (Kopie). */
    public static final double[] BAND_CENTERS_HZ = BANDS.clone();

    /** 30-cm-Natursteinwand. */
    public static final AcousticMaterial STONE_WALL = new AcousticMaterial("stone_wall",
            new double[] {42, 48, 54, 60, 66, 70, 72}, 0.30);
    /** Dünne Holztür (4 cm). */
    public static final AcousticMaterial WOOD_DOOR = new AcousticMaterial("wood_door",
            new double[] {18, 21, 24, 27, 29, 31, 32}, 0.04);
    /** 20-cm-Betonwand. */
    public static final AcousticMaterial CONCRETE = new AcousticMaterial("concrete",
            new double[] {40, 44, 50, 57, 63, 67, 70}, 0.20);
    /** 6-mm-Glasscheibe (mit Koinzidenzeinbruch bei 4 kHz). */
    public static final AcousticMaterial GLASS = new AcousticMaterial("glass",
            new double[] {18, 23, 28, 32, 33, 30, 35}, 0.006);
    /** 12,5-mm-Gipskartonplatte. */
    public static final AcousticMaterial DRYWALL = new AcousticMaterial("drywall",
            new double[] {15, 22, 30, 36, 40, 36, 42}, 0.0125);

    /**
     * Validiert und kopiert die Kurve.
     */
    public AcousticMaterial {
        Objects.requireNonNull(name, "name must not be null");
        if (transmissionLossDb == null || transmissionLossDb.length != BANDS.length) {
            throw new IllegalArgumentException("transmissionLossDb needs " + BANDS.length + " octave bands");
        }
        if (!(referenceThicknessM > 0.0)) {
            throw new IllegalArgumentException("referenceThicknessM must be > 0");
        }
        transmissionLossDb = transmissionLossDb.clone();
    }

    /**
     * Liefert eine Kopie der Dämmkurve.
     *
     * @return Dämmmaße pro Band
     */
    @Override
    public double[] transmissionLossDb() {
        return transmissionLossDb.clone();
    }

    /**
     * Anzahl der Oktavbänder.
     *
     * @return Bandzahl
     */
    public static int bandCount() {
        return BANDS.length;
    }

    /**
     * Mittenfrequenz eines Bandes.
     *
     * @param band Bandindex
     * @return Frequenz in Hz
     */
    public static double bandCenterHz(int band) {
        return BANDS[band];
    }

    /**
     * Dämmmaß eines Bandes bei gegebener Dicke (Massengesetz-Skalierung, nie negativ).
     *
     * @param band       Bandindex
     * @param thicknessM durchstrahlte Dicke in Metern
     * @return Dämmmaß in dB
     */
    public double transmissionLossDb(int band, double thicknessM) {
        if (!(thicknessM > 0.0)) {
            return 0.0;
        }
        return Math.max(0.0, transmissionLossDb[band] + 20.0 * Math.log10(thicknessM / referenceThicknessM));
    }
}
