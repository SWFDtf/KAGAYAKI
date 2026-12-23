package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.tools.BlockScriptBridge.Block;
import de.swfdtf.tools.BlockScriptBridge.Program;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests für {@link BlockScriptBridge} ({@code #5412}). */
class BlockScriptBridgeTest {

    @TempDir
    Path dir;

    @Test
    void blockProgramAndGeneratedTextBehaveIdenticallyInTheRealRuntime() throws IOException {
        SplittableRandom random = new SplittableRandom(5412);
        for (int n = 0; n < 150; n++) {
            Program program = randomProgram(random);
            String script = BlockScriptBridge.toScript(program);
            assertEquals(program, BlockScriptBridge.fromScript(script), script);
            Path root = Files.createDirectory(dir.resolve("p" + n));
            Files.writeString(root.resolve("main.vjava"), script);
            VJavaAst.ProjectAst project = ProjectScanner.scan(root);
            for (int path = 0; path < 6; path++) {
                long seed = random.nextLong();
                SplittableRandom direct = new SplittableRandom(seed);
                BlockScriptBridge.Trace expected = BlockScriptBridge.run(program, direct::nextInt);
                assertEquals(expected, runtimeTrace(project, program, new SplittableRandom(seed)), script);
            }
        }
    }

    private static BlockScriptBridge.Trace runtimeTrace(VJavaAst.ProjectAst project, Program program,
                                                        SplittableRandom random) {
        ScriptRuntime runtime = new ScriptRuntime(project);
        runtime.start("start");
        List<String> events = new ArrayList<>();
        while (runtime.getStatus() != ScriptRuntime.Status.ENDED) {
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                String speaker = runtime.getActiveDialogue().speakerId();
                events.add((speaker == null ? "" : speaker) + ":" + runtime.getActiveDialogue().rawText());
                runtime.advance();
            } else {
                List<ScriptRuntime.ChoiceOption> options = runtime.getActiveMenu().options();
                events.add("menu:" + options.stream().map(ScriptRuntime.ChoiceOption::text).toList());
                runtime.choose(random.nextInt(options.size()));
            }
        }
        Map<String, Integer> variables = new LinkedHashMap<>();
        program.variables().keySet()
                .forEach(k -> variables.put(k, runtime.getStateStore().getInt(k, Integer.MIN_VALUE)));
        return new BlockScriptBridge.Trace(events, variables);
    }

    private static Program randomProgram(SplittableRandom random) {
        Map<String, Integer> variables = new LinkedHashMap<>();
        variables.put("a", random.nextInt(-3, 4));
        variables.put("b", random.nextInt(-3, 4));
        List<String> labels = List.of("start", "mitte", "schluss");
        Map<String, List<Block>> bodies = new LinkedHashMap<>();
        for (int i = 0; i < labels.size(); i++) {
            List<Block> body = randomBlocks(random, 2);
            body.add(i + 1 < labels.size()
                    ? new BlockScriptBridge.Jump(labels.get(i + 1)) : new BlockScriptBridge.End());
            bodies.put(labels.get(i), body);
        }
        return new Program(variables, bodies);
    }

    private static List<Block> randomBlocks(SplittableRandom random, int depth) {
        List<Block> out = new ArrayList<>();
        int count = random.nextInt(1, 5);
        for (int i = 0; i < count; i++) {
            String name = random.nextBoolean() ? "a" : "b";
            switch (random.nextInt(depth > 0 ? 6 : 3)) {
                case 0 -> out.add(new BlockScriptBridge.Say(random.nextBoolean() ? null : "eva",
                        "Zeile " + random.nextInt(1000)));
                case 1 -> out.add(new BlockScriptBridge.SetVar(name, random.nextInt(-5, 6)));
                case 2 -> out.add(new BlockScriptBridge.ChangeVar(name, random.nextInt(-3, 4)));
                case 3, 4 -> out.add(new BlockScriptBridge.If(name,
                        BlockScriptBridge.Comparison.values()[random.nextInt(6)], random.nextInt(-3, 4),
                        randomBlocks(random, depth - 1),
                        random.nextBoolean() ? List.of() : randomBlocks(random, depth - 1)));
                default -> out.add(new BlockScriptBridge.Menu(List.of(
                        new BlockScriptBridge.Option("Ja", randomBlocks(random, depth - 1)),
                        new BlockScriptBridge.Option("Nein", randomBlocks(random, depth - 1)))));
            }
        }
        return out;
    }

    @Test
    void rejectsScriptsOutsideTheBlockSubset() {
        assertThrows(IllegalArgumentException.class,
                () -> BlockScriptBridge.fromScript("label start:\n    scene wald\n    return\n"));
        assertThrows(IllegalArgumentException.class,
                () -> BlockScriptBridge.fromScript("label start:\n    \"ohne Ende\"\n"));
    }
}
