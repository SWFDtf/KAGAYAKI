package de.swfdtf.math;

/**
 * Räumliches Hash-Grid für 2D-Bereichsabfragen ohne Allokation je Frame ({@code #1104}).
 *
 * <p>Zellen werden per Hash auf einen festen Bucket-Array abgebildet; Einträge hängen als verkettete Liste in
 * vorab reservierten Arrays. Jeder Eintrag liegt in genau einer Zelle, und eine Abfrage prüft beim Durchlaufen
 * der Zellen die Zellenkoordinate des Eintrags, daher liefert sie keine Duplikate. Ergebnisse entsprechen exakt
 * einer Brute-Force-Suche über alle Einträge.</p>
 */
public final class SpatialHashGrid2D {

    private final double cellSize;
    private final int mask;
    private final int[] head;
    private final int[] next;
    private final int[] ids;
    private final double[] xs;
    private final double[] ys;
    private int size;

    /**
     * Erzeugt ein leeres Grid.
     *
     * @param cellSize    Kantenlänge einer Zelle (positiv)
     * @param bucketBits  Zweierlogarithmus der Bucket-Anzahl (1..30)
     * @param capacity    maximale Anzahl Einträge (positiv)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public SpatialHashGrid2D(double cellSize, int bucketBits, int capacity) {
        if (!(cellSize > 0.0) || bucketBits < 1 || bucketBits > 30 || capacity < 1) {
            throw new IllegalArgumentException("invalid grid parameters");
        }
        this.cellSize = cellSize;
        this.mask = (1 << bucketBits) - 1;
        this.head = new int[1 << bucketBits];
        this.next = new int[capacity];
        this.ids = new int[capacity];
        this.xs = new double[capacity];
        this.ys = new double[capacity];
        clear();
    }

    /** Entfernt alle Einträge; reserviert keinen neuen Speicher. */
    public void clear() {
        java.util.Arrays.fill(head, -1);
        size = 0;
    }

    /**
     * Fügt einen Punkt ein.
     *
     * @param id Kennung des Eintrags
     * @param x  x-Koordinate
     * @param y  y-Koordinate
     * @throws IllegalStateException wenn die Kapazität erschöpft ist
     */
    public void insert(int id, double x, double y) {
        if (size == ids.length) {
            throw new IllegalStateException("grid capacity exhausted");
        }
        int cx = cell(x);
        int cy = cell(y);
        int b = bucket(cx, cy);
        ids[size] = id;
        xs[size] = x;
        ys[size] = y;
        next[size] = head[b];
        head[b] = size;
        size++;
    }

    /**
     * Sammelt alle Kennungen mit Koordinaten im abgeschlossenen Rechteck.
     *
     * @param x0  linke Kante
     * @param y0  untere Kante
     * @param x1  rechte Kante
     * @param y1  obere Kante
     * @param out Zielarray für Kennungen
     * @return Anzahl geschriebener Kennungen (höchstens {@code out.length})
     */
    public int query(double x0, double y0, double x1, double y1, int[] out) {
        int count = 0;
        int cx0 = cell(x0);
        int cx1 = cell(x1);
        int cy0 = cell(y0);
        int cy1 = cell(y1);
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cy = cy0; cy <= cy1; cy++) {
                for (int e = head[bucket(cx, cy)]; e >= 0; e = next[e]) {
                    if (cell(xs[e]) != cx || cell(ys[e]) != cy) {
                        continue;
                    }
                    if (xs[e] >= x0 && xs[e] <= x1 && ys[e] >= y0 && ys[e] <= y1) {
                        if (count == out.length) {
                            return count;
                        }
                        out[count++] = ids[e];
                    }
                }
            }
        }
        return count;
    }

    /**
     * Anzahl gespeicherter Einträge.
     *
     * @return Eintragszahl
     */
    public int size() {
        return size;
    }

    private int cell(double v) {
        return (int) Math.floor(v / cellSize);
    }

    private int bucket(int cx, int cy) {
        int h = cx * 0x9E3779B1 ^ cy * 0x85EBCA77;
        h ^= h >>> 15;
        return h & mask;
    }
}
