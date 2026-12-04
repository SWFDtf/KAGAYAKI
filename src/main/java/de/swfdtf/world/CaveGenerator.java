package de.swfdtf.world;

import de.swfdtf.math.SplitMix64;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Cellular-Automata-Höhlengenerator ({@code #4446}).
 *
 * <p>Ablauf: (1) Zufallsfüllung mit der konfigurierbaren Füllrate (Wandanteil, typisch 42–52 %) innerhalb des
 * Innenbereichs, der Rand von {@code borderPadding} Zellen bleibt Wand. (2) Mehrstufiger 4-5-Zellautomat: eine
 * Zelle wird zur Wand, wenn sie Wand ist und mindestens 4 der 8 Nachbarn Wände sind, oder wenn sie Boden ist und
 * mindestens 5 Nachbarn Wände sind (außerhalb der Karte zählt als Wand). (3) Kavernen-Clustering: Bodenkomponenten
 * (4er-Nachbarschaft) unter {@code minCavernSize} werden zugeschüttet. (4) Getrennte Inseln werden an die größte
 * Kaverne angeschlossen: eine Breitensuche von der Hauptkaverne durch den Innenbereich findet den kürzesten Tunnel
 * zur nächsten Insel und gräbt ihn aus; das wiederholt sich bis genau eine Komponente übrig ist.</p>
 */
public final class CaveGenerator {

    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DY = {0, 0, 1, -1};

    /**
     * Parameter.
     *
     * @param width          Breite
     * @param height         Höhe
     * @param fillRate       Anteil zufällig gesetzter Wandzellen (0,3–0,6; vorgesehen 0,42–0,52)
     * @param iterations     Anzahl der 4-5-Stufen (mindestens 1)
     * @param borderPadding  Randabstand, der immer Wand bleibt (mindestens 1)
     * @param minCavernSize  Mindestgröße einer Kaverne, kleinere werden zugeschüttet
     */
    public record Config(int width, int height, double fillRate, int iterations, int borderPadding,
                         int minCavernSize) {

        /**
         * Validiert die Parameter.
         *
         * @param width         Breite
         * @param height        Höhe
         * @param fillRate      Füllrate
         * @param iterations    Stufen
         * @param borderPadding Randabstand
         * @param minCavernSize minimale Kavernengröße
         */
        public Config {
            if (width < 8 || height < 8 || fillRate < 0.30 || fillRate > 0.60 || iterations < 1 || borderPadding < 1
                    || width <= 2 * borderPadding + 2 || height <= 2 * borderPadding + 2 || minCavernSize < 1) {
                throw new IllegalArgumentException("invalid cave config");
            }
        }

        /**
         * Vorgabe für eine 128×128-Karte.
         *
         * @param fillRate Füllrate
         * @return Konfiguration
         */
        public static Config standard(double fillRate) {
            return new Config(128, 128, fillRate, 5, 2, 24);
        }
    }

    /**
     * Erzeugte Höhle.
     *
     * @param width        Breite
     * @param height       Höhe
     * @param floor        begehbare Zellen ({@code y * width + x})
     * @param tunnels      Anzahl gegrabener Tunnel
     * @param filledPockets Anzahl zugeschütteter Kleinstkavernen
     */
    public record Cave(int width, int height, boolean[] floor, int tunnels, int filledPockets) {

        /**
         * Anzahl begehbarer Zellen.
         *
         * @return Bodenzellen
         */
        public int floorCount() {
            int n = 0;
            for (boolean f : floor) {
                if (f) {
                    n++;
                }
            }
            return n;
        }
    }

    private CaveGenerator() {
    }

    /**
     * Erzeugt eine Höhle mit genau einer zusammenhängenden begehbaren Komponente.
     *
     * @param cfg  Parameter
     * @param seed Seed
     * @return Höhle
     */
    public static Cave generate(Config cfg, long seed) {
        int w = cfg.width();
        int h = cfg.height();
        int pad = cfg.borderPadding();
        SplitMix64 rng = new SplitMix64(seed);
        boolean[] wall = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean border = x < pad || y < pad || x >= w - pad || y >= h - pad;
                wall[y * w + x] = border || (rng.nextLong() >>> 11) * 0x1.0p-53 < cfg.fillRate();
            }
        }
        for (int it = 0; it < cfg.iterations(); it++) {
            boolean[] next = new boolean[wall.length];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    boolean border = x < pad || y < pad || x >= w - pad || y >= h - pad;
                    int n = 0;
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if ((dx != 0 || dy != 0)
                                    && (x + dx < 0 || y + dy < 0 || x + dx >= w || y + dy >= h
                                    || wall[(y + dy) * w + x + dx])) {
                                n++;
                            }
                        }
                    }
                    next[y * w + x] = border || (wall[y * w + x] ? n >= 4 : n >= 5);
                }
            }
            wall = next;
        }
        int[] label = new int[w * h];
        List<Integer> sizes = label(wall, w, h, label);
        int filled = 0;
        if (sizes.isEmpty()) {
            carveSeed(wall, w, h);
            sizes = label(wall, w, h, label);
        }
        int largest = argMax(sizes);
        for (int c = 0; c < sizes.size(); c++) {
            if (c != largest && sizes.get(c) < cfg.minCavernSize()) {
                for (int i = 0; i < label.length; i++) {
                    if (label[i] == c + 1) {
                        wall[i] = true;
                        label[i] = 0;
                    }
                }
                filled++;
            }
        }
        sizes = label(wall, w, h, label);
        int tunnels = 0;
        int main = argMax(sizes) + 1;
        int remaining = sizes.size() - 1;
        while (remaining > 0) {
            tunnel(wall, label, w, h, pad, main);
            tunnels++;
            remaining--;
        }
        boolean[] floor = new boolean[wall.length];
        for (int i = 0; i < floor.length; i++) {
            floor[i] = !wall[i];
        }
        return new Cave(w, h, floor, tunnels, filled);
    }

    private static void carveSeed(boolean[] wall, int w, int h) {
        int cx = w / 2;
        int cy = h / 2;
        wall[cy * w + cx] = false;
        for (int d = 0; d < 4; d++) {
            wall[(cy + DY[d]) * w + cx + DX[d]] = false;
        }
    }

    private static int argMax(List<Integer> sizes) {
        int best = 0;
        for (int i = 1; i < sizes.size(); i++) {
            if (sizes.get(i) > sizes.get(best)) {
                best = i;
            }
        }
        return best;
    }

    /** Beschriftet Bodenkomponenten (4er-Nachbarschaft) mit 1..n; liefert die Größen. */
    private static List<Integer> label(boolean[] wall, int w, int h, int[] label) {
        Arrays.fill(label, 0);
        List<Integer> sizes = new ArrayList<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int s = 0; s < wall.length; s++) {
            if (wall[s] || label[s] != 0) {
                continue;
            }
            int id = sizes.size() + 1;
            int size = 0;
            label[s] = id;
            queue.add(s);
            while (!queue.isEmpty()) {
                int c = queue.poll();
                size++;
                for (int d = 0; d < 4; d++) {
                    int nx = c % w + DX[d];
                    int ny = c / w + DY[d];
                    if (nx >= 0 && ny >= 0 && nx < w && ny < h && !wall[ny * w + nx] && label[ny * w + nx] == 0) {
                        label[ny * w + nx] = id;
                        queue.add(ny * w + nx);
                    }
                }
            }
            sizes.add(size);
        }
        return sizes;
    }

    /** Gräbt den kürzesten Tunnel von der Hauptkaverne zur nächsten fremden Komponente und vereinigt sie. */
    private static void tunnel(boolean[] wall, int[] label, int w, int h, int pad, int main) {
        int[] parent = new int[w * h];
        Arrays.fill(parent, -2);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < label.length; i++) {
            if (label[i] == main) {
                parent[i] = -1;
                queue.add(i);
            }
        }
        int hit = -1;
        while (!queue.isEmpty() && hit < 0) {
            int c = queue.poll();
            for (int d = 0; d < 4 && hit < 0; d++) {
                int nx = c % w + DX[d];
                int ny = c / w + DY[d];
                if (nx < pad || ny < pad || nx >= w - pad || ny >= h - pad || parent[ny * w + nx] != -2) {
                    continue;
                }
                int n = ny * w + nx;
                parent[n] = c;
                if (!wall[n] && label[n] != main) {
                    hit = n;
                } else {
                    queue.add(n);
                }
            }
        }
        int other = label[hit];
        for (int c = parent[hit]; parent[c] != -1; c = parent[c]) {
            wall[c] = false;
            label[c] = main;
        }
        for (int i = 0; i < label.length; i++) {
            if (label[i] == other) {
                label[i] = main;
            }
        }
    }
}
