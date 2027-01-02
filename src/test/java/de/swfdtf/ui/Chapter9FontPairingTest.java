package de.swfdtf.ui;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2774}: die WCAG-Stufe folgt den Reglern. */
class Chapter9FontPairingTest {

    @Test
    void sizeAndShadowSlidersUpdateTheBadge(@TempDir Path dir) {
        FontPairingTester tester = new FontPairingTester(dir);
        tester.nextBackground();
        tester.nextBackground();
        tester.nextBackground();
        assertTrue(tester.badgeText().endsWith("WCAG FAIL"), tester.badgeText());

        tester.sizeSlider().setValue(30.0f);
        tester.shadowSlider().setValue(1.0f);
        tester.refresh();

        assertTrue(tester.badgeText().endsWith("WCAG AAA"), tester.badgeText());
    }
}
