package de.swfdtf.audio;

/**
 * Flüstern dicht am Kopf ({@code #2173}): Laufzeit- und Pegelunterschied gleiten stufenlos mit dem Azimut, auch
 * hinter dem Kopf; Zischlaute werden angehoben. Azimut {@code 90} rechts, {@code 180} hinten, {@code 270} links.
 */
public final class WhisperProximity {

    private static final double MAX_ITD_SECONDS = 0.00066;

    private final float sampleRate;
    private final float[] ring = new float[256];
    private final PeakingEq sibilance;
    private final float[] one = new float[1];
    private int written;
    private double lateral;

    /**
     * Erzeugt das Preset.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public WhisperProximity(float sampleRate) {
        this.sampleRate = sampleRate;
        this.sibilance = new PeakingEq(sampleRate, 7000, 6, 1);
    }

    /**
     * Rendert einen Block; der Azimut gleitet über den Block zum Ziel.
     *
     * @param mono       Eingang
     * @param left       linkes Ohr
     * @param right      rechtes Ohr
     * @param frames     Anzahl Frames
     * @param azimuthDeg Zielrichtung
     */
    public void process(float[] mono, float[] left, float[] right, int frames, double azimuthDeg) {
        double target = Math.sin(Math.toRadians(azimuthDeg));
        double step = (target - lateral) / Math.max(1, frames);
        for (int i = 0; i < frames; i++) {
            one[0] = mono[i];
            sibilance.process(one, one, 1);
            ring[written & 255] = one[0];
            lateral += step;
            double itd = MAX_ITD_SECONDS * sampleRate * lateral;
            left[i] = (float) (delayed(Math.max(0, itd)) * (1 - 0.35 * Math.max(0, lateral)));
            right[i] = (float) (delayed(Math.max(0, -itd)) * (1 - 0.35 * Math.max(0, -lateral)));
            written++;
        }
    }

    private float delayed(double delay) {
        int whole = (int) delay;
        float a = ring[written - whole & 255];
        float b = ring[written - whole - 1 & 255];
        return (float) (a + (b - a) * (delay - whole));
    }
}
