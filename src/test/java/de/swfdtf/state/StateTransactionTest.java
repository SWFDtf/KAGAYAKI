package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests für die transaktionale Änderung über mehrere State-Scopes ({@code #1159}).
 */
class StateTransactionTest {

    private static final String FISHING = "minigame_fishing";

    @Test
    void abortInsideTransactionRestoresEveryTouchedKeyIncludingNewOnes() {
        ModuleStateScopes state = new ModuleStateScopes();
        state.set(ModuleStateScopes.GLOBAL, "gold", 120);
        state.set(FISHING, "fish", 3);

        assertThrows(IllegalStateException.class, () -> {
            try (StateTransaction tx = new StateTransaction(state)) {
                tx.set(ModuleStateScopes.GLOBAL, "gold", 90);
                tx.set(FISHING, "fish", 4);
                tx.set(FISHING, "bonus", true);
                throw new IllegalStateException("Skript-Schritt abgebrochen");
            }
        });

        assertEquals(120, state.get(ModuleStateScopes.GLOBAL, "gold").orElseThrow());
        assertEquals(3, state.get(FISHING, "fish").orElseThrow());
        assertFalse(state.get(FISHING, "bonus").isPresent());
    }

    @Test
    void commitKeepsChangesAndClosesTransaction() {
        ModuleStateScopes state = new ModuleStateScopes();
        StateTransaction tx = new StateTransaction(state);
        tx.set(ModuleStateScopes.GLOBAL, "chapter", 2);
        tx.commit();
        tx.close();

        assertFalse(tx.isOpen());
        assertEquals(2, state.get(ModuleStateScopes.GLOBAL, "chapter").orElseThrow());
        assertThrows(IllegalStateException.class, () -> tx.set(ModuleStateScopes.GLOBAL, "chapter", 3));
        assertEquals(2, state.get(ModuleStateScopes.GLOBAL, "chapter").orElseThrow());
    }
}
