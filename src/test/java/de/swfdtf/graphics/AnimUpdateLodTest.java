package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #4851}: Animations-LOD – Kosten für 1000 Charaktere und ruckelfreie Wiedergabe. */
@Timeout(value = 2, unit = TimeUnit.MINUTES)
class AnimUpdateLodTest {

    private static final int BONES = 64;
    private static final float DT = 1f / 60f;
    private static final List<AnimUpdateLod.Tier> TIERS = List.of(
            new AnimUpdateLod.Tier(10f, 1, 0), new AnimUpdateLod.Tier(25f, 2, 0),
            new AnimUpdateLod.Tier(50f, 4, 1), new AnimUpdateLod.Tier(1000f, 8, 2));

    /** Wirbelsäule mit 8 Knochen, daran 8 Ketten zu je 7 Knochen. */
    private static SkeletonAsset skeleton() {
        String[] names = new String[BONES];
        int[] parents = new int[BONES];
        float[] bind = new float[BONES * PoseBuffer.FLOATS_PER_BONE];
        for (int b = 0; b < BONES; b++) {
            names[b] = "bone" + b;
            parents[b] = b < 8 ? b - 1 : (b % 7 == 1 ? (b - 8) / 7 : b - 1);
            int o = b * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.TY] = 0.1f;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("crowd", names, parents, bind, null);
    }

    /** Nahtlose 2-Sekunden-Schleife: jeder Knochen pendelt sinusförmig um Z. */
    private static ClipAsset clip(SkeletonAsset skeleton) {
        int frames = 61;
        float[] samples = new float[frames * BONES * PoseBuffer.FLOATS_PER_BONE];
        float[] bind = skeleton.bindLocalPose();
        for (int f = 0; f < frames; f++) {
            System.arraycopy(bind, 0, samples, f * bind.length, bind.length);
            for (int b = 0; b < BONES; b++) {
                double half = 0.5 * 0.15 * Math.sin(2 * Math.PI * f / (frames - 1) + b);
                int o = f * bind.length + b * PoseBuffer.FLOATS_PER_BONE;
                samples[o + PoseBuffer.QZ] = (float) Math.sin(half);
                samples[o + PoseBuffer.QW] = (float) Math.cos(half);
            }
        }
        return new ClipAsset("sway", BONES, frames, 30f, samples);
    }

    private static float[] reference(SkeletonAsset skeleton, ClipAsset clip, float time) {
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        clip.sample(time, pose, 0);
        float[] out = new float[BONES * 16];
        skeleton.computeSkinningMatrices(pose, 0, out);
        return out;
    }

    private static float[] palette(AnimUpdateLod lod, int id) {
        float[] out = new float[BONES * 16];
        System.arraycopy(lod.palettes(), lod.paletteOffset(id), out, 0, out.length);
        return out;
    }

    private static float maxDifference(float[] a, float[] b) {
        float max = 0f;
        for (int i = 0; i < a.length; i++) {
            max = Math.max(max, Math.abs(a[i] - b[i]));
        }
        return max;
    }

    @Test
    void nearCharactersAreEvaluatedEveryFrameAndMatchFullEvaluationExactly() {
        SkeletonAsset skeleton = skeleton();
        ClipAsset clip = clip(skeleton);
        AnimUpdateLod lod = new AnimUpdateLod(skeleton, 1, TIERS);
        lod.add(clip, 0f);
        lod.setPosition(0, 0f, 0f, 3f);
        float time = 0f;
        for (int frame = 0; frame < 300; frame++) {
            lod.update(DT, 0f, 0f, 0f);
            time = (time + DT) % clip.duration();
            assertEquals(1, lod.lastEvaluations());
            assertArrayEquals(reference(skeleton, clip, time), palette(lod, 0), 1e-5f, "Frame " + frame);
        }
    }

    @Test
    void interpolatedTiersAreEvaluatedRarelyButNeverStallOrJump() {
        SkeletonAsset skeleton = skeleton();
        ClipAsset clip = clip(skeleton);
        float[] distances = {18f, 40f, 90f};
        for (int t = 0; t < distances.length; t++) {
            AnimUpdateLod lod = new AnimUpdateLod(skeleton, 1, TIERS);
            lod.add(clip, 0f);
            lod.setPosition(0, distances[t], 0f, 0f);
            int interval = TIERS.get(t + 1).updateInterval();
            float time = 0f;
            float[] previous = null;
            float[] previousReference = null;
            int evaluations = 0;
            float maxStep = 0f;
            float maxReferenceStep = 0f;
            float minStep = Float.MAX_VALUE;
            for (int frame = 0; frame < 240; frame++) {
                lod.update(DT, 0f, 0f, 0f);
                time = (time + DT) % clip.duration();
                float[] now = palette(lod, 0);
                float[] expected = reference(skeleton, clip, time);
                evaluations += lod.lastEvaluations();
                if (frame > interval) {
                    // Wurzelketten (Knochen 0..7) werden in keiner Stufe weggelassen
                    float[] a = java.util.Arrays.copyOf(now, 8 * 16);
                    float step = maxDifference(a, java.util.Arrays.copyOf(previous, 8 * 16));
                    maxStep = Math.max(maxStep, step);
                    minStep = Math.min(minStep, step);
                    maxReferenceStep = Math.max(maxReferenceStep,
                            maxDifference(java.util.Arrays.copyOf(expected, 8 * 16),
                                    java.util.Arrays.copyOf(previousReference, 8 * 16)));
                }
                previous = now;
                previousReference = expected;
            }
            assertEquals(t + 1, lod.tierOf(0));
            assertTrue(evaluations <= 240 / interval + 2, "Auswertungen: " + evaluations);
            assertTrue(maxStep <= 1.5f * maxReferenceStep, "Sprung: " + maxStep + " vs " + maxReferenceStep);
            assertTrue(minStep > 0f, "stehendes Bild in Stufe " + (t + 1));
        }
    }

    @Test
    void tierChangesStayContinuousAndDroppedLeafBonesFollowTheirParent() {
        SkeletonAsset skeleton = skeleton();
        ClipAsset clip = clip(skeleton);
        AnimUpdateLod lod = new AnimUpdateLod(skeleton, 1, TIERS);
        lod.add(clip, 0f);
        lod.setPosition(0, 90f, 0f, 0f);
        float[] previous = null;
        float maxStep = 0f;
        for (int frame = 0; frame < 400; frame++) {
            // Kamera fährt vom Fernbereich bis in den Nahbereich
            lod.update(DT, Math.min(85f, frame * 0.25f), 0f, 0f);
            float[] now = java.util.Arrays.copyOf(palette(lod, 0), 8 * 16);
            if (previous != null) {
                maxStep = Math.max(maxStep, maxDifference(now, previous));
            }
            previous = now;
        }
        assertEquals(0, lod.tierOf(0));
        float reference = 0f;
        float[] last = null;
        for (int frame = 0; frame < 120; frame++) {
            float[] now = java.util.Arrays.copyOf(reference(skeleton, clip, frame * DT), 8 * 16);
            reference = last == null ? 0f : Math.max(reference, maxDifference(now, last));
            last = now;
        }
        assertTrue(maxStep <= 2f * reference, "Sprung beim Stufenwechsel: " + maxStep + " vs " + reference);

        AnimUpdateLod far = new AnimUpdateLod(skeleton, 1, TIERS);
        far.add(clip, 0f);
        far.setPosition(0, 90f, 0f, 0f);
        far.update(DT, 0f, 0f, 0f);
        float[] p = palette(far, 0);
        int leaf = BONES - 1;
        assertTrue(skeleton.isLeaf(leaf));
        // zwei Ebenen entfallen: Blatt und dessen Elternknochen teilen die Matrix des Großelternknochens
        int kept = skeleton.parent(skeleton.parent(leaf));
        assertArrayEquals(java.util.Arrays.copyOfRange(p, kept * 16, kept * 16 + 16),
                java.util.Arrays.copyOfRange(p, leaf * 16, leaf * 16 + 16));
    }

    @Test
    void thousandCharacterCrowdStaysBelowFiveMillisecondsPerFrame() {
        SkeletonAsset skeleton = skeleton();
        ClipAsset clip = clip(skeleton);
        AnimUpdateLod lod = new AnimUpdateLod(skeleton, 1000, TIERS);
        Random random = new Random(4851);
        for (int i = 0; i < 1000; i++) {
            lod.add(clip, random.nextFloat() * clip.duration());
            double radius = 80 * Math.sqrt(random.nextDouble());
            double angle = random.nextDouble() * 2 * Math.PI;
            lod.setPosition(i, (float) (radius * Math.cos(angle)), 0f, (float) (radius * Math.sin(angle)));
        }
        for (int frame = 0; frame < 150; frame++) {
            lod.update(DT, 0f, 0f, 0f);
        }
        // je Fenster zählt der teuerste Frame eines vollen 8er-Zyklus; bestes Fenster aus 20
        long best = Long.MAX_VALUE;
        int maxEvaluations = 0;
        for (int window = 0; window < 20; window++) {
            long worst = 0;
            for (int frame = 0; frame < 8; frame++) {
                long start = System.nanoTime();
                lod.update(DT, 0f, 0f, 0f);
                worst = Math.max(worst, System.nanoTime() - start);
                maxEvaluations = Math.max(maxEvaluations, lod.lastEvaluations());
            }
            best = Math.min(best, worst);
        }
        System.out.println("#4851 1000 Charaktere, " + BONES + " Bones: " + best + " ns/Frame (schlechtester Frame, "
                + "bestes Fenster), max. " + maxEvaluations + " Auswertungen/Frame");
        assertTrue(maxEvaluations < 400, "Versatz verteilt die Auswertungen: " + maxEvaluations);
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
            assertTrue(best < 5_000_000L, "Frame-Kosten: " + best + " ns");
        }
    }
}
