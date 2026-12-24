package de.swfdtf.ui;

import de.swfdtf.graphics.ColorBlindnessFilter;
import de.swfdtf.state.PreferencesState;

import java.util.Locale;

/**
 * Schaltet die Daltonisierungs-Korrektur ({@code #1834}) zur Laufzeit. Ein eigener Filter (Identität ohne gewählte
 * Farbfehlsichtigkeit) hängt an der 2D-Pipeline; die Einstellungen stellen ihn um.
 */
final class ColorVisionSupport {

    private final ColorBlindnessFilter filter = new ColorBlindnessFilter();

    ColorBlindnessFilter filter() {
        return filter;
    }

    void apply(PreferencesState prefs) {
        boolean active = !"none".equals(prefs.getColorVision());
        filter.setMode(active
                ? ColorBlindnessFilter.AccessibilityMode.valueOf(prefs.getColorVision().toUpperCase(Locale.ROOT))
                : ColorBlindnessFilter.AccessibilityMode.NONE);
        filter.setCorrection(active);
    }
}
