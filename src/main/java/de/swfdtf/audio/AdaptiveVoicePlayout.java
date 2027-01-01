package de.swfdtf.audio;

import java.util.Objects;

/**
 * Adaptive playout on top of {@link VoiceJitterBuffer} ({@code #2134}): the cushion follows the measured network
 * jitter, and excess or missing delay is worked off by removing or repeating one pitch period with a crossfade, so
 * speech speeds up or slows down without changing its pitch. Not thread-safe.
 */
public final class AdaptiveVoicePlayout {

    private final VoiceJitterBuffer buffer;
    private final int frameSamples;
    private final double frameMillis;
    private final int minPeriod;
    private final int maxPeriod;
    private final float[] frame;
    private float[] fifo;
    private int size;
    private double lastTransit = Double.NaN;
    private double jitterMillis;
    private double peakMillis;
    private int targetDepth = 2;
    private int sinceAdjust;

    /**
     * Creates the playout.
     *
     * @param decoder    packet decoder
     * @param sampleRate sample rate in Hz
     */
    public AdaptiveVoicePlayout(VoicePacketDecoder decoder, int sampleRate) {
        Objects.requireNonNull(decoder, "decoder must not be null");
        this.buffer = new VoiceJitterBuffer(decoder, 2, 10);
        this.frameSamples = decoder.frameSamples();
        this.frameMillis = 1000.0 * frameSamples / sampleRate;
        this.minPeriod = sampleRate / 400;
        this.maxPeriod = Math.min(sampleRate / 80, frameSamples);
        this.frame = new float[frameSamples];
        this.fifo = new float[frameSamples * 8];
    }

    /**
     * Accepts a packet.
     *
     * @param sequence      16-bit sequence number
     * @param packet        payload
     * @param length        payload length
     * @param arrivalMillis arrival time on the local clock
     */
    public void push(int sequence, byte[] packet, int length, double arrivalMillis) {
        double transit = arrivalMillis - (sequence & 0xFFFF) * frameMillis;
        if (!Double.isNaN(lastTransit)) {
            double delta = Math.abs(transit - lastTransit);
            if (delta < 1000.0) {
                jitterMillis += (delta - jitterMillis) / 16.0;
                peakMillis = Math.max(delta, peakMillis * 0.995);
            }
        }
        lastTransit = transit;
        targetDepth = Math.max(2, (int) Math.ceil(Math.max(peakMillis, 2.0 * jitterMillis) / frameMillis) + 1);
        buffer.setTargetDepth(targetDepth);
        buffer.push(sequence, packet, length);
    }

    /**
     * Produces the next output frame.
     *
     * @param out frame of the decoder's size
     */
    public void pull(float[] out) {
        while (size < frameSamples) {
            buffer.pull(frame);
            append(frame, 0, frameSamples);
            adjust();
        }
        System.arraycopy(fifo, 0, out, 0, frameSamples);
        size -= frameSamples;
        System.arraycopy(fifo, frameSamples, fifo, 0, size);
    }

    private void append(float[] source, int offset, int length) {
        if (size + length > fifo.length) {
            float[] grown = new float[(size + length) * 2];
            System.arraycopy(fifo, 0, grown, 0, size);
            fifo = grown;
        }
        System.arraycopy(source, offset, fifo, size, length);
        size += length;
    }

    // Höchstens jeder vierte Rahmen wird gedehnt oder gestaucht, damit man es nicht hört.
    private void adjust() {
        if (++sinceAdjust < 4 || size < 2 * maxPeriod) {
            return;
        }
        int waiting = buffer.bufferedFrames();
        if (waiting > targetDepth + 1) {
            int period = period();
            int from = size - 2 * period;
            for (int i = 0; i < period; i++) {
                float w = (i + 0.5f) / period;
                fifo[from + i] = fifo[from + i] * (1.0f - w) + fifo[from + period + i] * w;
            }
            size -= period;
            sinceAdjust = 0;
        } else if (waiting < targetDepth - 1) {
            int period = period();
            int from = size - period;
            float[] last = java.util.Arrays.copyOfRange(fifo, from, size);
            for (int i = 0; i < period; i++) {
                float w = (i + 0.5f) / period;
                fifo[from + i] = last[i] * (1.0f - w) + fifo[from - period + i] * w;
            }
            append(last, 0, period);
            sinceAdjust = 0;
        }
    }

    // Periode mit der höchsten Ähnlichkeit am Ende des Puffers.
    private int period() {
        int best = minPeriod;
        double bestScore = -Double.MAX_VALUE;
        for (int lag = minPeriod; lag <= maxPeriod && 2 * lag <= size; lag++) {
            double dot = 0.0;
            double energy = 1e-9;
            for (int i = 0; i < lag; i++) {
                float a = fifo[size - lag + i];
                float b = fifo[size - 2 * lag + i];
                dot += a * b;
                energy += a * a + b * b;
            }
            double score = 2.0 * dot / energy;
            if (score > bestScore + 1e-6) {
                bestScore = score;
                best = lag;
            }
        }
        return best;
    }

    /**
     * Current cushion.
     *
     * @return target depth in frames
     */
    public int targetDepth() {
        return targetDepth;
    }

    /**
     * Underlying buffer with its loss counters.
     *
     * @return buffer
     */
    public VoiceJitterBuffer buffer() {
        return buffer;
    }
}
