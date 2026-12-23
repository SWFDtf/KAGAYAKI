package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #1382}: knackfreier Schleifenübergang am vorgeschlagenen Sprung. */
@Timeout(60)
class WavLoopPointFinderTest {

    private static final int RATE = 44100;

    private static byte[] wav(double[] mono, int channels) {
        int dataSize = mono.length * channels * 2;
        ByteBuffer buf = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN);
        buf.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + dataSize);
        buf.put("WAVE".getBytes(StandardCharsets.US_ASCII));
        buf.put("fmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        buf.putShort((short) 1).putShort((short) channels).putInt(RATE);
        buf.putInt(RATE * channels * 2).putShort((short) (channels * 2)).putShort((short) 16);
        buf.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(dataSize);
        for (double v : mono) {
            for (int c = 0; c < channels; c++) {
                buf.putShort((short) Math.round(v * 32767));
            }
        }
        return buf.array();
    }

    private static double[] sine(int frames, double hz, double amplitude) {
        double[] s = new double[frames];
        for (int i = 0; i < frames; i++) {
            s[i] = amplitude * Math.sin(2 * Math.PI * hz * i / RATE);
        }
        return s;
    }

    @Test
    void sineLoopJumpStaysWithinOneHundredthOfAmplitude() throws IOException {
        double[] mono = WavLoopPointFinder.readMonoSamples(wav(sine(RATE, 440, 0.5), 1));
        WavLoopPointFinder.LoopSuggestion loop = WavLoopPointFinder.suggest(mono, RATE / 4);

        double measured = Math.abs(mono[loop.loopEnd() - 1] - mono[loop.loopStart()]);
        assertTrue(measured <= WavLoopPointFinder.MAX_JUMP, "Sprung " + measured + " über 0,01");
        assertEquals(loop.jump(), measured, 1e-9);
        assertTrue(loop.loopStart() >= 0 && loop.loopEnd() <= mono.length);
        assertTrue(loop.loopEnd() - loop.loopStart() >= RATE / 4);
    }

    @Test
    void stereoFileIsMixedToMonoBeforeSearch() throws IOException {
        double[] left = sine(4410, 220, 0.3);
        double[] mono = WavLoopPointFinder.readMonoSamples(wav(left, 2));
        assertEquals(left.length, mono.length);
        assertEquals(Math.round(left[100] * 32767) / 32768.0, mono[100], 1e-4);
    }

    @Test
    void rejectsNonPcmContainer() {
        byte[] notWav = "nicht ein WAV-Container".getBytes(StandardCharsets.US_ASCII);
        assertThrows(IOException.class, () -> WavLoopPointFinder.readMonoSamples(notWav));
    }

    @Test
    void rejectsSignalWithoutLoopPairs() {
        double[] silence = new double[1000];
        assertThrows(IllegalArgumentException.class, () -> WavLoopPointFinder.suggest(silence, 10));
    }
}
