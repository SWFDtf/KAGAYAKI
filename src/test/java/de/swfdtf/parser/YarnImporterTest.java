package de.swfdtf.parser;

import de.swfdtf.tools.ScriptFlowGraphExporter;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4235}: Der Import eines {@code .yarn}-Skripts mit 20 Nodes besteht den anschließenden
 * KAGAYAKI-Reachability-Check ({@link ScriptFlowGraphExporter}); zusätzlich wird der Import durchgespielt.
 */
class YarnImporterTest {

    /** 20 Nodes: Hauptkette {@code N01 → N02 → …} mit Shortcut-Options, {@code if}/{@code set} und Seitenpfaden. */
    private static String twentyNodeScript() {
        StringBuilder y = new StringBuilder();
        for (int i = 1; i <= 20; i++) {
            String name = String.format("N%02d", i);
            y.append("title: ").append(name).append("\ntags: demo\n---\n");
            y.append("// Kommentar in ").append(name).append('\n');
            y.append("Guide: Willkommen in ").append(name).append(". #line:").append(name).append("a\n");
            y.append("<<set $visited to $visited + 1>>\n");
            y.append("<<if $visited > 3>>\n    Guide: Du warst schon oft hier ({$visited}).\n<<else>>\n");
            y.append("    Es ist ruhig.\n<<endif>>\n");
            if (i < 19) {
                y.append("-> Weiter nach ").append(String.format("N%02d", i + 1)).append("\n");
                y.append("    <<jump ").append(String.format("N%02d", i + 1)).append(">>\n");
                y.append("-> Abkürzung <<if $gold >= 2>>\n");
                y.append("    <<jump ").append(String.format("N%02d", Math.min(i + 2, 20))).append(">>\n");
            } else if (i == 19) {
                y.append("<<set $gold += 5>>\n<<jump N20>>\n");
            } else {
                y.append("Das Ende.\n<<stop>>\n");
            }
            y.append("===\n");
        }
        return y.toString();
    }

    private static VJavaAst.ProjectAst scan(Path dir, String vjava) throws IOException {
        Files.writeString(dir.resolve("story.vjava"), vjava, StandardCharsets.UTF_8);
        return ProjectScanner.scan(dir);
    }

    @Test
    void twentyNodeYarnScriptPassesTheReachabilityCheck(@TempDir Path dir) throws IOException {
        YarnImporter.Result result = YarnImporter.importYarn(twentyNodeScript());

        assertEquals(20, result.nodes());
        assertEquals(36, result.options());
        assertEquals(List.of(), result.warnings());
        assertTrue(result.vjava().contains("label start:\n    jump N01"), "Einstiegs-Alias");

        VJavaAst.ProjectAst project = scan(dir, result.vjava());
        for (String label : result.labels()) {
            assertTrue(project.labels().containsKey(label), "Label fehlt: " + label);
        }
        ScriptFlowGraphExporter.FlowGraph graph = new ScriptFlowGraphExporter().buildGraph(project);
        assertEquals("start", graph.entryLabel());
        assertEquals(Set.of(), graph.unreachableLabels(), "alle 20 Nodes sind vom Start aus erreichbar");
        assertTrue(graph.labels().containsAll(result.labels()));
        assertEquals(21, graph.labels().size(), "20 Nodes + start-Alias");
        VJavaLinter.LintReport lint = VJavaLinter.lint(project);
        assertEquals(List.of(), lint.issues().stream().filter(i -> i.code().equals("UNREACHABLE_LABEL")).toList());
        assertEquals(List.of(), new NarrativeSymbolResolver().addPackage(dir).resolve().unresolved());
    }

    @Test
    void reachabilityCheckStillFlagsAnOrphanNodeAfterImport(@TempDir Path dir) throws IOException {
        String yarn = twentyNodeScript() + "title: Waise\n---\nGuide: Niemand kommt hier hin.\n===\n";
        YarnImporter.Result result = YarnImporter.importYarn(yarn);
        ScriptFlowGraphExporter.FlowGraph graph =
                new ScriptFlowGraphExporter().buildGraph(scan(dir, result.vjava()));
        assertEquals(Set.of("Waise"), graph.unreachableLabels());
        assertTrue(VJavaLinter.lint(scan(dir, result.vjava())).issues().stream()
                .anyMatch(i -> i.code().equals("UNREACHABLE_LABEL") && i.message().contains("'Waise'")));
    }

    @Test
    void importedScriptPlaysWithOptionsConditionsAndInterpolation(@TempDir Path dir) throws IOException {
        String yarn = """
                title: Start
                ---
                <<declare $gold = 1>>
                Hexe: Willkommen, "Fremder"! Du hast {$gold} Gold. #line:greet
                <<if $gold >= 3>>
                    Hexe: Reich!
                <<elseif $gold == 1>>
                    Hexe: Genau eins.
                <<else>>
                    Hexe: Arm.
                <<endif>>
                -> Kaufen <<if $gold >= 5>>
                    Hexe: Zu teuer.
                -> Handeln
                    <<set $gold += 2>>
                    Hexe: Gut gehandelt.
                    <<jump Ende>>
                Hexe: Das war der Rest.
                ===
                title: Ende
                ---
                Du hast jetzt {$gold} Gold.
                <<stop>>
                ===
                """;
        YarnImporter.Result result = YarnImporter.importYarn(yarn);
        assertEquals(List.of(), result.warnings());
        assertEquals(2, result.nodes());
        assertEquals(2, result.options());
        assertEquals(2, result.conditions(), "if + elseif zählen als zwei Bedingungen");
        assertEquals(1, result.assignments());
        assertEquals(List.of("line:greet"), result.lines().get(0).tags());
        assertEquals("Hexe", result.lines().get(0).speaker());

        VJavaAst.ProjectAst project = scan(dir, result.vjava());
        ScriptRuntime runtime = new ScriptRuntime(project);
        runtime.start("start");
        List<String> transcript = new ArrayList<>();
        for (int guard = 0; guard < 50 && runtime.getStatus() != ScriptRuntime.Status.ENDED; guard++) {
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE) {
                transcript.add(runtime.getActiveDialogue().interpolatedText());
                runtime.advance();
            } else {
                List<ScriptRuntime.ChoiceOption> opts = runtime.getActiveMenu().options();
                List<String> shown = new ArrayList<>();
                for (ScriptRuntime.ChoiceOption o : opts) {
                    if (o.visible() && o.enabled()) {
                        shown.add(o.text());
                    }
                }
                transcript.add("M:" + String.join("|", shown));
                runtime.choose(opts.size() - 1);
            }
        }
        assertEquals(List.of("Willkommen, \"Fremder\"! Du hast 1 Gold.", "Genau eins.", "M:Handeln",
                "Gut gehandelt.", "Du hast jetzt 3 Gold."), transcript);
    }

    @Test
    void unsupportedCommandsAreWarnedAndKeptAsComments() {
        YarnImporter.Result r = YarnImporter.importYarn("title: A\n---\n<<wait 2>>\nHi\n===\n");
        assertEquals(1, r.warnings().size());
        assertTrue(r.vjava().contains("// <<wait 2>>"));
    }

    @Test
    void structuralErrorsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> YarnImporter.importYarn("---\nHi\n===\n"));
        assertThrows(IllegalArgumentException.class,
                () -> YarnImporter.importYarn("title: A\n---\n<<if $x>>\nHi\n===\n"));
        assertThrows(IllegalArgumentException.class,
                () -> YarnImporter.importYarn("title: A\n---\n<<endif>>\n===\n"));
        assertThrows(IllegalArgumentException.class,
                () -> YarnImporter.importYarn("title: A\n---\nHi\n===\ntitle: A\n---\nHo\n===\n"));
        assertThrows(IllegalArgumentException.class, () -> YarnImporter.importYarn(""));
    }
}
