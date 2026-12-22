package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Story-Graph-Anfrage ({@code #5314}) am Beispielprojekt {@code demo/akt2}: Knoten mit Quelldatei und
 * Zeile zum Anspringen, Kanten mit gültigen Endpunkten.
 */
class StoryGraphExportTest {

    @Test
    void demoProjectGraphHasNavigableSceneNodesAndValidEdges() {
        JsonObject graph = StoryGraphExport.request(List.of(Path.of("demo/akt2")));

        JsonArray nodes = graph.getAsJsonArray("nodes");
        JsonArray edges = graph.getAsJsonArray("edges");
        assertFalse(nodes.isEmpty(), "Beispielprojekt muss Knoten liefern");
        assertFalse(edges.isEmpty(), "Beispielprojekt muss Kanten liefern");

        Set<Integer> ids = new HashSet<>();
        int scenes = 0;
        for (var element : nodes) {
            JsonObject node = element.getAsJsonObject();
            ids.add(node.get("id").getAsInt());
            if ("scene".equals(node.get("kind").getAsString())) {
                if (!node.get("sourceFile").isJsonNull()) {
                    // Knoten ohne Datei (undefiniertes Sprungziel, Zusammenführung) sind nicht anspringbar.
                    scenes++;
                    assertTrue(node.get("line").getAsInt() >= 1, "Szenenknoten mit Datei braucht eine Zeile");
                }
            }
        }
        assertTrue(scenes > 0, "Mindestens ein anspringbarer Szenenknoten");

        for (var element : edges) {
            JsonObject edge = element.getAsJsonObject();
            assertTrue(ids.contains(edge.get("from").getAsInt()), "Kante startet an unbekanntem Knoten");
            assertTrue(ids.contains(edge.get("to").getAsInt()), "Kante endet an unbekanntem Knoten");
            assertFalse(edge.get("kind").getAsString().isBlank());
        }
    }

    @Test
    void missingWorkspaceYieldsEmptyGraph() {
        JsonObject graph = StoryGraphExport.request(List.of(Path.of("does/not/exist")));

        assertEquals(0, graph.getAsJsonArray("nodes").size());
        assertEquals(0, graph.getAsJsonArray("edges").size());
    }
}
