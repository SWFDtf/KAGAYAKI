package de.swfdtf.audio;

import java.util.SplittableRandom;

/**
 * Analoges Sendersuchen ({@code #2187}): zwischen Sendern Rauschen, knapp daneben ein Überlagerungspfeifen, auf dem
 * Sender klar.
 */
public final class RadioTuner {

    private static final double CAPTURE_MHZ = 0.6;

    private final float sampleRate;
    private final SplittableRandom random = new SplittableRandom(3);
    private long time;
    private double whistlePhase;

    /**
     * Erzeugt den Empfänger.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public RadioTuner(float sampleRate) {
        this.sampleRate = sampleRate;
    }

    /**
     * Empfangsstärke eines Senders.
     *
     * @param tunedMhz   eingestellt
     * @param stationMhz Sender
     * @return {@code 0..1}
     */
    public static double reception(double tunedMhz, double stationMhz) {
        double t = Math.clamp(1 - Math.abs(tunedMhz - stationMhz) / CAPTURE_MHZ, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /**
     * Mischt Sender, Rauschen und Pfeifen.
     *
     * @param tunedMhz    eingestellt
     * @param stationMhz  Frequenzen der Sender
     * @param programmes  Programm je Sender
     * @param out         Ausgang
     * @param frames      Anzahl Frames
     */
    public void render(double tunedMhz, double[] stationMhz, float[][] programmes, float[] out, int frames) {
        double best = 0;
        double offset = CAPTURE_MHZ;
        for (double station : stationMhz) {
            best = Math.max(best, reception(tunedMhz, station));
            offset = Math.min(offset, Math.abs(tunedMhz - station));
        }
        double whistleHz = 200 + offset * 6000;
        double whistleGain = 0.08 * Math.sin(Math.PI * Math.min(1, offset / CAPTURE_MHZ));
        for (int i = 0; i < frames; i++) {
            double sum = 0;
            for (int s = 0; s < stationMhz.length; s++) {
                sum += reception(tunedMhz, stationMhz[s]) * programmes[s][(int) (time % programmes[s].length)];
            }
            double noise = (random.nextDouble() * 2 - 1) * 0.2 * (1 - best);
            whistlePhase += 2 * Math.PI * whistleHz / sampleRate;
            out[i] = (float) (sum + noise + whistleGain * Math.sin(whistlePhase));
            time++;
        }
    }
}
