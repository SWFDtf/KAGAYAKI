package de.swfdtf.graphics;

import de.swfdtf.graphics.MipPriorityQueue.Request;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MipPriorityQueueTest {

    @Test
    void foregroundCharacterIsServedBeforeDistantBackgroundTiles() {
        MipPriorityQueue queue = new MipPriorityQueue();
        queue.offer(new Request("bg-far", 5000, 100, false, false));
        queue.offer(new Request("bg-near", 3, 500, false, false));
        queue.offer(new Request("story", 20, 800, false, true));
        queue.offer(new Request("hero", 40, 9000, true, false));

        assertEquals("hero", queue.poll().orElseThrow().id());
        assertEquals("story", queue.poll().orElseThrow().id());
        assertEquals("bg-near", queue.poll().orElseThrow().id());
        assertEquals("bg-far", queue.poll().orElseThrow().id());
        assertTrue(queue.poll().isEmpty());
    }

    @Test
    void foregroundGetsHighestMipLevelWhileDistantTileGetsLowerDetail() {
        Request hero = new Request("hero", 4000, 9000, true, false);
        Request far = new Request("bg-far", 5000, 100, false, false);
        assertEquals(0, MipPriorityQueue.mipLevelFor(hero));
        assertEquals(MipPriorityQueue.MAX_MIP_LEVEL, MipPriorityQueue.mipLevelFor(far));
        assertTrue(MipPriorityQueue.mipLevelFor(far) > MipPriorityQueue.mipLevelFor(hero));
    }

    @Test
    void equalPriorityKeepsInsertionOrder() {
        MipPriorityQueue queue = new MipPriorityQueue();
        queue.offer(new Request("first", 10, 50, false, false));
        queue.offer(new Request("second", 10, 50, false, false));
        assertEquals(2, queue.size());
        assertEquals("first", queue.poll().orElseThrow().id());
        assertEquals("second", queue.poll().orElseThrow().id());
    }
}
