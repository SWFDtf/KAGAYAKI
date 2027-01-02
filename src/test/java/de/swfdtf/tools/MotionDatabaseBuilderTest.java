package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.MotionMatcher;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4853}: {@link MotionDatabaseBuilder} erzeugt normalisierte Features, Tags,
 * Ausschlussbereiche und {@code .kagmotion}-Dateien; 1 Stunde Mocap (108 000 Frames @ 30 Hz) baut deutlich
 * unter 2 Minuten.
 */
class MotionDatabaseBuilderTest {

    private static SkeletonAsset minimalHumanoid() {
        String[] names = {"hips", "upLegL", "legL", "footL", "upLegR", "legR", "footR"};
        int[] parents = {-1, 0, 1, 2, 0, 4, 5};
        float[] bind = new float[names.length * PoseBuffer.FLOATS_PER_BONE];
        float[][] offsets = {
            {0f, 1.0f, 0f},
            {-0.1f, -0.05f, 0f},
            {0f, -0.45f, 0f},
            {0f, -0.42f, 0f},
            {0.1f, -0.05f, 0f},
            {0f, -0.45f, 0f},
            {0f, -0.42f, 0f}
        };
        for (int b = 0; b < names.length; b++) {
            int o = b * PoseBuffer.FLOATS_PER_BONE;
            bind[o] = offsets[b][0];
            bind[o + 1] = offsets[b][1];
            bind[o + 2] = offsets[b][2];
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("humanoid-min", names, parents, bind, null);
    }

    private static ClipAsset walkClip(SkeletonAsset skeleton, String name, int frames, float rate, float speed) {
        int bones = skeleton.boneCount();
        int f10 = PoseBuffer.FLOATS_PER_BONE;
        float[] bind = skeleton.bindLocalPose();
        float[] samples = new float[frames * bones * f10];
        for (int f = 0; f < frames; f++) {
            float t = f / rate;
            float phase = (float) (2.0 * Math.PI * 1.1 * t);
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * f10;
                System.arraycopy(bind, b * f10, samples, o, f10);
                if (b == 0) {
                    samples[o + 2] = speed * t;
                } else if (b == 1 || b == 4) {
                    float a = (b == 1 ? 0.4f : -0.4f) * (float) Math.sin(phase);
                    samples[o + PoseBuffer.QX] = (float) Math.sin(a * 0.5f);
                    samples[o + PoseBuffer.QW] = (float) Math.cos(a * 0.5f);
                }
            }
        }
        return new ClipAsset(name, bones, frames, rate, samples);
    }

    @Test
    void roundTripsKagmotionWithNormalizationTagsAndExclusions(@TempDir Path tempDir) throws IOException {
        SkeletonAsset skeleton = minimalHumanoid();
        ClipAsset walk = walkClip(skeleton, "walk", 120, 30f, 1.4f);
        ClipAsset run = walkClip(skeleton, "run", 90, 30f, 3.2f);

        MotionDatabaseBuilder.MotionDatabase db = new MotionDatabaseBuilder(skeleton, "hips", "footL", "footR")
                .addTake(walk,
                        List.of(new MotionDatabaseBuilder.TagRange("walk", 0, 120)),
                        List.of(new MotionDatabaseBuilder.ExclusionRange(110, 120)))
                .addTake(run,
                        List.of(new MotionDatabaseBuilder.TagRange("run", 0, 90)),
                        List.of())
                .build();

        assertEquals(210, db.entryCount());
        assertEquals(2, db.takeCount());
        assertEquals(MotionDatabaseBuilder.FEATURE_DIM, db.featureDim());
        assertEquals(List.of("walk", "run"), db.tagNames());
        assertTrue(db.excluded()[115]);
        assertFalse(db.excluded()[10]);
        assertEquals(db.tagBit("walk"), db.tagMasks()[5]);
        assertEquals(db.tagBit("run"), db.tagMasks()[130]);

        float[] features = db.normalizedFeatures();
        float[] stds = db.stdDevs();
        for (int d = 0; d < db.featureDim(); d++) {
            double mean = 0.0;
            for (int i = 0; i < db.entryCount(); i++) {
                mean += features[i * db.featureDim() + d];
            }
            mean /= db.entryCount();
            assertEquals(0.0, mean, 1e-4);
            if (stds[d] > 1e-6f) {
                double var = 0.0;
                for (int i = 0; i < db.entryCount(); i++) {
                    double v = features[i * db.featureDim() + d];
                    var += v * v;
                }
                assertEquals(1.0, Math.sqrt(var / db.entryCount()), 1e-3);
            }
        }

        Path outFile = tempDir.resolve("locomotion" + MotionDatabaseBuilder.EXTENSION);
        db.write(outFile);
        assertTrue(Files.exists(outFile));

        MotionDatabaseBuilder.MotionDatabase loaded = MotionDatabaseBuilder.MotionDatabase.read(outFile);
        assertEquals(db.entryCount(), loaded.entryCount());
        assertEquals(db.takeCount(), loaded.takeCount());
        assertEquals(db.tagNames(), loaded.tagNames());
        assertArrayEquals(db.means(), loaded.means());
        assertArrayEquals(db.stdDevs(), loaded.stdDevs());
        assertArrayEquals(db.normalizedFeatures(), loaded.normalizedFeatures());
        assertArrayEquals(db.clipIds(), loaded.clipIds());
        assertArrayEquals(db.frameIndices(), loaded.frameIndices());
        assertArrayEquals(db.tagMasks(), loaded.tagMasks());
        assertArrayEquals(db.excluded(), loaded.excluded());

        MotionMatcher matcher = loaded.toMatcher();
        MotionMatcher.SearchScratch scratch = matcher.newScratch();
        float[] q = new float[db.featureDim()];
        System.arraycopy(loaded.normalizedFeatures(), 130 * db.featureDim(), q, 0, db.featureDim());
        matcher.searchNormalized(q, loaded.tagBit("run"), -1, -1, 0, scratch);
        assertEquals(1, scratch.bestClipId());
        assertTrue(scratch.bestDistanceSq() < 1e-5f);
    }

    @Test
    void rejectsCorruptedKagmotionFile() {
        assertThrows(IllegalArgumentException.class,
                () -> MotionDatabaseBuilder.MotionDatabase.fromBytes(new byte[] {1, 2, 3, 4}));
    }

    @Test
    void buildsOneHourOfMocapUnderTwoMinutes(@TempDir Path tempDir) throws IOException {
        SkeletonAsset skeleton = minimalHumanoid();
        // 1 Stunde Mocap @ 30 Hz = 108 000 Frames (18 Takes à 6 000 Frames = 200 s je Take)
        ClipAsset takeA = walkClip(skeleton, "takeA", 6_000, 30f, 1.3f);
        ClipAsset takeB = walkClip(skeleton, "takeB", 6_000, 30f, 2.8f);

        long t0 = System.nanoTime();
        MotionDatabaseBuilder builder = new MotionDatabaseBuilder(skeleton, "hips", "footL", "footR");
        for (int i = 0; i < 18; i++) {
            ClipAsset clip = (i % 2 == 0) ? takeA : takeB;
            String tag = (i % 2 == 0) ? "walk" : "run";
            builder.addTake(clip,
                    List.of(new MotionDatabaseBuilder.TagRange(tag, 0, clip.frameCount())),
                    List.of(new MotionDatabaseBuilder.ExclusionRange(5_990, 6_000)));
        }
        MotionDatabaseBuilder.MotionDatabase db = builder.build();
        Path file = tempDir.resolve("one_hour.kagmotion");
        db.write(file);
        double elapsedSeconds = (System.nanoTime() - t0) / 1e9;

        assertEquals(108_000, db.entryCount());
        assertTrue(Files.size(file) > 0L);
        System.out.printf("MotionDatabaseBuilder 1h (108k frames @ 30 Hz): %.3f s%n", elapsedSeconds);
        assertTrue(elapsedSeconds < 120.0, "Build dauerte " + elapsedSeconds + " s (Limit 120 s)");
    }
}
