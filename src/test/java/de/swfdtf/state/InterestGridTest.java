package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5051}: In einer 10 000-Entitäten-Welt erhält jeder Client nur relevante Entitäten; die
 * Bandbreite sinkt um 90 %.
 */
class InterestGridTest {

    private static final int ENTITIES = 10_000;
    private static final float WORLD = 1000f;
    private static final float RADIUS = 120f;

    private static InterestGrid world(Random rnd) {
        InterestGrid grid = new InterestGrid(50f);
        for (int id = 0; id < ENTITIES; id++) {
            byte[] payload = new byte[24];
            rnd.nextBytes(payload);
            grid.put(id, rnd.nextFloat() * WORLD, rnd.nextFloat() * WORLD, 1 << rnd.nextInt(3),
                    1f + rnd.nextInt(4), payload);
        }
        return grid;
    }

    private static int[] bruteForce(InterestGrid grid, float vx, float vy, float r, int mask) {
        List<Integer> out = new ArrayList<>();
        for (Map.Entry<Integer, InterestGrid.Entry> e : grid.entries().entrySet()) {
            InterestGrid.Entry en = e.getValue();
            float dx = en.x() - vx;
            float dy = en.y() - vy;
            if ((en.groupMask() & mask) != 0 && dx * dx + dy * dy <= r * r) {
                out.add(e.getKey());
            }
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    @Test
    void everyClientReceivesExactlyTheRelevantEntitiesAndBandwidthDropsByAtLeast90Percent() {
        Random rnd = new Random(5051);
        InterestGrid grid = world(rnd);
        assertEquals(ENTITIES, grid.size());
        int clients = 16;
        long naiveBytes = 0;
        long interestBytes = 0;
        int[] all = new int[ENTITIES];
        for (int i = 0; i < ENTITIES; i++) {
            all[i] = i;
        }
        int naivePerClient = grid.encode(all).length;
        for (int c = 0; c < clients; c++) {
            float vx = rnd.nextFloat() * WORLD;
            float vy = rnd.nextFloat() * WORLD;
            int mask = c % 2 == 0 ? 0b001 : 0b011;
            grid.setViewer(c, vx, vy, RADIUS, mask);
            int[] oracle = bruteForce(grid, vx, vy, RADIUS, mask);
            assertArrayEquals(oracle, grid.relevant(c), "Client " + c);
            InterestGrid.Selection sel = grid.select(c, Integer.MAX_VALUE);
            Set<Integer> sent = new HashSet<>();
            for (int id : sel.entityIds()) {
                sent.add(id);
            }
            assertEquals(oracle.length, sent.size(), "nur relevante Entitäten, keine fehlt");
            for (int id : oracle) {
                assertTrue(sent.contains(id));
            }
            int encoded = grid.encode(sel.entityIds()).length;
            assertEquals(sel.bytes(), encoded, "Budgetrechnung entspricht den serialisierten Bytes");
            naiveBytes += naivePerClient;
            interestBytes += encoded;
        }
        double ratio = (double) interestBytes / naiveBytes;
        assertTrue(ratio <= 0.10, "Bandbreitenanteil " + ratio);
        assertTrue(ratio > 0.005, "Relevanzanteil implausibel klein: " + ratio);
    }

    @Test
    void priorityAccumulationStarvesNoRelevantEntityUnderBudget() {
        Random rnd = new Random(77);
        InterestGrid grid = world(rnd);
        grid.setViewer(1, 500f, 500f, 150f, 0b111);
        int[] relevant = grid.relevant(1);
        assertTrue(relevant.length > 300, "Testaufbau: genug relevante Entitäten");
        int budget = 40 * 38 + 4;
        Set<Integer> seen = new HashSet<>();
        int perTick = 0;
        for (int tick = 0; tick < 150; tick++) {
            InterestGrid.Selection sel = grid.select(1, budget);
            perTick = sel.entityIds().length;
            assertTrue(sel.bytes() <= budget);
            for (int id : sel.entityIds()) {
                seen.add(id);
            }
        }
        assertEquals(40, perTick, "Budget wird ausgeschöpft");
        assertEquals(relevant.length, seen.size(), "keine relevante Entität verhungert");
    }

    @Test
    void movingEntitiesAndViewersUpdateRelevance() {
        InterestGrid grid = new InterestGrid(10f);
        grid.put(1, 5f, 5f, 1, 1f, new byte[] {1});
        grid.put(2, 95f, 95f, 1, 1f, new byte[] {2});
        grid.setViewer(7, 0f, 0f, 20f, 1);
        assertArrayEquals(new int[] {1}, grid.relevant(7));
        grid.put(2, 10f, 10f, 1, 1f, new byte[] {2});
        assertArrayEquals(new int[] {1, 2}, grid.relevant(7));
        grid.put(1, 5f, 5f, 2, 1f, new byte[] {1});
        assertArrayEquals(new int[] {2}, grid.relevant(7));
        grid.remove(2);
        assertEquals(0, grid.relevant(7).length);
    }
}
