package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryFlowchartExtractor;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4228}: Erreichbarkeits- und Sackgassenanalyse mit einer Diagnose je isoliertem Teilgraph.
 */
class StoryReachabilityAnalyzerTest {

    /** Zwei isolierte Teilgraphen, eine Sackgasse und ein Ending. */
    private static StoryGraph twoIsolatedSubgraphsStory() {
        return StoryGraph.builder()
                .scene("start", "start", "t.vjava", 1)
                .scene("mitte", "mitte", "t.vjava", 2)
                .scene("ending_gut", "ending_gut", "t.vjava", 3)
                .scene("sackgasse", "sackgasse", "t.vjava", 4)
                .scene("iso_a", "iso_a", "t.vjava", 5)
                .scene("iso_b", "iso_b", "t.vjava", 6)
                .scene("iso_c", "iso_c", "t.vjava", 7)
                .scene("iso_d", "iso_d", "t.vjava", 8)
                .edge("start", "mitte", ChoiceEdge.Kind.CHOICE, "Weiter", null, 2)
                .edge("mitte", "ending_gut", ChoiceEdge.Kind.CHOICE, "Gut", null, 3)
                .edge("mitte", "sackgasse", ChoiceEdge.Kind.CHOICE, "Schlecht", null, 4)
                .edge("iso_a", "iso_b", ChoiceEdge.Kind.JUMP, null, null, 5)
                .edge("iso_b", "iso_a", ChoiceEdge.Kind.JUMP, null, null, 6)
                .edge("iso_c", "iso_d", ChoiceEdge.Kind.JUMP, null, null, 7)
                .build();
    }

    @Test
    void twoIsolatedSubgraphsYieldExactlyTwoNar001Diagnostics() {
        List<StoryReachabilityAnalyzer.Diagnostic> diagnostics =
                StoryReachabilityAnalyzer.analyze(twoIsolatedSubgraphsStory(), "start");

        long nar001 = diagnostics.stream()
                .filter(d -> d.code().equals(StoryReachabilityAnalyzer.CODE_UNREACHABLE)).count();
        assertEquals(2, nar001, "genau 2 NAR001 für 2 isolierte Teilgraphen");
    }

    @Test
    void deadEndIsReportedAsNar002AndNotCountedAsNar001() {
        List<StoryReachabilityAnalyzer.Diagnostic> diagnostics =
                StoryReachabilityAnalyzer.analyze(twoIsolatedSubgraphsStory(), "start");

        List<StoryReachabilityAnalyzer.Diagnostic> deadEnds = diagnostics.stream()
                .filter(d -> d.code().equals(StoryReachabilityAnalyzer.CODE_DEAD_END)).toList();
        assertEquals(1, deadEnds.size());
        assertEquals("sackgasse", deadEnds.get(0).nodeKey());
        assertEquals(0, diagnostics.stream()
                .filter(d -> d.code().equals(StoryReachabilityAnalyzer.CODE_TRAP)).count());
    }

    @Test
    void reachableCycleWithoutEndingIsReportedAsTrap() {
        StoryGraph graph = StoryGraph.builder()
                .scene("start", "start", "t.vjava", 1)
                .scene("x", "x", "t.vjava", 2)
                .scene("y", "y", "t.vjava", 3)
                .edge("start", "x", ChoiceEdge.Kind.JUMP, null, null, 1)
                .edge("x", "y", ChoiceEdge.Kind.JUMP, null, null, 2)
                .edge("y", "x", ChoiceEdge.Kind.JUMP, null, null, 3)
                .build();

        List<StoryReachabilityAnalyzer.Diagnostic> diagnostics = StoryReachabilityAnalyzer.analyze(graph, "start");

        assertEquals(1, diagnostics.stream()
                .filter(d -> d.code().equals(StoryReachabilityAnalyzer.CODE_TRAP)).count());
        assertEquals(0, diagnostics.stream()
                .filter(d -> d.code().equals(StoryReachabilityAnalyzer.CODE_UNREACHABLE)).count());
    }

    @Test
    void cliStoryLintOnProjectWithTwoIsolatedSubgraphsPrintsExactlyTwoNar001(@TempDir Path dir) throws Exception {
        String script = """
                label start:
                    menu:
                        "Weiter" -> jump mitte
                label mitte:
                    menu:
                        "Gut" -> jump ending_gut
                        "Schlecht" -> jump sackgasse
                label ending_gut:
                    jump ending_gut
                label sackgasse:
                    jump sackgasse
                label iso_a:
                    jump iso_b
                label iso_b:
                    jump iso_a
                label iso_c:
                    jump iso_d
                label iso_d:
                    jump iso_d
                """;
        Files.writeString(dir.resolve("main.vjava"), script, StandardCharsets.UTF_8);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = StudioCliRunner.run(new String[] {"story-lint", dir.toString()},
                new PrintStream(out), new PrintStream(err));

        String output = out.toString(StandardCharsets.UTF_8);
        long nar001Lines = output.lines().filter(line -> line.startsWith("[NAR001]")).count();
        assertEquals(2, nar001Lines, output);
        assertEquals(1, exit);
        assertTrue(output.contains("Story lint result"), output);
    }

    @Test
    void parserDerivedGraphIsAnalysedWithoutErrors() {
        StoryGraph graph = StoryFlowchartExtractor.fromScripts(List.of(VJavaParser.parse(
                Path.of("p.vjava"), """
                        label start:
                            menu:
                                "Weiter" -> jump ende
                        label ende:
                            jump ende
                        """)));
        List<StoryReachabilityAnalyzer.Diagnostic> diagnostics =
                StoryReachabilityAnalyzer.analyze(graph, StoryFlowchartExtractor.labelKey("start"));
        assertEquals(0, diagnostics.stream()
                .filter(d -> d.code().equals(StoryReachabilityAnalyzer.CODE_UNREACHABLE)).count());
    }
}
