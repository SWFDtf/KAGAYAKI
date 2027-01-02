package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanztest für {@code #4910}: {@link SequencerAnimTrack} liefert bei wiederholter und umgekehrter
 * Frame-Abtastung (Editor-Scrubbing vs. Build) bitidentische Posen samt Root-Offset.
 */
class SequencerAnimTrackTest {

    @Test
    void cutsceneEvaluatesDeterministicallyAndFrameIdentically() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        ClipAsset clipA = AnimationTestData.mocap(skeleton, 61, 60f, 49101L);
        ClipAsset clipB = AnimationTestData.mocap(skeleton, 61, 60f, 49102L);

        SequencerAnimTrack track = new SequencerAnimTrack(skeleton, 0, List.of(
                new SequencerAnimTrack.Segment(clipA, 0.0f, 1.0f, 0.0f, 0.1f, 0.2f, 2.0f, 0.0f, 3.0f),
                new SequencerAnimTrack.Segment(clipB, 0.8f, 1.8f, 0.0f, 0.2f, 0.1f, -1.0f, 0.5f, 4.0f)));

        float fps = 60f;
        PoseBuffer forward = new PoseBuffer(skeleton, 108);
        for (int f = 0; f < 108; f++) {
            track.evaluateFrame(f, fps, forward, f);
        }

        // Rückwärts-Scrubbing muss bitidentische Posen liefern
        PoseBuffer scrubbed = new PoseBuffer(skeleton, 1);
        for (int f = 107; f >= 0; f--) {
            track.evaluateFrame(f, fps, scrubbed, 0);
            for (int b = 0; b < skeleton.boneCount(); b++) {
                for (int ch = 0; ch < PoseBuffer.FLOATS_PER_BONE; ch++) {
                    assertEquals(
                            Float.floatToRawIntBits(forward.get(ch, f, b)),
                            Float.floatToRawIntBits(scrubbed.get(ch, 0, b)),
                            "Abweichung bei Frame " + f + " Bone " + b + " Kanal " + ch);
                }
            }
        }
    }
}
