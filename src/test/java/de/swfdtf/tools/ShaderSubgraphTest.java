package de.swfdtf.tools;

import de.swfdtf.tools.ShaderGraphDocument.PortType;
import de.swfdtf.tools.ShaderSubgraph.Library;
import de.swfdtf.tools.ShaderSubgraph.MaterialEntry;
import de.swfdtf.tools.ShaderSubgraph.PortSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4672}: {@link ShaderSubgraph} kapselt wiederverwendbare Knotengruppen als
 * {@code .kagsubgraph} und aktualisiert bei einer Subgraph-Änderung automatisch alle 20 referenzierenden
 * Materialien im Testprojekt.
 */
class ShaderSubgraphTest {

    @Test
    void updatingSubgraphPropagatesToAllTwentyReferencingMaterials(@TempDir Path tempDir) throws Exception {
        // Subgraph v1: multipliziert die Eingangsfarbe mit einem Faktor (0.5) und liefert FLOAT3.
        ShaderGraphDocument bodyV1 = new ShaderGraphDocument();
        int inColor = bodyV1.addNode(ShaderSubgraph.KIND_INPUT, PortType.FLOAT3, List.of(), List.of());
        int gain = bodyV1.addNode("constant", PortType.FLOAT3, List.of(), List.of(0.5f, 0.5f, 0.5f));
        int mul = bodyV1.addNode("multiply", PortType.FLOAT3, List.of(PortType.FLOAT3, PortType.FLOAT3), List.of());
        int out = bodyV1.addNode(ShaderSubgraph.KIND_OUTPUT, PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());
        bodyV1.connect(inColor, mul, 0);
        bodyV1.connect(gain, mul, 1);
        bodyV1.connect(mul, out, 0);

        ShaderSubgraph tintSubgraph = new ShaderSubgraph(
                "rim_tint",
                List.of(new PortSpec("base_color", PortType.FLOAT3)),
                new PortSpec("tinted", PortType.FLOAT3),
                bodyV1);

        // .kagsubgraph-Roundtrip über Dateisystem prüfen.
        Path sgFile = tempDir.resolve("rim_tint.kagsubgraph");
        tintSubgraph.write(sgFile);
        ShaderSubgraph reloaded = ShaderSubgraph.read(sgFile);
        assertEquals(tintSubgraph, reloaded);

        Library library = new Library();
        library.registerSubgraph(reloaded);

        List<String> listenerEvents = new ArrayList<>();
        library.addUpdateListener(entry -> listenerEvents.add(entry.name()));

        // 20 Materialien referenzieren denselben Subgraphen "rim_tint".
        List<byte[]> initialExpandedBytes = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            ShaderGraphDocument mat = new ShaderGraphDocument();
            int base = mat.addNode("constant", PortType.FLOAT3, List.of(), List.of(0.05f * i, 0.2f, 0.8f));
            int call = mat.addNode(ShaderSubgraph.KIND_CALL, PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());
            int master = mat.addNode("master_surface", PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());
            mat.connect(base, call, 0);
            mat.connect(call, master, 0);

            MaterialEntry entry = library.addMaterial("material_" + i, mat, Map.of(call, "rim_tint"));
            assertEquals(1, entry.revision());
            assertEquals(1, entry.subgraphRevisions().get("rim_tint"));
            assertTrue(entry.expandedGraph().nodes().stream().noneMatch(
                    n -> ShaderSubgraph.KIND_CALL.equals(n.kind())));
            initialExpandedBytes.add(entry.expandedGraph().toBytes());
        }

        // Ein 21. Material ohne Subgraph-Referenz darf unberührt bleiben.
        ShaderGraphDocument standalone = new ShaderGraphDocument();
        int c = standalone.addNode("constant", PortType.FLOAT3, List.of(), List.of(1f, 1f, 1f));
        int m = standalone.addNode("master_unlit", PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());
        standalone.connect(c, m, 0);
        library.addMaterial("standalone_unlit", standalone, Map.of());

        // Subgraph v2: neuer Verstärkungsfaktor (0.85) + zusätzlicher Sättigungsknoten.
        ShaderGraphDocument bodyV2 = new ShaderGraphDocument();
        int in2 = bodyV2.addNode(ShaderSubgraph.KIND_INPUT, PortType.FLOAT3, List.of(), List.of());
        int gain2 = bodyV2.addNode("constant", PortType.FLOAT3, List.of(), List.of(0.85f, 0.85f, 0.85f));
        int mul2 = bodyV2.addNode("multiply", PortType.FLOAT3, List.of(PortType.FLOAT3, PortType.FLOAT3), List.of());
        int sat2 = bodyV2.addNode("saturate", PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());
        int out2 = bodyV2.addNode(ShaderSubgraph.KIND_OUTPUT, PortType.FLOAT3, List.of(PortType.FLOAT3), List.of());
        bodyV2.connect(in2, mul2, 0);
        bodyV2.connect(gain2, mul2, 1);
        bodyV2.connect(mul2, sat2, 0);
        bodyV2.connect(sat2, out2, 0);

        List<String> updatedNames = library.updateSubgraph(reloaded.withBody(bodyV2));

        assertEquals(20, updatedNames.size(), "alle 20 referenzierenden Materialien müssen aktualisiert werden");
        assertEquals(20, listenerEvents.size());
        assertFalse(updatedNames.contains("standalone_unlit"));
        assertEquals(1, library.material("standalone_unlit").revision());

        for (int i = 0; i < 20; i++) {
            String matName = "material_" + i;
            assertTrue(updatedNames.contains(matName));
            MaterialEntry updated = library.material(matName);
            assertEquals(2, updated.revision());
            assertEquals(2, updated.subgraphRevisions().get("rim_tint"));
            assertFalse(Arrays.equals(initialExpandedBytes.get(i), updated.expandedGraph().toBytes()),
                    "Expandierter Graph muss sich für " + matName + " geändert haben");
            assertTrue(updated.expandedGraph().nodes().stream().anyMatch(n -> "saturate".equals(n.kind())),
                    "Neuer Subgraph-Knoten muss in " + matName + " enthalten sein");
        }
    }
}
