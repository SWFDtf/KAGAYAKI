package de.swfdtf.ui;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Adaptive Werkzeug-Vorschläge {@code #1417}. */
class AdaptiveToolSuggesterTest {

    @Test
    void exportRanksFirstAfterLintOnRepeatedEditLintExport() {
        AdaptiveToolSuggester suggester = new AdaptiveToolSuggester();
        for (int i = 0; i < 5; i++) {
            suggester.recordAction("Edit");
            suggester.recordAction("Lint");
            suggester.recordAction("Export");
        }
        suggester.recordAction("Edit");
        suggester.recordAction("Lint");
        suggester.recordAction("Format");

        assertEquals(5, suggester.transitionCount("Lint", "Export"));
        assertEquals(1, suggester.transitionCount("Lint", "Format"));
        assertEquals(List.of("Export", "Format"), suggester.rank("Lint"));
        assertEquals(Optional.of("Export"), suggester.topSuggestion("Lint"));
    }

    @Test
    void tieIsResolvedAlphabeticallyAndUnknownStartHasNoSuggestion() {
        AdaptiveToolSuggester suggester = new AdaptiveToolSuggester();
        suggester.recordAction("Lint");
        suggester.recordAction("Zeta");
        suggester.resetSequence();
        suggester.recordAction("Lint");
        suggester.recordAction("Alpha");
        assertEquals(List.of("Alpha", "Zeta"), suggester.rank("Lint"));
        assertEquals(Optional.of("Alpha"), suggester.topSuggestion("Lint"));
        assertEquals(Optional.empty(), suggester.topSuggestion("Unbekannt"));
    }

    @Test
    void rejectsBlankAction() {
        AdaptiveToolSuggester suggester = new AdaptiveToolSuggester();
        assertThrows(IllegalArgumentException.class, () -> suggester.recordAction("  "));
    }

    @Test
    void sourceHasNoNetworkOrTelemetryDependency() throws IOException {
        Path source = Path.of("src/main/java/de/swfdtf/ui/AdaptiveToolSuggester.java");
        String text = Files.readString(source, StandardCharsets.UTF_8);
        assertFalse(text.contains("java.net"), "keine Netzwerk-API erlaubt");
        assertFalse(text.contains("java.io"), "keine Dateiausgabe erlaubt");
        assertTrue(text.contains("public final class AdaptiveToolSuggester"));
    }
}
