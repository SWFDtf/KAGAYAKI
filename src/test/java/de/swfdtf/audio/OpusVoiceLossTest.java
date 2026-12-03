package de.swfdtf.audio;

import io.github.jaredmdobson.concentus.OpusApplication;
import io.github.jaredmdobson.concentus.OpusEncoder;
import io.github.jaredmdobson.concentus.OpusException;
import io.github.jaredmdobson.concentus.OpusSignal;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #2047} gegen einen <em>echten Opus-Bitstrom</em>: Concentus-Encoder (VoIP, In-Band-FEC)
 * erzeugt 20-ms-Pakete, {@link OpusVoicePacketDecoder} dekodiert sie hinter {@link VoiceJitterBuffer}. 5 % simulierter
 * Paketverlust (plus erzwungener Doppelverlust) führt durch FEC/PLC zu keinem Knackser und keinem Buffer-Abbruch.
 */
class OpusVoiceLossTest {

    private static final int SAMPLE_RATE = 16_000;
    private static final int FRAME = 320;
    private static final int FRAMES = 500;

    /** Stimmhaftes Testsignal: 140 Hz mit Vibrato, 12 Obertöne, langsame Hüllkurve. */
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

    private static byte[][] encode(float[] input, boolean fec) throws OpusException {
        OpusEncoder enc = new OpusEncoder(SAMPLE_RATE, 1, OpusApplication.OPUS_APPLICATION_VOIP);
        enc.setBitrate(24_000);
        enc.setSignalType(OpusSignal.OPUS_SIGNAL_VOICE);
        enc.setUseInbandFEC(fec);
        enc.setPacketLossPercent(fec ? 10 : 0);
        enc.setComplexity(5);
        int frames = input.length / FRAME;
        byte[][] packets = new byte[frames][];
        short[] pcm = new short[FRAME];
        byte[] buf = new byte[1275];
        for (int i = 0; i < frames; i++) {
            for (int n = 0; n < FRAME; n++) {
                pcm[n] = (short) Math.round(input[i * FRAME + n] * 32767.0f);
            }
            int len = enc.encode(pcm, 0, FRAME, buf, 0, buf.length);
            packets[i] = java.util.Arrays.copyOf(buf, len);
        }
        return packets;
    }

    private static float[] decodeAll(byte[][] packets) {
        OpusVoicePacketDecoder dec = new OpusVoicePacketDecoder(SAMPLE_RATE, FRAME);
        float[] out = new float[packets.length * FRAME];
        float[] frame = new float[FRAME];
        for (int i = 0; i < packets.length; i++) {
            dec.decode(packets[i], packets[i].length, frame);
            System.arraycopy(frame, 0, out, i * FRAME, FRAME);
        }
        return out;
    }

    private static double maxSecondDifference(float[] x, int from, int to) {
        double max = 0;
        for (int n = Math.max(2, from); n < to; n++) {
            max = Math.max(max, Math.abs(x[n] - 2.0 * x[n - 1] + x[n - 2]));
        }
        return max;
    }

    private record Run(float[] output, VoiceJitterBuffer buffer, int lost, int silent, List<Integer> lostFrames) { }

    private static Run stream(byte[][] packets, boolean forcedDoubleLoss, long seed, double lossRate) {
        OpusVoicePacketDecoder codec = new OpusVoicePacketDecoder(SAMPLE_RATE, FRAME);
        VoiceJitterBuffer jitter = new VoiceJitterBuffer(codec, 3, 12);
        Random rnd = new Random(seed);
        int frames = packets.length;
        List<int[]> arrivals = new ArrayList<>();
        List<Integer> lostFrames = new ArrayList<>();
        for (int i = 0; i < frames; i++) {
            boolean drop = i > 10 && (rnd.nextDouble() < lossRate || forcedDoubleLoss && (i == 100 || i == 101));
            if (drop) {
                lostFrames.add(i);
                continue;
            }
            arrivals.add(new int[] {i * 20 + rnd.nextInt(41), i});
        }
        arrivals.sort((a, b) -> Integer.compare(a[0], b[0]));
        float[] out = new float[frames * FRAME];
        float[] frame = new float[FRAME];
        int ai = 0;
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
        return new Run(out, jitter, lostFrames.size(), (int) jitter.silentFrames(), lostFrames);
    }

    private static void assertNoClickNoAbort(Run run, float[] reference) {
        assertEquals(0, run.buffer().resyncs(), "Buffer-Abbruch (Resync)");
        int start = (run.silent() + 1) * FRAME;
        float[] out = run.output();
        for (float v : out) {
            assertTrue(Float.isFinite(v));
        }
        double ref = maxSecondDifference(reference, 0, reference.length);
        double got = maxSecondDifference(out, start, out.length);
        assertTrue(got <= 1.5 * ref, "Knackser: max d2 " + got + " > 1.5 * verlustfreie Opus-Referenz " + ref);
        double peak = 0;
        double refPeak = 0;
        for (int n = start; n < out.length; n++) {
            peak = Math.max(peak, Math.abs(out[n]));
        }
        for (float v : reference) {
            refPeak = Math.max(refPeak, Math.abs(v));
        }
        assertTrue(peak < 1.3 * refPeak, "Überschwinger " + peak + " vs " + refPeak);
    }

    /** Mittlerer quadratischer Fehler der verlorenen Rahmen gegen die verlustfreie Dekodierung. */
    private static double lostFrameError(Run run, float[] reference) {
        double sum = 0;
        int count = 0;
        for (int frameIndex : run.lostFrames()) {
            int base = (frameIndex + run.silent()) * FRAME;
            for (int n = 0; n < FRAME; n++) {
                double d = run.output()[base + n] - reference[frameIndex * FRAME + n];
                sum += d * d;
                count++;
            }
        }
        return sum / count;
    }

    @Test
    void losslessOpusRoundTripReproducesTheSignal() throws OpusException {
        float[] input = voicedSignal(FRAMES);
        float[] decoded = decodeAll(encode(input, true));
        // Codec-Vorlauf (Lookahead) verschiebt das Signal; maximale Kreuzkorrelation über ±400 Samples.
        double best = 0;
        for (int lag = -400; lag <= 400; lag++) {
            double c = 0;
            double e1 = 0;
            double e2 = 0;
            for (int n = 8000; n < 8000 + 16_000; n++) {
                float a = input[n];
                float b = decoded[n + lag];
                c += a * b;
                e1 += a * a;
                e2 += b * b;
            }
            best = Math.max(best, c / Math.sqrt(e1 * e2));
        }
        assertTrue(best > 0.8, "Korrelation Eingang/Opus-Ausgang " + best);
    }

    @Test
    void fivePercentLossWithFecProducesNoClickAndNoBufferAbort() throws OpusException {
        float[] input = voicedSignal(FRAMES);
        byte[][] packets = encode(input, true);
        float[] reference = decodeAll(packets);
        Run run = stream(packets, true, 42L, 0.05);
        assertTrue(run.lost() >= 15, "erwartet ~5 % Verlust, war " + run.lost());
        assertTrue(run.buffer().fecRecoveredFrames() > 0, "FEC muss Rahmen zurückgewinnen");
        assertTrue(run.buffer().concealedFrames() > 0, "Doppelverlust muss per PLC überbrückt werden");
        assertNoClickNoAbort(run, reference);
    }

    @Test
    void fivePercentLossWithPlcOnlyProducesNoClickAndNoBufferAbort() throws OpusException {
        float[] input = voicedSignal(FRAMES);
        byte[][] packets = encode(input, false);
        float[] reference = decodeAll(packets);
        Run run = stream(packets, true, 7L, 0.05);
        assertTrue(run.lost() >= 15);
        assertTrue(run.buffer().concealedFrames() + run.buffer().fecRecoveredFrames() >= run.lost() - 2);
        assertNoClickNoAbort(run, reference);
    }

    @Test
    void inBandFecRecoversLostFramesBetterThanPlc() throws OpusException {
        float[] input = voicedSignal(FRAMES);
        byte[][] withFec = encode(input, true);
        byte[][] withoutFec = encode(input, false);
        // Nur Einzelverluste (keine erzwungenen Doppelverluste), identische Verlustmuster.
        Run fec = stream(withFec, false, 99L, 0.05);
        Run plc = stream(withoutFec, false, 99L, 0.05);
        // Ohne FEC-Daten im Paket fällt decodeFec auf PLC-ähnliches Verhalten zurück; FEC-Pakete rekonstruieren
        // den Rahmen aus der Redundanz.
        double fecError = lostFrameError(fec, decodeAll(withFec));
        double plcError = lostFrameError(plc, decodeAll(withoutFec));
        assertTrue(fec.buffer().fecRecoveredFrames() > 0);
        assertTrue(fecError < plcError, "FEC-Fehler " + fecError + " < PLC-Fehler " + plcError);
    }

    @Test
    void decoderValidatesParametersAndSurvivesCorruptPackets() {
        assertThrows(IllegalArgumentException.class, () -> new OpusVoicePacketDecoder(44_100, 441));
        assertThrows(IllegalArgumentException.class, () -> new OpusVoicePacketDecoder(16_000, 333));
        OpusVoicePacketDecoder dec = new OpusVoicePacketDecoder(SAMPLE_RATE, FRAME);
        assertEquals(SAMPLE_RATE, dec.sampleRate());
        assertEquals(FRAME, dec.frameSamples());
        assertTrue(dec.supportsFec());
        float[] out = new float[FRAME];
        dec.decode(new byte[] {(byte) 0xFF, 1, 2, 3, 4}, 5, out);
        for (float v : out) {
            assertTrue(Float.isFinite(v));
        }
        assertThrows(IllegalArgumentException.class, () -> dec.conceal(new float[10]));
        dec.conceal(out);
    }
}
