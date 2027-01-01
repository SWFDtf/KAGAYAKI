package de.swfdtf.audio;

import java.util.Random;

/**
 * Physikalisches Modell für Klingen, Saiten und Holz nach Karplus-Strong ({@code #2116}): ein Rauschimpuls kreist
 * in einer gedämpften Verzögerungsleitung. Die Grundfrequenz folgt der Länge des schwingenden Körpers.
 */
public final class KarplusStrong {

    private KarplusStrong() {
    }

    /**
     * Grundfrequenz eines Körpers.
     *
     * @param lengthMeters Länge
     * @return Hz, umgekehrt proportional zur Länge
     */
    public static double frequencyFor(double lengthMeters) {
        return 200.0 / lengthMeters;
    }

    /**
     * Erzeugt einen Anschlag.
     *
     * @param lengthMeters Länge des Körpers, z. B. der Klinge
     * @param decaySeconds Zeit bis -60 dB
     * @param brightness   {@code 0} dumpf (Holz) bis {@code 1} hell (Metall)
     * @param sampleRate   Abtastrate in Hz
     * @param seed         Variiert den Anschlag reproduzierbar
     * @return Mono-Signal in {@code [-1, 1]}
     */
    public static float[] strike(double lengthMeters, double decaySeconds, double brightness, int sampleRate,
                                 long seed) {
        double frequency = frequencyFor(lengthMeters);
        double blend = 0.5 * (1.0 - 0.9 * Math.clamp(brightness, 0.0, 1.0));
        // Der Dämpfungsfilter verzögert selbst um "blend" Samples.
        double period = sampleRate / frequency - blend;
        float[] line = new float[(int) period + 2];
        Random random = new Random(seed);
        for (int i = 0; i < line.length; i++) {
            line[i] = random.nextFloat() * 2 - 1;
        }
        double loss = Math.pow(0.001, 1.0 / (frequency * decaySeconds));
        float[] out = new float[(int) (decaySeconds * sampleRate)];
        int write = 0;
        double previous = 0;
        for (int i = 0; i < out.length; i++) {
            double read = write - period + line.length * 2.0;
            int index = (int) read;
            double fraction = read - index;
            double sample = line[index % line.length] * (1 - fraction) + line[(index + 1) % line.length] * fraction;
            double filtered = loss * ((1 - blend) * sample + blend * previous);
            previous = sample;
            line[write] = (float) filtered;
            write = (write + 1) % line.length;
            out[i] = (float) Math.clamp(sample, -1.0, 1.0);
        }
        return out;
    }
}
