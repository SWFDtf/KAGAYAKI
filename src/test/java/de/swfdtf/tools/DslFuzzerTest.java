package de.swfdtf.tools;

import de.swfdtf.parser.ConditionEvaluator;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Coverage-gestütztes Fuzzing von Lexer, Parser und Bedingungs-Auswerter ({@code #3223}).
 *
 * <p>Der CI-Lauf über 10 Minuten läuft als {@code ./gradlew fuzzDsl -PfuzzSeconds=600}; dieser Test fährt einen
 * kurzen, deterministischen Lauf (Dauer per {@code -Dkagayaki.fuzzSeconds} erhöhbar).</p>
 */
class DslFuzzerTest {

    private static final long SECONDS_PER_TARGET = Long.getLong("kagayaki.fuzzSeconds", 4L);

    @Test
    void shortFuzzRunOnAllDslTargetsHasNoUnhandledExceptionsTimeoutsOrOom() {
        for (DslFuzzer.FuzzTarget target : DslFuzzer.defaultTargets()) {
            DslFuzzer.Report report = DslFuzzer.fuzz(target, new DslFuzzer.Options(3223L,
                    Duration.ofSeconds(SECONDS_PER_TARGET), 400_000, Duration.ofSeconds(5)));
            assertTrue(report.findings().isEmpty(), target.name() + ": " + report.findings());
            assertTrue(report.executions() > 1_000, target.name() + " zu wenige Ausführungen");
            assertTrue(report.features() > 10, target.name() + " erreicht kaum Abdeckung: " + report.features());
            assertTrue(report.minimizedCorpus().size() <= report.corpusSize());
        }
    }

    @Test
    void indexOutOfRangeFoundByFuzzerIsNowADocumentedException() {
        assertThrows(IllegalArgumentException.class, () -> ConditionEvaluator.evaluate("[][4]", null, null));
        assertThrows(IllegalArgumentException.class, () -> ConditionEvaluator.evaluate("\"ab\"[-1]", null, null));
    }

    @Test
    void harnessDetectsAndMinimizesCrashesAndTimeouts() {
        DslFuzzer.FuzzTarget buggy = new DslFuzzer.FuzzTarget() {
            @Override
            public String name() {
                return "buggy";
            }

            @Override
            public void execute(String input, DslFuzzer.FeatureSink sink) {
                for (char c : input.toCharArray()) {
                    sink.hit("c" + (int) c);
                }
                if (input.contains("!!")) {
                    throw new NullPointerException("boom");
                }
                if (input.contains("??")) {
                    while (!Thread.currentThread().isInterrupted()) {
                        Thread.onSpinWait();
                    }
                }
                if (input.isEmpty()) {
                    throw new IllegalArgumentException("leer");
                }
            }

            @Override
            public boolean expected(Throwable failure) {
                return failure instanceof IllegalArgumentException;
            }

            @Override
            public List<String> seeds() {
                return List.of("label start: abc !! def", "x ?? y", "", "harmlos");
            }
        };
        DslFuzzer.Report report = DslFuzzer.fuzz(buggy,
                new DslFuzzer.Options(1L, Duration.ofSeconds(2), 200, Duration.ofMillis(200)));
        DslFuzzer.Finding crash = report.findings().stream()
                .filter(f -> f.kind() == DslFuzzer.FindingKind.CRASH).findFirst().orElseThrow();
        assertTrue(crash.signature().startsWith("java.lang.NullPointerException"), crash.signature());
        assertEquals("!!", crash.minimizedInput(), "Delta-Debugging muss auf die Ursache schrumpfen");
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == DslFuzzer.FindingKind.TIMEOUT));
    }

    @Test
    void corpusMinimizationKeepsAllFeaturesWithFewerInputs() {
        Map<String, Set<String>> corpus = new LinkedHashMap<>();
        corpus.put("aaaa", Set.of("a", "b"));
        corpus.put("a", Set.of("a"));
        corpus.put("bb", Set.of("b"));
        corpus.put("ccc", Set.of("c"));
        corpus.put("abcde", Set.of("a", "b", "c"));
        List<String> minimized = DslFuzzer.minimizeCorpus(corpus);
        assertEquals(List.of("a", "bb", "ccc"), minimized);
    }
}
