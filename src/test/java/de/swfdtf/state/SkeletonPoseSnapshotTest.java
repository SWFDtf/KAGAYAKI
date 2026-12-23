package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die Skelett-Pose-Serialisierung ({@code #1107}).
 */
class SkeletonPoseSnapshotTest {

    private static SkeletonPoseSnapshot midBipedStep() {
        return new SkeletonPoseSnapshot(
                4_321L,
                new float[] {0.3f, -1.2f, 0.75f, 2.5f},
                new SkeletonPoseSnapshot.IkTarget[] {
                    new SkeletonPoseSnapshot.IkTarget(1, 12.5f, -3.25f, 0.6f),
                    new SkeletonPoseSnapshot.IkTarget(2, -7.0f, 0.0f, 1.0f),
                },
                new float[] {0.031f, -0.004f});
    }

    @Test
    void quickLoadRestoresPoseBitExactlyDuringActiveIkStep() {
        SkeletonPoseSnapshot captured = midBipedStep();
        SkeletonPoseSnapshot restored = SkeletonPoseSnapshot.decode(captured.encode());

        assertTrue(restored.sameBits(captured));
        assertEquals(captured.tick(), restored.tick());
        assertArrayEquals(captured.localAngles(), restored.localAngles());
        assertEquals(captured.ikTargets()[0], restored.ikTargets()[0]);
    }

    @Test
    void sameBitsDistinguishesSignedZeroAndNaN() {
        SkeletonPoseSnapshot zero = new SkeletonPoseSnapshot(1, new float[] {0.0f},
                new SkeletonPoseSnapshot.IkTarget[0], new float[0]);
        SkeletonPoseSnapshot negativeZero = new SkeletonPoseSnapshot(1, new float[] {-0.0f},
                new SkeletonPoseSnapshot.IkTarget[0], new float[0]);
        SkeletonPoseSnapshot nan = new SkeletonPoseSnapshot(1, new float[] {Float.NaN},
                new SkeletonPoseSnapshot.IkTarget[0], new float[0]);
        assertFalse(zero.sameBits(negativeZero));
        assertTrue(nan.sameBits(SkeletonPoseSnapshot.decode(nan.encode())));
    }

    @Test
    void rejectsForeignData() {
        assertThrows(IllegalArgumentException.class, () -> SkeletonPoseSnapshot.decode(new byte[12]));
    }
}
