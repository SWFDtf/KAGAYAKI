package de.swfdtf.state;

/**
 * Ring-Buffer-Ghost-Recorder für Time-Trial-Vergleiche ({@code #1111}): zeichnet Position, Rotation und
 * Animationszustand in fester Taktung auf. Ältere Keyframes werden überschrieben. Beim Abspielen wird zwischen den
 * Keyframes kubisch Hermite-interpoliert, die Tangenten stammen aus Catmull-Rom-Differenzen.
 */
public final class GhostRecorder {

    /** Aufnahmetakt in Ticks pro Sekunde. */
    public static final int TICKS_PER_SECOND = 60;

    /** Speicherbedarf eines Keyframes: drei {@code float} und ein {@code byte}. */
    private static final int BYTES_PER_FRAME = 3 * Float.BYTES + Byte.BYTES;

    private final int capacity;
    private final float[] xs;
    private final float[] ys;
    private final float[] rots;
    private final byte[] anims;
    private long recorded;

    /**
     * Erstellt einen Recorder für die angegebene Dauer.
     *
     * @param seconds Aufnahmedauer in Sekunden (mindestens eine)
     * @throws IllegalArgumentException bei Dauer kleiner eins
     */
    public GhostRecorder(int seconds) {
        if (seconds < 1) {
            throw new IllegalArgumentException("Aufnahmedauer muss mindestens eine Sekunde sein");
        }
        this.capacity = seconds * TICKS_PER_SECOND;
        this.xs = new float[capacity];
        this.ys = new float[capacity];
        this.rots = new float[capacity];
        this.anims = new byte[capacity];
    }

    /**
     * Zeichnet den nächsten Keyframe auf.
     *
     * @param x X-Position
     * @param y Y-Position
     * @param rot Rotation in Radiant
     * @param animState Animationszustand als Byte-Kennung
     */
    public void record(float x, float y, float rot, byte animState) {
        int slot = slot(recorded);
        xs[slot] = x;
        ys[slot] = y;
        rots[slot] = rot;
        anims[slot] = animState;
        recorded++;
    }

    /**
     * Liefert den ältesten noch gespeicherten Tick.
     *
     * @return erster verfügbarer Tick
     */
    public long firstTick() {
        return Math.max(0, recorded - capacity);
    }

    /**
     * Liefert den neuesten gespeicherten Tick.
     *
     * @return letzter verfügbarer Tick, {@code -1} wenn nichts aufgezeichnet wurde
     */
    public long lastTick() {
        return recorded - 1;
    }

    /**
     * Liefert den Speicherbedarf des Ring-Buffers.
     *
     * @return Bytes für alle Keyframes
     */
    public long memoryBytes() {
        return (long) capacity * BYTES_PER_FRAME;
    }

    /**
     * Interpoliert Position und Rotation zu einem fraktionalen Tick.
     *
     * @param tick Tick, kann zwischen zwei Keyframes liegen; wird auf den gespeicherten Bereich geklemmt
     * @return {@code {x, y, rot}}
     * @throws IllegalStateException wenn nichts aufgezeichnet wurde
     */
    public float[] sampleAt(double tick) {
        requireRecorded();
        long k = (long) Math.floor(tick);
        double t = tick - k;
        double p0x = xs[slot(clamp(k - 1))];
        double p1x = xs[slot(clamp(k))];
        double p2x = xs[slot(clamp(k + 1))];
        double p3x = xs[slot(clamp(k + 2))];
        double p0y = ys[slot(clamp(k - 1))];
        double p1y = ys[slot(clamp(k))];
        double p2y = ys[slot(clamp(k + 1))];
        double p3y = ys[slot(clamp(k + 2))];
        double p0r = rots[slot(clamp(k - 1))];
        double p1r = rots[slot(clamp(k))];
        double p2r = rots[slot(clamp(k + 1))];
        double p3r = rots[slot(clamp(k + 2))];
        return new float[] {
            (float) hermite(p1x, p2x, (p2x - p0x) / 2, (p3x - p1x) / 2, t),
            (float) hermite(p1y, p2y, (p2y - p0y) / 2, (p3y - p1y) / 2, t),
            (float) hermite(p1r, p2r, (p2r - p0r) / 2, (p3r - p1r) / 2, t),
        };
    }

    /**
     * Liefert den Animationszustand des letzten Keyframes an oder vor einem Tick.
     *
     * @param tick Tick
     * @return Animationskennung
     * @throws IllegalStateException wenn nichts aufgezeichnet wurde
     */
    public byte animAt(long tick) {
        requireRecorded();
        return anims[slot(clamp(tick))];
    }

    private void requireRecorded() {
        if (recorded == 0) {
            throw new IllegalStateException("Es wurde noch nichts aufgezeichnet");
        }
    }

    private long clamp(long tick) {
        return Math.max(firstTick(), Math.min(lastTick(), tick));
    }

    private int slot(long tick) {
        return (int) Math.floorMod(tick, (long) capacity);
    }

    private static double hermite(double p0, double p1, double m0, double m1, double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return (2 * t3 - 3 * t2 + 1) * p0 + (t3 - 2 * t2 + t) * m0 + (-2 * t3 + 3 * t2) * p1 + (t3 - t2) * m1;
    }
}
