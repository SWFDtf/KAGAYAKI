package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1165} (Kern-Seite): eine geänderte Code-Fence im {@code .vjava.md}-Tutorial wird neu
 * übersetzt und das Laufzeitverhalten ändert sich. Die Anbindung an ein laufendes Spiel ist nicht enthalten.
 */
class VJavaLiterateTest {

    private static String tutorial(int value) {
        return """
                # Tutorial

                Prosa ohne Code.

                ```vjava
                module tut
                def value() -> Int:
                    return VALUE
                ```

                ```text
                Dieser Block wird ignoriert.
                ```
                """.replace("VALUE", Integer.toString(value));
    }

    @Test
    void editedFenceIsRecompiledAndChangesBehaviour() {
        VJavaTypeChecker.Result first = VJavaLiterate.compile("tut.vjava.md", tutorial(1));
        assertFalse(first.hasErrors(), first.diagnostics().toString());
        assertEquals(1L, VJavaCoreInterpreter.fromChecked(first).call("tut", "value"));

        VJavaTypeChecker.Result edited = VJavaLiterate.compile("tut.vjava.md", tutorial(2));
        assertFalse(edited.hasErrors(), edited.diagnostics().toString());
        assertEquals(2L, VJavaCoreInterpreter.fromChecked(edited).call("tut", "value"));
    }

    @Test
    void onlyVjavaFencesBecomeModuleSource() {
        String module = VJavaLiterate.extractModule(tutorial(7));

        assertTrue(module.startsWith("module tut"), module);
        assertFalse(module.contains("Dieser Block"), module);
    }
}
