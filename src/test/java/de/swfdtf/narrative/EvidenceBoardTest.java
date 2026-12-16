package de.swfdtf.narrative;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link EvidenceBoard} ({@code #4230}). */
class EvidenceBoardTest {

    @Test
    void fiftyCluesThirtyContradictionsAndAcyclicDeductions() {
        EvidenceBoard board = new EvidenceBoard();
        for (int i = 0; i < 50; i++) {
            board.addClue(new ClueNode("c" + i, "Beweis " + i,
                    i < 10 ? ClueType.EVIDENCE : ClueType.DEDUCTION, List.of()));
        }
        for (int i = 0; i < 30; i++) {
            assertTrue(board.addContradiction("c" + i, "c" + (i + 20)));
        }
        for (int i = 10; i < 50; i++) {
            board.addRule(new DeductionRule("r" + i, Set.of("c" + (i - 1), "c" + (i - 10)), "c" + i, "f" + i));
        }
        assertEquals(50, board.clues().size());
        assertEquals(30, board.contradictions().size());
        assertFalse(board.addContradiction("c20", "c0"));

        List<String> order = board.deductionOrder();
        assertEquals(50, order.size());
        for (DeductionRule rule : board.rules()) {
            for (String input : rule.inputs()) {
                assertTrue(order.indexOf(input) < order.indexOf(rule.output()), rule.id());
            }
        }

        assertThrows(IllegalStateException.class,
                () -> board.addRule(new DeductionRule("cycle", Set.of("c49", "c0"), "c10", "f")));
        assertThrows(IllegalStateException.class,
                () -> board.addRule(new DeductionRule("self", Set.of("c11", "c0"), "c11", "f")));
        assertEquals(40, board.rules().size());
        assertEquals(50, board.deductionOrder().size());
    }

    @Test
    void alibisAndEdgesContradict() {
        EvidenceBoard board = new EvidenceBoard();
        board.addClue(new ClueNode("a", "A", ClueType.TESTIMONY, List.of(new AlibiTag("eve", "bar", 0, 60))));
        board.addClue(new ClueNode("b", "B", ClueType.TESTIMONY, List.of(new AlibiTag("eve", "dock", 30, 90))));
        board.addClue(new ClueNode("c", "C", ClueType.TESTIMONY, List.of(new AlibiTag("eve", "dock", 60, 90))));
        assertTrue(board.contradicts("a", "b"));
        assertFalse(board.contradicts("a", "c"));
        board.addContradiction("c", "a");
        assertTrue(board.contradicts("a", "c"));
    }
}
