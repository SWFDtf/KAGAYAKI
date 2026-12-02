package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link VoiceJitterBuffer}, {@link PitchLossConcealer} und das Decoder-SPI ({@code #2047}).
 *
 * <p>Als Stand-in für den Opus-Bitstrom dient {@link PcmFecTestCodec} (16-Bit-PCM plus 12-Bit-Redundanz des
 * Vorgängerrahmens, funktional äquivalent zu Opus-In-Band-FEC); ein echter Opus-Decoder liegt nicht vor.</p>
 */
class VoiceLossConcealmentTest {

    private static final int SAMPLE_RATE = 16_000;
    private static final int FRAME = 320;
    private static final int FRAMES = 500;

    /** Stimmhaftes Testsignal: 140 Hz mit leichtem Vibrato, 12 Obertöne, langsame Hüllkurve. */
    private static float[] voicedSignal(int frames) {
        float[] s = new float[frames * FRAME];
        double phase = 0;
        for (int n = 0; n < s.length; n++) {
            double t = n / (double) SAMPLE_RATE;
            double f0 = 140.0 + 6.0 * Math.sin(2 * Math.PI * 4.5 * t);
            phase += 2 * Math.PI * f0 / SAMPLE_RATE;
            double env = 0.25 + 0.1 * Math.sin(2 * Math.PI * 0.7 * t);
            double v = 0;
            for (int k = 1; k <= 12; k++) {
                v += Math.sin(k * phase) / k;
            }
            s[n] = (float) (env * v);
        }
        return s;
    }

    private static double maxSecondDifference(float[] x, int from, int to) {
        double max = 0;
        for (int n = Math.max(2, from); n < to; n++) {
            max = Math.max(max, Math.abs(x[n] - 2.0 * x[n - 1] + x[n - 2]));
        }
        return max;
    }

    /** Ergebnis eines Strom-Laufs. */
    private record Run(float[] output, VoiceJitterBuffer buffer, int lost, int silent) { }

    private static Run stream(float[] input, boolean fec, long seed, double lossRate) {
        PcmFecTestCodec codec = new PcmFecTestCodec(SAMPLE_RATE, FRAME, fec);
        VoiceJitterBuffer jitter = new VoiceJitterBuffer(codec, 3, 12);
        Random rnd = new Random(seed);
        int frames = input.length / FRAME;
        List<int[]> arrivals = new ArrayList<>();
        byte[][] packets = new byte[frames][];
        float[] prev = new float[FRAME];
        float[] cur = new float[FRAME];
        int lost = 0;
        int lastLost = -2;
        for (int i = 0; i < frames; i++) {
            System.arraycopy(input, i * FRAME, cur, 0, FRAME);
            packets[i] = PcmFecTestCodec.encode(cur, prev);
            System.arraycopy(cur, 0, prev, 0, FRAME);
            boolean drop = i > 10 && (rnd.nextDouble() < lossRate || i == 100 || i == 101);
            if (drop) {
                lost++;
                lastLost = i;
                continue;
            }
            int jitterMs = rnd.nextInt(41);
            arrivals.add(new int[] {i * 20 + jitterMs, i});
        }
        assertTrue(lastLost > 0);
        arrivals.sort((a, b) -> Integer.compare(a[0], b[0]));
        float[] out = new float[input.length];
        float[] frame = new float[FRAME];
        int ai = 0;
        int silent = 0;
        for (int tick = 0; tick < frames; tick++) {
            int now = tick * 20 + 60;
            while (ai < arrivals.size() && arrivals.get(ai)[0] <= now) {
                int idx = arrivals.get(ai)[1];
                jitter.push(idx, packets[idx], packets[idx].length);
                ai++;
            }
            jitter.pull(frame);
            System.arraycopy(frame, 0, out, tick * FRAME, FRAME);
        }
        return new Run(out, jitter, lost, (int) jitter.silentFrames());
    }

    private static void assertNoClickNoAbort(Run run, float[] input) {
        VoiceJitterBuffer b = run.buffer();
        assertEquals(0, b.resyncs(), "Buffer-Abbruch (Resync)");
        // Wiedergabe beginnt nach 3 Rahmen Vorlauf; ab da keine Lücke in der Ausgabe.
        int start = (run.silent() + 1) * FRAME;
        float[] out = run.output();
        for (float v : out) {
            assertTrue(Float.isFinite(v));
        }
        double ref = maxSecondDifference(input, 0, input.length);
        double got = maxSecondDifference(out, start, out.length);
        int where = 0;
        for (int n = Math.max(2, start); n < out.length; n++) {
            if (Math.abs(out[n] - 2.0 * out[n - 1] + out[n - 2]) == got) {
                where = n;
            }
        }
        assertTrue(got <= 1.5 * ref, "Knackser: max d2 " + got + " > 1.5 * Referenz " + ref + " bei Sample " + where
                + " (Rahmen " + where / FRAME + ", Rest " + where % FRAME + ")");
        double peak = 0;
        for (int n = start; n < out.length; n++) {
            peak = Math.max(peak, Math.abs(out[n]));
        }
        assertTrue(peak < 1.5 * maxAbs(input), "Überschwinger " + peak);
    }

    private static double maxAbs(float[] x) {
        double m = 0;
        for (float v : x) {
            m = Math.max(m, Math.abs(v));
        }
        return m;
    }

    @Test
    void fivePercentLossWithFecProducesNoClickAndNoBufferAbort() {
        float[] input = voicedSignal(FRAMES);
        Run run = stream(input, true, 42L, 0.05);
        assertTrue(run.lost() >= 15, "erwartet ~5 % Verlust, war " + run.lost());
        assertTrue(run.buffer().fecRecoveredFrames() > 0, "FEC muss Rahmen zurückgewinnen");
        assertTrue(run.buffer().concealedFrames() > 0, "Doppelverlust muss per PLC überbrückt werden");
        assertNoClickNoAbort(run, input);
    }

    @Test
    void fivePercentLossWithPlcOnlyProducesNoClickAndNoBufferAbort() {
        float[] input = voicedSignal(FRAMES);
        Run run = stream(input, false, 7L, 0.05);
        assertTrue(run.lost() >= 15);
        assertEquals(0, run.buffer().fecRecoveredFrames());
        assertTrue(run.buffer().concealedFrames() >= run.lost() - 2);
        assertNoClickNoAbort(run, input);
    }

    @Test
    void concealmentTracksThePitchOfTheLostFrame() {
        float[] input = voicedSignal(60);
        PitchLossConcealer plc = new PitchLossConcealer(SAMPLE_RATE);
        float[] frame = new float[FRAME];
        for (int i = 0; i < 30; i++) {
            System.arraycopy(input, i * FRAME, frame, 0, FRAME);
            plc.observe(frame);
        }
        float[] lost = new float[FRAME];
        plc.conceal(lost);
        double err = 0;
        double energy = 0;
        for (int n = 0; n < FRAME; n++) {
            double d = lost[n] - input[30 * FRAME + n];
            err += d * d;
            energy += input[30 * FRAME + n] * (double) input[30 * FRAME + n];
        }
        assertTrue(err / energy < 0.25, "PLC-Fehler relativ " + err / energy);
        assertEquals(1, plc.consecutiveLosses());
    }

    @Test
    void longOutageFadesToSilenceAndThenResyncsInsteadOfBuzzing() {
        PcmFecTestCodec codec = new PcmFecTestCodec(SAMPLE_RATE, FRAME, true);
        VoiceJitterBuffer jitter = new VoiceJitterBuffer(codec, 2, 8);
        float[] input = voicedSignal(40);
        float[] prev = new float[FRAME];
        float[] cur = new float[FRAME];
        for (int i = 0; i < 20; i++) {
            System.arraycopy(input, i * FRAME, cur, 0, FRAME);
            byte[] p = PcmFecTestCodec.encode(cur, prev);
            System.arraycopy(cur, 0, prev, 0, FRAME);
            jitter.push(i, p, p.length);
        }
        float[] out = new float[FRAME];
        for (int i = 0; i < 20; i++) {
            jitter.pull(out);
        }
        for (int i = 0; i < 9; i++) {
            jitter.pull(out);
        }
        assertEquals(1, jitter.resyncs());
        jitter.pull(out);
        assertEquals(0.0, maxAbs(out), 0.0);
    }

    @Test
    void duplicatesAndLatePacketsAreDroppedAndSequenceWrapIsHandled() {
        PcmFecTestCodec codec = new PcmFecTestCodec(SAMPLE_RATE, FRAME, true);
        VoiceJitterBuffer jitter = new VoiceJitterBuffer(codec, 2, 8);
        float[] input = voicedSignal(8);
        float[] prev = new float[FRAME];
        float[] cur = new float[FRAME];
        int[] seqs = {65534, 65535, 0, 1, 2, 3};
        byte[][] packets = new byte[seqs.length][];
        for (int i = 0; i < seqs.length; i++) {
            System.arraycopy(input, i * FRAME, cur, 0, FRAME);
            packets[i] = PcmFecTestCodec.encode(cur, prev);
            System.arraycopy(cur, 0, prev, 0, FRAME);
        }
        jitter.push(seqs[0], packets[0], packets[0].length);
        jitter.push(seqs[0], packets[0], packets[0].length);
        jitter.push(seqs[1], packets[1], packets[1].length);
        float[] out = new float[FRAME];
        jitter.pull(out);
        jitter.push(seqs[2], packets[2], packets[2].length);
        jitter.pull(out);
        jitter.push(seqs[0], packets[0], packets[0].length);
        jitter.push(seqs[3], packets[3], packets[3].length);
        jitter.pull(out);
        jitter.pull(out);
        assertEquals(1, jitter.duplicatePackets());
        assertEquals(1, jitter.lateDroppedPackets());
        assertEquals(4, jitter.decodedFrames());
        assertEquals(0, jitter.resyncs());
    }
}
