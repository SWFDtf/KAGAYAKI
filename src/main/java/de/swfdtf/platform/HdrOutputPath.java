package de.swfdtf.platform;

/**
 * Ausgabepfad für erweiterte Helligkeit ({@code #5537}): scRGB unter Windows, EDR unter macOS, sonst SDR.
 *
 * <p>Die Klasse wählt den Pfad und begrenzt Helligkeitswerte auf den Headroom des Displays. Der Headroom ist das
 * Verhältnis von Spitzenhelligkeit zu SDR-Weiß; SDR-Weiß entspricht dem Wert {@code 1.0}. Der Pfad selbst wird vom
 * Plattform-Backend mit den Werten aus {@link #ceiling(Mode, float, float)} gespeist.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt einen Messwert über SDR-Weiß auf einem aktivierten HDR-Monitor. Diese
 * Klasse prüft nur Auswahl und Begrenzung rechnerisch, ohne Monitormessung.</p>
 */
public final class HdrOutputPath {

    /** Standard-SDR-Weiß in Nits laut Referenzmodell. */
    public static final float DEFAULT_SDR_WHITE_NITS = 203f;

    /** Ausgabemodus. */
    public enum Mode {
        /** Windows scRGB (lineare Werte über 1,0). */
        SCRGB_WINDOWS,
        /** macOS Extended Dynamic Range. */
        EDR_MACOS,
        /** Kein HDR, Werte bleiben im Bereich 0 bis 1. */
        SDR
    }

    private HdrOutputPath() {
    }

    /**
     * Wählt den Ausgabemodus aus Betriebssystem und HDR-Zustand des Displays.
     *
     * @param os        Betriebssystemfamilie des Hosts
     * @param hdrActive {@code true}, wenn das Display HDR aktiv hat
     * @return {@link Mode#SCRGB_WINDOWS}, {@link Mode#EDR_MACOS} oder {@link Mode#SDR}
     */
    public static Mode select(HostOs os, boolean hdrActive) {
        if (!hdrActive) {
            return Mode.SDR;
        }
        return switch (os) {
            case WINDOWS -> Mode.SCRGB_WINDOWS;
            case MACOS -> Mode.EDR_MACOS;
            case LINUX, OTHER -> Mode.SDR;
        };
    }

    /**
     * Headroom des Displays: Verhältnis von Spitzenhelligkeit zu SDR-Weiß, mindestens 1,0.
     *
     * @param peakNits    Spitzenhelligkeit des Displays in Nits, positiv
     * @param sdrWhiteNits SDR-Weiß in Nits, positiv
     * @return Headroom ab 1,0
     */
    public static float headroom(float peakNits, float sdrWhiteNits) {
        if (!(peakNits > 0f) || !(sdrWhiteNits > 0f)) {
            throw new IllegalArgumentException("Helligkeitswerte müssen positiv sein: " + peakNits + ", "
                    + sdrWhiteNits);
        }
        return Math.max(1f, peakNits / sdrWhiteNits);
    }

    /**
     * Obergrenze für Ausgabewerte im gewählten Modus.
     *
     * @param mode        Ausgabemodus
     * @param peakNits    Spitzenhelligkeit in Nits
     * @param sdrWhiteNits SDR-Weiß in Nits
     * @return {@link #headroom(float, float)} für HDR-Modi, sonst {@code 1.0}
     */
    public static float ceiling(Mode mode, float peakNits, float sdrWhiteNits) {
        return mode == Mode.SDR ? 1f : headroom(peakNits, sdrWhiteNits);
    }

    /**
     * Begrenzt einen linearen Ausgabewert auf {@code [0, ceiling]}; {@code NaN} wird zu 0.
     *
     * @param linear  linearer Wert, 1,0 entspricht SDR-Weiß
     * @param ceiling Obergrenze aus {@link #ceiling(Mode, float, float)}
     * @return geklemmter Wert
     */
    public static float clamp(float linear, float ceiling) {
        if (Float.isNaN(linear)) {
            return 0f;
        }
        return Math.max(0f, Math.min(ceiling, linear));
    }
}
