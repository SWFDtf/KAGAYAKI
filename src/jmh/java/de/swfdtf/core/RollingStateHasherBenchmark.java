package de.swfdtf.core;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * JMH-Nachweis für {@code #2245}: Overhead von {@link RollingStateHasher} pro Determinismus-Tick
 * (Kriterium: unter 50 µs). Szenario wie im Unit-Test: 2 000 Variablen, 16 Änderungen pro Tick, 256
 * Minigame-Entities à 4 {@code long}s, Script-PC und RNG-State.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class RollingStateHasherBenchmark {

    private static final int VARIABLES = 2_000;
    private static final int CHANGES_PER_TICK = 16;
    private static final int ENTITY_LONGS = 256 * 4;

    private RollingStateHasher hasher;
    private String[] keys;
    private long[] entities;
    private long tick;

    /** Baut den Ausgangszustand auf. */
    @Setup(Level.Trial)
    public void setUp() {
        hasher = new RollingStateHasher();
        Map<String, Object> state = new LinkedHashMap<>();
        keys = new String[VARIABLES];
        for (int i = 0; i < VARIABLES; i++) {
            keys[i] = "var." + i;
            state.put(keys[i], i % 3 == 0 ? "text-" + i : (Object) (i * 7L));
        }
        hasher.syncVariables(state);
        entities = new long[ENTITY_LONGS];
    }

    /**
     * Ein vollständiger Logik-Tick: Variablenänderungen, Entity-Update, Tick-Hash.
     *
     * @return Tick-Hash (gegen Dead-Code-Eliminierung)
     */
    @Benchmark
    public long tick() {
        long t = ++tick;
        for (int c = 0; c < CHANGES_PER_TICK; c++) {
            hasher.putVariable(keys[(int) ((t * 31 + c * 97) % VARIABLES)], t + c);
        }
        for (int e = 0; e < ENTITY_LONGS; e++) {
            entities[e] += e ^ t;
        }
        return hasher.tick(t, t * 3, t * 0x9E3779B97F4A7C15L, entities, ENTITY_LONGS);
    }
}
