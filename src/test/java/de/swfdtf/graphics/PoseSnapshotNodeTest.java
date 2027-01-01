package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4874}: {@link PoseSnapshotNode} stellt eine gespeicherte Pose bitidentisch
 * wieder her.
 */
class PoseSnapshotNodeTest {

    @Test
    void restoresCapturedPoseBitIdentically() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        PoseBuffer source = new PoseBuffer(skeleton, 1);
        SplittableRandom rng = new SplittableRandom(4874L);
        for (int b = 0; b < skeleton.boneCount(); b++) {
            double[] q = AnimationTestData.euler(rng.nextDouble(), rng.nextDouble(), rng.nextDouble());
            source.setBone(0, b,
                    (float) rng.nextDouble() - 0.5f,
                    b == 0 ? -0.0f : (float) rng.nextDouble(),
                    (float) rng.nextDouble(),
                    (float) q[0], (float) q[1], (float) q[2], (float) q[3],
                    1.0f, 1.0f, 1.0f);
        }

        PoseSnapshotNode node = new PoseSnapshotNode(skeleton);
        assertFalse(node.hasSnapshot());
        assertThrows(IllegalStateException.class, () -> node.restore(new PoseBuffer(skeleton, 1), 0));

        node.capture(source, 0);
        assertTrue(node.hasSnapshot());

        // Quellpuffer komplett überschreiben
        source.setBindPose(0);

        PoseBuffer restored = new PoseBuffer(skeleton, 1);
        node.restore(restored, 0);

        // Erneut capture gegen restaurierte Kopie über gespeicherte Rohbits prüfen
        PoseBuffer expected = new PoseBuffer(skeleton, 1);
        node.restore(expected, 0);
        for (int b = 0; b < skeleton.boneCount(); b++) {
            for (int ch = 0; ch < PoseBuffer.FLOATS_PER_BONE; ch++) {
                assertEquals(
                        Float.floatToRawIntBits(expected.get(ch, 0, b)),
                        Float.floatToRawIntBits(restored.get(ch, 0, b)),
                        "Bitabweichung bei Bone " + b + " Kanal " + ch);
            }
        }
        assertEquals(Float.floatToRawIntBits(-0.0f), Float.floatToRawIntBits(restored.get(PoseBuffer.TY, 0, 0)));
    }
}
