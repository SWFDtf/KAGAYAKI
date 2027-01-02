package de.swfdtf.gameplay;

import de.swfdtf.tools.DetectiveBoardStarter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link AlibiTimelineValidator} ({@code #3059}, {@code DETECTIVE_BOARD}):
 * visuelle Zeitachse von 08:00 bis 24:00 Uhr, automatische Hervorhebung zeitlicher Überschneidungen und
 * Erkennung widersprüchlicher Ortsangaben derselben Person zur selben Minute.
 */
class AlibiTimelineValidatorTest {

    @Test
    void enforces0800To2400AxisAndComputesNormalizedPositions() {
        assertEquals(480, AlibiTimelineValidator.parseMinute("08:00"));
        assertEquals(960, AlibiTimelineValidator.parseMinute("16:00"));
        assertEquals(1440, AlibiTimelineValidator.parseMinute("24:00"));
        assertEquals(0.0, AlibiTimelineValidator.normalizedPosition(480), 1e-9);
        assertEquals(0.5, AlibiTimelineValidator.normalizedPosition(960), 1e-9);
        assertEquals(1.0, AlibiTimelineValidator.normalizedPosition(1440), 1e-9);
        assertEquals("08:00", AlibiTimelineValidator.formatMinute(480));
        assertEquals("24:00", AlibiTimelineValidator.formatMinute(1440));

        assertThrows(IllegalArgumentException.class, () -> AlibiTimelineValidator.parseMinute("07:59"));
        assertThrows(IllegalArgumentException.class, () -> AlibiTimelineValidator.parseMinute("24:01"));
    }

    @Test
    void detectsContradictingLocationsOfSamePersonAtExactSameMinute() {
        AlibiTimelineValidator validator = new AlibiTimelineValidator();
        // Dieselbe Person zur exakt selben Minute (14:30) an zwei verschiedenen Orten
        validator.addEntry(AlibiTimelineValidator.AlibiEntry.of(
                "s1", "Butler Arthur", "Vorratskammer", "10:00", "14:30", "Verhör"));
        validator.addEntry(AlibiTimelineValidator.AlibiEntry.of(
                "s2", "Butler Arthur", "Bibliothek", "14:30", "18:00", "Zeugin"));
        // Übereinstimmende Überschneidung derselben Person (kein Widerspruch, aber Highlight)
        validator.addEntry(AlibiTimelineValidator.AlibiEntry.of(
                "s3", "Köchin Marta", "Küche", "11:00", "15:00", "Verhör"));
        validator.addEntry(AlibiTimelineValidator.AlibiEntry.of(
                "s4", "Köchin Marta", "Küche", "13:00", "16:00", "Lieferant"));
        // Andere Person zur selben Zeit an anderem Ort (kein Konflikt)
        validator.addEntry(AlibiTimelineValidator.AlibiEntry.of(
                "s5", "Gärtner Henrik", "Garten", "14:30", "14:30", "Gartenlog"));

        AlibiTimelineValidator.ValidationReport report = validator.validate();
        assertTrue(report.hasContradictions());
        assertEquals(2, report.overlaps().size(), "Genau zwei Überschneidungen derselben Person erwartet");
        assertEquals(1, report.contradictions().size(), "Genau ein Ortswiderspruch erwartet");

        AlibiTimelineValidator.TimelineOverlap conflict = report.contradictions().get(0);
        assertEquals("Butler Arthur", conflict.first().person());
        assertEquals("14:30-14:30", conflict.formattedInterval());
        assertTrue(conflict.contradiction());

        assertEquals(1, report.contradictionsFor("butler arthur").size());
        assertTrue(report.contradictionsFor("Köchin Marta").isEmpty());
        assertTrue(report.contradictionsFor("Gärtner Henrik").isEmpty());

        // Visuelle Hervorhebungen enthalten Konflikt- und Nicht-Konflikt-Spannen mit normierten Koordinaten
        assertEquals(2, report.highlights().size());
        AlibiTimelineValidator.TimelineHighlight conflictHighlight = report.highlights().stream()
                .filter(AlibiTimelineValidator.TimelineHighlight::contradiction)
                .findFirst()
                .orElseThrow();
        double expectedRatio = (14 * 60 + 30 - 8 * 60) / (16.0 * 60.0);
        assertEquals(expectedRatio, conflictHighlight.startRatio(), 1e-9);
        assertEquals(expectedRatio, conflictHighlight.endRatio(), 1e-9);
        assertTrue(conflictHighlight.entryIds().contains("s1"));
        assertTrue(conflictHighlight.entryIds().contains("s2"));
    }

    @Test
    void validatesDetectiveBoardStarterCaseAndFlagsOnlyCulpritContradiction() {
        AlibiTimelineValidator validator = DetectiveBoardStarter.createAlibiValidator();
        AlibiTimelineValidator.ValidationReport report = validator.validate();

        assertTrue(report.hasContradictions());
        assertEquals(1, report.contradictions().size());
        assertEquals(DetectiveBoardStarter.CULPRIT, report.contradictions().get(0).first().person());
        assertEquals("10:00-20:00", report.contradictions().get(0).formattedInterval());
        assertFalse(report.contradictionsFor("butler").isEmpty());
        assertTrue(report.contradictionsFor("gardener").isEmpty());
        assertTrue(report.contradictionsFor("cook").isEmpty());
    }
}
