package de.swfdtf.gameplay;

import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #3033}: falscher Beweis kostet Glaubwürdigkeit, richtiger löst das Konter-Label aus. */
class EvidenceBoardGraphTest {

    private final List<String> labels = new ArrayList<>();
    private final EvidenceBoardGraph board = new EvidenceBoardGraph(new SimpleStateStore(), labels::add, 20);

    private void setUp() {
        board.addStatement("alibi", "counter_alibi",
                new EvidenceBoardGraph.Claim("butler", "ort", "küche", 2000, 2100));
        board.addEvidence("ticket", new EvidenceBoardGraph.Claim("butler", "ort", "theater", 2030, 2200));
        board.addEvidence("old_ticket", new EvidenceBoardGraph.Claim("butler", "ort", "theater", 1700, 1800));
        board.addEvidence("glove");
        board.addEvidence("fibre");
        board.addEvidence("coat");
        board.link("fibre", EvidenceBoardGraph.Relation.SUPPORTS, "coat");
        board.link("coat", EvidenceBoardGraph.Relation.REFUTES, "alibi");
    }

    @Test
    void wrongEvidenceLowersCredibility() {
        setUp();
        EvidenceBoardGraph.Verdict verdict = board.presentEvidence("alibi", "glove");
        assertFalse(verdict.contradiction());
        assertEquals(80, verdict.credibility());
        assertEquals(60, board.presentEvidence("alibi", "old_ticket").credibility(), "Zeit überlappt nicht");
        assertTrue(labels.isEmpty());
        for (int i = 0; i < 5; i++) {
            board.presentEvidence("alibi", "glove");
        }
        assertEquals(0, board.credibility());
    }

    @Test
    void correctEvidenceTriggersConfiguredCounterLabel() {
        setUp();
        EvidenceBoardGraph.Verdict verdict = board.presentEvidence("alibi", "ticket");
        assertTrue(verdict.contradiction());
        assertEquals("counter_alibi", verdict.counterLabel());
        assertEquals(100, verdict.credibility());
        assertEquals(List.of("counter_alibi"), labels);
        assertNull(board.presentEvidence("alibi", "ticket").counterLabel());
        assertEquals(1, labels.size());
    }

    @Test
    void directedSupportChainRefutesButNotBackwards() {
        setUp();
        assertTrue(board.contradicts("fibre", "alibi"));
        board.addEvidence("button");
        board.link("coat", EvidenceBoardGraph.Relation.SUPPORTS, "button");
        assertFalse(board.contradicts("button", "alibi"));
        assertThrows(IllegalArgumentException.class, () -> board.presentEvidence("ticket", "glove"));
    }
}
