package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4957}: Explosionssequenz startet alle Komponenten frame-genau zu den gesetzten Zeiten.
 */
class VfxSequenceEditorTest {

    @Test
    void explosionSequenceFiresEveryComponentAtExactStartFrame() {
        VfxSequenceEditor seq = new VfxSequenceEditor(60)
                .addCue(new VfxSequenceEditor.Cue("flash", VfxSequenceEditor.TrackType.LIGHT, 0, 10, 5f))
                .addCue(new VfxSequenceEditor.Cue("burst", VfxSequenceEditor.TrackType.EMITTER, 0, 30, 1f))
                .addCue(new VfxSequenceEditor.Cue("boom", VfxSequenceEditor.TrackType.SOUND, 2, 40, 1f))
                .addCue(new VfxSequenceEditor.Cue("shake", VfxSequenceEditor.TrackType.CAMERA_SHAKE, 3, 20, 0.8f))
                .addCue(new VfxSequenceEditor.Cue("smoke", VfxSequenceEditor.TrackType.EMITTER, 10, 60, 0.6f));

        List<VfxSequenceEditor.Cue> f0 = seq.advanceToFrame(0);
        assertEquals(2, f0.size());
        assertEquals("burst", f0.get(0).id());
        assertEquals("flash", f0.get(1).id());

        assertTrue(seq.advanceToFrame(1).isEmpty());

        List<VfxSequenceEditor.Cue> f2 = seq.advanceToFrame(2);
        assertEquals(1, f2.size());
        assertEquals("boom", f2.get(0).id());

        List<VfxSequenceEditor.Cue> f3 = seq.advanceToFrame(3);
        assertEquals(1, f3.size());
        assertEquals("shake", f3.get(0).id());

        assertTrue(seq.advanceToFrame(9).isEmpty());

        List<VfxSequenceEditor.Cue> f10 = seq.advanceToFrame(10);
        assertEquals(1, f10.size());
        assertEquals("smoke", f10.get(0).id());

        // Replay nach reset() verhält sich identisch
        seq.reset();
        assertEquals(2, seq.advanceToFrame(0).size());
        assertEquals(3, seq.advanceToFrame(10).size());
    }
}
