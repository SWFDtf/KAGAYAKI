package de.swfdtf.graphics;

/**
 * Additive Idle-Pose-Schicht für Atmung, Blinzeln und Kopfmikrobewegungen ({@code #1183}).
 *
 * <p>Die Schicht addiert ihre Offsets auf ein Pose-Array und überschreibt nichts: Bei Gewicht {@code 0} bleibt die
 * Basispose bitgenau unverändert. Die Atmung ist eine periodische Sinuswelle mit fester Periode; die Kopfbewegung
 * nutzt eine deterministische, glatt interpolierte Wertrauschfunktion als Perlin-artigen Offset. Das Blinzeln ist ein
 * kurzer periodischer Impuls mit fester Frequenz.
 */
public final class IdleMicroMotion {

    /** Periode der Atmung in Sekunden. */
    public static final double BREATH_PERIOD = 4.0;
    /** Abstand der Blinzelimpulse in Sekunden. */
    public static final double BLINK_INTERVAL = 3.5;
    /** Dauer eines Blinzelimpulses in Sekunden. */
    public static final double BLINK_DURATION = 0.15;

    private static final double HEAD_AMPLITUDE = 0.02;
    private static final double HEAD_NOISE_SPEED = 0.4;

    private final int chestChannel;
    private final int headChannel;
    private final int blinkChannel;
    private final double breathAmplitude;

    /**
     * Erzeugt die Idle-Schicht für drei Pose-Kanäle.
     *
     * @param chestChannel Index des Brustkorb-Kanals im Pose-Array
     * @param headChannel Index des Kopf-Kanals im Pose-Array
     * @param blinkChannel Index des Blinz-Kanals im Pose-Array
     * @param breathAmplitude Amplitude der Atmung, nicht negativ
     * @throws IllegalArgumentException bei negativen Kanalindizes oder Amplitude
     */
    public IdleMicroMotion(int chestChannel, int headChannel, int blinkChannel, double breathAmplitude) {
        if (chestChannel < 0 || headChannel < 0 || blinkChannel < 0 || breathAmplitude < 0.0) {
            throw new IllegalArgumentException("Ungültige Kanäle oder Amplitude");
        }
        this.chestChannel = chestChannel;
        this.headChannel = headChannel;
        this.blinkChannel = blinkChannel;
        this.breathAmplitude = breathAmplitude;
    }

    /**
     * Addiert die Idle-Offsets gewichtet auf das Pose-Array.
     *
     * @param pose Pose-Array, wird additiv verändert
     * @param timeSeconds Zeit in Sekunden
     * @param weight Gewicht in {@code [0, 1]}, wird begrenzt
     */
    public void apply(float[] pose, double timeSeconds, float weight) {
        double w = Math.min(1.0, Math.max(0.0, weight));
        if (w == 0.0) {
            return;
        }
        pose[chestChannel] += (float) (w * breathOffset(timeSeconds));
        pose[headChannel] += (float) (w * headOffset(timeSeconds));
        pose[blinkChannel] += (float) (w * blinkOffset(timeSeconds));
    }

    /**
     * Liefert den Atem-Offset des Brustkorbs.
     *
     * @param timeSeconds Zeit in Sekunden
     * @return Offset mit Periode {@link #BREATH_PERIOD}
     */
    public double breathOffset(double timeSeconds) {
        return breathAmplitude * Math.sin(2.0 * Math.PI * timeSeconds / BREATH_PERIOD);
    }

    /**
     * Liefert den Blinz-Offset: ein kurzer negativer Halbsinus-Impuls alle {@link #BLINK_INTERVAL} Sekunden.
     *
     * @param timeSeconds Zeit in Sekunden
     * @return Offset in {@code [-1, 0]}
     */
    public double blinkOffset(double timeSeconds) {
        double phase = timeSeconds % BLINK_INTERVAL;
        if (phase < 0.0) {
            phase += BLINK_INTERVAL;
        }
        if (phase >= BLINK_DURATION) {
            return 0.0;
        }
        return -Math.sin(Math.PI * phase / BLINK_DURATION);
    }

    /**
     * Liefert den Kopf-Offset als glatt interpolierte Wertrauschfunktion.
     *
     * @param timeSeconds Zeit in Sekunden
     * @return Offset im Bereich {@code [-HEAD_AMPLITUDE, HEAD_AMPLITUDE]}
     */
    public double headOffset(double timeSeconds) {
        double t = timeSeconds * HEAD_NOISE_SPEED;
        double i0 = Math.floor(t);
        double frac = t - i0;
        double s = frac * frac * (3.0 - 2.0 * frac);
        double v0 = hash(i0);
        double v1 = hash(i0 + 1.0);
        return HEAD_AMPLITUDE * (v0 + (v1 - v0) * s);
    }

    private static double hash(double n) {
        double v = Math.sin(n * 12.9898 + 78.233) * 43758.5453;
        return (v - Math.floor(v)) * 2.0 - 1.0;
    }
}
