package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Headless-Tests der Budget-Logik von {@link GpuUploadQueue} ({@code #5645}). */
class GpuUploadQueueTest {

    @Test
    void stopsWhenBudgetIsSpentAndKeepsOrder() {
        long[] now = {0};
        GpuUploadQueue queue = new GpuUploadQueue(2_000_000, () -> now[0]);
        List<Integer> executed = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            int id = i;
            queue.enqueue(() -> {
                executed.add(id);
                now[0] += 900_000;
            });
        }
        assertEquals(3, queue.processFrame());
        assertEquals(2, queue.processFrame());
        assertEquals(0, queue.processFrame());
        assertEquals(List.of(0, 1, 2, 3, 4), executed);
    }

    @Test
    void alwaysMakesProgressAndValidatesArguments() {
        long[] now = {0};
        GpuUploadQueue queue = new GpuUploadQueue(1, () -> now[0]);
        queue.enqueue(() -> now[0] += 50);
        queue.enqueue(() -> now[0] += 50);
        assertEquals(1, queue.processFrame());
        assertEquals(1, queue.pendingSteps());
        assertThrows(IllegalArgumentException.class, () -> new GpuUploadQueue(0));
        assertThrows(IllegalArgumentException.class, () -> queue.uploadTexture("x", 2, 2, new byte[3]));
    }
}
