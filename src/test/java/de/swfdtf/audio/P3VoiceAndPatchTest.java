package de.swfdtf.audio;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.state.PreferencesState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class P3VoiceAndPatchTest {

    private static final int RATE = 48000;
    private static final int FRAME = 960;

    /** Das Paket trägt nur seine Nummer; decodiert wird daraus der passende Abschnitt eines 200-Hz-Tons. */
    private static final class ToneDecoder implements VoicePacketDecoder {
        @Override
        public int sampleRate() {
            return RATE;
        }

        @Override
        public int frameSamples() {
            return FRAME;
        }

        @Override
        public boolean supportsFec() {
            return false;
        }

        @Override
        public void decode(byte[] packet, int length, float[] out) {
            int seq = (packet[0] & 0xFF) << 8 | packet[1] & 0xFF;
            for (int i = 0; i < out.length; i++) {
                out[i] = (float) (0.5 * Math.sin(2 * Math.PI * 200.0 * (seq * FRAME + i) / RATE));
            }
        }

        @Override
        public void decodeFec(byte[] nextPacket, int length, float[] out) {
            conceal(out);
        }

        @Override
        public void conceal(float[] out) {
            java.util.Arrays.fill(out, 0.0f);
        }
    }

    @Test
    void playoutSurvivesTenToEightyMillisecondsJitterWithoutGapsOrClicks() {
        AdaptiveVoicePlayout playout = new AdaptiveVoicePlayout(new ToneDecoder(), RATE);
        Random random = new Random(7);
        int packets = 1500;
        double[] arrival = new double[packets];
        for (int i = 0; i < packets; i++) {
            arrival[i] = i * 20.0 + 10.0 + random.nextDouble() * 70.0;
        }
        float[] out = new float[FRAME];
        boolean[] sent = new boolean[packets];
        int oldest = 0;
        int silent = 0;
        int frames = 0;
        float previous = 0.0f;
        float maxStep = 0.0f;
        for (int tick = 0; tick < packets; tick++) {
            double now = tick * 20.0;
            for (int i = oldest; i < Math.min(packets, tick + 1); i++) {
                if (!sent[i] && arrival[i] <= now) {
                    playout.push(i, new byte[] {(byte) (i >> 8), (byte) i}, 2, arrival[i]);
                    sent[i] = true;
                }
            }
            while (oldest < packets && sent[oldest]) {
                oldest++;
            }
            playout.pull(out);
            if (tick < 100) {
                previous = out[FRAME - 1];
                continue;
            }
            float peak = 0.0f;
            for (float sample : out) {
                maxStep = Math.max(maxStep, Math.abs(sample - previous));
                previous = sample;
                peak = Math.max(peak, Math.abs(sample));
            }
            frames++;
            silent += peak < 0.1f ? 1 : 0;
        }
        assertTrue(silent <= frames / 100, "silent frames " + silent + " of " + frames);
        assertTrue(maxStep < 0.05f, "step " + maxStep);
        assertTrue(playout.targetDepth() >= 3 && playout.targetDepth() <= 6, "depth " + playout.targetDepth());
        assertEquals(0, playout.buffer().resyncs());
    }

    @Test
    void sysExBankRoundTripsEveryParameter(@TempDir Path dir) throws IOException {
        PolyBlepSynth.Dadsr env = new PolyBlepSynth.Dadsr(0.01, 0.123456789, 0.2, 0.7, 1.5);
        PolyBlepSynth.Patch patch = new PolyBlepSynth.Patch(PolyBlepSynth.Waveform.PULSE, 0.31,
                PolyBlepSynth.FilterMode.BANDPASS, 812.5, PolyBlepSynth.FilterMode.HIGHPASS, 55.25, 0.9, env, env,
                -2.5, env, 12.0);
        Path file = dir.resolve("bank.syx");
        SynthPatchSysEx.writeBank(file, List.of(new SynthPatchSysEx.Named("Bass Ä", patch),
                new SynthPatchSysEx.Named("Open", PolyBlepSynth.Patch.open(PolyBlepSynth.Waveform.SAW))));
        List<SynthPatchSysEx.Named> back = SynthPatchSysEx.readBank(file);
        assertEquals(new SynthPatchSysEx.Named("Bass Ä", patch), back.get(0));
        assertEquals("Open", back.get(1).name());

        byte[] message = SynthPatchSysEx.encode("x", patch);
        for (int i = 1; i < message.length - 1; i++) {
            assertTrue((message[i] & 0x80) == 0);
        }
        assertEquals(message.length, SynthPatchSysEx.toMidi(message).getLength());
        message[10] ^= 1;
        assertThrows(IllegalArgumentException.class, () -> SynthPatchSysEx.decode(message));
    }

    @Test
    void beatJumpsToOneAndDecaysExponentially() {
        AudioReactiveEnvelope envelope = new AudioReactiveEnvelope();
        envelope.update(0.0f, 0.0f, 0.016);
        envelope.pulse();
        envelope.update(0.0f, 0.0f, 0.016);
        assertEquals(1.0f, envelope.beat(), 1e-6f);
        List<Float> values = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            envelope.update(0.0f, 0.0f, 0.016);
            values.add(envelope.beat());
        }
        assertEquals(values.get(1) / values.get(0), values.get(21) / values.get(20), 1e-4f);
        assertTrue(values.get(59) < 0.01f);
        envelope.update(0.8f, 0.5f, 0.016);
        assertEquals(1.0f, envelope.beat(), 1e-6f);
        assertTrue(envelope.bass() > 0.0f && envelope.rms() > 0.0f);
    }

    @Test
    void descriptionWaitsForDialogueAndDucksMusic(@TempDir Path dir) {
        PreferencesState prefs = new PreferencesState();
        AudioEngine audio = new AudioEngine(dir, prefs, null, new EngineLogger(), true);
        audio.init();
        for (String name : List.of("d.ogg", "m.ogg", "v.ogg", "v2.ogg")) {
            audio.registerInMemoryAudio(name, AudioDecoder.synthesizeTone(220.0, 2.0, 22050, 0.5f));
        }
        audio.play("description", "d.ogg", false, 0.0, 1.0);
        assertTrue(!audio.getChannel("description").isPlaying(), "off by default");

        prefs.setAudioDescription(true);
        audio.play("music", "m.ogg", true, 0.0, 1.0);
        audio.play("voice", "v.ogg", false, 0.0, 1.0);
        audio.play("description", "d.ogg", false, 0.0, 1.0);
        assertTrue(!audio.getChannel("description").isPlaying(), "waits for the dialogue gap");
        audio.stop("voice", 0.0);
        audio.update(0.016);
        assertTrue(audio.getChannel("description").isPlaying());
        audio.update(0.016);
        assertTrue(audio.getChannel("music").getDuckGain() <= 0.3f + 1e-6f);

        audio.play("voice", "v2.ogg", false, 0.0, 1.0);
        assertTrue(!audio.getChannel("voice").isPlaying(), "dialogue waits for the description");
        audio.stop("description", 0.0);
        audio.update(0.016);
        assertTrue(audio.getChannel("voice").isPlaying());
        audio.dispose();
    }
}
