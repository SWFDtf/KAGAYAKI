package de.swfdtf.world;

import de.swfdtf.math.SplitMix64;

import java.util.Arrays;

/**
 * Konfliktgesteuerter Wave-Function-Collapse-Solver für 2D- und 3D-Tile-Grids ({@code #4443}).
 *
 * <p>Jede Zelle hält eine Bitmenge möglicher Kacheln. Gewählt wird stets die Zelle mit der kleinsten
 * Shannon-Entropie {@code H = ln(Σw) − Σ(w·ln w)/Σw} über einen Min-Heap (veraltete Einträge werden per
 * Versionszähler verworfen; ein fester, seed-abhängiger Rauschterm bricht Gleichstände). Nach jeder Wahl
 * propagiert eine Arc-Consistency-Schleife die Einschränkungen auf die Nachbarn. Bei einem Widerspruch werden alle
 * Änderungen über ein Trail-Protokoll zurückgenommen, die zuletzt gewählte Kachel ausgeschlossen und die nächste
 * probiert (chronologisches Backtracking). Alle Zufallsentscheidungen stammen aus {@link SplitMix64}; gleicher
 * Seed liefert dasselbe Ergebnis.</p>
 *
 * <p>Der Solver ist zustandslos zwischen den Aufrufen und damit thread-sicher.</p>
 */
public final class WfcSolver {

    /** Standardgrenze für Rücksprünge. */
    public static final int DEFAULT_MAX_BACKTRACKS = 20_000;

    /**
     * Ergebnis eines Solver-Laufs.
     *
     * @param solved     {@code true}, wenn jede Zelle widerspruchsfrei belegt wurde
     * @param tiles      Kachelindex je Zelle ({@code x + w * (y + h * z)}), bei Misserfolg {@code null}
     * @param backtracks Anzahl der aufgelösten Widersprüche
     */
    public record Result(boolean solved, int[] tiles, int backtracks) {
    }

    private final WfcTileSet set;
    private final double[] wLogW;

    /**
     * Erzeugt einen Solver.
     *
     * @param set Tile-Satz
     */
    public WfcSolver(WfcTileSet set) {
        this.set = set;
        this.wLogW = new double[set.tileCount()];
        for (int i = 0; i < wLogW.length; i++) {
            wLogW[i] = set.weight(i) * Math.log(set.weight(i));
        }
    }

    /**
     * Löst ein 2D-Gitter.
     *
     * @param width  Breite
     * @param height Höhe
     * @param seed   Seed
     * @return Ergebnis
     */
    public Result solve(int width, int height, long seed) {
        return solve(width, height, 1, seed, DEFAULT_MAX_BACKTRACKS);
    }

    /**
     * Löst ein 2D- oder 3D-Gitter.
     *
     * @param width         Breite (x)
     * @param height        Höhe (y)
     * @param depth         Tiefe (z), 1 für 2D
     * @param seed          Seed
     * @param maxBacktracks Obergrenze für Rücksprünge (danach Misserfolg)
     * @return Ergebnis
     */
    public Result solve(int width, int height, int depth, long seed, int maxBacktracks) {
        if (width < 1 || height < 1 || depth < 1 || (set.dimensions() == 2 && depth != 1)) {
            throw new IllegalArgumentException("invalid grid size");
        }
        return new Run(width, height, depth, seed, maxBacktracks).run();
    }

    /** Zustand eines einzelnen Laufs. */
    private final class Run {
        private final int w;
        private final int h;
        private final int d;
        private final int cells;
        private final int words;
        private final int dirs;
        private final int maxBacktracks;
        private final SplitMix64 rng;
        private final long[] domain;
        private final double[] noise;
        private final int[] version;
        private long[] trail = new long[1024];
        private int trailSize;
        private int[] decCell = new int[64];
        private int[] decMark = new int[64];
        private int[] decChosen = new int[64];
        private long[] decTried = new long[64];
        private int decSize;
        private int[] queue;
        private final boolean[] queued;
        private int queueSize;
        private double[] hKey = new double[1024];
        private int[] hCell = new int[1024];
        private int[] hVer = new int[1024];
        private int hSize;
        private int backtracks;

        Run(int w, int h, int d, long seed, int maxBacktracks) {
            this.w = w;
            this.h = h;
            this.d = d;
            this.cells = w * h * d;
            this.words = set.words();
            this.dirs = set.dimensions() * 2;
            this.maxBacktracks = maxBacktracks;
            this.rng = new SplitMix64(seed);
            this.domain = new long[cells * words];
            this.noise = new double[cells];
            this.version = new int[cells];
            this.queue = new int[cells];
            this.queued = new boolean[cells];
            this.decTried = new long[64 * words];
        }

        Result run() {
            int n = set.tileCount();
            for (int c = 0; c < cells; c++) {
                for (int t = 0; t < n; t++) {
                    domain[c * words + (t >>> 6)] |= 1L << (t & 63);
                }
                noise[c] = (rng.nextLong() >>> 11) * 0x1.0p-53 * 1e-6;
            }
            for (int c = 0; c < cells; c++) {
                pushHeap(c);
            }
            boolean needNew = true;
            while (true) {
                if (needNew) {
                    int cell = nextCell();
                    if (cell < 0) {
                        break;
                    }
                    pushDecision(cell);
                }
                int top = decSize - 1;
                int cell = decCell[top];
                long[] cands = new long[words];
                double sum = 0.0;
                for (int k = 0; k < words; k++) {
                    cands[k] = domain[cell * words + k] & ~decTried[top * words + k];
                    sum += weightSum(cands[k], k);
                }
                if (sum == 0.0 && isEmpty(cands)) {
                    decSize--;
                    if (decSize == 0) {
                        return new Result(false, null, backtracks);
                    }
                    undo(decMark[decSize - 1]);
                    needNew = false;
                    continue;
                }
                int chosen = pick(cands, sum);
                decChosen[top] = chosen;
                decTried[top * words + (chosen >>> 6)] |= 1L << (chosen & 63);
                collapse(cell, chosen);
                if (propagate()) {
                    needNew = true;
                } else {
                    backtracks++;
                    if (backtracks > maxBacktracks) {
                        return new Result(false, null, backtracks);
                    }
                    undo(decMark[top]);
                    needNew = false;
                }
            }
            int[] out = new int[cells];
            for (int c = 0; c < cells; c++) {
                out[c] = firstTile(c);
            }
            return new Result(true, out, backtracks);
        }

        private double weightSum(long word, int k) {
            double s = 0.0;
            while (word != 0) {
                int b = Long.numberOfTrailingZeros(word);
                word &= word - 1;
                s += set.weight(k * 64 + b);
            }
            return s;
        }

        private boolean isEmpty(long[] a) {
            for (long v : a) {
                if (v != 0) {
                    return false;
                }
            }
            return true;
        }

        private int pick(long[] cands, double sum) {
            double r = (rng.nextLong() >>> 11) * 0x1.0p-53 * sum;
            int last = -1;
            for (int k = 0; k < words; k++) {
                long word = cands[k];
                while (word != 0) {
                    int b = Long.numberOfTrailingZeros(word);
                    word &= word - 1;
                    int t = k * 64 + b;
                    last = t;
                    r -= set.weight(t);
                    if (r < 0.0) {
                        return t;
                    }
                }
            }
            return last;
        }

        private int firstTile(int c) {
            for (int k = 0; k < words; k++) {
                long v = domain[c * words + k];
                if (v != 0) {
                    return k * 64 + Long.numberOfTrailingZeros(v);
                }
            }
            return -1;
        }

        private int count(int c) {
            int n = 0;
            for (int k = 0; k < words; k++) {
                n += Long.bitCount(domain[c * words + k]);
            }
            return n;
        }

        private double entropy(int c) {
            double s = 0.0;
            double wl = 0.0;
            for (int k = 0; k < words; k++) {
                long word = domain[c * words + k];
                while (word != 0) {
                    int t = k * 64 + Long.numberOfTrailingZeros(word);
                    word &= word - 1;
                    s += set.weight(t);
                    wl += wLogW[t];
                }
            }
            return Math.log(s) - wl / s;
        }

        private void pushDecision(int cell) {
            if (decSize == decCell.length) {
                decCell = Arrays.copyOf(decCell, decSize * 2);
                decMark = Arrays.copyOf(decMark, decSize * 2);
                decChosen = Arrays.copyOf(decChosen, decSize * 2);
                decTried = Arrays.copyOf(decTried, decSize * 2 * words);
            }
            decCell[decSize] = cell;
            decMark[decSize] = trailSize;
            Arrays.fill(decTried, decSize * words, (decSize + 1) * words, 0L);
            decSize++;
        }

        private void collapse(int cell, int tile) {
            save(cell);
            for (int k = 0; k < words; k++) {
                domain[cell * words + k] = 0L;
            }
            domain[cell * words + (tile >>> 6)] = 1L << (tile & 63);
            version[cell]++;
            if (!queued[cell]) {
                queued[cell] = true;
                queue[queueSize++] = cell;
            }
        }

        private void save(int cell) {
            if (trailSize + words + 1 > trail.length) {
                trail = Arrays.copyOf(trail, trail.length * 2);
            }
            for (int k = 0; k < words; k++) {
                trail[trailSize++] = domain[cell * words + k];
            }
            trail[trailSize++] = cell;
        }

        private void undo(int mark) {
            while (trailSize > mark) {
                int cell = (int) trail[--trailSize];
                trailSize -= words;
                for (int k = 0; k < words; k++) {
                    domain[cell * words + k] = trail[trailSize + k];
                }
                version[cell]++;
                pushHeap(cell);
            }
        }

        private boolean propagate() {
            long[] allowedMask = new long[words];
            while (queueSize > 0) {
                int c = queue[--queueSize];
                queued[c] = false;
                int cx = c % w;
                int cy = (c / w) % h;
                int cz = c / (w * h);
                for (int dir = 0; dir < dirs; dir++) {
                    int nx = cx + (dir == 0 ? 1 : dir == 1 ? -1 : 0);
                    int ny = cy + (dir == 2 ? 1 : dir == 3 ? -1 : 0);
                    int nz = cz + (dir == 4 ? 1 : dir == 5 ? -1 : 0);
                    if (nx < 0 || ny < 0 || nz < 0 || nx >= w || ny >= h || nz >= d) {
                        continue;
                    }
                    int nb = nx + w * (ny + h * nz);
                    Arrays.fill(allowedMask, 0L);
                    for (int k = 0; k < words; k++) {
                        long word = domain[c * words + k];
                        while (word != 0) {
                            int t = k * 64 + Long.numberOfTrailingZeros(word);
                            word &= word - 1;
                            long[] m = set.mask(dir, t);
                            for (int j = 0; j < words; j++) {
                                allowedMask[j] |= m[j];
                            }
                        }
                    }
                    boolean changed = false;
                    boolean empty = true;
                    for (int j = 0; j < words; j++) {
                        long cur = domain[nb * words + j];
                        long next = cur & allowedMask[j];
                        changed |= next != cur;
                        empty &= next == 0L;
                    }
                    if (empty) {
                        clearQueue();
                        return false;
                    }
                    if (changed) {
                        save(nb);
                        for (int j = 0; j < words; j++) {
                            domain[nb * words + j] &= allowedMask[j];
                        }
                        version[nb]++;
                        pushHeap(nb);
                        if (!queued[nb]) {
                            queued[nb] = true;
                            queue[queueSize++] = nb;
                        }
                    }
                }
            }
            return true;
        }

        private void clearQueue() {
            while (queueSize > 0) {
                queued[queue[--queueSize]] = false;
            }
        }

        private void pushHeap(int cell) {
            if (count(cell) <= 1) {
                return;
            }
            if (hSize == hKey.length) {
                hKey = Arrays.copyOf(hKey, hSize * 2);
                hCell = Arrays.copyOf(hCell, hSize * 2);
                hVer = Arrays.copyOf(hVer, hSize * 2);
            }
            double key = entropy(cell) + noise[cell];
            int i = hSize++;
            while (i > 0) {
                int p = (i - 1) >>> 1;
                if (hKey[p] <= key) {
                    break;
                }
                hKey[i] = hKey[p];
                hCell[i] = hCell[p];
                hVer[i] = hVer[p];
                i = p;
            }
            hKey[i] = key;
            hCell[i] = cell;
            hVer[i] = version[cell];
        }

        private int nextCell() {
            while (hSize > 0) {
                int cell = hCell[0];
                int ver = hVer[0];
                popHeap();
                if (ver == version[cell] && count(cell) > 1) {
                    return cell;
                }
            }
            return -1;
        }

        private void popHeap() {
            hSize--;
            if (hSize == 0) {
                return;
            }
            double key = hKey[hSize];
            int cell = hCell[hSize];
            int ver = hVer[hSize];
            int i = 0;
            while (true) {
                int c = 2 * i + 1;
                if (c >= hSize) {
                    break;
                }
                if (c + 1 < hSize && hKey[c + 1] < hKey[c]) {
                    c++;
                }
                if (hKey[c] >= key) {
                    break;
                }
                hKey[i] = hKey[c];
                hCell[i] = hCell[c];
                hVer[i] = hVer[c];
                i = c;
            }
            hKey[i] = key;
            hCell[i] = cell;
            hVer[i] = ver;
        }
    }
}
