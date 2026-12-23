package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #1375}: präzise Stil-Warnung mit Auto-Fix für Schreibvarianten. */
@Timeout(60)
class KagdictCheckerTest {

    private static final String DICT = """
            # Stilguide für Dialogtexte
            variant Kagayaki-Engine -> KAGAYAKI

            forbid Smartphone
            """;

    @Test
    void variantSpellingYieldsPreciseWarningWithAutoFix() {
        KagdictChecker checker = KagdictChecker.parse(DICT);
        String text = "Willkommen in der Kagayaki-Engine.\nDas Smartphone ist neu.";

        List<KagdictChecker.Finding> findings = checker.check(text);
        assertEquals(2, findings.size());

        KagdictChecker.Finding variant = findings.get(0);
        assertEquals(1, variant.line());
        assertEquals(text.indexOf("Kagayaki-Engine") + 1, variant.column());
        assertEquals("Kagayaki-Engine", variant.found());
        assertEquals("KAGAYAKI", variant.replacement());
        assertTrue(variant.message().contains("KAGAYAKI"));

        String fixed = KagdictChecker.autoFix(text, findings);
        assertEquals("Willkommen in der KAGAYAKI.\nDas Smartphone ist neu.", fixed);
    }

    @Test
    void forbiddenTermIsReportedWithoutAutoFix() {
        KagdictChecker checker = KagdictChecker.parse(DICT);
        List<KagdictChecker.Finding> findings = checker.check("Das smartphone liegt da.");
        assertEquals(1, findings.size());
        assertNull(findings.get(0).replacement());
        assertEquals("Das smartphone liegt da.", KagdictChecker.autoFix("Das smartphone liegt da.", findings));
    }

    @Test
    void matchesOnlyWholeWords() {
        KagdictChecker checker = KagdictChecker.parse(DICT);
        assertTrue(checker.check("Die Kagayaki-Engines laufen.").isEmpty());
    }

    @Test
    void invalidDictionaryLineIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> KagdictChecker.parse("unbekannte Zeile"));
    }
}
