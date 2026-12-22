package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link NarrativeFlowExtractor} (Ziel #5306) gegen eine handgepflegte Referenz. */
class NarrativeFlowExtractorTest {

    /** Handgepflegte Referenz des Beispielskripts: Labels, Menükanten und Sprungkanten. */
    private static final String MANUAL_REFERENCE = """
            entry start
            label ende
            label links
            label rechts
            label start
            edge links -> ende jump
            edge rechts -> ende jump
            edge start -> links menu
            edge start -> rechts menu
            """;

    private static final String SCRIPT = """
            label start:
                "Willkommen"
                menu "Wohin?":
                    "Links" -> links
                    "Rechts" -> rechts
            label links:
                "Links"
                jump ende
            label rechts:
                "Rechts"
                jump ende
            label ende:
                "Ende"
                return
            """;

    @Test
    void flowGraphOfExampleScriptMatchesManualReference(@TempDir Path dir) throws IOException {
        VJavaAst.ProjectAst project = project(dir, SCRIPT);

        NarrativeFlowExtractor.FlowGraph graph = NarrativeFlowExtractor.extract(project, "start");

        assertEquals(MANUAL_REFERENCE, graph.toText());
    }

    @Test
    void menuChoicesAreMarkedAsMenuEdges(@TempDir Path dir) throws IOException {
        VJavaAst.ProjectAst project = project(dir, SCRIPT);

        NarrativeFlowExtractor.FlowGraph graph = NarrativeFlowExtractor.extract(project, "start");

        assertTrue(graph.edges().contains(
                new NarrativeFlowExtractor.Edge("start", "links", NarrativeFlowExtractor.EdgeKind.MENU)));
        assertTrue(graph.edges().contains(
                new NarrativeFlowExtractor.Edge("links", "ende", NarrativeFlowExtractor.EdgeKind.JUMP)));
    }

    @Test
    void labelsThatAreNotReachableFromTheEntryAreLeftOut(@TempDir Path dir) throws IOException {
        VJavaAst.ProjectAst project = project(dir, SCRIPT + "label verwaist:\n    \"Nie\"\n    return\n");

        NarrativeFlowExtractor.FlowGraph graph = NarrativeFlowExtractor.extract(project, "start");

        assertFalse(graph.labels().contains("verwaist"));
        assertEquals(4, graph.labels().size());
    }

    private static VJavaAst.ProjectAst project(Path dir, String script) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), script, StandardCharsets.UTF_8);
        return ProjectScanner.scan(dir);
    }
}
