package de.swfdtf.parser;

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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * JMH-Suite für {@code #5302}: Durchsatz von Lexer, CST-Parser und inkrementellem Reparse auf dem Korpus
 * {@code 2d-dem/welt/zonen.vjava}. Ergebnisse (Durchsatz, ops/s) werden mit {@code perf/parser-baseline.json}
 * über {@code ./gradlew parserPerfGate} verglichen; ein Rückgang über den Schwellwert ist ein Regressionsfehler.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class ParserBenchmarks {

    private static final Path CORPUS = Path.of("2d-dem", "welt", "zonen.vjava");

    private String source;
    private VJavaSyntaxTree tree;

    /**
     * Lädt den Korpus und baut einmalig den Ausgangsbaum für den Reparse-Benchmark.
     *
     * @throws IOException wenn der Korpus nicht gelesen werden kann
     */
    @Setup(Level.Trial)
    public void setUp() throws IOException {
        source = Files.readString(CORPUS, StandardCharsets.UTF_8);
        tree = VJavaCstParser.parse(source);
    }

    /**
     * Lexer: Tokenisierung des gesamten Korpus.
     *
     * @return Anzahl der Tokens (verhindert Dead-Code-Elimination)
     */
    @Benchmark
    public int lexer() {
        return VJavaCstParser.tokenize(source).size();
    }

    /**
     * CST-Parser: vollständiges Parsen des Korpus.
     *
     * @return Anzahl der Syntaxfehler (verhindert Dead-Code-Elimination)
     */
    @Benchmark
    public int parse() {
        return VJavaCstParser.parse(source).errors().size();
    }

    /**
     * Inkrementeller Reparse: Einfügen eines Zeichens in der Mitte des Korpus auf einem vorhandenen Baum.
     *
     * @return Anzahl der Syntaxfehler (verhindert Dead-Code-Elimination)
     */
    @Benchmark
    public int incrementalReparse() {
        int offset = source.length() / 2;
        return VJavaCstParser.reparse(tree, new VJavaSyntaxTree.Edit(offset, 0, " ")).errors().size();
    }
}
