package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1325}, {@code #1326} und {@code #1331}. */
class Ch02ReportToolsTest {

    private static VJavaAst.ProjectAst project(Path dir, String script) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), script, StandardCharsets.UTF_8);
        return ProjectScanner.scan(dir);
    }

    @Test
    void cueSheetMarksEveryMissingVoiceFile(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("audio"));
        Files.writeString(dir.resolve("audio/a.ogg"), "x", StandardCharsets.UTF_8);
        VJavaAst.ProjectAst ast = project(dir, """
                define e = Character("Eva")

                label start:
                    voice "audio/a.ogg"
                    e "Vorhanden."
                    voice "audio/gone.ogg"
                    e "Datei fehlt."
                    "=Ohne Stimme, \\"Zitat\\"."
                    return
                """);
        VoiceCueSheet.export(ast, VoiceCueSheet.Order.CHRONOLOGICAL, dir.resolve("out"));

        JsonArray json = JsonParser.parseString(Files.readString(dir.resolve("out/voice-cues.json"))).getAsJsonArray();
        assertEquals(List.of("OK", "MISSING", "MISSING"), json.asList().stream()
                .map(e -> e.getAsJsonObject().get("status").getAsString()).toList());
        List<String> rows = Files.readString(dir.resolve("out/voice-cues.csv")).lines().skip(1).toList();
        assertEquals(3, rows.size());
        assertFalse(rows.get(0).contains("MISSING"));
        assertTrue(rows.get(1).contains(",MISSING,"));
        assertTrue(rows.get(2).contains(",MISSING,"));
        assertTrue(rows.get(2).contains("\"'=Ohne Stimme, \"\"Zitat\"\".\""), rows.get(2));
    }

    @Test
    void unvisitedPathsBetweenTwoPlayedEndingsAreZeroPercent(@TempDir Path dir) throws IOException {
        VJavaAst.ProjectAst ast = project(dir, """
                label start:
                    menu:
                        "A":
                            jump pathA
                        "B":
                            jump pathB
                        "C":
                            jump pathC

                label pathA:
                    jump endA

                label pathB:
                    jump endB

                label pathC:
                    jump endA

                label endA:
                    return

                label endB:
                    return
                """);
        List<List<String>> logs = List.of(play(ast, dir, 0), play(ast, dir, 1));
        FlowCoverageGraph.Result result =
                FlowCoverageGraph.analyze(new ScriptFlowGraphExporter().buildGraph(ast), logs);

        result.edges().forEach((edge, coverage) -> {
            boolean unused = edge.fromLabel().equals("pathC") || edge.toLabel().equals("pathC");
            assertEquals(unused ? 0.0 : 50.0, coverage.percent(), 0.0, edge.toString());
            assertEquals(unused ? FlowCoverageGraph.Shade.RED : FlowCoverageGraph.Shade.AMBER, coverage.shade());
        });
        assertEquals(6, result.edges().size());
        assertEquals(0.0, result.labels().get("pathC").percent(), 0.0);
        assertEquals(FlowCoverageGraph.Shade.GREEN, result.labels().get("start").shade());
        assertTrue(result.toMermaid().contains("pathC 0 %"));
    }

    private static List<String> play(VJavaAst.ProjectAst ast, Path dir, int choice) {
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        engine.getLogger().setConsoleOutputEnabled(false);
        ScriptRuntime runtime = new ScriptRuntime(ast, engine);
        List<String> log = new ArrayList<>();
        FlowCoverageGraph.record(runtime, log);
        runtime.start();
        for (int i = 0; i < 20 && runtime.getStatus() != ScriptRuntime.Status.ENDED; i++) {
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                runtime.choose(choice);
            } else {
                runtime.advance();
            }
        }
        return log;
    }

    @Test
    void exceededDrawCallBudgetFailsStudioCheckAndCliDeterministically(@TempDir Path dir) throws IOException {
        project(dir, """
                label start:
                    show eva
                    show bo
                    "Zwei Figuren."
                    return
                """);
        Files.writeString(dir.resolve("perf-budget.json"), "{\"maxDrawCalls\": 2}", StandardCharsets.UTF_8);
        for (int run = 0; run < 2; run++) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            int code = StudioCliRunner.run(new String[] {"perf-budget", dir.toString()},
                    new PrintStream(out, true, StandardCharsets.UTF_8), System.err);
            assertEquals(1, code, out.toString(StandardCharsets.UTF_8));
            assertTrue(out.toString(StandardCharsets.UTF_8).contains("Draw-Calls 3 > 2"));
        }
        ExportPreFlightChecker.CheckItem item = new ExportPreFlightChecker().check(dir).checks().stream()
                .filter(c -> c.name().equals("Performance Budget")).findFirst().orElseThrow();
        assertEquals(ExportPreFlightChecker.CheckStatus.FAIL, item.status());

        Files.writeString(dir.resolve("perf-budget.json"), "{\"maxDrawCalls\": 3}", StandardCharsets.UTF_8);
        assertEquals(0, StudioCliRunner.run(new String[] {"perf-budget", dir.toString()},
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8), System.err));
    }
}
