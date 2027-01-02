package de.swfdtf.tools;

import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanztest für {@code #4976}: Schieberegler auf 50 % ergibt exakt den gemittelten Pose-Wert.
 */
class TweenMachineTest {

    private static SkeletonAsset singleBone() {
        float[] bind = {0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 1f};
        return new SkeletonAsset("single", new String[] {"root"}, new int[] {-1}, bind, null);
    }

    @Test
    void fiftyPercentSliderProducesExactAveragePoseAndSupportsOvershoot() {
        SkeletonAsset skeleton = singleBone();
        PoseBuffer prev = new PoseBuffer(skeleton, 1);
        PoseBuffer next = new PoseBuffer(skeleton, 1);
        PoseBuffer out = new PoseBuffer(skeleton, 1);

        prev.set(PoseBuffer.TX, 0, 0, 1.0f);
        next.set(PoseBuffer.TX, 0, 0, 3.0f);
        Quaternionf qA = new Quaternionf().rotateY(0f).normalize();
        Quaternionf qB = new Quaternionf().rotateY((float) Math.toRadians(60.0)).normalize();
        prev.set(PoseBuffer.QY, 0, 0, qA.y);
        prev.set(PoseBuffer.QW, 0, 0, qA.w);
        next.set(PoseBuffer.QY, 0, 0, qB.y);
        next.set(PoseBuffer.QW, 0, 0, qB.w);

        TweenMachine machine = new TweenMachine();
        machine.evaluate(prev, 0, next, 0, 0.5f, out, 0);
        assertEquals(2.0f, out.get(PoseBuffer.TX, 0, 0), 1e-6f);
        Quaternionf qMid = new Quaternionf(
                out.get(PoseBuffer.QX, 0, 0),
                out.get(PoseBuffer.QY, 0, 0),
                out.get(PoseBuffer.QZ, 0, 0),
                out.get(PoseBuffer.QW, 0, 0));
        Quaternionf expectedMid = new Quaternionf().rotateY((float) Math.toRadians(30.0)).normalize();
        assertEquals(1.0f, Math.abs(qMid.dot(expectedMid)), 1e-5f);

        // Overshoot bei 125 %
        machine.evaluate(prev, 0, next, 0, 1.25f, out, 0);
        assertEquals(3.5f, out.get(PoseBuffer.TX, 0, 0), 1e-6f);
    }
}
