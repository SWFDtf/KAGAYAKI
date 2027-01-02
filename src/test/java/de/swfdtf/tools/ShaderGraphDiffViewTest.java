package de.swfdtf.tools;

import de.swfdtf.tools.ShaderGraphDiffView.ChangeKind;
import de.swfdtf.tools.ShaderGraphDiffView.NodeDiff;
import de.swfdtf.tools.ShaderGraphDocument.PortType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4770}: {@link ShaderGraphDiffView} markiert beim Diff zweier {@code .kagshader}-
 * Revisionen exakt die drei geänderten Knoten samt Farbcode und geänderten Feldern.
 */
class ShaderGraphDiffViewTest {

    @Test
    void diffOfTwoRevisionsHighlightsExactlyTheThreeChangedNodes() {
        ShaderGraphDocument base = buildTenNodeGraph();
        ShaderGraphDocument revised = ShaderGraphDocument.fromBytes(base.toBytes());

        // Identische Revisionen -> keine Änderungen.
        ShaderGraphDiffView identical = ShaderGraphDiffView.diff(base, revised);
        assertFalse(identical.hasChanges());
        assertTrue(identical.changedNodes().isEmpty());

        // Exakt 3 Knoten ändern:
        // 1) Knoten #1: Konstantenwert ändern (MODIFIED)
        revised.setValues(1, List.of(0.95f, 0.25f, 0.10f));
        // 2) Knoten #4: Konstantenwert ändern (MODIFIED)
        revised.setValues(4, List.of(0.75f));
        // 3) Knoten #10: neuen Knoten hinzufügen (ADDED)
        int addedId = revised.addNode("saturate", PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());
        revised.disconnect(9, 0);
        revised.connect(8, addedId, 0);
        revised.connect(addedId, 9, 0);

        ShaderGraphDiffView diff = ShaderGraphDiffView.diff(base, revised);

        assertTrue(diff.hasChanges());
        assertEquals(3, diff.changedNodes().size(), "Exakt die drei geänderten Knoten müssen markiert sein");

        Set<Integer> changedIds = diff.changedNodes().stream()
                .map(NodeDiff::nodeId)
                .collect(Collectors.toSet());
        assertEquals(Set.of(1, 4, addedId), changedIds);

        NodeDiff diff1 = diff.nodeDiffs().get(1);
        assertEquals(ChangeKind.MODIFIED, diff1.change());
        assertEquals(List.of("values"), diff1.changedFields());
        assertEquals(ChangeKind.MODIFIED.hexColor(), diff1.highlightColor());

        NodeDiff diff4 = diff.nodeDiffs().get(4);
        assertEquals(ChangeKind.MODIFIED, diff4.change());
        assertEquals(List.of("values"), diff4.changedFields());

        NodeDiff diffAdded = diff.nodeDiffs().get(addedId);
        assertEquals(ChangeKind.ADDED, diffAdded.change());
        assertEquals(ChangeKind.ADDED.hexColor(), diffAdded.highlightColor());

        // Alle übrigen 8 Knoten bleiben UNCHANGED.
        long unchangedCount = diff.nodeDiffs().stream()
                .filter(n -> n.change() == ChangeKind.UNCHANGED)
                .count();
        assertEquals(8, unchangedCount);

        // Kanten-Diff erkennt 1 entfernte + 2 hinzugefügte Verbindungen.
        assertEquals(3, diff.changedLinks().size());

        String summary = diff.toSummaryText();
        assertTrue(summary.contains("geänderte Knoten=3"));
        assertTrue(summary.contains("node#1"));
        assertTrue(summary.contains("node#4"));
        assertTrue(summary.contains("node#" + addedId));
    }

    private static ShaderGraphDocument buildTenNodeGraph() {
        ShaderGraphDocument doc = new ShaderGraphDocument();
        int n0 = doc.addNode("constant", PortType.FLOAT3, List.of(), List.of(0.1f, 0.2f, 0.3f));
        int n1 = doc.addNode("constant", PortType.FLOAT3, List.of(), List.of(0.4f, 0.5f, 0.6f));
        int n2 = doc.addNode("add", PortType.FLOAT3, List.of(PortType.FLOAT3, PortType.FLOAT3), List.of());
        int n3 = doc.addNode("constant", PortType.FLOAT3, List.of(), List.of(1.0f, 1.0f, 1.0f));
        int n4 = doc.addNode("constant", PortType.FLOAT1, List.of(), List.of(0.5f));
        int n5 = doc.addNode("multiply", PortType.FLOAT3, List.of(PortType.FLOAT3, PortType.FLOAT3), List.of());
        int n6 = doc.addNode("scale", PortType.FLOAT3, List.of(PortType.FLOAT3, PortType.FLOAT1), List.of());
        int n7 = doc.addNode("constant", PortType.FLOAT3, List.of(), List.of(0.2f, 0.2f, 0.2f));
        int n8 = doc.addNode("mix", PortType.FLOAT3, List.of(PortType.FLOAT3, PortType.FLOAT3), List.of());
        int n9 = doc.addNode("output", PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());

        doc.connect(n0, n2, 0);
        doc.connect(n1, n2, 1);
        doc.connect(n2, n5, 0);
        doc.connect(n3, n5, 1);
        doc.connect(n5, n6, 0);
        doc.connect(n4, n6, 1);
        doc.connect(n6, n8, 0);
        doc.connect(n7, n8, 1);
        doc.connect(n8, n9, 0);
        return doc;
    }
}
