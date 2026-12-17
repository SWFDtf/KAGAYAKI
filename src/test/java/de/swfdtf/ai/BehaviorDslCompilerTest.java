package de.swfdtf.ai;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaCoreParser;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Behavior-DSL in {@code .vjava}-Skripten ({@code #4428}).
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class BehaviorDslCompilerTest {

    private static final String SCRIPT = """
            define e = Character("Eileen")

            behavior Guard(speed: 1.5) {
                reactive_selector {
                    blackboard(key: alarm, equals: true, abort: lower_priority) {
                        sequence {
                            condition canSee(range: 8, tag: "a } {")
                            parallel(require_all) {
                                action attack(damage: 5)
                                repeater(3) { action shout(text: "Halt!") }
                            }
                        }
                    }
                    cooldown(2s) { timeout(500ms) { action patrol(speed: $speed) } }
                    inverter { force_success { subtree Idle(pause: 4) } }
                }
            }

            behavior Idle(pause: 1) { selector { action wait(seconds: $pause) } }

            label start:
                e "Hallo"
            """;

    @TempDir
    Path dir;

    private final BlackboardRegistry registry = new BlackboardRegistry();
    private final BlackboardKey<Boolean> alarm =
            registry.define("alarm", Boolean.class, BlackboardScope.ENTITY, false);

    private VJavaAst.ScriptFileAst parse(String script) throws IOException {
        Path file = dir.resolve("guard.vjava");
        Files.writeString(file, script);
        return VJavaParser.parse(file);
    }

    private static List<BehaviorDslCompiler.Source> sources(VJavaAst.ScriptFileAst ast) {
        return ast.coreDeclarations().stream()
                .filter(d -> d.keyword().equals("behavior"))
                .map(d -> new BehaviorDslCompiler.Source(d.source(), d.sourceFile(), d.lineNumber()))
                .toList();
    }

    private List<BtDiagnostic> errors(String behaviour) {
        BehaviorDslCompiler compiler = new BehaviorDslCompiler(registry);
        return assertThrows(BtCompileException.class,
                () -> compiler.compile(List.of(new BehaviorDslCompiler.Source(behaviour, "x.vjava", 10))))
                .diagnostics();
    }

    @Test
    void nestedTreesWithParametersInsideVjavaScriptCompileAndRun() throws IOException {
        VJavaAst.ScriptFileAst ast = parse(SCRIPT);
        assertEquals(1, ast.labels().size(), "Skript außerhalb der Blöcke bleibt nutzbar");
        assertTrue(VJavaCoreParser.parseScriptFile(ast).decls().isEmpty(), "Kernsprache ignoriert behavior");

        Map<String, BtCompiledTree> trees = new BehaviorDslCompiler(registry).compile(sources(ast));
        BtCompiledTree guard = trees.get("Guard");
        assertEquals(List.of("canSee", "attack", "shout", "patrol", "wait"),
                guard.leaves().stream().map(BtCompiledTree.Leaf::name).toList());
        assertEquals(Map.of("range", 8L, "tag", "a } {"), guard.leaves().get(0).parameters());
        assertEquals(1.5, guard.leaves().get(3).parameters().get("speed"), "Baumparameter-Vorgabe");
        assertEquals(4L, guard.leaves().get(4).parameters().get("seconds"), "Unterbaum-Parameter überschrieben");
        assertEquals(1L, trees.get("Idle").leaves().get(0).parameters().get("seconds"));
        assertEquals(BehaviorTreeProgram.OP_REACTIVE_SELECTOR, guard.program().code()[0]);

        List<String> calls = new ArrayList<>();
        BehaviorTreeRuntime runtime = new BehaviorTreeRuntime(guard.program(), 1, (agent, id, action) -> {
            calls.add(guard.leaves().get(id).name());
            return action ? BtStatus.RUNNING : BtStatus.SUCCESS;
        });
        Blackboard board = new Blackboard(registry, BlackboardScope.ENTITY, null);
        runtime.bindBlackboards(a -> board);
        assertEquals(BtStatus.RUNNING, runtime.tick(0, 0));
        assertEquals(List.of("patrol"), calls);
        calls.clear();
        board.set(alarm, true);
        assertEquals(BtStatus.RUNNING, runtime.tick(0, 1));
        assertEquals(List.of("canSee", "attack", "shout"), calls);
    }

    @Test
    void invalidChildCardinalityIsReportedAsKagAi001() {
        String bad = """
                behavior Broken {
                    sequence {
                        inverter { action a action b }
                        cooldown(1s) { }
                        selector { }
                        action leaf { action nested }
                    }
                }""";
        List<BtDiagnostic> diagnostics = errors(bad);
        assertEquals(4, diagnostics.size(), diagnostics.toString());
        assertTrue(diagnostics.stream().allMatch(d -> d.code().equals("KAG-AI-001")), diagnostics.toString());
        assertEquals(List.of(12, 13, 14, 15), diagnostics.stream().map(BtDiagnostic::line).toList());
        assertEquals("KAG-AI-001", errors("behavior Empty { }").get(0).code());
        assertEquals("KAG-AI-001", errors("behavior Two { action a action b }").get(0).code());
        assertEquals("KAG-AI-001", errors("behavior P { parallel(require_one) }").get(0).code());
    }

    @Test
    void otherErrorsUseKagAi002() {
        for (String bad : new String[] {
            "behavior X { jump }",
            "behavior X { subtree X }",
            "behavior X { action a(p: $missing) }",
            "behavior X { blackboard(key: nope, equals: true) { action a } }",
            "behavior X { blackboard(key: alarm, equals: 3) { action a } }",
            "behavior X { cooldown(0) { action a } }",
            "behavior X { action a"}) {
            assertEquals("KAG-AI-002", errors(bad).get(0).code(), bad);
        }
    }

    @Test
    void unclosedBlockIsAParseError() {
        assertThrows(VJavaParseException.class, () -> parse("behavior X {\n    selector {\n"));
    }
}
