package de.swfdtf.state;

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

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;

/**
 * JMH-Nachweis für {@code #2235}: exakte LCA-Suche per {@link CommonAncestorFinder} in einem 50.000-Knoten-Save-DAG
 * (Kriterium: unter 0,2 ms je Suche). DAG-Form wie im Unit-Test: lange Ketten, zufällige Abzweige, jeder
 * 500. Knoten ein Merge.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class CommonAncestorFinderBenchmark {

    private static final int NODES = 50_000;
    private static final int PAIRS = 4_096;

    private CommonAncestorFinder finder;
    private ContentHash[] left;
    private ContentHash[] right;
    private int cursor;

    /** Baut DAG, Jump-Pointer-Tabellen und Anfragepaare auf. */
    @Setup(Level.Trial)
    public void setUp() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        SplittableRandom random = new SplittableRandom(2235);
        List<ContentHash> ids = new ArrayList<>(NODES);
        for (int i = 0; i < NODES; i++) {
            byte[] payload = ByteBuffer.allocate(4).putInt(i).array();
            List<ContentHash> parents;
            if (i == 0) {
                parents = List.of();
            } else if (i % 500 == 0) {
                parents = List.of(ids.get(i - 1), ids.get(random.nextInt(i - 1)));
            } else if (random.nextInt(10) == 0) {
                parents = List.of(ids.get(random.nextInt(i)));
            } else {
                parents = List.of(ids.get(i - 1));
            }
            ids.add(dag.commit(payload, parents, TimelineNode.ChoiceEdge.none("n")).id());
        }
        finder = CommonAncestorFinder.build(dag);
        left = new ContentHash[PAIRS];
        right = new ContentHash[PAIRS];
        for (int p = 0; p < PAIRS; p++) {
            left[p] = ids.get(random.nextInt(NODES));
            right[p] = ids.get(random.nextInt(NODES));
        }
    }

    /**
     * Eine LCA-Suche.
     *
     * @return LCA (gegen Dead-Code-Eliminierung)
     */
    @Benchmark
    public Optional<ContentHash> lowestCommonAncestor() {
        int p = cursor++ & (PAIRS - 1);
        return finder.lowestCommonAncestor(left[p], right[p]);
    }
}
