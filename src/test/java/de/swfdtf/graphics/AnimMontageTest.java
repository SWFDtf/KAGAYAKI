package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4872}: Combo-Montage springt bei Eingabe innerhalb des Fensters korrekt in den
 * nächsten Abschnitt und ignoriert Eingaben außerhalb.
 */
class AnimMontageTest {

    @Test
    void comboMontageBranchesOnlyInsideInputWindow() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        ClipAsset clip = AnimationTestData.mocap(skeleton, 121, 60f, 4872L);

        List<AnimMontage.Section> sections = List.of(
                new AnimMontage.Section("attack1", 0.0f, 0.5f, null, 0.25f, 0.45f),
                new AnimMontage.Section("attack2", 0.5f, 1.0f, null, 0.25f, 0.45f),
                new AnimMontage.Section("attack3", 1.0f, 1.5f, null, 0.0f, 0.4f));

        AnimMontage montage = new AnimMontage(clip, "FullBody", 0.1f, 0.1f, sections);
        assertEquals("FullBody", montage.slotName());

        // Außerhalb des Fensters wird ignoriert -> Montage endet nach attack1
        AnimMontage.Playback missed = montage.play("attack1");
        assertFalse(missed.triggerBranch("attack2"));
        missed.advance(0.65f);
        assertTrue(missed.isFinished());

        // Innerhalb des Fensters -> springt von attack1 -> attack2 -> attack3
        AnimMontage.Playback combo = montage.play("attack1");
        combo.advance(0.30f);
        assertTrue(combo.isInBranchWindow());
        assertEquals(1.0f, combo.blendWeight(), 1e-5f);
        assertTrue(combo.triggerBranch("attack2"));

        combo.advance(0.25f);
        assertEquals("attack2", combo.currentSection().name());
        combo.advance(0.25f);
        assertTrue(combo.isInBranchWindow());
        assertTrue(combo.triggerBranch("attack3"));

        combo.advance(0.25f);
        assertEquals("attack3", combo.currentSection().name());
        PoseBuffer out = new PoseBuffer(skeleton, 1);
        combo.sample(out, 0);
        assertEquals(clip.value(60, 0, PoseBuffer.TY), out.get(PoseBuffer.TY, 0, 0), 0.1f);
    }
}
