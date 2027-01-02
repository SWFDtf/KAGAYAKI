package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.List;

/**
 * A*-Pfadfindung und Reichweiten für rundenbasierte Raster-Taktik ({@code #3031}, {@code TURN_TACTICS}).
 *
 * <p>Schritte kosten {@code Geländekosten(Zielfeld) * 10} gerade bzw. {@code * 14} diagonal. Diagonalschritte
 * dürfen keine Hindernisecke schneiden. Gegner blockieren ihr Feld; alle acht Nachbarfelder eines Gegners sind
 * Kontrollzone: Wer sie betritt, muss dort stehen bleiben (das Startfeld darf man verlassen). Die Heuristik ist
 * die Oktil-Distanz mit Mindestkosten 1 und damit zulässig und konsistent. Nicht thread-sicher.</p>
 */
public final class TacticalGridSolver {

    /** Kosten eines geraden Schritts auf Gelände mit Kosten 1. */
    public static final int STRAIGHT = 10;
    /** Kosten eines diagonalen Schritts auf Gelände mit Kosten 1. */
    public static final int DIAGONAL = 14;

    private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DY = {0, 0, 1, -1, 1, -1, 1, -1};
    private static final int UNSEEN = Integer.MAX_VALUE;

    /**
     * Rasterfeld.
     *
     * @param x Spalte
     * @param y Zeile
     */
    public record Cell(int x, int y) {
    }

    /**
     * Gefundener Pfad.
     *
     * @param cells Felder von Start bis Ziel (beide inklusive)
     * @param cost  Summe der Schrittkosten
     */
    public record Path(List<Cell> cells, int cost) {
        /** Kopiert die Felder. */
        public Path {
            cells = List.copyOf(cells);
        }
    }

    private final int width;
    private final int height;
    private final int[] terrain;
    private final BitSet enemies;
    private final int[] enemyNeighbours;
    private final int[] cost;
    private final int[] parent;
    private long[] heap = new long[256];
    private int heapSize;

    /**
     * Erzeugt ein Raster mit Geländekosten 1.
     *
     * @param width  Breite ({@code >= 1})
     * @param height Höhe ({@code >= 1})
     */
    public TacticalGridSolver(int width, int height) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Rastergröße: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        int size = Math.multiplyExact(width, height);
        terrain = new int[size];
        Arrays.fill(terrain, 1);
        enemies = new BitSet(size);
        enemyNeighbours = new int[size];
        cost = new int[size];
        parent = new int[size];
    }

    /**
     * Setzt die Geländekosten eines Felds.
     *
     * @param x     Spalte
     * @param y     Zeile
     * @param value Kosten {@code 1..1000}, {@code 0} für ein Hindernis
     */
    public void setTerrain(int x, int y, int value) {
        if (value < 0 || value > 1000) {
            throw new IllegalArgumentException("Geländekosten: " + value);
        }
        terrain[index(x, y)] = value;
    }

    /**
     * Setzt oder entfernt einen Gegner samt Kontrollzone.
     *
     * @param x       Spalte
     * @param y       Zeile
     * @param present {@code true} = Gegner steht dort
     */
    public void setEnemy(int x, int y, boolean present) {
        int at = index(x, y);
        if (enemies.get(at) == present) {
            return;
        }
        enemies.set(at, present);
        for (int d = 0; d < 8; d++) {
            if (inside(x + DX[d], y + DY[d])) {
                enemyNeighbours[(y + DY[d]) * width + x + DX[d]] += present ? 1 : -1;
            }
        }
    }

    /**
     * Liefert die Rasterbreite.
     *
     * @return Breite in Feldern
     */
    public int width() {
        return width;
    }

    /**
     * Liefert die Rasterhöhe.
     *
     * @return Höhe in Feldern
     */
    public int height() {
        return height;
    }

    /**
     * Prüft, ob auf dem Feld ein Gegner steht.
     *
     * @param x Spalte
     * @param y Zeile
     * @return {@code true}, wenn ein Gegner dort steht
     */
    public boolean isEnemy(int x, int y) {
        return enemies.get(index(x, y));
    }

    /**
     * Liefert eine Kopie der Gegner-Bitmaske ({@code y * width + x}).
     *
     * @return Bitmaske aller Gegnerpositionen
     */
    public BitSet enemyMask() {
        return (BitSet) enemies.clone();
    }

    /**
     * Liefert eine Bitmaske aller Felder, die aktuell in einer gegnerischen Kontrollzone liegen.
     *
     * @return Bitmaske der Kontrollzonen ({@code y * width + x})
     */
    public BitSet zoneOfControlMask() {
        BitSet mask = new BitSet(enemyNeighbours.length);
        for (int i = 0; i < enemyNeighbours.length; i++) {
            if (enemyNeighbours[i] > 0) {
                mask.set(i);
            }
        }
        return mask;
    }

    /**
     * Stellt die Gegnerbelegung und alle daraus abgeleiteten Kontrollzonen bitgenau aus einem Schnappschuss
     * wieder her.
     *
     * @param snapshot zuvor mit {@link #enemyMask()} erfasste Bitmaske
     */
    public void restoreEnemies(BitSet snapshot) {
        int size = width * height;
        for (int i = 0; i < size; i++) {
            boolean expected = snapshot.get(i);
            if (enemies.get(i) != expected) {
                setEnemy(i % width, i / width, expected);
            }
        }
    }

    /**
     * Prüft, ob ein Feld in einer gegnerischen Kontrollzone liegt.
     *
     * @param x Spalte
     * @param y Zeile
     * @return {@code true} in der Kontrollzone
     */
    public boolean inZoneOfControl(int x, int y) {
        return enemyNeighbours[index(x, y)] > 0;
    }

    /**
     * Zulässige Diagonal-Heuristik (Oktil-Distanz bei Mindestkosten 1).
     *
     * @param from Start
     * @param to   Ziel
     * @return untere Schranke der Pfadkosten
     */
    public static int heuristic(Cell from, Cell to) {
        return octile(from.x() - to.x(), from.y() - to.y());
    }

    /**
     * Kosten eines Einzelschritts auf ein Nachbarfeld, ohne Kontrollzonen-Regel.
     *
     * @param from Ausgangsfeld
     * @param to   Nachbarfeld
     * @return Kosten oder {@code -1}, wenn der Schritt nicht erlaubt ist
     */
    public int stepCost(Cell from, Cell to) {
        int dx = to.x() - from.x();
        int dy = to.y() - from.y();
        if (Math.abs(dx) > 1 || Math.abs(dy) > 1 || dx == 0 && dy == 0 || !passable(to.x(), to.y())) {
            return -1;
        }
        boolean diagonal = dx != 0 && dy != 0;
        if (diagonal && (!open(from.x() + dx, from.y()) || !open(from.x(), from.y() + dy))) {
            return -1;
        }
        return terrain[index(to.x(), to.y())] * (diagonal ? DIAGONAL : STRAIGHT);
    }

    /**
     * Sucht den günstigsten Pfad.
     *
     * @param start Startfeld
     * @param goal  Zielfeld
     * @return Pfad oder {@code null}, wenn das Ziel unerreichbar ist
     */
    public Path findPath(Cell start, Cell goal) {
        int goalAt = index(goal.x(), goal.y());
        search(index(start.x(), start.y()), goalAt, UNSEEN - 1);
        if (cost[goalAt] == UNSEEN) {
            return null;
        }
        List<Cell> cells = new ArrayList<>();
        for (int at = goalAt; at >= 0; at = parent[at]) {
            cells.add(new Cell(at % width, at / width));
        }
        Collections.reverse(cells);
        return new Path(cells, cost[goalAt]);
    }

    /**
     * Berechnet alle Felder, die mit dem Bewegungsbudget erreichbar sind.
     *
     * @param start  Startfeld
     * @param budget Bewegungspunkte in Schrittkosten-Einheiten ({@code >= 0})
     * @return Bitmenge über {@code y * width + x}
     */
    public BitSet movementRange(Cell start, int budget) {
        if (budget < 0) {
            throw new IllegalArgumentException("budget < 0");
        }
        search(index(start.x(), start.y()), -1, budget);
        BitSet result = new BitSet(cost.length);
        for (int i = 0; i < cost.length; i++) {
            if (cost[i] != UNSEEN) {
                result.set(i);
            }
        }
        return result;
    }

    /**
     * Berechnet alle Felder, die nach der Bewegung angegriffen werden können (Manhattan-Abstand im Intervall).
     * Hindernisse sind keine Angriffsziele; eine Sichtlinienprüfung findet nicht statt.
     *
     * @param start    Startfeld
     * @param budget   Bewegungspunkte
     * @param minRange kleinste Angriffsreichweite ({@code >= 1})
     * @param maxRange größte Angriffsreichweite
     * @return Bitmenge über {@code y * width + x}
     */
    public BitSet attackRange(Cell start, int budget, int minRange, int maxRange) {
        if (minRange < 1 || maxRange < minRange) {
            throw new IllegalArgumentException("Reichweite: " + minRange + ".." + maxRange);
        }
        BitSet standing = movementRange(start, budget);
        BitSet result = new BitSet(cost.length);
        for (int s = standing.nextSetBit(0); s >= 0; s = standing.nextSetBit(s + 1)) {
            int sx = s % width;
            int sy = s / width;
            for (int y = Math.max(0, sy - maxRange); y <= Math.min(height - 1, sy + maxRange); y++) {
                int rest = maxRange - Math.abs(y - sy);
                for (int x = Math.max(0, sx - rest); x <= Math.min(width - 1, sx + rest); x++) {
                    if (Math.abs(x - sx) + Math.abs(y - sy) >= minRange && terrain[y * width + x] > 0) {
                        result.set(y * width + x);
                    }
                }
            }
        }
        return result;
    }

    /** Dijkstra ({@code goal < 0}) bzw. A*; Heap-Schlüssel: Priorität in den oberen, Index in den unteren 32 Bit. */
    private void search(int start, int goal, int budget) {
        Arrays.fill(cost, UNSEEN);
        cost[start] = 0;
        parent[start] = -1;
        heapSize = 0;
        BitSet closed = new BitSet(cost.length);
        pushKey(start);
        while (heapSize > 0) {
            int at = (int) pop();
            if (closed.get(at)) {
                continue;
            }
            closed.set(at);
            if (at == goal) {
                return;
            }
            if (at != start && enemyNeighbours[at] > 0) {
                continue;
            }
            int x = at % width;
            int y = at / width;
            for (int d = 0; d < 8; d++) {
                int nx = x + DX[d];
                int ny = y + DY[d];
                if (!passable(nx, ny) || d >= 4 && (!open(nx, y) || !open(x, ny))) {
                    continue;
                }
                int next = ny * width + nx;
                int total = cost[at] + terrain[next] * (d >= 4 ? DIAGONAL : STRAIGHT);
                if (total < cost[next] && total <= budget) {
                    cost[next] = total;
                    parent[next] = at;
                    int estimate = goal < 0 ? 0 : octile(nx - goal % width, ny - goal / width);
                    pushKey(((long) (total + estimate) << 32) | next);
                }
            }
        }
    }

    private static int octile(int dx, int dy) {
        int ax = Math.abs(dx);
        int ay = Math.abs(dy);
        return STRAIGHT * Math.max(ax, ay) + (DIAGONAL - STRAIGHT) * Math.min(ax, ay);
    }

    private void pushKey(long key) {
        if (heapSize == heap.length) {
            heap = Arrays.copyOf(heap, heapSize * 2);
        }
        int i = heapSize++;
        while (i > 0 && heap[(i - 1) / 2] > key) {
            heap[i] = heap[(i - 1) / 2];
            i = (i - 1) / 2;
        }
        heap[i] = key;
    }

    private long pop() {
        long top = heap[0];
        long last = heap[--heapSize];
        int i = 0;
        while (2 * i + 1 < heapSize) {
            int child = 2 * i + 1;
            if (child + 1 < heapSize && heap[child + 1] < heap[child]) {
                child++;
            }
            if (heap[child] >= last) {
                break;
            }
            heap[i] = heap[child];
            i = child;
        }
        heap[i] = last;
        return top;
    }

    private boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    private boolean open(int x, int y) {
        return inside(x, y) && terrain[y * width + x] > 0;
    }

    private boolean passable(int x, int y) {
        return open(x, y) && !enemies.get(y * width + x);
    }

    private int index(int x, int y) {
        if (!inside(x, y)) {
            throw new IllegalArgumentException("Außerhalb des Rasters: " + x + "," + y);
        }
        return y * width + x;
    }
}
