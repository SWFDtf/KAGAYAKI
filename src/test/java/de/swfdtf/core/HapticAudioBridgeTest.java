package de.swfdtf.core;

import de.swfdtf.audio.AudioBusMatrix;
import de.swfdtf.audio.AudioDsp;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für die DualSense-Audio-to-Haptics-DSP-Brücke ({@code #2444}).
 */
class HapticAudioBridgeTest {

    @Test
    void sfxBus120HzImpulseProducesValidLimitedHapticFramesWithin12Ms() {
        int sampleRate = HapticAudioBridge.DEFAULT_INPUT_SAMPLE_RATE;
        AudioBusMatrix matrix = new AudioBusMatrix(sampleRate);
        matrix.addBus("sfx", AudioBusMatrix.MASTER);

        HapticAudioBridge bridge = new HapticAudioBridge();
        List<HapticAudioBridge.HapticPcmFrame> captured = new ArrayList<>();
        bridge.setFrameSink(captured::add);

        int blockFrames = 128; // 2,67 ms je Block bei 48 kHz
        int totalBlocks = 6;   // 16 ms Gesamtstrom
        float[] sfxInput = new float[blockFrames];
        float[] masterOut = new float[blockFrames];
        long impulseStartWallNanos = System.nanoTime();
        long firstActiveAudioOffsetNanos = -1L;
        long firstActiveWallLatencyNanos = -1L;

        int globalSample = 0;
        for (int b = 0; b < totalBlocks; b++) {
            for (int i = 0; i < blockFrames; i++) {
                double t = globalSample / (double) sampleRate;
                // 120-Hz-Testimpuls mit Übersteuerung (1.4) zur Prüfung des Peak-Limiters <= 0.95
                sfxInput[i] = (t < 0.014)
                        ? (float) (1.4 * Math.sin(2.0 * Math.PI * 120.0 * t))
                        : 0.0f;
                globalSample++;
            }
            matrix.process(Map.of("sfx", sfxInput), masterOut, blockFrames);
            long blockTs = impulseStartWallNanos + Math.round((b * blockFrames) * (1_000_000_000.0 / sampleRate));
            List<HapticAudioBridge.HapticPcmFrame> frames =
                    bridge.feedBus("sfx", sfxInput, 0, blockFrames, blockTs);
            for (HapticAudioBridge.HapticPcmFrame frame : frames) {
                assertTrue(frame.isValid(), "Ungültiges Haptik-Paket: " + frame);
                assertEquals(HapticAudioBridge.HAPTIC_SAMPLE_RATE, frame.sampleRateHz());
                assertTrue(frame.peakAmplitude() <= 0.95f + 1e-6f,
                        "Peak-Limiter überschritten: " + frame.peakAmplitude());
                if (firstActiveAudioOffsetNanos < 0L && frame.peakAmplitude() > 0.05f) {
                    long endSample = (frame.sequenceNumber() + 1L) * frame.frameCount();
                    firstActiveAudioOffsetNanos = Math.round(endSample * (1_000_000_000.0 / 3_000.0));
                    firstActiveWallLatencyNanos = System.nanoTime() - impulseStartWallNanos;
                }
            }
        }

        assertFalse(captured.isEmpty(), "Es müssen Haptik-PCM-Frames erzeugt worden sein");
        assertTrue(firstActiveAudioOffsetNanos > 0L, "120-Hz-Impuls muss aktives Haptik-Paket erzeugen");
        double audioLatencyMs = firstActiveAudioOffsetNanos / 1_000_000.0;
        double wallLatencyMs = firstActiveWallLatencyNanos / 1_000_000.0;
        assertTrue(audioLatencyMs <= 12.0, "Audiozeit-Latenz > 12 ms: " + audioLatencyMs + " ms");
        // Wall-Clock-Latenz nur bei moderater Systemlast hart prüfen (JIT-Warmup + Fremdlast); die
        // deterministische Audiozeit-Latenz oben gilt immer.
        double load = java.lang.management.ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (load < 0 || load < Runtime.getRuntime().availableProcessors() * 0.75) {
            assertTrue(wallLatencyMs <= 12.0, "Wall-Clock-Latenz > 12 ms: " + wallLatencyMs + " ms");
        }

        int totalHapticSamples = captured.stream().mapToInt(HapticAudioBridge.HapticPcmFrame::frameCount).sum();
        float[] combinedLeft = new float[totalHapticSamples];
        int pos = 0;
        float maxObserved = 0.0f;
        short maxPcm16 = 0;
        for (HapticAudioBridge.HapticPcmFrame frame : captured) {
            for (int i = 0; i < frame.frameCount(); i++) {
                float s = frame.leftPcm()[i];
                assertTrue(Math.abs(s) <= 0.95f + 1e-6f, "Sample über Limiter: " + s);
                maxObserved = Math.max(maxObserved, Math.abs(s));
                combinedLeft[pos++] = s;
            }
            for (short p : frame.interleavedPcm16()) {
                maxPcm16 = (short) Math.max(maxPcm16, Math.abs((int) p));
            }
        }
        assertTrue(maxObserved > 0.2f && maxObserved <= 0.95f + 1e-6f, "Maximalamplitude unerwartet: " + maxObserved);
        assertTrue(maxPcm16 <= Math.ceil(0.95 * Short.MAX_VALUE), "PCM16 über Limiter: " + maxPcm16);

        float mag120 = AudioDsp.computeGoertzelMagnitude(
                combinedLeft, 0, combinedLeft.length, 120.0f, HapticAudioBridge.HAPTIC_SAMPLE_RATE);
        assertTrue(mag120 > 0.05f, "120-Hz-Anteil im 3-kHz-Haptikstrom zu schwach: " + mag120);
    }

    @Test
    void bandpassAttenuatesSubSonicAndHighFrequenciesWhilePreserving120Hz() {
        float rms120 = measureSteadyRms(120.0);
        float rms5 = measureSteadyRms(5.0);
        float rms2000 = measureSteadyRms(2000.0);

        assertTrue(rms120 > 0.35f, "120 Hz muss passieren: " + rms120);
        assertTrue(rms5 < rms120 * 0.15f, "5 Hz muss deutlich gedämpft werden: " + rms5 + " vs " + rms120);
        assertTrue(rms2000 < rms120 * 0.10f, "2 kHz muss vor Downsampling stark gedämpft werden: " + rms2000);
    }

    @Test
    void ignoresOtherBusesAndSupports44100HzStereoResampling() {
        HapticAudioBridge bridge = new HapticAudioBridge(44_100, 12, 0.95f, "sfx");
        float[] mono = new float[441];
        for (int i = 0; i < mono.length; i++) {
            mono[i] = (float) Math.sin(2.0 * Math.PI * 110.0 * i / 44_100.0);
        }
        assertTrue(bridge.feedBus("music", mono, 0, mono.length, 1_000L).isEmpty());
        assertEquals(0L, bridge.emittedFrameCount());

        float[] stereo = new float[441 * 2];
        for (int i = 0; i < 441; i++) {
            stereo[i * 2] = mono[i];
            stereo[i * 2 + 1] = 0.0f;
        }
        List<HapticAudioBridge.HapticPcmFrame> frames = bridge.feedStereoInterleaved(stereo, 0, 441, 2_000L);
        assertFalse(frames.isEmpty());
        assertTrue(frames.stream().allMatch(HapticAudioBridge.HapticPcmFrame::isValid));
        assertEquals(frames.size(), bridge.drainFrames().size());
        assertTrue(bridge.pollFrame().isEmpty());
    }

    private static float measureSteadyRms(double freqHz) {
        HapticAudioBridge bridge = new HapticAudioBridge();
        int n = 4800; // 100 ms bei 48 kHz
        float[] buf = new float[n];
        for (int i = 0; i < n; i++) {
            buf[i] = (float) (0.7 * Math.sin(2.0 * Math.PI * freqHz * i / 48_000.0));
        }
        List<HapticAudioBridge.HapticPcmFrame> frames = bridge.feedMono(buf, 0, n, 10_000L);
        // Erste Einschwingphase überspringen, zweite Hälfte messen
        int half = frames.size() / 2;
        float[] tail = new float[(frames.size() - half) * bridge.packetFrames()];
        int idx = 0;
        for (int i = half; i < frames.size(); i++) {
            float[] left = frames.get(i).leftPcm();
            System.arraycopy(left, 0, tail, idx, left.length);
            idx += left.length;
        }
        return AudioDsp.computeRms(tail, 0, idx);
    }
}
