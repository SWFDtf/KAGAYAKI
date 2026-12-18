package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.narrative.StoryGraphCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4249}: Exitcode der Snapshot-CLI signalisiert brechende Änderungen an
 * speicherkompatiblen Szenenknoten; Vergleich über stabile Schlüssel statt Topologie-IDs.
 */
class StoryGraphStructuralDiffTest {

    /** Ausgangsgraph: start → mitte → ende. */
    private static StoryGraph base() {
        return StoryGraph.builder()
                .scene("label:start", "start", "s.vjava", 1)
                .scene("label:mitte", "mitte", "s.vjava", 5)
                .scene("label:ende", "ende", "s.vjava", 9)
                .edge("label:start", "label:mitte", ChoiceEdge.Kind.JUMP, null, null, 2)
                .edge("label:mitte", "label:ende", ChoiceEdge.Kind.CHOICE, "Weiter", null, 6)
                .build();
    }

    /** Hinzugefügter Knoten, dessen Schlüssel vor allen anderen sortiert: verschiebt die Topologie-IDs. */
    private static StoryGraph withAddedNode() {
        return StoryGraph.builder()
                .scene("label:aaa_vor", "aaa_vor", "s.vjava", 20)
                .scene("label:start", "start", "s.vjava", 1)
                .scene("label:mitte", "mitte", "s.vjava", 5)
                .scene("label:ende", "ende", "s.vjava", 9)
                .edge("label:start", "label:mitte", ChoiceEdge.Kind.JUMP, null, null, 2)
                .edge("label:mitte", "label:ende", ChoiceEdge.Kind.CHOICE, "Weiter", null, 6)
                .edge("label:start", "label:aaa_vor", ChoiceEdge.Kind.CHOICE, "Abzweig", null, 3)
                .build();
    }

    /** Ohne Szene {@code mitte}: brechende Änderung. */
    private static StoryGraph withoutMitte() {
        return StoryGraph.builder()
                .scene("label:start", "start", "s.vjava", 1)
                .scene("label:ende", "ende", "s.vjava", 9)
                .edge("label:start", "label:ende", ChoiceEdge.Kind.JUMP, null, null, 2)
                .build();
    }

    /** Dieselben Knoten, aber {@code start} springt nun direkt nach {@code ende}: Umleitung. */
    private static StoryGraph rerouted() {
        return StoryGraph.builder()
                .scene("label:start", "start", "s.vjava", 1)
                .scene("label:mitte", "mitte", "s.vjava", 5)
                .scene("label:ende", "ende", "s.vjava", 9)
                .edge("label:start", "label:ende", ChoiceEdge.Kind.JUMP, null, null, 2)
                .edge("label:mitte", "label:ende", ChoiceEdge.Kind.CHOICE, "Weiter", null, 6)
                .build();
    }

    private static int cli(Path before, Path after, ByteArrayOutputStream out) {
        return StoryGraphStructuralDiff.run(new String[] {before.toString(), after.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
    }

    private static Path snapshot(Path dir, String name, StoryGraph graph) throws IOException {
        Path file = dir.resolve(name);
        Files.write(file, StoryGraphCodec.encode(graph));
        return file;
    }

    @Test
    void addedNodeWithShiftedTopologyIdsIsCompatibleAndExitsZero(@TempDir Path dir) throws IOException {
        Path before = snapshot(dir, "vorher.kstg", base());
        Path after = snapshot(dir, "nachher.kstg", withAddedNode());
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        int exit = cli(before, after, out);

        assertEquals(StoryGraphStructuralDiff.EXIT_COMPATIBLE, exit, out.toString(StandardCharsets.UTF_8));
        StoryGraphStructuralDiff.Result result = StoryGraphStructuralDiff.compare(base(), withAddedNode());
        assertFalse(result.breaking());
        assertEquals(1L, result.changes().stream()
                .filter(c -> c.kind() == StoryGraphStructuralDiff.ChangeKind.NODE_ADDED).count());
        assertEquals(0L, result.changes().stream()
                .filter(c -> c.kind() == StoryGraphStructuralDiff.ChangeKind.NODE_REMOVED).count(),
                "Topologie-ID-Verschiebung darf keine Entfernung melden");
    }

    @Test
    void removedSceneNodeIsBreakingAndExitsOne(@TempDir Path dir) throws IOException {
        Path before = snapshot(dir, "vorher.kstg", base());
        Path after = snapshot(dir, "nachher.kstg", withoutMitte());
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        int exit = cli(before, after, out);

        assertEquals(StoryGraphStructuralDiff.EXIT_BREAKING, exit);
        String text = out.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("[BREAKING] NODE_REMOVED label:mitte"), text);
    }

    @Test
    void reroutedEdgeIsReportedButNotBreaking() {
        StoryGraphStructuralDiff.Result result = StoryGraphStructuralDiff.compare(base(), rerouted());

        assertFalse(result.breaking());
        assertTrue(result.changes().stream()
                .anyMatch(c -> c.kind() == StoryGraphStructuralDiff.ChangeKind.EDGE_REROUTED));
    }

    @Test
    void unreadableSnapshotExitsWithUsageCode(@TempDir Path dir) throws IOException {
        Path garbage = dir.resolve("kaputt.kstg");
        Files.writeString(garbage, "kein Snapshot", StandardCharsets.UTF_8);
        Path ok = snapshot(dir, "ok.kstg", base());

        int exit = StoryGraphStructuralDiff.run(new String[] {garbage.toString(), ok.toString()},
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8),
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));

        assertEquals(StoryGraphStructuralDiff.EXIT_USAGE, exit);
    }
}
