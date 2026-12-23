package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecondaryRenderQueueTest {

    private static List<String> bucket(int index) {
        List<String> commands = new ArrayList<>();
        for (int j = 0; j < index % 5 + 1; j++) {
            commands.add("b" + index + "-" + j);
        }
        return commands;
    }

    @Test
    void fourThreadRecordingMatchesSingleThreadOrderExactly() {
        List<String> single = SecondaryRenderQueue.record(16, 1, SecondaryRenderQueueTest::bucket);
        List<String> parallel = SecondaryRenderQueue.record(16, 4, SecondaryRenderQueueTest::bucket);
        assertEquals(single, parallel);
        assertEquals("b0-0", parallel.get(0));
        assertEquals("b15-0", parallel.get(parallel.size() - 1));
    }

    @Test
    void failingBucketIsReportedInsteadOfHanging() {
        assertThrows(IllegalStateException.class, () -> SecondaryRenderQueue.record(4, 2, i -> {
            if (i == 2) {
                throw new IllegalArgumentException("kaputt");
            }
            return List.of("ok");
        }));
    }

    @Test
    void invalidThreadCountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> SecondaryRenderQueue.record(2, 0, i -> List.of()));
    }
}
