package de.swfdtf.audio;

/**
 * Amplitudenpanning auf 7.1.4 ({@code #2126}): paarweises VBAP auf dem Ohr- und dem Deckenring, dazwischen nach
 * Höhe überblendet. Kanalreihenfolge: L, R, C, LFE, Lss, Rss, Lrs, Rrs, Ltf, Rtf, Ltr, Rtr.
 */
public final class SurroundPanner {

    /** Zahl der Ausgangskanäle. */
    public static final int CHANNELS = 12;

    private static final double[] EAR_AZIMUTH = {-135, -90, -30, 0, 30, 90, 135};
    private static final int[] EAR_CHANNEL = {6, 4, 0, 2, 1, 5, 7};
    private static final double[] TOP_AZIMUTH = {-135, -45, 45, 135};
    private static final int[] TOP_CHANNEL = {10, 8, 9, 11};
    private static final double TOP_ELEVATION = 45;

    private SurroundPanner() {
    }

    /**
     * Pegel je Kanal für eine Richtung; die Leistung bleibt konstant.
     *
     * @param azimuth   Grad, {@code 0} vorn, positiv rechts
     * @param elevation Grad, {@code 0} Ohrhöhe, {@code 90} über dem Kopf
     * @return {@value #CHANNELS} lineare Faktoren
     */
    public static float[] gains(double azimuth, double elevation) {
        float[] gains = new float[CHANNELS];
        double height = Math.clamp(elevation / TOP_ELEVATION, 0, 1);
        double overhead = Math.clamp((elevation - TOP_ELEVATION) / (90 - TOP_ELEVATION), 0, 1);
        ring(gains, EAR_AZIMUTH, EAR_CHANNEL, azimuth, Math.cos(height * Math.PI / 2));
        float[] top = new float[CHANNELS];
        ring(top, TOP_AZIMUTH, TOP_CHANNEL, azimuth, 1);
        double power = 0;
        for (int channel : TOP_CHANNEL) {
            // Senkrecht darüber spielen alle vier Deckenkanäle gleich laut.
            top[channel] = (float) Math.sqrt((1 - overhead) * top[channel] * top[channel] + overhead * 0.25);
            power += top[channel] * top[channel];
        }
        for (int channel : TOP_CHANNEL) {
            gains[channel] = (float) (top[channel] / Math.sqrt(power) * Math.sin(height * Math.PI / 2));
        }
        return gains;
    }

    private static void ring(float[] gains, double[] speakers, int[] channels, double azimuth, double level) {
        double wrapped = ((azimuth - speakers[0]) % 360 + 360) % 360 + speakers[0];
        for (int i = 0; i < speakers.length; i++) {
            double from = speakers[i];
            double to = i + 1 < speakers.length ? speakers[i + 1] : speakers[0] + 360;
            if (wrapped >= from && wrapped <= to) {
                double a = Math.sin(Math.toRadians(to - wrapped));
                double b = Math.sin(Math.toRadians(wrapped - from));
                double norm = Math.hypot(a, b);
                gains[channels[i]] = (float) (level * a / norm);
                gains[channels[(i + 1) % speakers.length]] = (float) (level * b / norm);
                return;
            }
        }
    }
}
