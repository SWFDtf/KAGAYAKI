package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für BLAKE3 und den inhaltsadressierten {@link MerkleTimelineDag} ({@code #2224}).
 */
class MerkleTimelineDagTest {

    private static byte[] pattern(int length) {
        byte[] data = new byte[length];
        for (int i = 0; i < length; i++) {
            data[i] = (byte) (i % 251);
        }
        return data;
    }

    /** BLAKE3 gegen die offiziellen Testvektoren (Eingabe {@code i % 251}). */
    @Test
    void blake3MatchesOfficialTestVectors() {
        HexFormat hex = HexFormat.of();
        assertEquals("af1349b9f5f9a1a6a0404dea36dcc9499bcb25c9adc112b7cc9a93cae41f3262",
                hex.formatHex(Blake3.hash(pattern(0))));
        assertEquals("2d3adedff11b61f14c886e35afa036736dcd87a74d27b5c1510225d0f592e213",
                hex.formatHex(Blake3.hash(pattern(1))));
        assertEquals("42214739f095a406f3fc83deb889744ac00df831c10daa55189b5d121c855af7",
                hex.formatHex(Blake3.hash(pattern(1024))));
        assertEquals("d00278ae47eb27b34faecf67b4fe263f82d5412916c1ffd97c8cb7fb814b8444",
                hex.formatHex(Blake3.hash(pattern(1025))));
        assertEquals("628bd2cb2004694adaab7bbd778a25df25c47b9d4155a55f8fbd79f2fe154cff",
                hex.formatHex(Blake3.hash(pattern(5121))));
        byte[] data = pattern(5121);
        Blake3 incremental = new Blake3();
        for (int i = 0; i < data.length; i += 13) {
            incremental.update(data, i, Math.min(13, data.length - i));
        }
        assertEquals(hex.formatHex(Blake3.hash(data)), hex.formatHex(incremental.digest()));
    }

    /**
     * Akzeptanz {@code #2224}: identische Spielzustände zweier konvergierender Äste deduplizieren ihren
     * Payload-Hash automatisch, während die Knoten (andere Eltern/Choice-Kanten) verschieden bleiben.
     */
    @Test
    void convergingBranchesDeduplicatePayloadHash() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        Map<String, Object> start = new TreeMap<>(Map.of("chapter", 1, "trust", 0));
        TimelineNode root = dag.commitState(start, List.of(), TimelineNode.ChoiceEdge.none("prolog"));

        Map<String, Object> left = new TreeMap<>(start);
        left.put("trust", 1);
        left.put("route", "wald");
        TimelineNode leftNode = dag.commitState(left, List.of(root.id()),
                new TimelineNode.ChoiceEdge("menu.weg", 0, "Wald"));
        Map<String, Object> right = new TreeMap<>(start);
        right.put("trust", 2);
        right.put("route", "fluss");
        TimelineNode rightNode = dag.commitState(right, List.of(root.id()),
                new TimelineNode.ChoiceEdge("menu.weg", 1, "Fluss"));

        Map<String, Object> converged = new TreeMap<>(Map.of("chapter", 2, "trust", 3, "route", "schloss"));
        TimelineNode fromLeft = dag.commitState(converged, List.of(leftNode.id()),
                new TimelineNode.ChoiceEdge("menu.tor", 0, "Tor"));
        TimelineNode fromRight = dag.commitState(new java.util.LinkedHashMap<>(converged), List.of(rightNode.id()),
                new TimelineNode.ChoiceEdge("menu.bruecke", 2, "Brücke"));

        assertEquals(fromLeft.payloadHash(), fromRight.payloadHash(), "Payload-Hash dedupliziert");
        assertNotEquals(fromLeft.id(), fromRight.id(), "Knoten bleiben unterscheidbar");
        assertEquals(5, dag.nodeCount());
        assertEquals(4, dag.payloadCount(), "konvergierter Zustand nur einmal gespeichert");
        assertEquals(converged, dag.state(fromRight.id()));
        assertEquals(root.id(), dag.lowestCommonAncestor(fromLeft.id(), fromRight.id()).orElseThrow());
        assertEquals(2, dag.generation(fromLeft.id()));
        assertTrue(dag.verify());

        TimelineNode again = dag.commitState(converged, List.of(leftNode.id()),
                new TimelineNode.ChoiceEdge("menu.tor", 0, "Tor"));
        assertEquals(fromLeft, again, "identischer Commit ist idempotent");
        assertEquals(5, dag.nodeCount());
    }

    @Test
    void importMergesDagsByContentAndRejectsUnknownParents() {
        MerkleTimelineDag a = new MerkleTimelineDag();
        TimelineNode root = a.commit("root".getBytes(StandardCharsets.UTF_8), List.of(),
                TimelineNode.ChoiceEdge.none("root"));
        MerkleTimelineDag b = new MerkleTimelineDag();
        b.importFrom(a);
        TimelineNode child = b.commit("child".getBytes(StandardCharsets.UTF_8), List.of(root.id()),
                TimelineNode.ChoiceEdge.none("weiter"));
        assertEquals(1, a.importFrom(b));
        assertEquals(child, a.node(child.id()).orElseThrow());
        assertEquals(0, a.importFrom(b));
        MerkleTimelineDag empty = new MerkleTimelineDag();
        assertThrows(IllegalArgumentException.class, () -> empty.commit(new byte[1], List.of(root.id()),
                TimelineNode.ChoiceEdge.none("x")));
    }
}
