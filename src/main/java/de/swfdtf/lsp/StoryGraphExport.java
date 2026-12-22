package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.MergeJoinNode;
import de.swfdtf.narrative.SceneNode;
import de.swfdtf.narrative.StoryFlowchartExtractor;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.narrative.StoryNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/**
 * Story-Graph-Anfrage als LSP-Erweiterung ({@code #5314}): liefert den Narrative-Flussgraphen als JSON für
 * Editor-Visualisierungen. Jeder Knoten nennt Quelldatei und Zeile, damit ein Klick zur Stelle im Skript springt.
 *
 * <p>Anfrage {@code vjava/storyGraph} ohne Parameter; der Graph stammt aus dem ersten vorhandenen
 * Arbeitsbereichsordner. Antwort: {@code {"nodes": [...], "edges": [...]}}. Szenenknoten tragen
 * {@code kind: "scene"} mit {@code sourceFile} und {@code line}; Zusammenführungsknoten tragen
 * {@code kind: "merge"} und {@code ownerLabel}, ohne Position.</p>
 */
final class StoryGraphExport {

    /** Anfrage-Methode des Sprachservers. */
    static final String METHOD = "vjava/storyGraph";

    private StoryGraphExport() {
    }

    /**
     * Beantwortet eine {@code vjava/storyGraph}-Anfrage.
     *
     * @param roots Wurzelordner des Arbeitsbereichs
     * @return Graph als JSON; ohne vorhandenen Ordner ein leerer Graph
     */
    static JsonObject request(List<Path> roots) {
        for (Path root : Objects.requireNonNull(roots, "roots must not be null")) {
            if (Files.isDirectory(root)) {
                return toJson(StoryFlowchartExtractor.fromDirectory(root));
            }
        }
        return toJson(StoryGraph.builder().build());
    }

    /**
     * Wandelt einen Story-Graph in das Antwortformat um.
     *
     * @param graph Story-Graph
     * @return JSON mit {@code nodes} und {@code edges}
     */
    static JsonObject toJson(StoryGraph graph) {
        Objects.requireNonNull(graph, "graph must not be null");
        JsonArray nodes = new JsonArray();
        for (StoryNode node : graph.nodes()) {
            nodes.add(nodeJson(node));
        }
        JsonArray edges = new JsonArray();
        for (ChoiceEdge edge : graph.edges()) {
            edges.add(edgeJson(edge));
        }
        JsonObject result = new JsonObject();
        result.add("nodes", nodes);
        result.add("edges", edges);
        return result;
    }

    private static JsonObject nodeJson(StoryNode node) {
        JsonObject json = new JsonObject();
        switch (node) {
            case SceneNode scene -> {
                json.addProperty("id", scene.id());
                json.addProperty("key", scene.key());
                json.addProperty("label", scene.label());
                json.addProperty("kind", "scene");
                json.addProperty("sourceFile", scene.sourceFile());
                json.addProperty("line", scene.lineNumber());
            }
            case MergeJoinNode merge -> {
                json.addProperty("id", merge.id());
                json.addProperty("key", merge.key());
                json.add("label", JsonNull.INSTANCE);
                json.addProperty("kind", "merge");
                json.addProperty("ownerLabel", merge.ownerLabel());
                json.add("sourceFile", JsonNull.INSTANCE);
                json.addProperty("line", 0);
            }
        }
        return json;
    }

    private static JsonObject edgeJson(ChoiceEdge edge) {
        JsonObject json = new JsonObject();
        json.addProperty("id", edge.id());
        json.addProperty("from", edge.from());
        json.addProperty("to", edge.to());
        json.addProperty("kind", edge.kind().name());
        json.addProperty("text", edge.text());
        json.addProperty("line", edge.lineNumber());
        if (edge.guard() == null) {
            json.add("guard", JsonNull.INSTANCE);
        } else {
            json.addProperty("guard", edge.guard().source());
        }
        return json;
    }
}
