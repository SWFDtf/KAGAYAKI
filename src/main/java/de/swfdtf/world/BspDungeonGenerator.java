package de.swfdtf.world;

import de.swfdtf.math.SplitMix64;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * BSP-Dungeon-Layout-Generator ({@code #4445}).
 *
 * <p>Die Fläche wird rekursiv per Binary Space Partitioning in Blätter unterteilt. Die Teilungsachse folgt dem
 * konfigurierbaren maximalen Seitenverhältnis (zu breite Zellen werden vertikal, zu hohe horizontal geteilt, sonst
 * zufällig). Jedes Blatt erhält einen Raum, der mindestens {@code roomPadding} Zellen Abstand zum Blattrand hält –
 * Räume benachbarter Blätter überlappen daher nie. Die Räume werden über einen Minimum Spanning Tree (Prim, Abstand
 * der Raummittelpunkte) mit L-förmigen Korridoren verbunden; zusätzlich entstehen mit {@code loopChance} Schleifen
 * zu den drei nächsten Nachbarräumen. Gleicher Seed liefert dasselbe Layout.</p>
 */
public final class BspDungeonGenerator {

    /**
     * Parameter.
     *
     * @param width       Kartenbreite
     * @param height      Kartenhöhe
     * @param minLeafSize minimale Blattkantenlänge (mindestens {@code minRoomSize + 2 * roomPadding})
     * @param maxLeafSize Blätter über dieser Kantenlänge werden stets geteilt
     * @param maxAspect   maximales Seitenverhältnis eines Blatts (mindestens 1)
     * @param roomPadding Abstand der Räume zum Blattrand (mindestens 1)
     * @param minRoomSize minimale Raumkantenlänge
     * @param loopChance  Wahrscheinlichkeit je zusätzlichem Nachbarschaftskorridor (0–1)
     */
    public record Config(int width, int height, int minLeafSize, int maxLeafSize, double maxAspect, int roomPadding,
                         int minRoomSize, double loopChance) {

        /**
         * Validiert die Parameter.
         *
         * @param width       Kartenbreite
         * @param height      Kartenhöhe
         * @param minLeafSize minimale Blattgröße
         * @param maxLeafSize maximale Blattgröße
         * @param maxAspect   maximales Seitenverhältnis
         * @param roomPadding Raum-Padding
         * @param minRoomSize minimale Raumgröße
         * @param loopChance  Schleifenwahrscheinlichkeit
         */
        public Config {
            if (roomPadding < 1 || minRoomSize < 3 || minLeafSize < minRoomSize + 2 * roomPadding
                    || maxLeafSize < 2 * minLeafSize || maxAspect < 1.0 || loopChance < 0.0 || loopChance > 1.0
                    || width < minLeafSize || height < minLeafSize) {
                throw new IllegalArgumentException("invalid dungeon config");
            }
        }

        /**
         * Vorgabe für 64×64-Karten.
         *
         * @return Konfiguration
         */
        public static Config standard() {
            return new Config(64, 64, 10, 24, 1.5, 1, 4, 0.3);
        }
    }

    /**
     * Rechteckiger Raum.
     *
     * @param x linke Kante
     * @param y obere Kante
     * @param w Breite
     * @param h Höhe
     */
    public record Room(int x, int y, int w, int h) {

        /**
         * Mittelpunkt X.
         *
         * @return X
         */
        public int centerX() {
            return x + w / 2;
        }

        /**
         * Mittelpunkt Y.
         *
         * @return Y
         */
        public int centerY() {
            return y + h / 2;
        }

        /**
         * Prüft Überlappung.
         *
         * @param o anderer Raum
         * @return {@code true}, wenn sich die Rechtecke überlappen
         */
        public boolean overlaps(Room o) {
            return x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h;
        }
    }

    /**
     * Erzeugter Dungeon.
     *
     * @param width     Breite
     * @param height    Höhe
     * @param floor     begehbare Zellen ({@code y * width + x})
     * @param rooms     Räume
     * @param corridors Anzahl der Korridore (MST-Kanten plus Schleifen)
     */
    public record Dungeon(int width, int height, boolean[] floor, List<Room> rooms, int corridors) {
    }

    private BspDungeonGenerator() {
    }

    /**
     * Erzeugt einen Dungeon.
     *
     * @param cfg  Parameter
     * @param seed Seed
     * @return Dungeon
     */
    public static Dungeon generate(Config cfg, long seed) {
        SplitMix64 rng = new SplitMix64(seed);
        List<int[]> leaves = new ArrayList<>();
        split(new int[] {0, 0, cfg.width(), cfg.height()}, cfg, rng, leaves);
        List<Room> rooms = new ArrayList<>();
        for (int[] leaf : leaves) {
            int pad = cfg.roomPadding();
            int aw = leaf[2] - 2 * pad;
            int ah = leaf[3] - 2 * pad;
            int rw = cfg.minRoomSize() + nextInt(rng, aw - cfg.minRoomSize() + 1);
            int rh = cfg.minRoomSize() + nextInt(rng, ah - cfg.minRoomSize() + 1);
            rooms.add(new Room(leaf[0] + pad + nextInt(rng, aw - rw + 1), leaf[1] + pad + nextInt(rng, ah - rh + 1),
                    rw, rh));
        }
        boolean[] floor = new boolean[cfg.width() * cfg.height()];
        for (Room r : rooms) {
            for (int y = r.y(); y < r.y() + r.h(); y++) {
                Arrays.fill(floor, y * cfg.width() + r.x(), y * cfg.width() + r.x() + r.w(), true);
            }
        }
        int corridors = connect(rooms, cfg, floor, rng);
        return new Dungeon(cfg.width(), cfg.height(), floor, List.copyOf(rooms), corridors);
    }

    private static void split(int[] node, Config cfg, SplitMix64 rng, List<int[]> leaves) {
        int w = node[2];
        int h = node[3];
        boolean canX = w >= 2 * cfg.minLeafSize();
        boolean canY = h >= 2 * cfg.minLeafSize();
        boolean big = w > cfg.maxLeafSize() || h > cfg.maxLeafSize();
        if ((!canX && !canY) || (!big && nextInt(rng, 2) == 0)) {
            leaves.add(node);
            return;
        }
        boolean splitX;
        if (canX && (double) w / h >= cfg.maxAspect()) {
            splitX = true;
        } else if (canY && (double) h / w >= cfg.maxAspect()) {
            splitX = false;
        } else if (canX && canY) {
            splitX = nextInt(rng, 2) == 0;
        } else {
            splitX = canX;
        }
        int len = splitX ? w : h;
        int lo = Math.max(cfg.minLeafSize(), len * 3 / 10);
        int hi = Math.min(len - cfg.minLeafSize(), len * 7 / 10);
        if (lo > hi) {
            lo = cfg.minLeafSize();
            hi = len - cfg.minLeafSize();
        }
        int cut = lo + nextInt(rng, hi - lo + 1);
        if (splitX) {
            split(new int[] {node[0], node[1], cut, h}, cfg, rng, leaves);
            split(new int[] {node[0] + cut, node[1], w - cut, h}, cfg, rng, leaves);
        } else {
            split(new int[] {node[0], node[1], w, cut}, cfg, rng, leaves);
            split(new int[] {node[0], node[1] + cut, w, h - cut}, cfg, rng, leaves);
        }
    }

    private static int connect(List<Room> rooms, Config cfg, boolean[] floor, SplitMix64 rng) {
        int n = rooms.size();
        boolean[][] linked = new boolean[n][n];
        int corridors = 0;
        boolean[] inTree = new boolean[n];
        long[] best = new long[n];
        int[] from = new int[n];
        Arrays.fill(best, Long.MAX_VALUE);
        best[0] = 0;
        for (int step = 0; step < n; step++) {
            int u = -1;
            for (int i = 0; i < n; i++) {
                if (!inTree[i] && (u < 0 || best[i] < best[u])) {
                    u = i;
                }
            }
            inTree[u] = true;
            if (step > 0) {
                carve(rooms.get(from[u]), rooms.get(u), cfg.width(), floor, nextInt(rng, 2) == 0);
                linked[from[u]][u] = true;
                linked[u][from[u]] = true;
                corridors++;
            }
            for (int v = 0; v < n; v++) {
                long d = dist2(rooms.get(u), rooms.get(v));
                if (!inTree[v] && d < best[v]) {
                    best[v] = d;
                    from[v] = u;
                }
            }
        }
        for (int i = 0; i < n; i++) {
            Integer[] order = new Integer[n];
            for (int k = 0; k < n; k++) {
                order[k] = k;
            }
            final int ii = i;
            Arrays.sort(order, (a, b) -> Long.compare(dist2(rooms.get(ii), rooms.get(a)),
                    dist2(rooms.get(ii), rooms.get(b))));
            for (int k = 1; k <= Math.min(3, n - 1); k++) {
                int j = order[k];
                if (!linked[i][j] && (rng.nextLong() >>> 11) * 0x1.0p-53 < cfg.loopChance()) {
                    carve(rooms.get(i), rooms.get(j), cfg.width(), floor, nextInt(rng, 2) == 0);
                    linked[i][j] = true;
                    linked[j][i] = true;
                    corridors++;
                }
            }
        }
        return corridors;
    }

    private static long dist2(Room a, Room b) {
        long dx = a.centerX() - b.centerX();
        long dy = a.centerY() - b.centerY();
        return dx * dx + dy * dy;
    }

    private static void carve(Room a, Room b, int width, boolean[] floor, boolean horizontalFirst) {
        int x = a.centerX();
        int y = a.centerY();
        int tx = b.centerX();
        int ty = b.centerY();
        floor[y * width + x] = true;
        for (int phase = 0; phase < 2; phase++) {
            boolean horizontal = (phase == 0) == horizontalFirst;
            while (horizontal ? x != tx : y != ty) {
                if (horizontal) {
                    x += Integer.signum(tx - x);
                } else {
                    y += Integer.signum(ty - y);
                }
                floor[y * width + x] = true;
            }
        }
    }

    private static int nextInt(SplitMix64 rng, int bound) {
        return (int) ((rng.nextLong() >>> 1) % bound);
    }
}
