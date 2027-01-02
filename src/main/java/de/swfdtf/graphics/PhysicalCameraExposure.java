package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Physikalische Kamera-Belichtung nach ISO 2720 / photometrischen Einheiten ({@code #4702}).
 *
 * <p>Berechnet den Belichtungswert {@code EV100} aus Blendenzahl ({@code f/N}), Verschlusszeit ({@code s}) und
 * Empfindlichkeit ({@code ISO}), rechnet Lichtstärken und Beleuchtungsstärken zwischen Lumen, Candela, Lux und
 * Leuchtdichte ({@code cd/m^2}) um und skaliert lineare Szenen-Leuchtdichten in belichtete Kamerawerte.</p>
 *
 * <p>Im Standard-Kalibrierungsmodus {@link CalibrationMode#STANDARD_INCIDENT} entspricht die Belichtung
 * {@code 1 / 2^EV100} (Einfallslicht-Konstante {@code C = 100 * pi ≈ 314,16 lx·s} nach ISO 2720). Damit ergibt
 * direktes Sonnenlicht mit {@code 100 000 Lux} auf einer diffusen 18-%-Referenz-Graukarte bei {@code EV100 = 15}
 * (Sunny-16-Regel) eine korrekt belichtete Graukarte nahe {@code 0,18} linear.</p>
 */
public final class PhysicalCameraExposure {

    /** Standard-Reflexionsgrad einer fotografischen 18-%-Referenz-Graukarte. */
    public static final double MIDDLE_GREY_ALBEDO = 0.18;
    /** Typische Beleuchtungsstärke direkten Sonnenlichts in Lux. */
    public static final double SUNLIGHT_LUX = 100_000.0;

    private static final double LOG2 = Math.log(2.0);

    /**
     * Kalibrierungsmodus der Kamera-Belichtungsformel.
     */
    public enum CalibrationMode {
        /**
         * Einfallslicht-Kalibrierung nach ISO 2720 ({@code C = 100 * pi}, {@code L_max = 1.0 * 2^EV100}):
         * 100 000 Lux Sonnenlicht auf 18-%-Graukarte bei EV 15 belichten auf ~18 % linear.
         */
        STANDARD_INCIDENT(1.0),
        /**
         * Saturation-Based-Speed-Kalibrierung (SBS / Frostbite, {@code q = 0.65}, {@code L_max = 1.2 * 2^EV100}).
         */
        SBS_FROSTBITE(1.2);

        private final double luminanceScale;

        CalibrationMode(double luminanceScale) {
            this.luminanceScale = luminanceScale;
        }

        /**
         * Liefert den Kalibrierungsfaktor für die maximale Sensor-Leuchtdichte.
         *
         * @return Faktor vor {@code 2^EV100}
         */
        public double luminanceScale() {
            return luminanceScale;
        }
    }

    /**
     * Physikalische Kameraparameter zur Berechnung der Belichtung.
     *
     * @param apertureFNumber Blendenzahl {@code N} (z. B. {@code 16.0} für {@code f/16}, {@code > 0})
     * @param shutterSeconds  Belichtungszeit in Sekunden (z. B. {@code 1.0 / 125.0}, {@code > 0})
     * @param iso             ISO-Empfindlichkeit (z. B. {@code 100.0}, {@code > 0})
     */
    public record CameraSettings(double apertureFNumber, double shutterSeconds, double iso) {
        /** Validiert positive, endliche Kameraparameter. */
        public CameraSettings {
            requirePositiveFinite("apertureFNumber", apertureFNumber);
            requirePositiveFinite("shutterSeconds", shutterSeconds);
            requirePositiveFinite("iso", iso);
        }

        /**
         * Liefert die klassische Sunny-16-Einstellung ({@code f/16}, {@code 1/125 s}, {@code ISO 100}).
         *
         * @return Sunny-16-Kameraeinstellungen
         */
        public static CameraSettings sunny16() {
            return new CameraSettings(16.0, 1.0 / 125.0, 100.0);
        }

        /**
         * Liefert eine exakte EV15-Einstellung ({@code f/16}, {@code 1/128 s}, {@code ISO 100}).
         *
         * @return EV15-Kameraeinstellungen
         */
        public static CameraSettings ev15() {
            return new CameraSettings(16.0, 1.0 / 128.0, 100.0);
        }
    }

    private final CalibrationMode mode;

    /**
     * Erzeugt eine Belichtungsinstanz mit {@link CalibrationMode#STANDARD_INCIDENT}.
     */
    public PhysicalCameraExposure() {
        this(CalibrationMode.STANDARD_INCIDENT);
    }

    /**
     * Erzeugt eine Belichtungsinstanz mit dem angegebenen Kalibrierungsmodus.
     *
     * @param mode Kalibrierungsmodus
     */
    public PhysicalCameraExposure(CalibrationMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    /**
     * Liefert den aktiven Kalibrierungsmodus.
     *
     * @return Kalibrierungsmodus
     */
    public CalibrationMode mode() {
        return mode;
    }

    /**
     * Berechnet {@code EV100} aus Blende, Verschlusszeit und ISO:
     * {@code log2((N^2 / t) * (100 / ISO))}.
     *
     * @param apertureFNumber Blendenzahl {@code N > 0}
     * @param shutterSeconds  Belichtungszeit in Sekunden {@code > 0}
     * @param iso             ISO-Empfindlichkeit {@code > 0}
     * @return Belichtungswert {@code EV100}
     */
    public static double computeEv100(double apertureFNumber, double shutterSeconds, double iso) {
        requirePositiveFinite("apertureFNumber", apertureFNumber);
        requirePositiveFinite("shutterSeconds", shutterSeconds);
        requirePositiveFinite("iso", iso);
        return log2((apertureFNumber * apertureFNumber) / shutterSeconds * (100.0 / iso));
    }

    /**
     * Berechnet {@code EV100} aus den übergebenen Kameraeinstellungen.
     *
     * @param settings Kameraparameter
     * @return Belichtungswert {@code EV100}
     */
    public static double computeEv100(CameraSettings settings) {
        Objects.requireNonNull(settings, "settings");
        return computeEv100(settings.apertureFNumber(), settings.shutterSeconds(), settings.iso());
    }

    /**
     * Berechnet die benötigte {@code EV100}-Stufe für eine gegebene mittlere Szenen-Leuchtdichte
     * (Auto-Exposure), sodass diese Leuchtdichte auf {@code targetMiddleGrey} abgebildet wird.
     *
     * @param averageLuminanceNits mittlere Leuchtdichte in {@code cd/m^2} ({@code > 0})
     * @param targetMiddleGrey     Ziel-Grauwert linear (z. B. {@code 0.18}, {@code > 0})
     * @return passender {@code EV100}-Wert
     */
    public double computeEv100FromLuminance(double averageLuminanceNits, double targetMiddleGrey) {
        requirePositiveFinite("averageLuminanceNits", averageLuminanceNits);
        requirePositiveFinite("targetMiddleGrey", targetMiddleGrey);
        return log2(averageLuminanceNits / (mode.luminanceScale() * targetMiddleGrey));
    }

    /**
     * Berechnet die maximale Leuchtdichte {@code L_max} in {@code cd/m^2}, die bei {@code ev100} auf
     * {@code 1.0} linear abgebildet wird.
     *
     * @param ev100 Belichtungswert
     * @return {@code L_max} in {@code cd/m^2}
     */
    public double maxLuminanceNits(double ev100) {
        requireFinite("ev100", ev100);
        return mode.luminanceScale() * Math.pow(2.0, ev100);
    }

    /**
     * Berechnet den linearen Belichtungsfaktor {@code 1 / L_max(ev100)}.
     *
     * @param ev100 Belichtungswert
     * @return Multiplikator für lineare Szenen-Leuchtdichte ({@code cd/m^2})
     */
    public double exposureFactor(double ev100) {
        return 1.0 / maxLuminanceNits(ev100);
    }

    /**
     * Berechnet den linearen Belichtungsfaktor aus den Kameraeinstellungen.
     *
     * @param settings Kameraparameter
     * @return Multiplikator für lineare Szenen-Leuchtdichte
     */
    public double exposureFactor(CameraSettings settings) {
        return exposureFactor(computeEv100(settings));
    }

    /**
     * Belichtet eine lineare Leuchtdichte (in {@code cd/m^2}) mit dem angegebenen {@code EV100}-Wert.
     *
     * @param luminanceNits Leuchtdichte in {@code cd/m^2} ({@code >= 0})
     * @param ev100         Belichtungswert
     * @return belichteter linearer Pixelwert
     */
    public double exposeLuminance(double luminanceNits, double ev100) {
        if (!Double.isFinite(luminanceNits) || luminanceNits < 0.0) {
            throw new IllegalArgumentException("luminanceNits muss endlich und >= 0 sein: " + luminanceNits);
        }
        return luminanceNits * exposureFactor(ev100);
    }

    /**
     * Belichtet eine lineare RGB-Strahldichte mit dem angegebenen {@code EV100}-Wert.
     *
     * @param r     Rotkanal in {@code cd/m^2}
     * @param g     Grünkanal in {@code cd/m^2}
     * @param b     Blaukanal in {@code cd/m^2}
     * @param ev100 Belichtungswert
     * @return belichtetes lineares RGB-Tripel
     */
    public float[] exposeRgb(float r, float g, float b, double ev100) {
        double factor = exposureFactor(ev100);
        return new float[]{(float) (r * factor), (float) (g * factor), (float) (b * factor)};
    }

    /**
     * Berechnet die reflektierte Leuchtdichte ({@code cd/m^2}) einer ideal diffusen Lambert-Oberfläche unter
     * gerichtetem Licht mit Beleuchtungsstärke {@code lux}: {@code L = lux * diffuseAlbedo * cosTheta / pi}.
     *
     * @param illuminanceLux Beleuchtungsstärke in Lux ({@code >= 0})
     * @param diffuseAlbedo  diffuser Reflexionsgrad in {@code [0, 1]}
     * @param cosTheta       Kosinus des Einfallswinkels {@code max(0, N·L)} in {@code [0, 1]}
     * @return reflektierte Leuchtdichte in {@code cd/m^2} (Nits)
     */
    public static double directionalIlluminanceToLuminance(
            double illuminanceLux,
            double diffuseAlbedo,
            double cosTheta
    ) {
        if (!Double.isFinite(illuminanceLux) || illuminanceLux < 0.0) {
            throw new IllegalArgumentException("illuminanceLux muss >= 0 sein: " + illuminanceLux);
        }
        if (!Double.isFinite(diffuseAlbedo) || diffuseAlbedo < 0.0 || diffuseAlbedo > 1.0) {
            throw new IllegalArgumentException("diffuseAlbedo muss in [0, 1] liegen: " + diffuseAlbedo);
        }
        if (!Double.isFinite(cosTheta) || cosTheta < 0.0 || cosTheta > 1.0) {
            throw new IllegalArgumentException("cosTheta muss in [0, 1] liegen: " + cosTheta);
        }
        return illuminanceLux * diffuseAlbedo * cosTheta / Math.PI;
    }

    /**
     * Rechnet den Lichtstrom eines isotropen Punktlichts (Lumen) in Lichtstärke (Candela) um:
     * {@code I = Phi / (4 * pi)}.
     *
     * @param lumens Lichtstrom in Lumen ({@code >= 0})
     * @return Lichtstärke in Candela
     */
    public static double lumensToCandela(double lumens) {
        if (!Double.isFinite(lumens) || lumens < 0.0) {
            throw new IllegalArgumentException("lumens muss >= 0 sein: " + lumens);
        }
        return lumens / (4.0 * Math.PI);
    }

    /**
     * Rechnet den Lichtstrom eines Spotlights (Lumen) mit halbem Öffnungswinkel in Lichtstärke (Candela) um:
     * {@code I = Phi / (2 * pi * (1 - cos(theta)))}.
     *
     * @param lumens            Lichtstrom in Lumen ({@code >= 0})
     * @param outerHalfAngleRad halber äußerer Kegelwinkel im Bogenmaß in {@code (0, pi]}
     * @return Lichtstärke in Candela
     */
    public static double spotLumensToCandela(double lumens, double outerHalfAngleRad) {
        if (!Double.isFinite(lumens) || lumens < 0.0) {
            throw new IllegalArgumentException("lumens muss >= 0 sein: " + lumens);
        }
        if (!Double.isFinite(outerHalfAngleRad) || outerHalfAngleRad <= 0.0 || outerHalfAngleRad > Math.PI) {
            throw new IllegalArgumentException("outerHalfAngleRad muss in (0, pi] liegen: " + outerHalfAngleRad);
        }
        double solidAngle = 2.0 * Math.PI * (1.0 - Math.cos(outerHalfAngleRad));
        return lumens / solidAngle;
    }

    /**
     * Berechnet die Beleuchtungsstärke (Lux) aus einer Lichtstärke (Candela) nach dem quadratischen
     * Abstandsgesetz: {@code E = I / d^2}.
     *
     * @param candela        Lichtstärke in Candela ({@code >= 0})
     * @param distanceMeters Abstand in Metern ({@code > 0})
     * @return Beleuchtungsstärke in Lux
     */
    public static double candelaToIlluminance(double candela, double distanceMeters) {
        if (!Double.isFinite(candela) || candela < 0.0) {
            throw new IllegalArgumentException("candela muss >= 0 sein: " + candela);
        }
        requirePositiveFinite("distanceMeters", distanceMeters);
        return candela / (distanceMeters * distanceMeters);
    }

    /**
     * Wandelt einen linearen Intensitätswert in sRGB um (IEC 61966-2-1).
     *
     * @param linear linearer Wert (auf {@code [0, 1]} begrenzt)
     * @return sRGB-Wert in {@code [0, 1]}
     */
    public static double linearToSrgb(double linear) {
        double c = Math.max(0.0, Math.min(1.0, linear));
        if (c <= 0.0031308) {
            return 12.92 * c;
        }
        return 1.055 * Math.pow(c, 1.0 / 2.4) - 0.055;
    }

    private static double log2(double value) {
        return Math.log(value) / LOG2;
    }

    private static void requireFinite(String name, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " muss endlich sein: " + value);
        }
    }

    private static void requirePositiveFinite(String name, double value) {
        if (!Double.isFinite(value) || value <= 0.0) {
            throw new IllegalArgumentException(name + " muss endlich und > 0 sein: " + value);
        }
    }
}
