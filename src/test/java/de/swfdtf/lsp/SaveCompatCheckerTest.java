package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Speicherstand-Kompatibilitätsprüfung ({@code #5317}): Umbenennen eines Labels mit gespeichertem
 * Rücksprungpunkt erzeugt eine Warnung mit Migrationsvorschlag.
 */
class SaveCompatCheckerTest {

    private static final Map<String, String> OLD = Map.of("story.vjava",
            "label kapitel_2:\n    say \"Hallo\"\nlabel kapitel_3:\n    say \"Ende\"\n");

    @Test
    void renamingLabelWithSavedReturnPointWarnsWithMigrationSuggestion() {
        Map<String, String> renamed = Map.of("story.vjava",
                "label kapitel_zwei:\n    say \"Hallo\"\nlabel kapitel_3:\n    say \"Ende\"\n");

        List<SaveCompatChecker.Warning> warnings =
                SaveCompatChecker.check(OLD, renamed, Set.of("kapitel_2"));

        assertEquals(1, warnings.size());
        SaveCompatChecker.Warning warning = warnings.get(0);
        assertEquals(SaveCompatChecker.CODE_LABEL_REMOVED, warning.code());
        assertEquals("kapitel_2", warning.label());
        assertTrue(warning.suggestion().contains("label kapitel_2:"), warning.suggestion());
        assertTrue(warning.suggestion().contains("jump kapitel_zwei"), warning.suggestion());
    }

    @Test
    void renamingWithoutSavedReferenceStaysSilent() {
        Map<String, String> renamed = Map.of("story.vjava", "label kapitel_zwei:\n    say \"Hallo\"\n");

        assertTrue(SaveCompatChecker.check(OLD, renamed, Set.of()).isEmpty());
        assertTrue(SaveCompatChecker.check(OLD, renamed, Set.of("unbekannt")).isEmpty(),
                "Nur tatsächlich entfernte, gespeicherte Labels melden");
    }

    @Test
    void keptLabelNeverWarns() {
        assertTrue(SaveCompatChecker.check(OLD, OLD, Set.of("kapitel_2", "kapitel_3")).isEmpty());
    }

    @Test
    void labelsAreCollectedAcrossFilesWithoutDuplicates() {
        Map<String, String> files = Map.of(
                "a.vjava", "label x:\n    say \"1\"\n",
                "b.vjava", "label x:\n    say \"2\"\nlabel y:\n    say \"3\"\n");

        assertEquals(Set.of("x", "y"), SaveCompatChecker.labelsOf(files));
    }
}
