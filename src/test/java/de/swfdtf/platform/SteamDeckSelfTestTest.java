package de.swfdtf.platform;

import de.swfdtf.platform.SteamDeckSelfTest.Measurements;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5568}: der Selbsttest liefert einen Bericht mit Bestanden/Nicht-bestanden je Kriterium. Die
 * Messung am echten Steam Deck ist damit nicht belegt.
 */
class SteamDeckSelfTestTest {

    private static final Measurements DECK_OK = new Measurements(1280, 800, 1.25f, true, true);

    @Test
    void conformingMeasurementsPassEveryCriterion() {
        var report = SteamDeckSelfTest.evaluate(DECK_OK);
        assertTrue(report.passed());
        assertEquals(4, report.results().size());
        assertTrue(report.toText().endsWith("Ergebnis: 4/4 bestanden"));
    }

    @Test
    void reportNamesEachFailingCriterionSeparately() {
        var report = SteamDeckSelfTest.evaluate(new Measurements(1920, 1080, 1.0f, false, true));
        assertFalse(report.passed());
        assertFalse(report.results().get(0).passed(), "Auflösung");
        assertFalse(report.results().get(1).passed(), "Textgröße");
        assertFalse(report.results().get(2).passed(), "Vollbild");
        assertTrue(report.results().get(3).passed(), "Standardsteuerung");
        assertTrue(report.toText().contains("[NICHT BESTANDEN] Auflösung: Soll 1280x800, Ist 1920x1080"));
        assertTrue(report.toText().endsWith("Ergebnis: 1/4 bestanden"));
    }

    @Test
    void fontScaleBelowProfileFailsTextCriterion() {
        var report = SteamDeckSelfTest.evaluate(new Measurements(1280, 800, 1.2f, true, true));
        assertFalse(report.results().get(1).passed());
    }

    @Test
    void unmappedControlsFailControlCriterion() {
        var report = SteamDeckSelfTest.evaluate(new Measurements(1280, 800, 1.25f, true, false));
        assertFalse(report.results().get(3).passed());
        assertFalse(report.passed());
    }
}
