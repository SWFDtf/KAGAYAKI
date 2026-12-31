package de.swfdtf.audio;

import de.swfdtf.parser.MmlParser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequencingAndVoiceTest {

    private static final int FS = 48_000;

    @Test
    void sixtyFourFmVoicesPlayTogether() {
        for (FmSynth.Patch patch : List.of(FmSynth.Patch.electricPiano(), FmSynth.Patch.bass())) {
            FmSynth synth = new FmSynth(FS, patch, 64);
            for (int n = 0; n < 80; n++) {
                synth.noteOn(30 + n % 60, 0.8f);
            }
            assertEquals(64, synth.activeVoices());
            float[] out = new float[4800];
            synth.render(out, out.length);
            for (float v : out) {
                assertTrue(Float.isFinite(v));
            }
        }
    }

    @Test
    void fmNoteSoundsAtItsPitchAndDiesAfterRelease() {
        FmSynth synth = new FmSynth(FS, FmSynth.Patch.electricPiano(), 4);
        synth.noteOn(69, 1f);
        float[] out = new float[FS];
        synth.render(out, FS);
        assertTrue(amplitude(out, 4800, 9600, 440, FS) > 0.05);
        synth.noteOff(69);
        synth.render(out, FS);
        assertEquals(0, synth.activeVoices());
    }

    @Test
    void fiveStrikesRotateThroughFiveSamples() {
        StringBuilder sfz = new StringBuilder("<group> key=c4 seq_length=5\n");
        for (int i = 1; i <= 5; i++) {
            sfz.append("<region> sample=snare hit ").append(i).append(".wav seq_position=").append(i)
                    .append(" // take\n");
        }
        SfzInstrument instrument = SfzInstrument.parse(sfz.toString());
        List<String> played = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            played.add(instrument.noteOn(60, 100).getFirst().sample());
        }
        assertEquals("snare hit 1.wav", played.get(0));
        assertEquals("snare hit 5.wav", played.get(4));
        assertEquals(played.subList(0, 5), played.subList(5, 10));
        assertEquals(5, played.stream().distinct().count());
        assertTrue(instrument.noteOn(61, 100).isEmpty());
    }

    @Test
    void mmlCompilesNotesAndReportsColumns() {
        List<MmlParser.Note> notes = MmlParser.parse("t120 o4 l8 cdefg>c4.");
        assertEquals(6, notes.size());
        assertEquals(60, notes.get(0).note());
        assertEquals(72, notes.get(5).note());
        assertEquals(0.25, notes.get(1).startSeconds(), 1e-9);
        assertEquals(0.75, notes.get(5).seconds(), 1e-9);
        assertEquals(4, assertThrows(MmlParser.MmlException.class, () -> MmlParser.parse("cd o9")).column());
        assertEquals(3, assertThrows(MmlParser.MmlException.class, () -> MmlParser.parse("c c99")).column());
    }

    @Test
    void mouthSpritesHoldAtLeast65Ms() {
        MouthSpriteSequencer mouth = new MouthSpriteSequencer(65);
        List<Viseme> fast = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            fast.add(i % 2 == 0 ? Viseme.AI : Viseme.MBP);
        }
        List<Integer> sprites = mouth.sequence(fast, 10);
        int run = 1;
        int changes = 0;
        for (int i = 1; i < sprites.size(); i++) {
            if (sprites.get(i).equals(sprites.get(i - 1))) {
                run++;
            } else {
                assertTrue(changes == 0 || run * 10 >= 65, "held " + run * 10 + " ms");
                run = 1;
                changes++;
            }
        }
        assertTrue(changes > 5);
    }

    @Test
    void voiceDetectorOpensQuicklyAndKeepsTheHangover() {
        VoiceActivityDetector vad = new VoiceActivityDetector(FS, 200, 1);
        float[] tone = sine(300, 0.3, FS / 2, FS);
        for (int i = 0; i < FS / 2; i++) {
            assertTrue(!vad.process(0.0005f * (i % 7 - 3)));
        }
        int opened = -1;
        for (int i = 0; i < tone.length; i++) {
            if (vad.process(tone[i]) && opened < 0) {
                opened = i;
            }
        }
        assertTrue(opened >= 0 && opened <= FS * 15 / 1000, "opened after " + opened);
        int stayed = 0;
        while (vad.process(0f)) {
            stayed++;
        }
        assertEquals(FS / 5, stayed, FS / 100);
        float[] quiet = new float[4800];
        vad.gate(quiet, quiet.length, 0.001f);
        assertTrue(DspTestSupport.amplitude(quiet, 0, 4800, 1000, FS) > 0 && Math.abs(quiet[100]) <= 0.001f);
    }

    @Test
    void stretchingKeepsThePitch() {
        for (double speed : new double[] {0.5, 1.5, 2.0}) {
            float[] out = TimeStretcher.stretch(sine(220, 0.5, FS * 2, FS), FS, speed);
            assertEquals((int) (FS * 2 / speed), out.length);
            assertEquals(0.5, amplitude(out, 4800, 4800 + FS / 4, 220, FS), 0.05);
        }
    }
}
