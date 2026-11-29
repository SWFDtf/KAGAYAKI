package de.swfdtf.narrative;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4222}: Story-Flowchart-IR mit deterministischer Topologie-ID-Vergabe und bitgenauer
 * Round-Trip-Serialisierung eines 500-Knoten-Graphen.
 */
class StoryGraphTest {

    private static final String[] GUARDS = {
        "zwergen_affinitaet >= 3",
        "not vorsicht_bonus and spiegel_abfragen == 2",
        "persistent.ending_seen or gold > 10 * level - 1",
        "len(inventar) != 0 && !flags[\"tuer\"]",
        "\"apfel\" in korb",
        "x == null || y == None",
        "a ? b : c",
        "-(score % 7) < 0.5",
        "player.stats.trust >= -2",
    };

    @Test
    void roundTripOfFiveHundredNodeGraphIsBitExact() {
        StoryGraph.Builder builder = StoryGraph.builder();
        buildRandomGraph(builder, 500, 4242L);
        StoryGraph graph = builder.build();
        assertEquals(500, graph.nodes().size());
        assertTrue(graph.edges().size() >= 1500, "edges: " + graph.edges().size());

        byte[] bytes = graph.toBytes();
        StoryGraph decoded = StoryGraphCodec.decode(bytes);
        assertEquals(graph, decoded);
        assertArrayEquals(bytes, decoded.toBytes(), "Re-Serialisierung muss bitgenau sein");
        assertEquals(graph.edges().size(), decoded.edges().size());
        int guarded = 0;
        for (int i = 0; i < graph.edges().size(); i++) {
            ChoiceEdge a = graph.edges().get(i);
            ChoiceEdge b = decoded.edges().get(i);
            assertEquals(a, b);
            if (a.guard() != null) {
                guarded++;
                assertEquals(a.guard().ast(), b.guard().ast());
                assertEquals(GuardExpr.print(a.guard().ast()), GuardExpr.print(b.guard().ast()));
            }
        }
        assertTrue(guarded > 300, "zu wenige Guards: " + guarded);
        for (StoryNode node : graph.nodes()) {
            assertEquals(graph.outgoing(node.id()), decoded.outgoing(node.id()));
            assertEquals(graph.incoming(node.id()), decoded.incoming(node.id()));
        }
    }

    @Test
    void topologyIdsAreIndependentOfInsertionOrder() {
        StoryGraph.Builder ordered = StoryGraph.builder();
        buildRandomGraph(ordered, 500, 7L);
        byte[] reference = ordered.build().toBytes();

        for (long shuffleSeed = 1; shuffleSeed <= 3; shuffleSeed++) {
            StoryGraph.Builder shuffled = StoryGraph.builder();
            List<Runnable> ops = new ArrayList<>();
            buildRandomGraphDeferred(shuffled, ops, 500, 7L);
            Collections.shuffle(ops, new Random(shuffleSeed));
            ops.forEach(Runnable::run);
            assertArrayEquals(reference, shuffled.build().toBytes(), "Seed " + shuffleSeed);
        }
    }

    @Test
    void guardParserProducesStructuredAst() {
        ConditionGuard guard = ConditionGuard.parse("zwergen_affinitaet >= 3 and not vorsicht_bonus");
        GuardExpr.Binary and = assertInstanceOf(GuardExpr.Binary.class, guard.ast());
        assertEquals("&&", and.op());
        GuardExpr.Binary ge = assertInstanceOf(GuardExpr.Binary.class, and.left());
        assertEquals(new GuardExpr.Ref("zwergen_affinitaet"), ge.left());
        assertEquals(new GuardExpr.Literal(GuardExpr.LiteralKind.NUMBER, "3"), ge.right());
        assertEquals(new GuardExpr.Unary("!", new GuardExpr.Ref("vorsicht_bonus")), and.right());
        assertInstanceOf(GuardExpr.Raw.class, ConditionGuard.parse("a ? b : c").ast());
    }

    @Test
    void demoSnowWhiteFlowchartContainsAllLabelsAndJumps() throws Exception {
        Path demo = Path.of("demo/project");
        StoryGraph graph = StoryFlowchartExtractor.fromDirectory(demo);
        List<VJavaAst.ScriptFileAst> scripts;
        try (Stream<Path> walk = Files.walk(demo)) {
            scripts = new ArrayList<>();
            for (Path p : walk.filter(p -> p.toString().endsWith(".vjava"))
                    .filter(p -> !p.toString().contains("/build/") && !p.toString().contains("/dist/")
                            && !p.toString().contains("/saves/"))
                    .sorted().toList()) {
                scripts.add(VJavaParser.parse(p));
            }
        }
        Set<String> labels = scripts.stream().flatMap(s -> s.labels().stream()).map(VJavaAst.LabelNode::name)
                .collect(Collectors.toSet());
        assertTrue(labels.size() >= 10, "Demo-Labels: " + labels);
        for (String label : labels) {
            StoryNode node = graph.nodeByKey(StoryFlowchartExtractor.labelKey(label)).orElse(null);
            assertNotNull(node, label);
            SceneNode scene = assertInstanceOf(SceneNode.class, node);
            assertNotNull(scene.sourceFile(), "Label ohne Quelldatei: " + label);
        }
        long jumps = graph.edges().stream().filter(e -> e.kind() == ChoiceEdge.Kind.JUMP).count();
        assertTrue(jumps >= 7, "Sprünge: " + jumps);
        assertTrue(graph.edges().stream().anyMatch(e -> e.kind() == ChoiceEdge.Kind.CHOICE));
        assertTrue(graph.nodes().stream().anyMatch(n -> n instanceof MergeJoinNode));
        // Jede Kante hin zu kapitel_6 aus Kapitel 3 muss vorhanden sein.
        int target = graph.nodeByKey("label:kapitel_6_glassarg_und_erloesung").orElseThrow().id();
        assertTrue(graph.incoming(target).stream().anyMatch(e -> e.kind() == ChoiceEdge.Kind.JUMP));

        byte[] bytes = graph.toBytes();
        assertArrayEquals(bytes, StoryGraphCodec.decode(bytes).toBytes());
        assertArrayEquals(bytes, StoryFlowchartExtractor.fromDirectory(demo).toBytes(), "deterministisch");
    }

    @Test
    void timedMenuBecomesTimeoutEdge() {
        String src = """
                label start:
                    menu:
                        timeout 1.5 -> jump zu_spaet
                        "Bleiben" if mut >= 2 -> jump bleiben
                        "Fliehen":
                            $ mut = 0
                    "Weiter."
                label bleiben:
                    return
                label zu_spaet:
                    return
                """;
        StoryGraph graph = StoryFlowchartExtractor.fromScripts(
                List.of(VJavaParser.parse(Path.of("timed.vjava"), src)));
        ChoiceEdge timeout = graph.edges().stream().filter(e -> e.kind() == ChoiceEdge.Kind.TIMEOUT)
                .findFirst().orElseThrow();
        assertEquals(1500L, timeout.timeoutMillis());
        assertEquals("label:zu_spaet", graph.node(timeout.to()).key());
        ChoiceEdge guarded = graph.edges().stream().filter(e -> "Bleiben".equals(e.text())).findFirst()
                .orElseThrow();
        assertEquals("mut >= 2", guarded.guard().source());
    }

    private static void buildRandomGraph(StoryGraph.Builder b, int nodes, long seed) {
        List<Runnable> ops = new ArrayList<>();
        buildRandomGraphDeferred(b, ops, nodes, seed);
        ops.forEach(Runnable::run);
    }

    /** Erzeugt Knoten- und Kanten-Operationen; Kanten nutzen nur Schlüssel, jede Reihenfolge ist gültig. */
    private static void buildRandomGraphDeferred(StoryGraph.Builder b, List<Runnable> ops, int nodes, long seed) {
        Random rnd = new Random(seed);
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < nodes; i++) {
            String key = String.format("n%04d", i);
            keys.add(key);
            if (i % 5 == 4) {
                ops.add(() -> b.merge(key, "owner" + key));
            } else {
                int line = i + 1;
                ops.add(() -> b.scene(key, "label_" + key, "kapitel/" + (line % 7) + ".vjava", line));
            }
        }
        ChoiceEdge.Kind[] kinds = ChoiceEdge.Kind.values();
        for (int i = 0; i < nodes * 3 + 17; i++) {
            String from = keys.get(rnd.nextInt(nodes));
            String to = keys.get(rnd.nextInt(nodes));
            ChoiceEdge.Kind kind = kinds[rnd.nextInt(kinds.length)];
            String text = rnd.nextInt(3) == 0 ? null : "Option ⟨" + i + "⟩ \"ä\"";
            ConditionGuard guard = rnd.nextBoolean() ? null : ConditionGuard.parse(GUARDS[rnd.nextInt(GUARDS.length)]
                    + " and k" + i + " > " + rnd.nextInt(100));
            int line = rnd.nextInt(400);
            ops.add(() -> b.edge(from, to, kind, text, guard, line));
        }
    }
}
