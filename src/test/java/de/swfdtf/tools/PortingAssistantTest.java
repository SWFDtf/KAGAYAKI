package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft das Schrittmodell von {@link PortingAssistant} ({@code #5569}): feste Reihenfolge, Lint nur ohne Fehler,
 * Testbuild nur bei Erfolg.
 */
class PortingAssistantTest {

    @Test
    void stepsRunInFixedOrderToCompletion() {
        PortingAssistant assistant = new PortingAssistant();
        assertEquals(Optional.of(PortingAssistant.Step.TARGET), assistant.nextStep());

        assistant.complete(PortingAssistant.Step.TARGET, "web");
        assistant.complete(PortingAssistant.Step.PROFILE, "standard");
        assistant.reviewLint(0);
        assistant.reportTestBuild(true);

        assertEquals(Optional.empty(), assistant.nextStep());
        assertEquals(4, assistant.completedSteps().size());
    }

    @Test
    void outOfOrderStepIsRejected() {
        PortingAssistant assistant = new PortingAssistant();

        assertThrows(IllegalStateException.class,
                () -> assistant.complete(PortingAssistant.Step.PROFILE, "x"));
    }

    @Test
    void openLintErrorsBlockLintStep() {
        PortingAssistant assistant = new PortingAssistant();
        assistant.complete(PortingAssistant.Step.TARGET, "web");
        assistant.complete(PortingAssistant.Step.PROFILE, "standard");

        assertThrows(IllegalStateException.class, () -> assistant.reviewLint(3));
        assertEquals(Optional.of(PortingAssistant.Step.LINT_REVIEW), assistant.nextStep());
    }

    @Test
    void failedTestBuildBlocksCompletion() {
        PortingAssistant assistant = new PortingAssistant();
        assistant.complete(PortingAssistant.Step.TARGET, "web");
        assistant.complete(PortingAssistant.Step.PROFILE, "standard");
        assistant.reviewLint(0);

        assertThrows(IllegalStateException.class, () -> assistant.reportTestBuild(false));
        assertTrue(assistant.nextStep().isPresent());
        assertFalse(assistant.completedSteps().stream()
                .anyMatch(c -> c.step() == PortingAssistant.Step.TEST_BUILD));
    }
}
