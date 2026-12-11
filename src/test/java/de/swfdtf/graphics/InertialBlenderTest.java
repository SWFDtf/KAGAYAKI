package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link InertialBlender} ({@code #4830}). */
@Timeout(120)
class InertialBlenderTest {

    private final SkeletonAsset skeleton = AnimationTestData.humanoid(false);

    /** Glatte analytische Quelle, damit Geschwindigkeitssprünge nicht aus der Clip-Abtastung stammen. */
    private PoseSource smooth(double seed) {
        return new PoseSource() {
            @Override
            public float duration() {
                return 100f;
            }

            @Override
            public int boneCount() {
                return skeleton.boneCount();
            }

            @Override
            public void sample(float time, PoseBuffer out, int pose) {
                for (int b = 0; b < skeleton.boneCount(); b++) {
                    double p = seed * 1.3 + b * 0.37;
                    double[] q = AnimationTestData.euler(0.8 * Math.sin(3 * time + p), 0.5 * Math.sin(2 * time + 2 * p),
                            0.4 * Math.cos(2.5 * time + p + seed));
                    out.setBone(pose, b, (float) (0.3 * Math.sin(4 * time + p)), (float) (seed * 0.2),
                            (float) (0.2 * Math.cos(3 * time + p)), (float) q[0], (float) q[1], (float) q[2],
                            (float) q[3], 1f, 1f, 1f);
                }
            }
        };
    }

    /**
     * Größte Geschwindigkeitsänderung zwischen zwei Frames über alle Kanäle; Wechsel bei t = 1 s, Abklingen
     * über 0,4 s.
     */
    private double worstVelocityJump(float dt, boolean inertial) {
        PoseSource a = smooth(1);
        PoseSource b = smooth(2);
        InertialBlender blender = new InertialBlender(skeleton);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        PoseBuffer target = new PoseBuffer(skeleton, 2);
        float[][] h = new float[3][pose.poseStride()];
        int frames = Math.round(2f / dt);
        int switchAt = frames / 2;
        double worst = 0;
        for (int f = 0; f < frames; f++) {
            if (f == switchAt && inertial) {
                b.sample((f - 1) * dt, target, 0);
                b.sample((f - 2) * dt, target, 1);
                blender.transition(target, 0, target, 1, 0.4f);
            }
            (f < switchAt ? a : b).sample(f * dt, pose, 0);
            if (inertial) {
                blender.apply(pose, 0, dt);
            }
            float[] oldest = h[0];
            h[0] = h[1];
            h[1] = h[2];
            h[2] = oldest;
            pose.readBlock(0, h[2], 0);
            if (f >= 2) {
                for (int i = 0; i < h[2].length; i++) {
                    worst = Math.max(worst, Math.abs((h[2][i] - 2.0 * h[1][i] + h[0][i]) / dt));
                }
            }
        }
        assertTrue(!blender.isActive(), "Übergang beendet");
        return worst;
    }

    @Test
    void transitionCreatesNoVelocityJumps() {
        double coarse = worstVelocityJump(1f / 120f, true);
        double fine = worstVelocityJump(1f / 480f, true);
        double cut = worstVelocityJump(1f / 120f, false);
        System.out.printf("#4830: max. Δv/Frame inertial %.3f (120 Hz), %.3f (480 Hz), harter Schnitt %.1f%n",
                coarse, fine, cut);
        // stetige Geschwindigkeit: Δv je Frame schrumpft mit dem Zeitschritt (Sprung bliebe konstant oder wüchse)
        assertTrue(fine < 0.4 * coarse, coarse + " -> " + fine);
        assertTrue(coarse < 0.02 * cut, coarse + " vs. " + cut);
    }

    @Test
    void outputStartsAtTheSourceMotionAndEndsOnTheTarget() {
        PoseSource a = smooth(1);
        PoseSource b = smooth(2);
        InertialBlender blender = new InertialBlender(skeleton);
        PoseBuffer pose = new PoseBuffer(skeleton, 2);
        PoseBuffer target = new PoseBuffer(skeleton, 2);
        float dt = 1f / 1000f;
        a.sample(0f, pose, 0);
        blender.apply(pose, 0, dt);
        a.sample(dt, pose, 0);
        blender.apply(pose, 0, dt);
        b.sample(dt, target, 0);
        b.sample(0f, target, 1);
        blender.transition(target, 0, target, 1, 0.1f);
        b.sample(2 * dt, pose, 0);
        blender.apply(pose, 0, dt);
        a.sample(2 * dt, pose, 1);
        for (int ch = 0; ch < PoseBuffer.FLOATS_PER_BONE; ch++) {
            for (int bone = 0; bone < skeleton.boneCount(); bone++) {
                assertEquals(pose.get(ch, 1, bone), pose.get(ch, 0, bone), 2e-3f, "Start folgt der alten Bewegung");
            }
        }
        for (int f = 3; f <= 110; f++) {
            b.sample(f * dt, pose, 0);
            blender.apply(pose, 0, dt);
        }
        b.sample(110 * dt, pose, 1);
        assertEquals(pose.get(PoseBuffer.QX, 1, 3), pose.get(PoseBuffer.QX, 0, 3), 0f);
    }

    @Test
    void transitionCostsAtLeastFortyPercentLessThanCrossfade() {
        SkeletonAsset full = AnimationTestData.humanoid();
        ClipAsset[] clips = new ClipAsset[4];
        for (int i = 0; i < clips.length; i++) {
            clips[i] = AnimationTestData.mocap(full, 90, 30f, 10L + i);
        }
        // Quell- und Zielzustand sind je ein Zwei-Clip-Blend; Crossfade = vorhandener Zustandsknoten
        AnimGraph.Builder fadeBuilder = AnimGraph.builder(full);
        int w = fadeBuilder.parameter("w", 0.5f);
        int state = fadeBuilder.parameter("state", 0f);
        int from = fadeBuilder.blend(fadeBuilder.clip(clips[0], 1f, true), fadeBuilder.clip(clips[1], 1f, true), w);
        int to = fadeBuilder.blend(fadeBuilder.clip(clips[2], 1f, true), fadeBuilder.clip(clips[3], 1f, true), w);
        AnimGraphRuntime fade = new AnimGraphRuntime(
                fadeBuilder.build(fadeBuilder.state(state, 1e6f, from, to)), 1, null);
        fade.addCharacter();
        fade.update(0.001f);
        fade.setParameter(0, state, 1f);

        AnimGraph.Builder targetBuilder = AnimGraph.builder(full);
        int w2 = targetBuilder.parameter("w", 0.5f);
        AnimGraphRuntime target = new AnimGraphRuntime(targetBuilder.build(targetBuilder.blend(
                targetBuilder.clip(clips[2], 1f, true), targetBuilder.clip(clips[3], 1f, true), w2)), 1, null);
        target.addCharacter();

        InertialBlender blender = new InertialBlender(full);
        PoseBuffer history = new PoseBuffer(full, 2);
        clips[0].sample(0f, history, 0);
        blender.apply(history, 0, 0.001f);
        blender.apply(history, 0, 0.001f);
        clips[2].sample(0.5f, history, 1);
        blender.transition(history, 1, history, 1, 1e6f);

        fade.update(0.001f);
        target.update(0.001f);
        long fadeNodes = fade.lastEvaluatedNodes();
        long targetNodes = target.lastEvaluatedNodes();
        assertTrue(targetNodes <= 0.6 * fadeNodes, targetNodes + " vs. " + fadeNodes);

        long fadeBest = Long.MAX_VALUE;
        long inertialBest = Long.MAX_VALUE;
        int iterations = 2000;
        for (int round = 0; round < 40; round++) {
            long t0 = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                fade.update(0.001f);
            }
            long t1 = System.nanoTime();
            for (int i = 0; i < iterations; i++) {
                target.update(0.001f);
                blender.apply(target.output(), 0, 0.001f);
            }
            long t2 = System.nanoTime();
            fadeBest = Math.min(fadeBest, t1 - t0);
            inertialBest = Math.min(inertialBest, t2 - t1);
        }
        assertTrue(blender.isActive(), "während des Übergangs gemessen");
        double saving = 1.0 - inertialBest / (double) fadeBest;
        System.out.printf("#4830: Crossfade %d ns, Inertialisierung %d ns je Frame, Ersparnis %.1f %%; Knoten %d/%d%n",
                fadeBest / iterations, inertialBest / iterations, saving * 100, targetNodes, fadeNodes);
        var os = ManagementFactory.getOperatingSystemMXBean();
        if (os.getAvailableProcessors() >= 8 && os.getSystemLoadAverage() < 0.5 * os.getAvailableProcessors()) {
            assertTrue(saving >= 0.4, "Ersparnis " + saving);
        }
    }
}
