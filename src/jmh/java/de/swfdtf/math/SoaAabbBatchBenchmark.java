package de.swfdtf.math;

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

import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;

/**
 * JMH-Nachweis für {@code #3649}: Durchsatz des AABB-Updates von 50 000 Körpern im SoA-Layout
 * ({@link SoaAabbBatch}) gegenüber AoS-Objekten (ein Objekt pro Körper, gleiche Felder und Rechnung).
 * Kriterium: SoA-Durchsatz mindestens 2,5× AoS.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class SoaAabbBatchBenchmark {

    private static final int BODIES = 50_000;
    private static final float DT = 1f / 60f;

    /** AoS-Referenz: ein Objekt pro Körper. */
    static final class AosBody {
        float x;
        float y;
        float vx;
        float vy;
        float hx;
        float hy;
        float minX;
        float minY;
        float maxX;
        float maxY;

        void update(float dt) {
            x += vx * dt;
            y += vy * dt;
            minX = x - hx;
            minY = y - hy;
            maxX = x + hx;
            maxY = y + hy;
        }
    }

    private SoaAabbBatch soa;
    private AosBody[] aos;

    /** Befüllt beide Layouts mit identischen Körpern. */
    @Setup(Level.Trial)
    public void setUp() {
        soa = new SoaAabbBatch(BODIES);
        aos = new AosBody[BODIES];
        SplittableRandom rnd = new SplittableRandom(3649);
        for (int i = 0; i < BODIES; i++) {
            AosBody b = new AosBody();
            b.x = (float) rnd.nextDouble(0, 1000);
            b.y = (float) rnd.nextDouble(0, 1000);
            b.vx = (float) rnd.nextDouble(-50, 50);
            b.vy = (float) rnd.nextDouble(-50, 50);
            b.hx = (float) rnd.nextDouble(0.5, 8);
            b.hy = (float) rnd.nextDouble(0.5, 8);
            b.update(0f);
            aos[i] = b;
            soa.set(i, b.x, b.y, b.vx, b.vy, b.hx, b.hy);
        }
    }

    /**
     * AABB-Update aller Körper im AoS-Layout.
     *
     * @return Prüfwert
     */
    @Benchmark
    public float aosUpdate() {
        for (AosBody b : aos) {
            b.update(DT);
        }
        return aos[BODIES / 2].maxX;
    }

    /**
     * AABB-Update aller Körper im SoA-Layout.
     *
     * @return Prüfwert
     */
    @Benchmark
    public float soaUpdate() {
        soa.update(DT, 0, BODIES);
        return soa.maxX(BODIES / 2);
    }
}
