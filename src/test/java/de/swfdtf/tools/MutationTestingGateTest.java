package de.swfdtf.tools;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Mutation-Testing-Gate mit paketweisen Budgets ({@code #3227}).
 *
 * <p>Der vollständige Gate-Lauf (ca. 40 s) lässt sich mit {@code -PskipMutationGate} abschalten.</p>
 */
class MutationTestingGateTest {

    @TempDir
    Path work;

    @Test
    void generatorMutatesOperatorsButNotGenericsCommentsStringsOrImports() {
        String source = """
                package x;
                import java.util.List;
                @SuppressWarnings("a < b")
                class A {
                    // i < n
                    List<String> names;
                    boolean f(int i, int n) {
                        String s = "a + b";
                        if (i < n && n >= 0) {
                            return true;
                        }
                        return i * 2 == n - 1;
                    }
                }
                """;
        List<MutationTestingGate.Mutant> mutants = MutationTestingGate.generateMutants(source);
        assertTrue(mutants.stream().noneMatch(m -> m.line() <= 6 || m.line() == 8), mutants.toString());
        assertTrue(mutants.stream().anyMatch(m -> m.operator() == MutationTestingGate.Operator.CONDITIONALS_BOUNDARY
                && m.replacement().equals(" <= ")));
        assertTrue(mutants.stream().anyMatch(m -> m.operator() == MutationTestingGate.Operator.NEGATE_CONDITIONALS
                && m.original().equals(" == ")));
        assertTrue(mutants.stream().anyMatch(m -> m.operator() == MutationTestingGate.Operator.LOGICAL));
        assertTrue(mutants.stream().anyMatch(m -> m.operator() == MutationTestingGate.Operator.BOOLEAN_RETURN));
        assertTrue(mutants.stream().anyMatch(m -> m.operator() == MutationTestingGate.Operator.MATH
                && m.original().equals(" * ")));
        MutationTestingGate.Mutant first = mutants.get(0);
        String mutated = first.apply(source);
        assertEquals(source.length() + first.replacement().length() - first.original().length(), mutated.length());
        assertTrue(mutated.contains("List<String> names;"));
    }

    @Test
    void incrementalSelectionKeepsOnlyChangedSourcesOrTests() {
        List<MutationTestingGate.Target> targets = MutationGateMain.targets(Path.of("").toAbsolutePath());
        List<MutationTestingGate.Target> changed = MutationTestingGate.selectChanged(targets,
                List.of("src/main/java/de/swfdtf/state/Hkdf.java",
                        "src/test/java/de/swfdtf/core/FrameLinearArenaTest.java", "docs/CHANGELOG_DEV.md"));
        assertEquals(List.of("FrameLinearArena.java", "Hkdf.java"), changed.stream()
                .map(t -> t.sourceFile().getFileName().toString()).sorted().toList());
    }

    @Test
    void gateResultBlocksWhenAnyPackageMissesItsBudget() {
        MutationTestingGate.GateResult ok = new MutationTestingGate.GateResult(
                Map.of("de.swfdtf.core", 0.9, "de.swfdtf.state", 0.85), MutationGateMain.BUDGETS, List.of());
        assertEquals(0, ok.exitCode());
        MutationTestingGate.GateResult bad = new MutationTestingGate.GateResult(
                Map.of("de.swfdtf.core", 0.84, "de.swfdtf.state", 0.99), MutationGateMain.BUDGETS, List.of());
        assertEquals(1, bad.exitCode());
        assertEquals(List.of("de.swfdtf.core"), bad.failingPackages());
    }

    @Test
    void mutationGateReachesBudgetsInCoreAndStateWithExitCodeZero() throws Exception {
        Assumptions.assumeFalse(Boolean.getBoolean("kagayaki.skipMutationGate"), "per -PskipMutationGate deaktiviert");
        Path repo = Path.of("").toAbsolutePath();
        Assumptions.assumeTrue(Files.isDirectory(repo.resolve("build/classes/java/main")));
        MutationTestingGate gate = new MutationTestingGate(repo.resolve("build/classes/java/main"),
                System.getProperty("java.class.path"), MutationMinion.class.getName(),
                Duration.ofSeconds(30), work.resolve("mutants"), work.resolve("cache.properties"));
        MutationTestingGate.GateResult result = gate.run(MutationGateMain.targets(repo), MutationGateMain.BUDGETS,
                MutationGateMain.MAX_MUTANTS_PER_TARGET);
        assertEquals(0, result.exitCode(), result.describe());
        assertTrue(result.killRatios().get("de.swfdtf.core") >= 0.85, result.describe());
        assertTrue(result.killRatios().get("de.swfdtf.state") >= 0.85, result.describe());
        long viable = result.targets().stream().mapToLong(t -> t.count(MutationTestingGate.Status.KILLED)
                + t.count(MutationTestingGate.Status.TIMED_OUT) + t.count(MutationTestingGate.Status.SURVIVED)).sum();
        assertTrue(viable >= 80, "zu wenige lebensfähige Mutanten: " + viable);

        long start = System.nanoTime();
        MutationTestingGate.GateResult again = gate.run(MutationGateMain.targets(repo), MutationGateMain.BUDGETS,
                MutationGateMain.MAX_MUTANTS_PER_TARGET);
        assertTrue(again.targets().stream().allMatch(MutationTestingGate.TargetResult::cached), "inkrementell");
        assertEquals(result.killRatios(), again.killRatios());
        assertFalse(System.nanoTime() - start > 5_000_000_000L, "Cache-Lauf muss ohne Minion auskommen");
    }
}
