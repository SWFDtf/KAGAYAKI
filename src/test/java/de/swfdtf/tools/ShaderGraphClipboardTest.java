package de.swfdtf.tools;

import de.swfdtf.tools.ShaderGraphDocument.Link;
import de.swfdtf.tools.ShaderGraphDocument.Node;
import de.swfdtf.tools.ShaderGraphDocument.PortType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4675}: {@link ShaderGraphClipboard} führt 500 zufällige Graph-Operationen aus und
 * kehrt bei vollständigem Undo byte-identisch zum Ausgangsgraph zurück; Copy-Paste überträgt Knotenselektionen
 * inklusive interner Verbindungen zwischen Projekten.
 */
class ShaderGraphClipboardTest {

    @Test
    void fiveHundredRandomOperationsFullyUndoToByteIdenticalInitialGraph() {
        ShaderGraphDocument doc = new ShaderGraphDocument();
        int c0 = doc.addNode("constant", PortType.FLOAT3, List.of(), List.of(0.2f, 0.4f, 0.6f));
        int c1 = doc.addNode("constant", PortType.FLOAT3, List.of(), List.of(1.0f, 0.5f, 0.25f));
        int mix = doc.addNode("mix", PortType.FLOAT3, List.of(PortType.FLOAT3, PortType.FLOAT3), List.of());
        int out = doc.addNode("output", PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());
        doc.connect(c0, mix, 0);
        doc.connect(c1, mix, 1);
        doc.connect(mix, out, 0);

        byte[] initialBytes = doc.toBytes();
        List<Node> initialNodes = doc.nodes();
        List<Link> initialLinks = doc.links();

        ShaderGraphClipboard editor = new ShaderGraphClipboard(doc);
        Random rng = new Random(4675L);
        int executedOps = 0;

        while (executedOps < 500) {
            int action = rng.nextInt(6);
            List<Node> currentNodes = doc.nodes();
            List<Link> currentLinks = doc.links();

            if (action == 0 || currentNodes.size() < 3) {
                // Knoten hinzufügen (Konstante oder Verknüpfungsknoten).
                if (rng.nextBoolean()) {
                    editor.addNode("constant", PortType.FLOAT3, List.of(),
                            List.of(rng.nextFloat(), rng.nextFloat(), rng.nextFloat()));
                } else {
                    editor.addNode("add", PortType.FLOAT3, List.of(PortType.FLOAT3, PortType.FLOAT3), List.of());
                }
                executedOps++;
            } else if (action == 1 && currentNodes.size() > 2) {
                // Zufälligen Knoten entfernen.
                Node victim = currentNodes.get(rng.nextInt(currentNodes.size()));
                editor.removeNode(victim.id());
                executedOps++;
            } else if (action == 2) {
                // Zufällige gültige Verbindung herstellen.
                if (tryRandomConnect(editor, doc, rng)) {
                    executedOps++;
                }
            } else if (action == 3 && !currentLinks.isEmpty()) {
                // Zufällige Verbindung trennen.
                Link victim = currentLinks.get(rng.nextInt(currentLinks.size()));
                editor.disconnect(victim.to(), victim.input());
                executedOps++;
            } else if (action == 4) {
                // Werte eines Knotens ändern.
                Node target = currentNodes.get(rng.nextInt(currentNodes.size()));
                editor.setValues(target.id(), List.of(rng.nextFloat(), rng.nextFloat(), rng.nextFloat()));
                executedOps++;
            } else if (action == 5 && currentNodes.size() >= 2 && currentNodes.size() < 80) {
                // Teilauswahl kopieren und wieder einfügen.
                Set<Integer> selection = new HashSet<>();
                int count = 1 + rng.nextInt(Math.min(3, currentNodes.size()));
                for (int k = 0; k < count; k++) {
                    selection.add(currentNodes.get(rng.nextInt(currentNodes.size())).id());
                }
                String json = ShaderGraphClipboard.copySelection(doc, selection);
                editor.paste(json);
                executedOps++;
            }
        }

        assertEquals(500, editor.undoCount());
        byte[] afterOpsBytes = doc.toBytes();

        // Alle 500 Operationen vollständig rückgängig machen.
        int undone = 0;
        while (editor.undo()) {
            undone++;
        }
        assertEquals(500, undone);
        assertFalse(editor.canUndo());
        assertEquals(500, editor.redoCount());
        assertEquals(initialNodes, doc.nodes());
        assertEquals(initialLinks, doc.links());
        assertArrayEquals(initialBytes, doc.toBytes(),
                "Vollständiges Undo muss byte-identisch zum Ausgangsgraph zurückkehren");

        // Vollständiges Redo stellt den Zustand nach den 500 Operationen exakt wieder her.
        int redone = 0;
        while (editor.redo()) {
            redone++;
        }
        assertEquals(500, redone);
        assertArrayEquals(afterOpsBytes, doc.toBytes());

        // Erneutes vollständiges Undo kehrt abermals exakt zum Ausgangsgraph zurück.
        while (editor.undo()) {
            // leeren
        }
        assertArrayEquals(initialBytes, doc.toBytes());
    }

    @Test
    void copyPasteTransfersNodeSelectionAndInternalLinksAcrossProjects() {
        ShaderGraphDocument projectA = new ShaderGraphDocument();
        int external = projectA.addNode("constant", PortType.FLOAT3, List.of(), List.of(0.1f, 0.2f, 0.3f));
        int tint = projectA.addNode("constant", PortType.FLOAT3, List.of(), List.of(0.9f, 0.8f, 0.7f));
        int mul = projectA.addNode("multiply", PortType.FLOAT3, List.of(PortType.FLOAT3, PortType.FLOAT3), List.of());
        int out = projectA.addNode("output", PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());
        projectA.connect(external, mul, 0);
        projectA.connect(tint, mul, 1);
        projectA.connect(mul, out, 0);

        // Nur {tint, mul} kopieren -> interne Verbindung tint -> mul:1 bleibt, externe Links werden ausgelassen.
        String clipboardJson = ShaderGraphClipboard.copySelection(projectA, Set.of(tint, mul));

        ShaderGraphDocument projectB = new ShaderGraphDocument();
        int existing = projectB.addNode("constant", PortType.FLOAT1, List.of(), List.of(42.0f));
        ShaderGraphClipboard editorB = new ShaderGraphClipboard(projectB);

        Map<Integer, Integer> mapping = editorB.paste(clipboardJson);
        assertEquals(2, mapping.size());
        assertEquals(3, projectB.nodes().size());
        assertEquals(1, projectB.links().size());

        int pastedTint = mapping.get(tint);
        int pastedMul = mapping.get(mul);
        assertTrue(pastedTint != existing && pastedMul != existing);
        assertEquals(new Link(pastedTint, pastedMul, 1), projectB.links().get(0));

        // Ein einziges Undo entfernt den gesamten Paste-Block atomar.
        assertTrue(editorB.undo());
        assertEquals(1, projectB.nodes().size());
        assertTrue(projectB.links().isEmpty());
    }

    private static boolean tryRandomConnect(ShaderGraphClipboard editor, ShaderGraphDocument doc, Random rng) {
        List<Node> nodes = doc.nodes();
        Set<String> occupied = new HashSet<>();
        for (Link link : doc.links()) {
            occupied.add(link.to() + ":" + link.input());
        }
        List<int[]> candidates = new ArrayList<>();
        for (Node from : nodes) {
            for (Node to : nodes) {
                if (from.id() == to.id()) {
                    continue;
                }
                for (int p = 0; p < to.inputs().size(); p++) {
                    if (from.output() == to.inputs().get(p) && !occupied.contains(to.id() + ":" + p)) {
                        candidates.add(new int[]{from.id(), to.id(), p});
                    }
                }
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        for (int tries = 0; tries < 8; tries++) {
            int[] pick = candidates.get(rng.nextInt(candidates.size()));
            try {
                editor.connect(pick[0], pick[1], pick[2]);
                return true;
            } catch (IllegalArgumentException cycle) {
                // Zyklische Kandidaten überspringen.
            }
        }
        return false;
    }
}
