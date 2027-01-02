package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

/**
 * Separate deterministic random streams per subsystem ({@code #2293}): drawing more particles never moves the story
 * stream. Each stream is seeded from the run seed and its name only. Not thread-safe.
 */
public final class PrngStreamIsolator {

    private final long seed;
    private final Map<String, Xoroshiro128PlusPlus> streams = new TreeMap<>();

    /**
     * Creates the isolator.
     *
     * @param seed seed of the run
     */
    public PrngStreamIsolator(long seed) {
        this.seed = seed;
    }

    /**
     * Stream of a subsystem.
     *
     * @param name for example {@code story} or {@code particles}
     * @return the same generator on every call
     */
    public Xoroshiro128PlusPlus stream(String name) {
        return streams.computeIfAbsent(name, n -> {
            long hash = 0xcbf29ce484222325L;
            for (byte b : n.getBytes(StandardCharsets.UTF_8)) {
                hash = (hash ^ (b & 0xFF)) * 0x100000001b3L;
            }
            SplitMix64 mix = new SplitMix64(seed ^ hash);
            return new Xoroshiro128PlusPlus(mix.nextLong(), mix.nextLong());
        });
    }
}
