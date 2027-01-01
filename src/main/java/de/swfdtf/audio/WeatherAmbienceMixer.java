package de.swfdtf.audio;

/**
 * Pegel der Wetterschichten ({@code #2137}) aus Niederschlag, Wind und Überdachung, mit gleitenden Übergängen.
 */
public final class WeatherAmbienceMixer {

    private static final double SMOOTHING_SECONDS = 0.5;

    private double rain;
    private double wind;
    private double indoors;
    private double targetRain;
    private double targetWind;
    private double targetIndoors;

    /**
     * Pegel der Schichten, je {@code 0..1}.
     *
     * @param rainOutside     Regen im Freien
     * @param rainOnRoof      gedämpftes Prasseln auf dem Dach
     * @param wind            Wind
     * @param outsideCutoffHz Tiefpass für alles, was von draußen kommt
     */
    public record Levels(float rainOutside, float rainOnRoof, float wind, float outsideCutoffHz) {
    }

    /** Erzeugt einen Mischer für trockenes, windstilles Wetter. */
    public WeatherAmbienceMixer() {
    }

    /**
     * Setzt das Wetter.
     *
     * @param millimetresPerHour Niederschlag, ab 20 voll
     * @param metresPerSecond    Windgeschwindigkeit, ab 25 voll
     * @param cover              {@code 0} im Freien bis {@code 1} unter festem Dach
     */
    public void setWeather(double millimetresPerHour, double metresPerSecond, double cover) {
        targetRain = Math.clamp(millimetresPerHour / 20, 0, 1);
        targetWind = Math.clamp(metresPerSecond / 25, 0, 1);
        targetIndoors = Math.clamp(cover, 0, 1);
    }

    /**
     * Rückt die Überblendung vor.
     *
     * @param seconds vergangene Zeit
     * @return aktuelle Pegel
     */
    public Levels update(double seconds) {
        double k = 1 - Math.exp(-seconds / SMOOTHING_SECONDS);
        rain += (targetRain - rain) * k;
        wind += (targetWind - wind) * k;
        indoors += (targetIndoors - indoors) * k;
        double outside = Math.cos(indoors * Math.PI / 2);
        double roof = Math.sin(indoors * Math.PI / 2);
        return new Levels((float) (rain * outside), (float) (0.6 * rain * roof),
                (float) (wind * (1 - 0.7 * indoors)), (float) (20_000 * Math.pow(800.0 / 20_000, indoors)));
    }
}
