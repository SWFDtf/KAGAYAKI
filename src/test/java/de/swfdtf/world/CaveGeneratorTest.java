package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cellular-Automata-Höhlengenerator ({@code #4446}).
 */
class CaveGeneratorTest {

    private static int components(boolean[] floor, int w, int h) {
        boolean[] seen = new boolean[floor.length];
        int count = 0;
        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};
        for (int s = 0; s < floor.length; s++) {
            if (!floor[s] || seen[s]) {
                continue;
            }
            count++;
            ArrayDeque<Integer> q = new ArrayDeque<>();
            q.add(s);
            seen[s] = true;
            while (!q.isEmpty()) {
                int c = q.poll();
                for (int k = 0; k < 4; k++) {
                    int nx = c % w + dx[k];
                    int ny = c / w + dy[k];
                    if (nx >= 0 && ny >= 0 && nx < w && ny < h && floor[ny * w + nx] && !seen[ny * w + nx]) {
                        seen[ny * w + nx] = true;
                        q.add(ny * w + nx);
                    }
                }
            }
        }
        return count;
    }

    @Test
    void generated128x128MapHasExactlyOneWalkableComponentForAllFillRates() {
        int tunnels = 0;
        int maps = 0;
        for (int pct = 42; pct <= 52; pct++) {
            for (int seed = 0; seed < 40; seed++) {
                CaveGenerator.Config cfg = CaveGenerator.Config.standard(pct / 100.0);
                CaveGenerator.Cave cave = CaveGenerator.generate(cfg, 4446L * 1000 + pct * 100 + seed);
                assertEquals(1, components(cave.floor(), 128, 128), "Füllrate " + pct + " Seed " + seed);
                assertTrue(cave.floorCount() > 1000, "genug Boden: " + cave.floorCount());
                tunnels += cave.tunnels();
                maps++;
                for (int y = 0; y < 128; y++) {
                    for (int x = 0; x < 128; x++) {
                        if (x < 2 || y < 2 || x >= 126 || y >= 126) {
                            assertFalse(cave.floor()[y * 128 + x], "Rand-Padding bleibt Wand");
                        }
                    }
                }
            }
        }
        System.out.println("Höhlen: " + maps + " Karten, Tunnel gesamt=" + tunnels);
    }

    @Test
    void tunnelsConnectIslandsAndFillRateControlsDensity() {
        CaveGenerator.Config noClustering = new CaveGenerator.Config(128, 128, 0.45, 1, 2, 1);
        int withTunnels = 0;
        for (int seed = 0; seed < 20; seed++) {
            CaveGenerator.Cave cave = CaveGenerator.generate(noClustering, seed);
            assertEquals(1, components(cave.floor(), 128, 128));
            withTunnels += cave.tunnels();
        }
        assertTrue(withTunnels > 0, "ohne Clustering müssen Tunnel gegraben werden");
        double sparse = CaveGenerator.generate(CaveGenerator.Config.standard(0.42), 1L).floorCount();
        double dense = CaveGenerator.generate(CaveGenerator.Config.standard(0.52), 1L).floorCount();
        assertTrue(sparse > dense, "höhere Füllrate = weniger Boden");
        assertArrayEquals(CaveGenerator.generate(CaveGenerator.Config.standard(0.47), 5L).floor(),
                CaveGenerator.generate(CaveGenerator.Config.standard(0.47), 5L).floor());
        assertThrows(IllegalArgumentException.class, () -> new CaveGenerator.Config(128, 128, 0.9, 5, 2, 24));
    }
}
