package de.swfdtf.narrative;

import de.swfdtf.narrative.CodexUnlockStateMachine.Stage;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4233}: Mehrfaches Triggern desselben Unlock-Events ist idempotent und bewahrt höhere
 * Stufen.
 */
class CodexUnlockStateMachineTest {

    @Test
    void repeatedEventsAreIdempotentAndKeepHigherStages() {
        CodexUnlockStateMachine codex = new CodexUnlockStateMachine();
        assertEquals(Stage.LOCKED, codex.stage(1, "mirror"));
        assertTrue(codex.unlock(1, "mirror", Stage.STUB));
        Map<String, String> once = codex.snapshot(1);
        for (int i = 0; i < 5; i++) {
            assertFalse(codex.unlock(1, "mirror", Stage.STUB));
        }
        assertEquals(once, codex.snapshot(1));

        assertTrue(codex.unlock(1, "mirror", Stage.TWIST_REVEALED));
        for (Stage lower : Stage.values()) {
            assertFalse(codex.unlock(1, "mirror", lower));
            assertEquals(Stage.TWIST_REVEALED, codex.stage(1, "mirror"));
        }
    }

    @Test
    void stagesAreIsolatedPerSaveSlotAndSurviveRestore() {
        CodexUnlockStateMachine codex = new CodexUnlockStateMachine();
        codex.unlock(1, "queen", Stage.FULL);
        codex.unlock(2, "queen", Stage.STUB);
        assertEquals(Stage.FULL, codex.stage(1, "queen"));
        assertEquals(Stage.STUB, codex.stage(2, "queen"));

        CodexUnlockStateMachine loaded = new CodexUnlockStateMachine();
        loaded.restore(1, codex.snapshot(1));
        assertEquals(Stage.FULL, loaded.stage(1, "queen"));
        assertFalse(loaded.unlock(1, "queen", Stage.STUB));
        assertEquals(Stage.LOCKED, loaded.stage(2, "queen"));

        assertThrows(IllegalArgumentException.class, () -> loaded.restore(1, Map.of("queen", "BOGUS")));
        assertEquals(Stage.FULL, loaded.stage(1, "queen"));
        assertThrows(IllegalArgumentException.class, () -> loaded.unlock(-1, "queen", Stage.STUB));
    }
}
