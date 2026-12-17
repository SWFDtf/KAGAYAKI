package de.swfdtf.gameplay;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * JMH-Nachweis für {@code #4032}: {@link StatCurve#valueAt(int)} ist ein Array-Zugriff und damit O(1). Gemessen wird
 * je Kurventyp über alle Level 1..99 im Round-Robin. Ziel ist eine nahezu gleiche Zeit je Kurventyp und Level.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class StatCurveBenchmark {

    /** Kurventyp für die Messung. */
    @Param({"polynomial", "exponential", "lookupTable"})
    public String kind;

    private StatCurve curve;
    private int level;

    /** Erzeugt die Kurve für den gewählten Typ. */
    @Setup(Level.Trial)
    public void setUp() {
        curve = switch (kind) {
            case "polynomial" -> StatCurve.polynomial(2.0, 3.0, 0.5);
            case "exponential" -> StatCurve.exponential(1.0, Math.log(2.0) / 10.0, 0.0);
            case "lookupTable" -> StatCurve.lookupTable(Map.of(1, 10.0, 50, 100.0, 99, 500.0));
            default -> throw new IllegalArgumentException("Unbekannter Kurventyp: " + kind);
        };
    }

    /**
     * Wertet die Kurve für das nächste Level aus.
     *
     * @return Wert (verhindert Wegoptimierung)
     */
    @Benchmark
    public double valueAt() {
        level = level % StatCurve.MAX_LEVEL + 1;
        return curve.valueAt(level);
    }
}
