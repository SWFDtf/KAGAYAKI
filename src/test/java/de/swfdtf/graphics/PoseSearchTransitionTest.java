package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4931}: Übergangs-Pose-Fehler sinkt im Mittel um mindestens 60 % gegenüber Frame 0.
 */
class PoseSearchTransitionTest {

    private static SkeletonAsset twoBoneRig() {
        String[] names = {"root", "legL", "legR"};
        int[] parents = {-1, 0, 0};
        float[] bind = new float[3 * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < 3; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("rig", names, parents, bind, null);
    }

    private static ClipAsset walkCycle(SkeletonAsset rig, int frames) {
        int bones = rig.boneCount();
        float[] samples = new float[frames * bones * PoseBuffer.FLOATS_PER_BONE];
        Quaternionf q = new Quaternionf();
        for (int f = 0; f < frames; f++) {
            double phase = (2.0 * Math.PI * f) / frames;
            // Root hebt/senkt sich leicht, beide Beine sind phasenversetzt -> eindeutiger Zyklus
            int r = (f * bones) * PoseBuffer.FLOATS_PER_BONE;
            samples[r + PoseBuffer.TY] = (float) (0.05 * Math.cos(phase));
            samples[r + PoseBuffer.QW] = 1f;
            samples[r + PoseBuffer.SX] = 1f;
            samples[r + PoseBuffer.SY] = 1f;
            samples[r + PoseBuffer.SZ] = 1f;

            int l = r + PoseBuffer.FLOATS_PER_BONE;
            q.identity().rotateX((float) (0.65 * Math.cos(phase))).normalize();
            samples[l + PoseBuffer.QX] = q.x;
            samples[l + PoseBuffer.QY] = q.y;
            samples[l + PoseBuffer.QZ] = q.z;
            samples[l + PoseBuffer.QW] = q.w;
            samples[l + PoseBuffer.SX] = 1f;
            samples[l + PoseBuffer.SY] = 1f;
            samples[l + PoseBuffer.SZ] = 1f;

            int rr = l + PoseBuffer.FLOATS_PER_BONE;
            q.identity().rotateX((float) (0.65 * Math.sin(phase))).normalize();
            samples[rr + PoseBuffer.QX] = q.x;
            samples[rr + PoseBuffer.QY] = q.y;
            samples[rr + PoseBuffer.QZ] = q.z;
            samples[rr + PoseBuffer.QW] = q.w;
            samples[rr + PoseBuffer.SX] = 1f;
            samples[rr + PoseBuffer.SY] = 1f;
            samples[rr + PoseBuffer.SZ] = 1f;
        }
        return new ClipAsset("walk", bones, frames, 30f, samples);
    }

    @Test
    void poseSearchReducesTransitionErrorByMoreThanSixtyPercentOnAverage() {
        SkeletonAsset rig = twoBoneRig();
        ClipAsset target = walkCycle(rig, 40);
        PoseSearchTransition matcher = new PoseSearchTransition();
        PoseBuffer current = new PoseBuffer(rig, 1);

        double sumReduction = 0.0;
        int trials = 0;
        for (int f = 10; f <= 30; f++) {
            target.sample(f / target.frameRate(), current, 0);
            PoseSearchTransition.SearchResult result = matcher.findBestEntryFrame(current, 0, target);
            assertTrue(Math.abs(result.bestFrame() - f) <= 1,
                    "Erwartet Frame " + f + ", erhalten " + result.bestFrame());
            sumReduction += result.errorReduction();
            trials++;
        }
        double meanReduction = sumReduction / trials;
        assertTrue(meanReduction > 0.60, "Mittlere Fehlerreduktion: " + (meanReduction * 100.0) + " %");
    }
}
