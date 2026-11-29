package de.swfdtf.gameplay;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Gekapselter, deterministischer Zufallsgenerator auf Basis von SplitMix64 ({@code #4027}). Gleicher Seed ergibt
 * auf jeder Plattform dieselbe Folge; der Zustand ist ein einzelnes {@code long} und damit trivial speicher- und
 * wiederherstellbar. Unabhängige Teilströme entstehen über {@link #derive(long, String)}.
 */
public final class SeededRandom {

    private static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;

    private long state;
    private long draws;

    /**
     * Erzeugt einen Generator.
     *
     * @param seed Seed
     */
    public SeededRandom(long seed) {
        this.state = seed;
    }

    /**
     * Leitet einen unabhängigen, benannten Teilstrom ab (hängt nur von Seed und Name ab).
     *
     * @param seed  Basis-Seed
     * @param label Name des Teilstroms (z. B. {@code "loot"})
     * @return neuer Generator
     */
    public static SeededRandom derive(long seed, String label) {
        long h = 0xCBF29CE484222325L;
        for (byte b : label.getBytes(StandardCharsets.UTF_8)) {
            h ^= b & 0xFF;
            h *= 0x100000001B3L;
        }
        return new SeededRandom(mix64(seed ^ mix64(h)));
    }

    /**
     * SplitMix64-Finalisierer (bijektive 64-Bit-Mischfunktion).
     *
     * @param z Eingabe
     * @return gemischter Wert
     */
    public static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /**
     * Liefert den nächsten 64-Bit-Wert.
     *
     * @return Zufallswert
     */
    public long nextLong() {
        state += GOLDEN_GAMMA;
        draws++;
        return mix64(state);
    }

    /**
     * Liefert eine gleichverteilte Zahl in {@code [0, bound)} (ohne Modulo-Verzerrung, per Verwerfung).
     *
     * @param bound obere Grenze ({@code > 0})
     * @return Zufallszahl
     */
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound muss > 0 sein: " + bound);
        }
        long m = bound - 1L;
        long u = nextLong() >>> 1;
        long r = u % bound;
        while (u - r + m < 0) {
            u = nextLong() >>> 1;
            r = u % bound;
        }
        return (int) r;
    }

    /**
     * Liefert eine gleichverteilte Zahl in {@code [min, max]}.
     *
     * @param min Untergrenze
     * @param max Obergrenze ({@code >= min})
     * @return Zufallszahl
     */
    public int nextIntInclusive(int min, int max) {
        if (max < min) {
            throw new IllegalArgumentException("max < min");
        }
        return min + nextInt(max - min + 1);
    }

    /**
     * Liefert eine UUID (Version 4, Variante IETF) aus zwei Zufallswerten.
     *
     * @return deterministische UUID
     */
    public UUID nextUuid() {
        long msb = (nextLong() & ~0xF000L) | 0x4000L;
        long lsb = (nextLong() & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L;
        return new UUID(msb, lsb);
    }

    /**
     * Liefert den internen Zustand (zum Speichern).
     *
     * @return Zustand
     */
    public long state() {
        return state;
    }

    /**
     * Liefert die Anzahl bisheriger 64-Bit-Ziehungen.
     *
     * @return Ziehungen
     */
    public long draws() {
        return draws;
    }
}
