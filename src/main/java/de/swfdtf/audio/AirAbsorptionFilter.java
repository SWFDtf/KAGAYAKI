package de.swfdtf.audio;

/**
 * Distanzabhängige Luftabsorption ({@code #2034}) nach ISO 9613-1: berechnet den Absorptionskoeffizienten in
 * dB/m aus Frequenz, Temperatur, relativer Luftfeuchte und Druck und setzt ihn als Tiefpass um, dessen
 * Cutoff dort liegt, wo die Gesamtdämpfung über die Distanz 3 dB beträgt.
 */
public final class AirAbsorptionFilter {

    private static final double REFERENCE_KPA = 101.325;
    private static final double REFERENCE_TEMPERATURE_K = 293.15;
    private static final double TRIPLE_POINT_K = 273.16;
    private static final double CUTOFF_LOSS_DB = 3.0103;

    private final float sampleRate;
    private final double temperatureC;
    private final double humidityPercent;
    private final double pressureKpa;
    private final StateVariableFilter lowpass;

    /**
     * Erzeugt den Filter für Standarddruck.
     *
     * @param sampleRate      Abtastrate in Hz
     * @param temperatureC    Lufttemperatur in °C
     * @param humidityPercent relative Luftfeuchte in % (0–100)
     */
    public AirAbsorptionFilter(float sampleRate, double temperatureC, double humidityPercent) {
        this.sampleRate = sampleRate;
        this.temperatureC = temperatureC;
        this.humidityPercent = humidityPercent;
        this.pressureKpa = REFERENCE_KPA;
        this.lowpass = new StateVariableFilter(sampleRate, StateVariableFilter.Mode.LOWPASS,
                StateVariableFilter.Slope.DB_12, 0.45f * sampleRate, 0.7071f, 0f);
    }

    /**
     * Absorptionskoeffizient reiner Töne nach ISO 9613-1.
     *
     * @param frequencyHz     Frequenz in Hz
     * @param temperatureC    Temperatur in °C
     * @param humidityPercent relative Luftfeuchte in %
     * @param pressureKpa     Luftdruck in kPa
     * @return Absorption in dB pro Meter
     */
    public static double absorptionDbPerMeter(double frequencyHz, double temperatureC, double humidityPercent,
                                              double pressureKpa) {
        double t = temperatureC + 273.15;
        double pr = pressureKpa / REFERENCE_KPA;
        double c = -6.8346 * Math.pow(TRIPLE_POINT_K / t, 1.261) + 4.6151;
        double h = humidityPercent * Math.pow(10.0, c) / pr;
        double tr = t / REFERENCE_TEMPERATURE_K;
        double frO = pr * (24.0 + 4.04e4 * h * (0.02 + h) / (0.391 + h));
        double frN = pr * Math.pow(tr, -0.5) * (9.0 + 280.0 * h * Math.exp(-4.170 * (Math.pow(tr, -1.0 / 3.0) - 1.0)));
        double f2 = frequencyHz * frequencyHz;
        return 8.686 * f2 * (1.84e-11 / pr * Math.sqrt(tr)
                + Math.pow(tr, -2.5) * (0.01275 * Math.exp(-2239.1 / t) / (frO + f2 / frO)
                + 0.1068 * Math.exp(-3352.0 / t) / (frN + f2 / frN)));
    }

    /**
     * Berechnet den 3-dB-Cutoff für eine Distanz.
     *
     * @param distanceM Distanz in m
     * @return Cutoff in Hz (höchstens 0,45·fs)
     */
    public double cutoffForDistance(double distanceM) {
        double hi = 0.45 * sampleRate;
        if (distanceM <= 0.0
                || absorptionDbPerMeter(hi, temperatureC, humidityPercent, pressureKpa) * distanceM < CUTOFF_LOSS_DB) {
            return hi;
        }
        double lo = 20.0;
        for (int i = 0; i < 40; i++) {
            double mid = 0.5 * (lo + hi);
            if (absorptionDbPerMeter(mid, temperatureC, humidityPercent, pressureKpa) * distanceM < CUTOFF_LOSS_DB) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return 0.5 * (lo + hi);
    }

    /**
     * Setzt die Quelldistanz; der Cutoff gleitet geglättet auf den neuen Wert.
     *
     * @param distanceM Distanz in m
     */
    public void setDistance(double distanceM) {
        lowpass.setFrequency((float) cutoffForDistance(distanceM));
    }

    /**
     * Setzt die Quelldistanz ohne Glättung.
     *
     * @param distanceM Distanz in m
     */
    public void jumpToDistance(double distanceM) {
        lowpass.jumpToFrequency((float) cutoffForDistance(distanceM));
    }

    /**
     * Filtert einen Block (Ein- und Ausgabe dürfen identisch sein).
     *
     * @param input  Eingang
     * @param output Ausgang
     * @param frames Anzahl Frames
     */
    public void process(float[] input, float[] output, int frames) {
        lowpass.process(input, output, frames);
    }
}
