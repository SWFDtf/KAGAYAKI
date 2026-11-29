package de.swfdtf.math;

/**
 * Knoten der hierarchischen Seed-Kaskade {@code world -> region -> chunk -> entity} ({@code #4426}). Jeder Kind-Seed
 * hängt ausschließlich vom Eltern-Seed, der Ebene und dem Schlüssel ab (SplitMix64-Ableitung); Geschwister sind
 * daher bitgenau voneinander unabhängig — ein geänderter Entity-Seed berührt keinen anderen Knoten.
 *
 * @param level Ebene des Knotens
 * @param seed  abgeleiteter 64-Bit-Seed
 */
public record SeedNode(Level level, long seed) {

    /** Ebenen der Kaskade. */
    public enum Level {
        /** Welt (Wurzel). */
        WORLD,
        /** Region. */
        REGION,
        /** Chunk. */
        CHUNK,
        /** Entity. */
        ENTITY
    }

    /**
     * Erzeugt die Wurzel.
     *
     * @param worldSeed Welt-Seed
     * @return Wurzelknoten
     */
    public static SeedNode world(long worldSeed) {
        return new SeedNode(Level.WORLD, SplitMix64.mix64(worldSeed));
    }

    /**
     * Forkt eine Region (nur von {@code WORLD} aus).
     *
     * @param rx Regionsspalte
     * @param rz Regionszeile
     * @return Regionsknoten
     */
    public SeedNode region(int rx, int rz) {
        return child(Level.WORLD, Level.REGION, pack(rx, rz));
    }

    /**
     * Forkt einen Chunk (nur von {@code REGION} aus).
     *
     * @param cx Chunkspalte
     * @param cz Chunkzeile
     * @return Chunkknoten
     */
    public SeedNode chunk(int cx, int cz) {
        return child(Level.REGION, Level.CHUNK, pack(cx, cz));
    }

    /**
     * Forkt eine Entity (nur von {@code CHUNK} aus).
     *
     * @param entityId Entity-Kennung
     * @return Entityknoten
     */
    public SeedNode entity(long entityId) {
        return child(Level.CHUNK, Level.ENTITY, entityId);
    }

    /**
     * Forkt einen benannten Teilstrom auf derselben Ebene (z. B. {@code "loot"}, {@code "terrain"}).
     *
     * @param streamKey Stromschlüssel
     * @return Seed des Teilstroms
     */
    public long fork(long streamKey) {
        return derive(seed, 0x5EED_0000L + level.ordinal(), streamKey);
    }

    /**
     * SplitMix64-Strom dieses Knotens.
     *
     * @return neuer Generator
     */
    public SplitMix64 splitMix() {
        return new SplitMix64(seed);
    }

    /**
     * PCG32-Strom dieses Knotens (Strom-Kennung aus dem Seed abgeleitet).
     *
     * @return neuer Generator
     */
    public Pcg32 pcg32() {
        return new Pcg32(seed, SplitMix64.mix64(seed ^ SplitMix64.GOLDEN_GAMMA));
    }

    private SeedNode child(Level expected, Level childLevel, long key) {
        if (level != expected) {
            throw new IllegalStateException("cannot fork " + childLevel + " from " + level);
        }
        return new SeedNode(childLevel, derive(seed, childLevel.ordinal(), key));
    }

    private static long derive(long parent, long salt, long key) {
        long z = parent + SplitMix64.GOLDEN_GAMMA * (salt + 1);
        return SplitMix64.mix64(SplitMix64.mix64(z) ^ SplitMix64.mix64(key + SplitMix64.GOLDEN_GAMMA));
    }

    private static long pack(int a, int b) {
        return ((long) a << 32) | (b & 0xFFFFFFFFL);
    }
}
