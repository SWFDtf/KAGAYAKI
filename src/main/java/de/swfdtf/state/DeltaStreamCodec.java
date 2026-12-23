package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * Delta-Kompression für kontinuierliche Bewegungs- und Pose-Streams ({@code #1160}).
 *
 * <p>Jede Komponente wird aus dem rekonstruierten Wert und einer geglätteten Geschwindigkeit vorhergesagt. Nur
 * signifikante Abweichungen werden übertragen: liegt das Residuum innerhalb von {@link #MAX_ERROR}, wird nichts
 * gesendet, sonst das auf {@link #QUANTUM} gerundete Residuum als Zigzag-Varint. Unveränderte Frames werden als
 * Lauflänge kodiert. Der Decoder rechnet mit denselben rekonstruierten Werten, daher wächst der Fehler nicht über die
 * Zeit; der Rekonstruktionsfehler bleibt durch {@link #MAX_ERROR} begrenzt.</p>
 *
 * <p>Format (Big-Endian Header): {@code int frames}, {@code byte components}. Danach folgt je geänderter Frame
 * {@code varint(übersprungene Frames)}, {@code byte mask}, je markierter Komponente ein Zigzag-Varint. Abschließend
 * steht {@code varint(übersprungene Frames am Ende)}.</p>
 */
public final class DeltaStreamCodec {

    /** Quantisierungsschritt in Pixeln für übertragene Residuen. */
    public static final float QUANTUM = 0.125f;

    /** Maximaler Rekonstruktionsfehler in Pixeln (Totzone; liegt über dem halben Quantum). */
    public static final float MAX_ERROR = 0.09f;

    /** Gewicht der bisherigen Geschwindigkeit bei der Glättung. */
    private static final double VELOCITY_SMOOTHING = 0.25;

    private static final int HEADER_BYTES = Integer.BYTES + Byte.BYTES;

    private DeltaStreamCodec() {
    }

    /**
     * Kodiert einen Strom aus Frames, deren Komponenten hintereinander im Array liegen.
     *
     * @param samples Werte in Frame-Reihenfolge, je Frame {@code components} Werte
     * @param components Anzahl Komponenten je Frame (1 bis 8)
     * @return kodierte Bytes
     * @throws IllegalArgumentException bei ungültiger Komponentenzahl oder unpassender Arraylänge
     */
    public static byte[] encode(float[] samples, int components) {
        checkComponents(components);
        if (samples.length % components != 0) {
            throw new IllegalArgumentException("Anzahl Werte passt nicht zur Komponentenzahl");
        }
        int frames = samples.length / components;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(ByteBuffer.allocate(HEADER_BYTES).putInt(frames).put((byte) components).array());

        State state = new State(components);
        long[] residuals = new long[components];
        int skipped = 0;
        for (int f = 0; f < frames; f++) {
            int mask = 0;
            for (int c = 0; c < components; c++) {
                double predicted = state.predicted(c);
                double diff = samples[f * components + c] - predicted;
                residuals[c] = Math.abs(diff) < MAX_ERROR ? 0 : Math.round(diff / QUANTUM);
                if (residuals[c] != 0) {
                    mask |= 1 << c;
                }
            }
            if (mask == 0) {
                skipped++;
            } else {
                VarInt.writeUnsigned(out, skipped);
                skipped = 0;
                out.write(mask);
                for (int c = 0; c < components; c++) {
                    if ((mask & (1 << c)) != 0) {
                        VarInt.writeUnsigned(out, VarInt.zigzag(residuals[c]));
                    }
                }
            }
            state.advance(residuals);
        }
        VarInt.writeUnsigned(out, skipped);
        return out.toByteArray();
    }

    /**
     * Dekodiert einen mit {@link #encode(float[], int)} erzeugten Strom.
     *
     * @param data kodierte Bytes
     * @return rekonstruierte Werte in Frame-Reihenfolge
     * @throws IllegalArgumentException bei ungültiger Komponentenzahl oder Lauflänge im Strom
     */
    public static float[] decode(byte[] data) {
        ByteBuffer in = ByteBuffer.wrap(data);
        int frames = in.getInt();
        int components = in.get();
        checkComponents(components);
        float[] samples = new float[frames * components];
        State state = new State(components);
        long[] residuals = new long[components];
        int f = 0;
        while (true) {
            long skip = VarInt.readUnsigned(in);
            if (skip < 0 || skip > frames - f) {
                throw new IllegalArgumentException("Ungültige Lauflänge " + skip + " an Frame " + f);
            }
            for (long k = 0; k < skip; k++) {
                Arrays.fill(residuals, 0L);
                state.advance(residuals);
                state.writeTo(samples, f++, components);
            }
            if (f == frames) {
                break;
            }
            int mask = in.get();
            for (int c = 0; c < components; c++) {
                residuals[c] = (mask & (1 << c)) != 0 ? VarInt.unzigzag(VarInt.readUnsigned(in)) : 0L;
            }
            state.advance(residuals);
            state.writeTo(samples, f++, components);
        }
        return samples;
    }

    private static void checkComponents(int components) {
        if (components < 1 || components > 8) {
            throw new IllegalArgumentException("Komponentenzahl muss zwischen 1 und 8 liegen: " + components);
        }
    }

    /** Vorhersage-Zustand, den Encoder und Decoder identisch fortschreiben. */
    private static final class State {
        private final double[] last;
        private final double[] velocity;
        private final double[] current;

        private State(int components) {
            this.last = new double[components];
            this.velocity = new double[components];
            this.current = new double[components];
        }

        private double predicted(int c) {
            return last[c] + velocity[c];
        }

        private void advance(long[] residuals) {
            for (int c = 0; c < last.length; c++) {
                double reconstructed = predicted(c) + residuals[c] * QUANTUM;
                velocity[c] = VELOCITY_SMOOTHING * velocity[c] + (1 - VELOCITY_SMOOTHING) * (reconstructed - last[c]);
                last[c] = reconstructed;
                current[c] = reconstructed;
            }
        }

        private void writeTo(float[] samples, int frame, int components) {
            for (int c = 0; c < components; c++) {
                samples[frame * components + c] = (float) current[c];
            }
        }
    }
}
