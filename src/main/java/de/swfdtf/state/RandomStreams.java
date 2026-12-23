package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Deterministische, voneinander isolierte Zufallsströme pro System ({@code #1161}). Jeder benannte Strom
 * (Coroutine, Steering-Agent, Partikeleffekt …) wird aus dem Hauptseed und dem FNV-1a-Hash seines Namens abgeleitet.
 * Zusätzliche Ziehungen in einem Strom verändern damit keine anderen Ströme.
 */
public final class RandomStreams {

    private static final long FNV_OFFSET = 0xCBF29CE484222325L;
    private static final long FNV_PRIME = 0x100000001B3L;

    private final long masterSeed;
    private final Map<String, Xoroshiro128PlusPlus> streams = new HashMap<>();

    /**
     * Erstellt die Stromverwaltung.
     *
     * @param masterSeed Hauptseed des Spielstands
     */
    public RandomStreams(long masterSeed) {
        this.masterSeed = masterSeed;
    }

    /**
     * Liefert den Strom eines Systems; wiederholte Aufrufe mit demselben Namen liefern denselben Generator.
     *
     * @param name eindeutiger Systemname
     * @return Zufallsgenerator des Systems
     */
    public Xoroshiro128PlusPlus stream(String name) {
        Objects.requireNonNull(name, "name");
        return streams.computeIfAbsent(name, n -> {
            SplitMix64 expander = new SplitMix64(masterSeed ^ fnv1a(n));
            long s0 = expander.nextLong();
            long s1 = expander.nextLong();
            if (s0 == 0 && s1 == 0) {
                s1 = 1;
            }
            return new Xoroshiro128PlusPlus(s0, s1);
        });
    }

    private static long fnv1a(String name) {
        long hash = FNV_OFFSET;
        for (byte b : name.getBytes(StandardCharsets.UTF_8)) {
            hash ^= b & 0xFF;
            hash *= FNV_PRIME;
        }
        return hash;
    }
}
