package de.swfdtf.graphics;

/**
 * Physikalische Kameraparameter (ISO, Verschlusszeit, Blende) als Belichtungsfaktor und Bewegungsunschärfe
 * ({@code #1740}).
 *
 * <p>Der Lichtwert {@code EV100 = log2(N² / t) - log2(ISO / 100)} bestimmt die Belichtung. Die Verschlusszeit
 * {@code t} geht zweifach ein: als Lichtmenge pro Frame (Frame-Luminanz proportional zu {@code t}) und als Länge
 * der Bewegungsunschärfe (proportional zu {@code t}). Halbiert man {@code t}, halbieren sich beide Werte exakt.
 * Die Blende {@code N} wirkt über {@code N²} auf die Belichtung. Ein Unschärfekreis (CoC) für Tiefenschärfe ist
 * hier nicht enthalten.
 */
public final class PhysicalCameraExposure {

    /** Konstante des Belichtungsfaktors nach Lagarde und de Rousiers (2014): {@code 1 / (1,2 · 2^EV100)}. */
    private static final double EXPOSURE_CONSTANT = 1.2;

    private final double iso;
    private final double shutterSeconds;
    private final double aperture;

    /**
     * Erzeugt eine Kameraeinstellung.
     *
     * @param iso            ISO-Empfindlichkeit, größer 0
     * @param shutterSeconds Verschlusszeit in Sekunden, größer 0
     * @param aperture       Blendenzahl N, größer 0
     * @throws IllegalArgumentException bei nicht positiven Werten
     */
    public PhysicalCameraExposure(double iso, double shutterSeconds, double aperture) {
        this.iso = requirePositive(iso, "iso");
        this.shutterSeconds = requirePositive(shutterSeconds, "shutterSeconds");
        this.aperture = requirePositive(aperture, "aperture");
    }

    /**
     * Lichtwert bei ISO 100.
     *
     * @return {@code EV100}
     */
    public double ev100() {
        return Math.log(aperture * aperture / shutterSeconds) / Math.log(2.0)
                - Math.log(iso / 100.0) / Math.log(2.0);
    }

    /**
     * Multiplikator für die Szenenluminanz. Er ist {@code 1 / (1,2 · 2^EV100)}, umgeschrieben als
     * {@code t · ISO / (120 · N²)}, damit die Verschlusszeit exakt linear eingeht.
     *
     * @return Belichtungsmultiplikator
     */
    public double exposureMultiplier() {
        return shutterSeconds * iso / (EXPOSURE_CONSTANT * 100.0 * aperture * aperture);
    }

    /**
     * Frame-Luminanz einer Szene mit der Luminanz {@code sceneLuminance}.
     *
     * @param sceneLuminance Szenenluminanz vor der Belichtung, größer oder gleich 0
     * @return belichtete Luminanz
     */
    public double frameLuminance(double sceneLuminance) {
        return sceneLuminance * exposureMultiplier();
    }

    /**
     * Länge der Bewegungsunschärfe in Pixeln, die ein Objekt mit der angegebenen Geschwindigkeit überstreicht.
     *
     * @param velocityPxPerSecond Geschwindigkeit im Bild in Pixeln pro Sekunde
     * @return Unschärfelänge in Pixeln
     */
    public double motionBlurLengthPx(double velocityPxPerSecond) {
        return velocityPxPerSecond * shutterSeconds;
    }

    /**
     * Verschlusszeit in Sekunden.
     *
     * @return Verschlusszeit
     */
    public double shutterSeconds() {
        return shutterSeconds;
    }

    private static double requirePositive(double value, String name) {
        if (!(value > 0.0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " muss endlich und > 0 sein: " + value);
        }
        return value;
    }
}
