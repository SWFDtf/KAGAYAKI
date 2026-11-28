package de.swfdtf.assets;

import de.swfdtf.assets.AssetDependencyGraph.Node;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des {@link AssetDependencyGraph} und der inkrementellen {@link AssetImportPipeline} ({@code #5625}).
 */
class AssetDependencyGraphTest {

    @TempDir
    Path tmp;

    /** Tileset-Importer: Artefakt = Quelle ohne Kommentarzeilen ({@code #}). */
    private static final class TilesetImporter implements AssetImporter {
        @Override
        public String id() {
            return "test.tileset";
        }

        @Override
        public int version() {
            return 1;
        }

        @Override
        public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
            StringBuilder sb = new StringBuilder();
            for (String line : new String(source, StandardCharsets.UTF_8).split("\n")) {
                if (!line.startsWith("#")) {
                    sb.append(line).append('\n');
                }
            }
            context.writeArtifact("tileset.bin", sb.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    /** Karten-Importer: erste Zeile {@code tileset=<guid>} deklariert die Abhängigkeit. */
    private static final class MapImporter implements AssetImporter {
        @Override
        public String id() {
            return "test.map";
        }

        @Override
        public int version() {
            return 1;
        }

        @Override
        public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
            String text = new String(source, StandardCharsets.UTF_8);
            String first = text.lines().findFirst().orElse("");
            if (first.startsWith("tileset=")) {
                context.dependsOn(AssetGuid.parse(first.substring("tileset=".length())));
            }
            String scale = settings.get("scale", "1");
            context.writeArtifact("map.bin", (scale + "|" + text).getBytes(StandardCharsets.UTF_8));
        }
    }

    private final Map<AssetGuid, SourceAsset> sources = new HashMap<>();

    private AssetGuid add(String path, String importer, String content) {
        AssetGuid guid = AssetGuid.newGuid();
        put(guid, path, importer, ImportSettings.EMPTY, content);
        return guid;
    }

    private void put(AssetGuid guid, String path, String importer, ImportSettings settings, String content) {
        sources.put(guid, new SourceAsset(guid, path, importer, settings, content.getBytes(StandardCharsets.UTF_8)));
    }

    private void edit(AssetGuid guid, String content) {
        SourceAsset old = sources.get(guid);
        put(guid, old.path(), old.importerId(), old.settings(), content);
    }

    /**
     * Akzeptanz {@code #5625}: Die Änderung eines Tilesets reimportiert genau die drei abhängigen Karten (neben
     * dem geänderten Tileset selbst), sonst nichts — weder Karten anderer Tilesets noch Texturen.
     */
    @Test
    void tilesetChangeReimportsExactlyTheThreeDependentMaps() throws IOException {
        AssetGuid forest = add("tiles/forest.tiles", "test.tileset", "grass\ntree\n");
        AssetGuid desert = add("tiles/desert.tiles", "test.tileset", "sand\ncactus\n");
        List<AssetGuid> forestMaps = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            forestMaps.add(add("maps/forest" + i + ".map", "test.map", "tileset=" + forest + "\nrow " + i));
        }
        List<AssetGuid> desertMaps = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            desertMaps.add(add("maps/desert" + i + ".map", "test.map", "tileset=" + desert + "\nrow " + i));
        }
        AssetGuid lonelyMap = add("maps/lonely.map", "test.map", "no tileset");
        AssetGuid texture = add("bg/park.ppm", PpmTextureImporter.ID, "P3 1 1 255 1 2 3");

        try (ImportDatabase db = ImportDatabase.open(tmp)) {
            AssetImportPipeline pipeline = new AssetImportPipeline(db, new AssetDependencyGraph(), sources::get);
            pipeline.registerImporter(new TilesetImporter());
            pipeline.registerImporter(new MapImporter());
            pipeline.registerImporter(new PpmTextureImporter());

            assertEquals(9, pipeline.importAll(sources.keySet()).size());
            assertEquals(9, db.size());
            assertEquals(List.of(), pipeline.importAll(sources.keySet()), "Unveränderte Assets nicht reimportieren");
            AssetDependencyGraph graph = pipeline.graph();
            assertEquals(Set.copyOf(forestMaps.stream().map(Node::importOf).toList()),
                    Set.copyOf(graph.dependentsOf(Node.importOf(forest)).stream()
                            .filter(n -> n.kind() == AssetDependencyGraph.Kind.IMPORT).toList()));

            edit(forest, "grass\ntree\nwater\n");
            List<AssetGuid> reimported = pipeline.reimportChanged(List.of(forest));
            assertEquals(forest, reimported.get(0), "Tileset vor seinen Karten");
            assertEquals(Set.copyOf(forestMaps), Set.copyOf(reimported.subList(1, reimported.size())));
            assertEquals(4, reimported.size(), "Genau Tileset + drei abhängige Karten: " + reimported);
            for (AssetGuid untouched : List.of(desert, desertMaps.get(0), desertMaps.get(1), lonelyMap, texture)) {
                assertTrue(!reimported.contains(untouched), "Unbeteiligtes Asset reimportiert: " + untouched);
            }
            assertEquals(9 + 4, pipeline.importHistory().size());

            // Early Cutoff: Kommentaränderung erzeugt bitidentisches Tileset-Artefakt → Karten bleiben unberührt.
            edit(forest, "# Kommentar\ngrass\ntree\nwater\n");
            assertEquals(List.of(forest), pipeline.reimportChanged(List.of(forest)));

            // Einstellungsänderung einer Karte betrifft nur diese Karte.
            SourceAsset map0 = sources.get(desertMaps.get(0));
            put(map0.guid(), map0.path(), map0.importerId(), map0.settings().with("scale", "2"),
                    new String(map0.bytes(), StandardCharsets.UTF_8));
            assertEquals(List.of(desertMaps.get(0)), pipeline.reimportChanged(sources.keySet()));
        }

        // Neustart: Datenbank kennt alle Einträge, nichts ist veraltet.
        try (ImportDatabase db = ImportDatabase.open(tmp)) {
            AssetImportPipeline pipeline = new AssetImportPipeline(db, new AssetDependencyGraph(), sources::get);
            pipeline.registerImporter(new TilesetImporter());
            pipeline.registerImporter(new MapImporter());
            pipeline.registerImporter(new PpmTextureImporter());
            assertEquals(List.of(), pipeline.reimportChanged(sources.keySet()));
        }
    }

    @Test
    void invalidationIsTransitiveTopologicalAndRejectsCycles() {
        AssetGuid a = AssetGuid.newGuid();
        AssetGuid b = AssetGuid.newGuid();
        AssetGuid c = AssetGuid.newGuid();
        AssetDependencyGraph graph = new AssetDependencyGraph();
        graph.addEdge(Node.source(a), Node.importOf(a));
        graph.addEdge(Node.importOf(a), Node.artifact(a, "out.bin"));
        graph.addEdge(Node.importOf(a), Node.importOf(b));
        graph.addEdge(Node.importOf(b), Node.importOf(c));
        graph.addEdge(Node.settings(c), Node.importOf(c));

        List<Node> order = graph.invalidate(List.of(Node.source(a)));
        assertEquals(5, order.size());
        assertTrue(order.indexOf(Node.importOf(a)) < order.indexOf(Node.importOf(b)));
        assertTrue(order.indexOf(Node.importOf(b)) < order.indexOf(Node.importOf(c)));
        assertEquals(List.of(c), graph.importsAffectedBy(List.of(Node.settings(c))));
        assertEquals(List.of(a, b, c), graph.importsAffectedBy(List.of(Node.source(a))));

        assertThrows(IllegalArgumentException.class, () -> graph.addEdge(Node.importOf(c), Node.importOf(a)));
        assertThrows(IllegalArgumentException.class,
                () -> graph.replaceInputs(Node.importOf(a), List.of(Node.importOf(c))));
        assertEquals(Set.of(Node.source(a)), graph.inputsOf(Node.importOf(a)), "Alter Zustand bleibt erhalten");
        int edges = graph.edgeCount();
        graph.removeNode(Node.importOf(b));
        assertEquals(edges - 2, graph.edgeCount());
        assertEquals(List.of(a), graph.importsAffectedBy(List.of(Node.source(a))));
    }
}
