package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für isolierte Modul-State-Namespaces ({@code #1110}).
 */
class ModuleStateScopesTest {

    @Test
    void resetScopeDeletesOnlyItsOwnKeys() {
        ModuleStateScopes state = new ModuleStateScopes();
        state.set(ModuleStateScopes.GLOBAL, "gold", 120);
        state.set(ModuleStateScopes.GLOBAL, "chapter", 3);
        state.set("minigame_fishing", "fish_count", 7);
        state.set("minigame_fishing", "best_time", 42.5);
        state.set("minigame_darts", "score", 99);

        state.resetScope("minigame_fishing");

        assertEquals(Set.of(), state.keys("minigame_fishing"));
        assertFalse(state.get("minigame_fishing", "fish_count").isPresent());
        assertEquals(Set.of("score"), state.keys("minigame_darts"));
        assertEquals(Set.of("chapter", "gold"), state.keys(ModuleStateScopes.GLOBAL));
        assertEquals(120, state.get(ModuleStateScopes.GLOBAL, "gold").orElseThrow());
        assertEquals(99, state.get("minigame_darts", "score").orElseThrow());
    }

    @Test
    void globalStoryNamespaceCannotBeResetAndNamesAreValidated() {
        ModuleStateScopes state = new ModuleStateScopes();
        state.set(ModuleStateScopes.GLOBAL, "flag", true);
        assertThrows(IllegalArgumentException.class, () -> state.resetScope(ModuleStateScopes.GLOBAL));
        assertThrows(IllegalArgumentException.class, () -> state.set("Bad-Name", "k", 1));
        assertTrue(state.scopes().contains(ModuleStateScopes.GLOBAL));
    }
}
