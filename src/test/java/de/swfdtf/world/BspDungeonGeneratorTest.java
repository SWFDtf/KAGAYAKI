package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BSP-Dungeon-Layout-Generator ({@code #4445}).
 */
class BspDungeonGeneratorTest {

    private static boolean[] bfs(BspDungeonGenerator.Dungeon d, BspDungeonGenerator.Room from) {
        boolean[] seen = new boolean[d.floor().length];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        int start = from.centerY() * d.width() + from.centerX();
        seen[start] = true;
        q.add(start);
        int[] dx = {1, -1, 0, 0};
        int[] dy = {0, 0, 1, -1};
        while (!q.isEmpty()) {
            int c = q.poll();
            for (int k = 0; k < 4; k++) {
                int nx = c % d.width() + dx[k];
                int ny = c / d.width() + dy[k];
                if (nx >= 0 && ny >= 0 && nx < d.width() && ny < d.height() && d.floor()[ny * d.width() + nx]
                        && !seen[ny * d.width() + nx]) {
                    seen[ny * d.width() + nx] = true;
                    q.add(ny * d.width() + nx);
                }
            }
        }
        return seen;
    }

    @Test
    void thousandDungeonsAreFullyReachableWithZeroRoomOverlaps() {
        BspDungeonGenerator.Config[] configs = {
            BspDungeonGenerator.Config.standard(),
            new BspDungeonGenerator.Config(96, 48, 12, 28, 1.2, 2, 4, 0.5),
            new BspDungeonGenerator.Config(80, 80, 9, 20, 2.0, 1, 5, 0.0)
        };
        int totalRooms = 0;
        int totalOverlaps = 0;
        int unreachable = 0;
        for (int i = 0; i < 1000; i++) {
            BspDungeonGenerator.Config cfg = configs[i % configs.length];
            BspDungeonGenerator.Dungeon d = BspDungeonGenerator.generate(cfg, 4445L + i);
            List<BspDungeonGenerator.Room> rooms = d.rooms();
            assertFalse(rooms.isEmpty());
            totalRooms += rooms.size();
            for (int a = 0; a < rooms.size(); a++) {
                BspDungeonGenerator.Room r = rooms.get(a);
                assertTrue(r.x() >= 1 && r.y() >= 1 && r.x() + r.w() < cfg.width() && r.y() + r.h() < cfg.height(),
                        "Raum liegt mit Randabstand in der Karte");
                for (int b = a + 1; b < rooms.size(); b++) {
                    if (r.overlaps(rooms.get(b))) {
                        totalOverlaps++;
                    }
                }
            }
            boolean[] seen = bfs(d, rooms.get(0));
            for (BspDungeonGenerator.Room r : rooms) {
                for (int y = r.y(); y < r.y() + r.h(); y++) {
                    for (int x = r.x(); x < r.x() + r.w(); x++) {
                        assertTrue(d.floor()[y * d.width() + x]);
                        if (!seen[y * d.width() + x]) {
                            unreachable++;
                        }
                    }
                }
            }
            assertTrue(d.corridors() >= rooms.size() - 1, "mindestens MST-Kanten");
        }
        System.out.println("1000 Dungeons: Räume=" + totalRooms + " Überlappungen=" + totalOverlaps
                + " unerreichbare Raumzellen=" + unreachable);
        assertEquals(0, totalOverlaps, "0 Raum-Überlappungen");
        assertEquals(0, unreachable, "100 % Erreichbarkeit");
        assertTrue(totalRooms > 3000);
    }

    @Test
    void loopsAddCorridorsAndSeedIsDeterministic() {
        BspDungeonGenerator.Config noLoops = new BspDungeonGenerator.Config(64, 64, 10, 24, 1.5, 1, 4, 0.0);
        BspDungeonGenerator.Config loops = new BspDungeonGenerator.Config(64, 64, 10, 24, 1.5, 1, 4, 1.0);
        BspDungeonGenerator.Dungeon a = BspDungeonGenerator.generate(noLoops, 7L);
        BspDungeonGenerator.Dungeon b = BspDungeonGenerator.generate(loops, 7L);
        assertEquals(a.rooms().size() - 1, a.corridors());
        assertTrue(b.corridors() > b.rooms().size() - 1, "Schleifen vorhanden");
        assertArrayEquals(a.floor(), BspDungeonGenerator.generate(noLoops, 7L).floor());
    }
}
