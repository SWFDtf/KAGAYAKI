package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Headless-Tests für {@link IndirectCountSubmitter} ({@code #4651}). */
class IndirectCountSubmitterTest {

    private static final int OBJECTS = 50_000;
    private static final int BUCKETS = 8;

    @Test
    void fiftyThousandObjectsNeedOneDrawPerMaterialBucket() {
        float[] spheres = new float[OBJECTS * 4];
        int[] bucketOf = new int[OBJECTS];
        int[] capacity = new int[BUCKETS];
        for (int i = 0; i < OBJECTS; i++) {
            spheres[i * 4] = i;
            spheres[i * 4 + 3] = 0.25f;
            bucketOf[i] = i % BUCKETS;
            capacity[i % BUCKETS]++;
        }
        IndirectCountSubmitter submitter = new IndirectCountSubmitter(capacity);
        ByteBuffer commands = ByteBuffer.allocateDirect(submitter.commandBufferBytes()).order(ByteOrder.nativeOrder());
        ByteBuffer counts = ByteBuffer.allocateDirect(submitter.countBufferBytes()).order(ByteOrder.nativeOrder());
        // Frustum: nur x <= 29 999 sichtbar
        submitter.cullReference(spheres, bucketOf, new float[] {-1, 0, 0, 29_999}, 36, commands, counts);

        List<Integer> executed = new ArrayList<>();
        // das Backend spielt die GPU und liest Zähler und Commands; der Submitter selbst bekommt keine Puffer
        int calls = submitter.submit(new IndirectCountSubmitter.Backend() {
            @Override
            public void bindMaterial(int bucket) {
            }

            @Override
            public void drawIndexedIndirectCount(long commandOffset, long countOffset, int max, int stride) {
                int count = Math.min(max, counts.getInt((int) countOffset));
                for (int d = 0; d < count; d++) {
                    int at = (int) commandOffset + d * stride;
                    assertEquals(36, commands.getInt(at));
                    assertEquals(countOffset / 4, bucketOf[commands.getInt(at + 16)]);
                    executed.add(commands.getInt(at + 16));
                }
            }
        });
        assertEquals(BUCKETS, calls);
        assertEquals(30_000, executed.size());
        assertEquals(30_000, executed.stream().distinct().filter(i -> i < 30_000).count());
    }

    @Test
    void emptyBucketsAreSkippedAndOverflowIsReported() {
        IndirectCountSubmitter submitter = new IndirectCountSubmitter(new int[] {1, 0});
        ByteBuffer commands = ByteBuffer.allocate(submitter.commandBufferBytes());
        ByteBuffer counts = ByteBuffer.allocate(submitter.countBufferBytes());
        assertThrows(IllegalStateException.class, () -> submitter.cullReference(new float[8], new int[] {0, 0},
                new float[] {0, 0, 0, 1}, 3, commands, counts));
        int[] draws = {0};
        assertEquals(1, submitter.submit(new IndirectCountSubmitter.Backend() {
            @Override
            public void bindMaterial(int bucket) {
                assertEquals(0, bucket);
            }

            @Override
            public void drawIndexedIndirectCount(long commandOffset, long countOffset, int max, int stride) {
                draws[0]++;
            }
        }));
        assertEquals(1, draws[0]);
    }
}
