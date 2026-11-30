package de.swfdtf.math;

/**
 * SoA-Transform- und AABB-Batch ({@code #3649}): {@code n} 2D-Körper im Structure-of-Arrays-Layout
 * ({@code posX[], posY[], velX[], velY[], halfX[], halfY[], minX[], minY[], maxX[], maxY[]}) für cache-lokale,
 * vektorisierbare Transform-Updates und verzweigungsfreie Overlap-Tests.
 *
 * <p>{@link #update(float, int, int)} integriert die Position und leitet die Hülle verzweigungsfrei in kurzen,
 * vektorisierbaren Spalten-Schleifen ab; {@link #overlapQuery} wertet die vier Achsentests mit
 * nicht-kurzschließendem {@code &} aus und schreibt eine 0/1-Maske, sodass keine datenabhängigen Sprünge entstehen.</p>
 */
public final class SoaAabbBatch {

    /** Versatz zwischen den Spalten in {@code float} (96 Byte, kein Vielfaches einer Cache-Set-Periode). */
    private static final int COLUMN_STAGGER = 24;

    private final int size;
    private final float[] posX;
    private final float[] posY;
    private final float[] velX;
    private final float[] velY;
    private final float[] halfX;
    private final float[] halfY;
    private final float[] minX;
    private final float[] minY;
    private final float[] maxX;
    private final float[] maxY;

    /**
     * Erzeugt einen Batch mit {@code size} Körpern (alle Felder 0).
     *
     * @param size Anzahl Körper (&ge; 0)
     * @throws IllegalArgumentException bei negativer Größe
     */
    public SoaAabbBatch(int size) {
        if (size < 0) {
            throw new IllegalArgumentException("size must be >= 0: " + size);
        }
        this.size = size;
        posX = column(size, 0);
        posY = column(size, 1);
        velX = column(size, 2);
        velY = column(size, 3);
        halfX = column(size, 4);
        halfY = column(size, 5);
        minX = column(size, 6);
        minY = column(size, 7);
        maxX = column(size, 8);
        maxY = column(size, 9);
    }

    /**
     * Legt eine Spalte mit spaltenabhängigem Versatz an: nacheinander allokierte Arrays gleicher Länge landen sonst
     * auf denselben L1-Cache-Sets (4K-Aliasing), was die vektorisierte Schleife layoutabhängig um bis zu Faktor 2,5
     * bremst. Der Überhang wird nie gelesen.
     */
    private static float[] column(int size, int index) {
        return new float[size + COLUMN_STAGGER * index];
    }

    /**
     * Anzahl Körper.
     *
     * @return Größe
     */
    public int size() {
        return size;
    }

    /**
     * Setzt einen Körper.
     *
     * @param i Index
     * @param x Mittelpunkt X
     * @param y Mittelpunkt Y
     * @param vx Geschwindigkeit X
     * @param vy Geschwindigkeit Y
     * @param hx halbe Breite
     * @param hy halbe Höhe
     * @return dieser Batch
     */
    public SoaAabbBatch set(int i, float x, float y, float vx, float vy, float hx, float hy) {
        posX[i] = x;
        posY[i] = y;
        velX[i] = vx;
        velY[i] = vy;
        halfX[i] = hx;
        halfY[i] = hy;
        minX[i] = x - hx;
        minY[i] = y - hy;
        maxX[i] = x + hx;
        maxY[i] = y + hy;
        return this;
    }

    /**
     * Transform- und AABB-Update {@code pos += vel·dt}, {@code min = pos − half}, {@code max = pos + half} für
     * {@code [from, to)} (verzweigungsfrei, vektorisierbar).
     *
     * @param dt Zeitschritt
     * @param from erster Index
     * @param to Ende (exklusiv)
     */
    public void update(float dt, int from, int to) {
        // Eine kurze Schleife pro Achse über fünf Spalten: diese Form vektorisiert C2 (SuperWord) zuverlässig,
        // eine einzige Schleife über alle zehn Spalten dagegen nur teilweise und layoutabhängig.
        updateAxis(posX, velX, halfX, minX, maxX, dt, from, to);
        updateAxis(posY, velY, halfY, minY, maxY, dt, from, to);
    }

    private static void updateAxis(float[] p, float[] v, float[] h, float[] min, float[] max, float dt, int from,
                                   int to) {
        for (int i = from; i < to; i++) {
            float x = p[i] + v[i] * dt;
            p[i] = x;
            min[i] = x - h[i];
            max[i] = x + h[i];
        }
    }

    /**
     * Verzweigungsfreier Overlap-Test aller Körper gegen eine Abfrage-Box: {@code mask[i] = 1}, wenn sich die
     * geschlossenen Intervalle auf beiden Achsen schneiden, sonst {@code 0}.
     *
     * @param qMinX Abfrage-Minimum X
     * @param qMinY Abfrage-Minimum Y
     * @param qMaxX Abfrage-Maximum X
     * @param qMaxY Abfrage-Maximum Y
     * @param mask Ausgabe der Länge &ge; {@link #size()}
     * @return Anzahl überlappender Körper
     */
    public int overlapQuery(float qMinX, float qMinY, float qMaxX, float qMaxY, byte[] mask) {
        int hits = 0;
        for (int i = 0; i < size; i++) {
            boolean overlap = (minX[i] <= qMaxX) & (maxX[i] >= qMinX) & (minY[i] <= qMaxY) & (maxY[i] >= qMinY);
            int bit = overlap ? 1 : 0;
            mask[i] = (byte) bit;
            hits += bit;
        }
        return hits;
    }

    /**
     * Minimum X des Körpers {@code i}.
     *
     * @param i Index
     * @return {@code minX}
     */
    public float minX(int i) {
        return minX[i];
    }

    /**
     * Minimum Y des Körpers {@code i}.
     *
     * @param i Index
     * @return {@code minY}
     */
    public float minY(int i) {
        return minY[i];
    }

    /**
     * Maximum X des Körpers {@code i}.
     *
     * @param i Index
     * @return {@code maxX}
     */
    public float maxX(int i) {
        return maxX[i];
    }

    /**
     * Maximum Y des Körpers {@code i}.
     *
     * @param i Index
     * @return {@code maxY}
     */
    public float maxY(int i) {
        return maxY[i];
    }
}
