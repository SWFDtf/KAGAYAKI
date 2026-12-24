package de.swfdtf.ui;

import de.swfdtf.graphics.ColorBlindnessFilter;
import de.swfdtf.state.PreferencesState;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1834}: LMS-Simulation bestätigt für alle Statusfarben paarweise DeltaE (CIEDE2000) >= 25. */
class StatusPaletteTest {

    private static final ColorBlindnessFilter.AccessibilityMode[] TYPES = {
        ColorBlindnessFilter.AccessibilityMode.PROTANOPIA,
        ColorBlindnessFilter.AccessibilityMode.DEUTERANOPIA,
        ColorBlindnessFilter.AccessibilityMode.TRITANOPIA
    };

    @Test
    void deltaEImplementationMatchesSharmaReference() {
        assertEquals(2.0425, ColorScience.deltaE2000(
                new double[]{50, 2.6772, -79.7751}, new double[]{50, 0, -82.7485}), 1e-4);
        assertEquals(27.1492, ColorScience.deltaE2000(
                new double[]{50, 2.5, 0}, new double[]{73, 25, -18}), 1e-4);
    }

    @Test
    void replacementPalettesStayDistinctForEveryStatusPair() {
        StatusPalette.Status[] all = StatusPalette.Status.values();
        for (int type = 0; type < TYPES.length; type++) {
            StatusPalette palette = StatusPalette.forMode(TYPES[type]);
            double min = Double.MAX_VALUE;
            for (int i = 0; i < all.length; i++) {
                for (int j = i + 1; j < all.length; j++) {
                    double[] a = ColorScience.linear(palette.color(all[i]));
                    double[] b = ColorScience.linear(palette.color(all[j]));
                    double lms = ColorScience.deltaE2000(ColorScience.lab(ColorScience.simulateLms(a, type)),
                            ColorScience.lab(ColorScience.simulateLms(b, type)));
                    double machado = ColorScience.deltaE2000(ColorScience.lab(ColorScience.simulateMachado(a, type)),
                            ColorScience.lab(ColorScience.simulateMachado(b, type)));
                    assertTrue(lms >= 25 && machado >= 25,
                            TYPES[type] + " " + all[i] + "/" + all[j] + ": LMS " + lms + ", Machado " + machado);
                    min = Math.min(min, Math.min(lms, machado));
                }
                assertTrue(ColorScience.contrast(palette.color(all[i]), ThemePalette.CANVAS_BG) >= 3.0,
                        TYPES[type] + " Kontrast " + all[i]);
            }
            System.out.println("#1834 " + TYPES[type] + " min DeltaE2000 = " + min);
        }
    }

    @Test
    void symbolsAreRedundantAndBadgeFollowsThePalette() {
        Set<String> shapes = new HashSet<>();
        for (StatusPalette.Status status : StatusPalette.Status.values()) {
            assertTrue(shapes.add(String.join("\n", status.symbolRows())), "Form doppelt: " + status);
        }
        StatusBadge badge = new StatusBadge(StatusPalette.Status.ERROR);
        assertEquals(ThemePalette.ERROR, badge.colorHex());
        badge.setAccessibilityMode(ColorBlindnessFilter.AccessibilityMode.DEUTERANOPIA);
        assertNotEquals(ThemePalette.ERROR, badge.colorHex());
    }

    @Test
    void chosenColorVisionSwitchesTheRuntimeFilterToCorrection() {
        PreferencesState prefs = new PreferencesState();
        ColorVisionSupport support = new ColorVisionSupport();
        support.apply(prefs);
        assertEquals(ColorBlindnessFilter.AccessibilityMode.NONE, support.filter().getMode());
        prefs.setColorVision("deuteranopia");
        support.apply(prefs);
        assertEquals(ColorBlindnessFilter.daltonizationMatrix(TYPES[1], 1.0f), support.filter().buildMatrix());
    }

    @Test
    void daltonizationShiftsLostContrastIntoVisibleChannels() {
        for (int type = 0; type < TYPES.length; type++) {
            ColorBlindnessFilter filter = new ColorBlindnessFilter(TYPES[type], 1.0f);
            filter.setCorrection(true);
            float[] m = filter.buildMatrix().toFloatArray();
            assertNotEquals(ColorBlindnessFilter.forMode(TYPES[type], 1.0f), filter.buildMatrix());
            float identityDistance = 0;
            for (int i = 0; i < 16; i++) {
                identityDistance += Math.abs(m[i] - (i % 5 == 0 ? 1 : 0));
            }
            assertTrue(identityDistance > 0.2f);
        }
        // Grau bleibt grau: der Simulationsfehler eines Grautons ist null.
        float[] gray = ColorBlindnessFilter.daltonizationMatrix(TYPES[0], 1.0f)
                .applyPremultiplied(0.5f, 0.5f, 0.5f, 1.0f);
        assertEquals(0.5f, gray[0], 1e-3f);
        assertEquals(0.5f, gray[1], 1e-3f);
        assertEquals(0.5f, gray[2], 1e-3f);
    }
}
