package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4852}: KD-Baum-Suche über 200 000 Mocap-Frames stimmt mit Brute-Force überein,
 * beachtet Tags/Ausschlüsse und benötigt pro Charakter unter 50 µs.
 */
class MotionMatcherTest {

    private static final int DIM = 24;

    private static MotionMatcher buildDatabase(int entries, long seed) {
        int dim = DIM;
        float[] features = new float[entries * dim];
        int[] clipIds = new int[entries];
        int[] frameIndices = new int[entries];
        long[] tags = new long[entries];
        boolean[] excluded = new boolean[entries];

        int framesPerClip = 1000;
        for (int i = 0; i < entries; i++) {
            int clip = i / framesPerClip;
            int frame = i % framesPerClip;
            clipIds[i] = clip;
            frameIndices[i] = frame;
            // Kontinuierliche Lokomotions-Mannigfaltigkeit (Tempo, Kurvenrate, Gangphase)
            float speed = 0.5f + 4.5f * ((clip % 20) / 19f);
            float turn = -1.2f + 2.4f * ((clip / 20) / 9f);
            float phase = frame * (float) (2.0 * Math.PI / 60.0) * (0.6f + 0.25f * speed);
            int base = i * dim;
            for (int k = 0; k < 3; k++) {
                float dt = (k + 1) * 0.2f;
                float ang = turn * dt;
                features[base + k * 4] = (float) Math.sin(ang) * speed * dt;
                features[base + k * 4 + 1] = (float) Math.cos(ang) * speed * dt;
                features[base + k * 4 + 2] = (float) Math.sin(ang);
                features[base + k * 4 + 3] = (float) Math.cos(ang);
            }
            float stride = 0.25f + 0.1f * speed;
            features[base + 12] = -0.1f;
            features[base + 13] = Math.max(0f, 0.12f * (float) Math.sin(phase));
            features[base + 14] = stride * (float) Math.cos(phase);
            features[base + 15] = 0.1f;
            features[base + 16] = Math.max(0f, -0.12f * (float) Math.sin(phase));
            features[base + 17] = -stride * (float) Math.cos(phase);
            features[base + 18] = 0f;
            features[base + 19] = 0.12f * (float) Math.cos(phase);
            features[base + 20] = -stride * (float) Math.sin(phase);
            features[base + 21] = 0f;
            features[base + 22] = -0.12f * (float) Math.cos(phase);
            features[base + 23] = stride * (float) Math.sin(phase);
            tags[i] = speed > 2.5f ? 2L : 1L;
            excluded[i] = (frame >= framesPerClip - 5);
        }

        double[] sum = new double[dim];
        for (int i = 0; i < entries; i++) {
            int base = i * dim;
            for (int d = 0; d < dim; d++) {
                sum[d] += features[base + d];
            }
        }
        float[] means = new float[dim];
        for (int d = 0; d < dim; d++) {
            means[d] = (float) (sum[d] / entries);
        }
        double[] var = new double[dim];
        for (int i = 0; i < entries; i++) {
            int base = i * dim;
            for (int d = 0; d < dim; d++) {
                double diff = features[base + d] - means[d];
                var[d] += diff * diff;
            }
        }
        float[] stdDevs = new float[dim];
        for (int d = 0; d < dim; d++) {
            float sd = (float) Math.sqrt(var[d] / entries);
            stdDevs[d] = sd;
            float inv = sd > 1e-8f ? 1f / sd : 0f;
            for (int i = 0; i < entries; i++) {
                features[i * dim + d] = (features[i * dim + d] - means[d]) * inv;
            }
        }
        // Kleine Störung für unterscheidbare Distanzen
        SplittableRandom rng = new SplittableRandom(seed);
        for (int i = 0; i < features.length; i++) {
            features[i] += (float) ((rng.nextDouble() - 0.5) * 1e-4);
        }
        return new MotionMatcher(dim, entries, features, means, stdDevs, clipIds, frameIndices, tags, excluded);
    }

    @Test
    void kdTreeMatchesBruteForceWithTagsAndExclusions() {
        MotionMatcher matcher = buildDatabase(5_000, 4852L);
        MotionMatcher.SearchScratch scratch = matcher.newScratch();
        SplittableRandom rng = new SplittableRandom(99L);
        float[] query = new float[DIM];
        for (int q = 0; q < 25; q++) {
            for (int d = 0; d < DIM; d++) {
                query[d] = (float) (rng.nextDouble() * 3.0 - 1.5);
            }
            long reqTag = (q % 2 == 0) ? 1L : 2L;
            int exclClip = q % 5;
            int exclFrame = 100 + q * 5;
            matcher.searchNormalized(query, reqTag, exclClip, exclFrame, 10, scratch);
            MotionMatcher.Match ref = matcher.searchBruteForceNormalized(query, reqTag, exclClip, exclFrame, 10);
            assertEquals(ref.distanceSq(), scratch.bestDistanceSq(), 1e-5f);
            assertEquals(ref.entryIndex(), scratch.bestEntry());
        }
    }

    @Test
    void searchOverTwoHundredThousandFramesTakesUnderFiftyMicroseconds() {
        int entries = 200_000;
        MotionMatcher matcher = buildDatabase(entries, 4852L);
        assertEquals(entries, matcher.entryCount());
        assertTrue(matcher.nodeCount() > 1);

        int queryCount = 500;
        float[][] queries = new float[queryCount][DIM];
        SplittableRandom rng = new SplittableRandom(12345L);
        for (int q = 0; q < queryCount; q++) {
            int clip = rng.nextInt(entries / 1000);
            int frame = rng.nextInt(900);
            float speed = 0.5f + 4.5f * ((clip % 20) / 19f);
            float turn = -1.2f + 2.4f * ((clip / 20) / 9f);
            float phase = frame * (float) (2.0 * Math.PI / 60.0) * (0.6f + 0.25f * speed);
            float[] raw = new float[DIM];
            for (int k = 0; k < 3; k++) {
                float dt = (k + 1) * 0.2f;
                float ang = turn * dt;
                raw[k * 4] = (float) Math.sin(ang) * speed * dt;
                raw[k * 4 + 1] = (float) Math.cos(ang) * speed * dt;
                raw[k * 4 + 2] = (float) Math.sin(ang);
                raw[k * 4 + 3] = (float) Math.cos(ang);
            }
            float stride = 0.25f + 0.1f * speed;
            raw[12] = -0.1f;
            raw[13] = Math.max(0f, 0.12f * (float) Math.sin(phase));
            raw[14] = stride * (float) Math.cos(phase);
            raw[15] = 0.1f;
            raw[16] = Math.max(0f, -0.12f * (float) Math.sin(phase));
            raw[17] = -stride * (float) Math.cos(phase);
            raw[18] = 0f;
            raw[19] = 0.12f * (float) Math.cos(phase);
            raw[20] = -stride * (float) Math.sin(phase);
            raw[21] = 0f;
            raw[22] = -0.12f * (float) Math.cos(phase);
            raw[23] = stride * (float) Math.sin(phase);
            matcher.normalize(raw, queries[q]);
        }

        MotionMatcher.SearchScratch scratch = matcher.newScratch();
        for (int i = 0; i < 400; i++) {
            matcher.searchNormalized(queries[i % queryCount], 0L, -1, -1, 0, scratch);
        }

        long totalVisited = 0L;
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        long allocBefore = threads.getThreadAllocatedBytes(tid);
        long t0 = System.nanoTime();
        for (int i = 0; i < queryCount; i++) {
            matcher.searchNormalized(queries[i], 0L, -1, -1, 0, scratch);
            totalVisited += scratch.visitedNodes();
        }
        long elapsedNanos = System.nanoTime() - t0;
        long allocated = threads.getThreadAllocatedBytes(tid) - allocBefore;
        double avgMicros = (elapsedNanos / 1000.0) / queryCount;
        double avgVisited = (double) totalVisited / queryCount;
        System.out.printf("MotionMatcher 200k: avg %.2f us/query, avg %.1f nodes visited, allocated %d B%n",
                avgMicros, avgVisited, allocated);
        assertTrue(avgMicros < 50.0, "Suche dauerte " + avgMicros + " us (Limit 50 us)");
        assertEquals(0L, allocated, "Suche muss allokationsfrei sein");
        assertTrue(scratch.bestEntry() >= 0);
    }
}
