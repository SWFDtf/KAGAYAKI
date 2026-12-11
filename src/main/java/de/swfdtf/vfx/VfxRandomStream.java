package de.swfdtf.vfx;

/**
 * Seedbarer, deterministischer Zufallsstrom nach PCG32 (XSH-RR, 64-Bit-Zustand) je Emitter-Instanz
 * ({@code #4849}).
 *
 * <p>Gleicher Seed und gleiche Strom-Nummer liefern auf jeder Plattform dieselbe Folge. {@link #state()} und
 * {@link #restore(long)} erlauben das Zurückspulen (Replays, Rollback). Nicht thread-sicher.</p>
 */
public final class VfxRandomStream {

    private static final long MULTIPLIER = 6364136223846793005L;

    private long state;
    private long increment;

    /**
     * Erstellt einen Strom.
     *
     * @param seed Startwert
     * @param stream Strom-Nummer (unterschiedliche Nummern liefern unabhängige Folgen)
     */
    public VfxRandomStream(long seed, long stream) {
        reseed(seed, stream);
    }

    /**
     * Setzt den Strom neu auf.
     *
     * @param seed Startwert
     * @param stream Strom-Nummer
     */
    public void reseed(long seed, long stream) {
        increment = (stream << 1) | 1L;
        state = 0L;
        nextInt();
        state += seed;
        nextInt();
    }

    /**
     * Liefert die nächsten 32 Zufallsbits.
     *
     * @return Zufallszahl über den ganzen {@code int}-Bereich
     */
    public int nextInt() {
        long old = state;
        state = old * MULTIPLIER + increment;
        int xorShifted = (int) (((old >>> 18) ^ old) >>> 27);
        return Integer.rotateRight(xorShifted, (int) (old >>> 59));
    }

    /**
     * Liefert eine gleichverteilte Zahl in {@code [0, 1)}.
     *
     * @return Zufallszahl mit 24 Bit Auflösung
     */
    public float nextFloat() {
        return (nextInt() >>> 8) * (1f / (1 << 24));
    }

    /**
     * Liefert den internen Zustand.
     *
     * @return Zustand für {@link #restore(long)}
     */
    public long state() {
        return state;
    }

    /**
     * Stellt einen früheren Zustand desselben Stroms wieder her.
     *
     * @param saved Wert aus {@link #state()}
     */
    public void restore(long saved) {
        state = saved;
    }
}
