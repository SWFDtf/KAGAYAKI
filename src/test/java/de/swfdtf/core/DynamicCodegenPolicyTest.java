package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5522}: der simulierte No-JIT-Modus verbietet dynamische Codegenerierung und stellt den
 * vorherigen Zustand beim Schließen des Bereichs wieder her.
 */
class DynamicCodegenPolicyTest {

    @Test
    void codegenIsAllowedByDefault() {
        assertFalse(DynamicCodegenPolicy.isNoJit());
        assertDoesNotThrow(() -> DynamicCodegenPolicy.requireAllowed("test"));
    }

    @Test
    void noJitScopeRefusesCodegenAndRestoresOnClose() {
        try (DynamicCodegenPolicy.Scope scope = DynamicCodegenPolicy.simulateNoJit()) {
            assertTrue(DynamicCodegenPolicy.isNoJit());
            IllegalStateException refused = assertThrows(IllegalStateException.class,
                    () -> DynamicCodegenPolicy.requireAllowed("javac"));
            assertTrue(refused.getMessage().contains("javac"));
        }
        assertFalse(DynamicCodegenPolicy.isNoJit());
        assertDoesNotThrow(() -> DynamicCodegenPolicy.requireAllowed("javac"));
    }

    @Test
    void nestedScopesRestorePreviousState() {
        try (DynamicCodegenPolicy.Scope outer = DynamicCodegenPolicy.simulateNoJit()) {
            try (DynamicCodegenPolicy.Scope inner = DynamicCodegenPolicy.simulateNoJit()) {
                assertTrue(DynamicCodegenPolicy.isNoJit());
            }
            assertTrue(DynamicCodegenPolicy.isNoJit(), "äußerer Bereich bleibt aktiv");
        }
        assertFalse(DynamicCodegenPolicy.isNoJit());
    }
}
