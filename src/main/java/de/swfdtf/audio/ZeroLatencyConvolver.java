package de.swfdtf.audio;

import java.util.Arrays;

/**
 * Faltungshall ohne Eingangslatenz ({@code #2113}): die ersten {@value #HEAD} Samples der Impulsantwort werden
 * direkt gefaltet, der Rest in FFT-Blöcken wachsender Größe, deren Latenz genau ihrem Versatz entspricht.
 */
public final class ZeroLatencyConvolver {

    private static final int HEAD = 128;
    private static final int TAIL = 1024;

    private final float[] head;
    private final float[] history = new float[HEAD];
    private int position;
    private final PartitionedConvolver middle;
    private final PartitionedConvolver tail;
    private float[] scratch = new float[0];
    private float[] dry = new float[0];

    /**
     * Erzeugt den Prozessor.
     *
     * @param impulseResponse Impulsantwort mit mindestens einem Sample
     */
    public ZeroLatencyConvolver(float[] impulseResponse) {
        head = Arrays.copyOf(impulseResponse, HEAD);
        middle = impulseResponse.length > HEAD ? new PartitionedConvolver(
                Arrays.copyOfRange(impulseResponse, HEAD, Math.min(TAIL, impulseResponse.length)), HEAD) : null;
        tail = impulseResponse.length > TAIL ? new PartitionedConvolver(
                Arrays.copyOfRange(impulseResponse, TAIL, impulseResponse.length), TAIL) : null;
    }

    /**
     * Faltet einen Block; Ein- und Ausgang dürfen dasselbe Array sein.
     *
     * @param input  Eingang
     * @param output Ausgang
     * @param frames Anzahl Frames
     */
    public void process(float[] input, float[] output, int frames) {
        if (dry.length < frames) {
            dry = new float[frames];
            scratch = new float[frames];
        }
        System.arraycopy(input, 0, dry, 0, frames);
        for (int i = 0; i < frames; i++) {
            history[position] = dry[i];
            float sum = 0;
            for (int k = 0; k < HEAD; k++) {
                sum += head[k] * history[(position - k + HEAD) % HEAD];
            }
            output[i] = sum;
            position = (position + 1) % HEAD;
        }
        add(middle, output, frames);
        add(tail, output, frames);
    }

    private void add(PartitionedConvolver part, float[] output, int frames) {
        if (part == null) {
            return;
        }
        part.process(dry, scratch, frames);
        for (int i = 0; i < frames; i++) {
            output[i] += scratch[i];
        }
    }
}
