package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/** Fehler aus dem Gegenlesen von Kapitel 9. */
class Chapter9ReviewFixesGraphicsTest {

    @Test
    void zeroWidthWordBeforeAnOversizedWordTerminates() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> OptimalParagraphBreaker.justify(
                "\u200B Donaudampfschifffahrt", 5, s -> s.equals("\u200B") ? 0 : s.length(),
                new OptimalParagraphBreaker.Justification(0.8, 1.3, 0.02)));
    }
}
