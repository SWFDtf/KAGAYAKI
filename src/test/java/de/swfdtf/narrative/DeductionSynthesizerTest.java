package de.swfdtf.narrative;

import de.swfdtf.state.SimpleStateStore;
import de.swfdtf.state.StateStore;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link DeductionSynthesizer} ({@code #4231}). */
class DeductionSynthesizerTest {

    private static EvidenceBoard board() {
        EvidenceBoard board = new EvidenceBoard();
        for (String id : List.of("knife", "glove", "note", "coin")) {
            board.addClue(new ClueNode(id, id, ClueType.EVIDENCE, List.of()));
        }
        board.addClue(new ClueNode("culprit", "Täter", ClueType.DEDUCTION, List.of()));
        board.addRule(new DeductionRule("r", Set.of("knife", "glove", "note"), "culprit", "case.solved"));
        return board;
    }

    @Test
    void invalidCombinationsKeepStoryFlagsAndReturnHintCode() {
        StateStore state = new SimpleStateStore();
        int[] writes = {0};
        DeductionSynthesizer synth = new DeductionSynthesizer(board(), flag -> {
            writes[0]++;
            state.set(flag, true);
        });
        assertEquals(HintCode.NOT_DISCOVERED, synth.combine(List.of("knife", "glove", "note")).code());
        List.of("knife", "glove", "note", "coin").forEach(synth::discover);
        Set<String> before = synth.discovered();

        assertEquals(HintCode.TOO_FEW, synth.combine(List.of("knife", "knife")).code());
        assertEquals(HintCode.UNKNOWN_CLUE, synth.combine(List.of("knife", "ghost")).code());
        assertEquals(HintCode.INCOMPLETE, synth.combine(List.of("knife", "glove")).code());
        assertEquals(HintCode.SURPLUS, synth.combine(List.of("knife", "glove", "note", "coin")).code());
        DeductionSynthesizer.Result miss = synth.combine(List.of("knife", "coin"));
        assertEquals(HintCode.NO_MATCH, miss.code());
        assertTrue(miss.conclusion().isEmpty());

        assertEquals(0, writes[0]);
        assertFalse(state.getBoolean("case.solved", false));
        assertEquals(before, synth.discovered());
        assertEquals(6, synth.failedAttempts().size());

        DeductionSynthesizer.Result hit = synth.combine(List.of("note", "knife", "glove"));
        assertEquals(HintCode.SUCCESS, hit.code());
        assertEquals("culprit", hit.conclusion().orElseThrow().id());
        assertTrue(state.getBoolean("case.solved", false));
        assertTrue(synth.discovered().contains("culprit"));

        assertEquals(HintCode.ALREADY_DEDUCED, synth.combine(List.of("note", "knife", "glove")).code());
        assertEquals(1, writes[0]);
        assertEquals(7, synth.failedAttempts().size());
    }
}
