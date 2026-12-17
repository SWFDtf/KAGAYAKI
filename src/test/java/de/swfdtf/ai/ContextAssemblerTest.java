package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt das Akzeptanzkriterium von {@code #6041}: Der Kontext überschreitet nie das Modellbudget und enthält die
 * aktuelle Szene.
 */
class ContextAssemblerTest {

    private static final String CURRENT = "Die aktuelle Szene: Mira betritt den Keller.";

    private final ContextAssembler assembler = new ContextAssembler();

    @Test
    void assembledContextNeverExceedsBudgetAndAlwaysContainsCurrentScene() {
        List<ContextAssembler.Item> items = List.of(
                new ContextAssembler.Item("lore", ContextAssembler.Kind.LORE, "L".repeat(900)),
                new ContextAssembler.Item("arc", ContextAssembler.Kind.CHARACTER_ARC, "A".repeat(300)),
                new ContextAssembler.Item("prev1", ContextAssembler.Kind.PRECEDING_SCENE, "P".repeat(120)),
                new ContextAssembler.Item("current", ContextAssembler.Kind.CURRENT_SCENE, CURRENT));

        for (int budget = ContextAssembler.estimateTokens(CURRENT); budget <= 400; budget += 7) {
            ContextAssembler.Result result = assembler.assemble(items, budget);
            assertTrue(ContextAssembler.estimateTokens(result.text()) <= budget, "Budget " + budget);
            assertEquals(result.estimatedTokens(), ContextAssembler.estimateTokens(result.text()));
            assertTrue(result.text().contains(CURRENT), "aktuelle Szene fehlt bei Budget " + budget);
            assertTrue(result.includedIds().contains("current"));
        }
    }

    @Test
    void higherPriorityIsKeptAndLowerPriorityIsDroppedWhenBudgetIsTight() {
        List<ContextAssembler.Item> items = List.of(
                new ContextAssembler.Item("lore", ContextAssembler.Kind.LORE, "L".repeat(400)),
                new ContextAssembler.Item("prev1", ContextAssembler.Kind.PRECEDING_SCENE, "P".repeat(40)),
                new ContextAssembler.Item("current", ContextAssembler.Kind.CURRENT_SCENE, CURRENT));

        ContextAssembler.Result result = assembler.assemble(items, 40);

        assertTrue(result.includedIds().contains("prev1"));
        assertEquals(List.of("lore"), result.droppedIds());
        assertFalse(result.currentSceneTruncated());
    }

    @Test
    void currentSceneLargerThanBudgetIsTruncatedAndFlagged() {
        String huge = "S".repeat(1000);
        ContextAssembler.Result result = assembler.assemble(
                List.of(new ContextAssembler.Item("current", ContextAssembler.Kind.CURRENT_SCENE, huge)), 10);

        assertTrue(result.currentSceneTruncated());
        assertTrue(ContextAssembler.estimateTokens(result.text()) <= 10);
        assertEquals(40, result.text().length());
    }

    @Test
    void missingOrDuplicateCurrentSceneIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> assembler.assemble(
                List.of(new ContextAssembler.Item("lore", ContextAssembler.Kind.LORE, "x")), 100));
        assertThrows(IllegalArgumentException.class, () -> assembler.assemble(List.of(
                new ContextAssembler.Item("a", ContextAssembler.Kind.CURRENT_SCENE, "x"),
                new ContextAssembler.Item("b", ContextAssembler.Kind.CURRENT_SCENE, "y")), 100));
    }
}
