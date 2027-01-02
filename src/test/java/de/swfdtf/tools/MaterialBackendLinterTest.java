package de.swfdtf.tools;

import de.swfdtf.tools.MaterialBackendLinter.Finding;
import de.swfdtf.tools.MaterialBackendLinter.LintReport;
import de.swfdtf.tools.MaterialBackendLinter.Severity;
import de.swfdtf.tools.MaterialBackendLinter.TargetBackend;
import de.swfdtf.tools.MaterialBackendLinter.VulkanOnlyRule;
import de.swfdtf.tools.ShaderGraphDocument.PortType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4679}: {@link MaterialBackendLinter} erkennt alle 12 Vulkan-only-Knoten im Testgraph
 * bei Wechsel auf OpenGL und schlägt für jeden Knoten einen konkreten Ersatzknoten samt Fallback-Hinweis vor.
 */
class MaterialBackendLinterTest {

    @Test
    void detectsAllTwelveVulkanOnlyNodesAndSuggestsReplacements() {
        assertEquals(12, MaterialBackendLinter.vulkanOnlyRules().size(),
                "Es müssen genau 12 Vulkan-only-Regeln hinterlegt sein");

        ShaderGraphDocument graph = new ShaderGraphDocument();
        // Portierbare Basisknoten, die keinen Fehler erzeugen dürfen.
        int baseColor = graph.addNode("constant", PortType.FLOAT4, List.of(), List.of(0.8f, 0.7f, 0.6f, 1.0f));
        int mix = graph.addNode("mix", PortType.FLOAT4, List.of(PortType.FLOAT4, PortType.FLOAT4), List.of());
        graph.connect(baseColor, mix, 0);

        // Alle 12 Vulkan-only-Knoten in den Testgraph einfügen.
        Set<String> expectedKinds = new HashSet<>();
        for (VulkanOnlyRule rule : MaterialBackendLinter.vulkanOnlyRules().values()) {
            graph.addNode(rule.nodeKind(), PortType.FLOAT4, List.of(), List.of());
            expectedKinds.add(rule.nodeKind());
        }
        assertEquals(12, expectedKinds.size());

        MaterialBackendLinter linter = new MaterialBackendLinter();

        // Unter Vulkan 1.3 sind alle 12 Knoten erlaubt -> 0 Befunde.
        LintReport vulkanReport = linter.lint(graph, TargetBackend.VULKAN_1_3);
        assertTrue(vulkanReport.isCompatible());
        assertEquals(0, vulkanReport.findings().size());

        // Unter OpenGL 3.3 müssen alle 12 Vulkan-only-Knoten erkannt und mit Ersatzknoten gemeldet werden.
        LintReport glReport = linter.lint(graph, TargetBackend.OPENGL_3_3);
        assertFalse(glReport.isCompatible());
        assertEquals(12, glReport.errorCount());
        assertEquals(12, glReport.findings().size());

        Set<String> detectedKinds = new HashSet<>();
        for (Finding finding : glReport.findings()) {
            assertEquals(Severity.ERROR, finding.severity());
            assertFalse(finding.requiredExtension().isBlank());
            assertFalse(finding.replacementKind().isBlank());
            assertNotEquals(finding.nodeKind(), finding.replacementKind());
            assertFalse(finding.fallbackHint().isBlank());
            detectedKinds.add(finding.nodeKind());
        }
        assertEquals(expectedKinds, detectedKinds);
        assertEquals(1, glReport.findingsForKind("ray_query_shadow").size());
        assertEquals("shadow_map_sample", glReport.findingsForKind("ray_query_shadow").get(0).replacementKind());
        assertEquals("alpha_blend_sorted",
                glReport.findingsForKind("fragment_interlock_blend").get(0).replacementKind());

        // Automatische Fallback-Ersetzung erzeugt einen OpenGL-kompatiblen Graphen.
        ShaderGraphDocument fallbackGraph = linter.applyFallbacks(graph, TargetBackend.OPENGL_3_3);
        LintReport afterFallback = linter.lint(fallbackGraph, TargetBackend.OPENGL_3_3);
        assertTrue(afterFallback.isCompatible(), "Nach Fallback-Ersetzung darf kein Vulkan-only-Knoten verbleiben");
        assertEquals(graph.nodes().size(), fallbackGraph.nodes().size());
        assertEquals(graph.links().size(), fallbackGraph.links().size());
    }
}
