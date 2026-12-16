package de.swfdtf.narrative;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static de.swfdtf.narrative.CrossExaminationController.Action.NEXT_STATEMENT;
import static de.swfdtf.narrative.CrossExaminationController.Action.PRESENT_EVIDENCE;
import static de.swfdtf.narrative.CrossExaminationController.Action.PRESS_STATEMENT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Akzeptanztest für {@code #4245}: 4 Aussagen, Nachhaken bei 2, gültiger Widerspruch bei 4. */
class CrossExaminationControllerTest {

    private static CrossExaminationController controller() {
        EvidenceBoard board = new EvidenceBoard();
        List<CrossExaminationController.Statement> statements = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            board.addClue(new ClueNode("s" + i, "Aussage " + i, ClueType.TESTIMONY, List.of()));
            statements.add(new CrossExaminationController.Statement("s" + i, "Text " + i, "Nachfrage " + i));
        }
        board.addClue(new ClueNode("kassenbon", "Kassenbon", ClueType.EVIDENCE, List.of()));
        board.addContradiction("s4", "kassenbon");
        return new CrossExaminationController(board, statements);
    }

    @Test
    void walksFourStatementsPressesSecondAndContradictsFourth() {
        CrossExaminationController c = controller();
        c.apply(NEXT_STATEMENT, null);
        assertEquals("s2", c.current().clueId());
        assertEquals(CrossExaminationController.State.PRESSING, c.apply(PRESS_STATEMENT, null));
        assertEquals("s2", c.current().clueId());
        c.apply(NEXT_STATEMENT, null);
        c.apply(NEXT_STATEMENT, null);
        assertEquals("s4", c.current().clueId());
        assertEquals(CrossExaminationController.State.SOLVED, c.apply(PRESENT_EVIDENCE, "kassenbon"));
        assertEquals(0, c.failedAttempts());
        assertThrows(IllegalStateException.class, c::next);
    }

    @Test
    void wrongEvidenceKeepsStatementAndSequenceWraps() {
        CrossExaminationController c = controller();
        assertFalse(c.present("kassenbon"));
        assertEquals(0, c.index());
        assertEquals(1, c.failedAttempts());
        for (int i = 0; i < 4; i++) {
            c.next();
        }
        assertEquals(0, c.index());
        assertEquals(1, c.loops());
        assertEquals("Nachfrage 1", c.press());
    }
}
