package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt das Akzeptanzkriterium aus {@code #5419}: nicht aktiviertes Feature erzeugt eine klare Diagnose mit
 * Aktivierungshinweis.
 */
class ExperimentalSyntaxGateTest {

    private static final String ENABLED_HEADER = "#![feature(pipe)]\n";

    @Test
    void unactivatedFeatureProducesDiagnosticWithActivationHint() {
        String source = "label start:\n    x = 1 |> inc\n";

        ExperimentalSyntaxGate.Result result = new ExperimentalSyntaxGate().check(source);

        assertFalse(result.isClean());
        assertEquals(1, result.diagnostics().size());
        ExperimentalSyntaxGate.Diagnostic diagnostic = result.diagnostics().get(0);
        assertEquals(ExperimentalSyntaxGate.CODE_NOT_ENABLED, diagnostic.code());
        assertEquals("pipe", diagnostic.feature());
        assertEquals(2, diagnostic.line());
        assertTrue(diagnostic.message().contains("#![feature(pipe)]"), diagnostic.message());
        assertTrue(diagnostic.message().contains("nicht aktiviert"), diagnostic.message());
    }

    @Test
    void activatedFeatureIsCleanAndUsageIsCounted() {
        ExperimentalSyntaxGate gate = new ExperimentalSyntaxGate();
        String source = ENABLED_HEADER + "label start:\n    x = 1 |> inc\n    y = 2 |> inc\n";

        ExperimentalSyntaxGate.Result result = gate.check(source);

        assertTrue(result.isClean());
        assertTrue(result.enabled().contains("pipe"));
        assertEquals(Map.of("pipe", 2), result.usage());
        assertEquals(Map.of("pipe", 2L), gate.usageCounts());
    }

    @Test
    void markerInsideStringOrLineCommentIsIgnored() {
        String source = "label start:\n    s = \"a |> b\"\n    // c |> d\n";

        assertTrue(new ExperimentalSyntaxGate().check(source).isClean());
    }

    @Test
    void unknownFeatureNameIsReportedInHeader() {
        String source = "#![feature(warp)]\nlabel start:\n    pause 0.1\n";

        ExperimentalSyntaxGate.Result result = new ExperimentalSyntaxGate().check(source);

        assertEquals(1, result.diagnostics().size());
        assertEquals(ExperimentalSyntaxGate.CODE_UNKNOWN_FEATURE, result.diagnostics().get(0).code());
        assertEquals(1, result.diagnostics().get(0).line());
    }

    @Test
    void featureAttributeAfterFirstStatementDoesNotActivate() {
        String source = "label start:\n    x = 1 |> inc\n#![feature(pipe)]\n";

        ExperimentalSyntaxGate.Result result = new ExperimentalSyntaxGate().check(source);

        assertFalse(result.enabled().contains("pipe"));
        assertEquals(1, result.diagnostics().size());
    }
}
