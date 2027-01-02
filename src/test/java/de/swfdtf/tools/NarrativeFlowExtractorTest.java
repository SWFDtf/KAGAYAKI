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

/**
 * Akzeptanztest für {@link NarrativeFlowExtractor} (Ziel {@code #5306}): prüft den aus KIR extrahierten
 * Story-Flussgraphen gegen handgepflegte Referenzen für Einzel- und echte Beispielprojekte.
 */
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

    /** Handgepflegte Referenz der offiziellen Starter-Beispielvorlage ({@code ProjectTemplateGenerator.STARTER}). */
    private static final String STARTER_REFERENCE = """
            entry start
            label dialog_zwei
            label start
            label umgebung_pruefen
            edge start -> dialog_zwei menu
            edge start -> umgebung_pruefen menu
            edge umgebung_pruefen -> dialog_zwei jump
            """;

    /** Handgepflegte Referenz der vollständigen Demo-Beispielvorlage ({@code ProjectTemplateGenerator.FULL_DEMO}). */
    private static final String FULL_DEMO_REFERENCE = """
            entry start
            label arena_victory
            label dialog_zwei
            label start
            label umgebung_pruefen
            label wasd_arena
            edge start -> dialog_zwei menu
            edge start -> umgebung_pruefen menu
            edge start -> wasd_arena menu
            edge umgebung_pruefen -> dialog_zwei jump
            edge wasd_arena -> arena_victory jump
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
    void flowGraphOfStarterExampleProjectMatchesManualReferenceAndVerifiesKir(@TempDir Path dir) throws IOException {
        ProjectTemplateGenerator.generate(dir, "Beispiel", "2D", ProjectTemplateGenerator.TemplateType.STARTER);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);

        IrLowering.LoweredScript lowered = IrLowering.lowerScriptForFlow(project, "start");
        assertTrue(IrVerifier.verify(lowered.module()).isEmpty(),
                "KIR des Starter-Beispielprojekts muss verifizierbar sein");

        NarrativeFlowExtractor.FlowGraph graph = NarrativeFlowExtractor.extract(project, "start");
        assertEquals(STARTER_REFERENCE, graph.toText());
    }

    @Test
    void flowGraphOfFullDemoExampleProjectMatchesManualReferenceAndVerifiesKir(@TempDir Path dir) throws IOException {
        ProjectTemplateGenerator.generate(dir, "VollDemo", "2D", ProjectTemplateGenerator.TemplateType.FULL_DEMO);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);

        IrLowering.LoweredScript lowered = IrLowering.lowerScriptForFlow(project, "start");
        assertTrue(IrVerifier.verify(lowered.module()).isEmpty(),
                "KIR der Full-Demo-Vorlage muss verifizierbar sein");

        NarrativeFlowExtractor.FlowGraph graph = NarrativeFlowExtractor.extract(project, "start");
        assertEquals(FULL_DEMO_REFERENCE, graph.toText());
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
