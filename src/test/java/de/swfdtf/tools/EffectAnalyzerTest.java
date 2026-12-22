package de.swfdtf.tools;

import de.swfdtf.tools.EffectAnalyzer.Effect;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #5339}: eine {@code @pure}-Funktion mit State-Zugriff wird gemeldet. */
class EffectAnalyzerTest {

    private static final String SOURCE = """
            module fx
            struct Box(v: Int)
            var gold = 0
            let limit = 10
            @pure
            def readsGold(n: Int) -> Int = n + gold
            @pure
            def writesGold(n: Int) -> Int:
                gold = n
                return n
            @pure
            def indirect(n: Int) -> Int = readsGold(n)
            @pure
            def square(n: Int) -> Int = n * n + limit
            @pure
            def shadowed(gold: Int) -> Int = gold + 1
            @pure
            def localBox(n: Int) -> Int:
                let b = Box(n)
                b.v = n + 1
                return b.v
            @pure
            def mutatesArgument(b: Box) -> Int:
                b.v = 1
                return 1
            @pure
            def logs(n: Int) -> Int:
                trace(n)
                return n
            def unannotated() -> Int = gold
            """;

    @Test
    void pureFunctionWithStateAccessIsReported() {
        EffectAnalyzer.Report report = EffectAnalyzer.analyzeSource("fx.vjava", SOURCE);
        assertEquals(List.of("readsGold", "writesGold", "indirect", "mutatesArgument", "logs"),
                report.violations().stream().map(EffectAnalyzer.Violation::function).toList(),
                report.violations().toString());
        EffectAnalyzer.Violation first = report.violations().get(0);
        assertEquals(Set.of(Effect.READS_STATE), first.effects());
        assertEquals(6, first.line());
        assertTrue(first.message().contains("@pure"), first.message());
        assertEquals(Set.of(Effect.WRITES_STATE), report.effects().get("writesGold"));
        assertEquals(Set.of(), report.effects().get("square"));
        assertEquals(Set.of(), report.effects().get("shadowed"));
        assertEquals(Set.of(), report.effects().get("localBox"));
        assertEquals(Set.of(Effect.IO), report.effects().get("logs"));
        assertEquals(Set.of(Effect.READS_STATE), report.effects().get("unannotated"));
    }

    @Test
    void kirAnalysisPropagatesBuiltinIoThroughCalls() {
        var effects = EffectAnalyzer.analyze(IrLowering.lowerSource("io.vjava", """
                module io
                def log(n: Int):
                    trace(n)
                def twice(n: Int) -> Int = n * 2
                def both(n: Int) -> Int:
                    log(n)
                    return twice(n)
                """));
        assertEquals(Set.of(Effect.IO), effects.get("log"));
        assertEquals(Set.of(), effects.get("twice"));
        assertEquals(Set.of(Effect.IO), effects.get("both"));
    }
}
