package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link DiagnosticRenderer} (Ziel #5309): Unterstreichung, mehrzeilige Spannen und Hinweise. */
class DiagnosticRendererTest {

    private static final List<String> SCRIPT = List.of(
            "label start:",
            "    jump nowhere");

    private static final List<String> BLOCK = List.of(
            "label start:",
            "    menu:",
            "        \"a\"",
            "    jump x");

    @Test
    void singleLineSpanIsUnderlinedAtItsColumns() {
        VJavaDiagnostic d = new VJavaDiagnostic("VJ0024", "missing-jump-target", VJavaLinter.Severity.ERROR,
                "Sprungziel fehlt", "main.vjava", new VJavaDiagnostic.Span(2, 10, 2, 16),
                List.of("Label fehlt"), List.of("Label anlegen"));

        String text = DiagnosticRenderer.render(d, SCRIPT, false);

        String expected = "error[VJ0024]: Sprungziel fehlt\n"
                + "  --> main.vjava:2:10\n"
                + "  |\n"
                + "2 |     jump nowhere\n"
                + "  | " + " ".repeat(9) + "^".repeat(7) + "\n"
                + "  = note: Label fehlt\n"
                + "  = help: Label anlegen\n";
        assertEquals(expected, text);
    }

    @Test
    void multiLineSpanGetsMarginMarkersAndClosingUnderline() {
        VJavaDiagnostic d = new VJavaDiagnostic("VJ0007", "high-poly-mesh", VJavaLinter.Severity.WARNING,
                "Block zu lang", "main.vjava", new VJavaDiagnostic.Span(2, 5, 4, 8),
                List.of(), List.of());

        String text = DiagnosticRenderer.render(d, BLOCK, false);

        String expected = "warning[VJ0007]: Block zu lang\n"
                + "  --> main.vjava:2:5\n"
                + "  |\n"
                + "2 | /     menu:\n"
                + "3 | |         \"a\"\n"
                + "4 | |     jump x\n"
                + "  | |" + "_".repeat(8) + "^\n";
        assertEquals(expected, text);
    }

    @Test
    void colorIsOnlyEmittedWhenRequested() {
        VJavaDiagnostic d = new VJavaDiagnostic("VJ0024", "missing-jump-target", VJavaLinter.Severity.ERROR,
                "Sprungziel fehlt", "main.vjava", new VJavaDiagnostic.Span(2, 10, 2, 16), List.of(), List.of());

        assertFalse(DiagnosticRenderer.render(d, SCRIPT, false).contains("\u001b"));
        assertTrue(DiagnosticRenderer.render(d, SCRIPT, true).contains("\u001b[1;31m"));
    }

    @Test
    void renderAllAddsSummaryLine() {
        VJavaDiagnostic error = new VJavaDiagnostic("VJ0024", "missing-jump-target", VJavaLinter.Severity.ERROR,
                "Sprungziel fehlt", "main.vjava", VJavaDiagnostic.Span.line(2), List.of(), List.of());
        VJavaDiagnostic warning = new VJavaDiagnostic("VJ0040", "unreachable-label", VJavaLinter.Severity.WARNING,
                "Label nicht erreichbar", "main.vjava", VJavaDiagnostic.Span.line(1), List.of(), List.of());

        String text = DiagnosticRenderer.renderAll(List.of(error, warning), file -> SCRIPT, false);

        assertTrue(text.endsWith("1 Fehler, 1 Warnungen\n"), text);
    }
}
