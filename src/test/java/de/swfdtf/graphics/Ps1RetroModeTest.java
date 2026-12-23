package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ps1RetroModeTest {

    @Test
    void disabledModeLeavesVerticesAndUvsUntouched() {
        Ps1RetroMode mode = new Ps1RetroMode();
        assertEquals(1.2345, mode.snapCoordinate("rock", 1.2345, 1.0), 0.0);
        assertEquals(0.2, mode.interpolateUv("rock", 0.0, 1.0, 1.0, 4.0, 0.5), 1e-12, "perspektivisch korrekt");
    }

    @Test
    void togglingOffRestoresTheOriginalResultExactly() {
        Ps1RetroMode mode = new Ps1RetroMode();
        double before = mode.interpolateUv("rock", 0.0, 1.0, 1.0, 4.0, 0.5);
        mode.setGlobalEnabled(true);
        assertEquals(1.0, mode.snapCoordinate("rock", 1.2, 1.0), 0.0);
        mode.setGlobalEnabled(false);
        assertEquals(1.2, mode.snapCoordinate("rock", 1.2, 1.0), 0.0, "rückstandslos aus");
        assertEquals(before, mode.interpolateUv("rock", 0.0, 1.0, 1.0, 4.0, 0.5), 0.0);
    }

    @Test
    void materialOverrideWinsOverTheGlobalSwitch() {
        Ps1RetroMode mode = new Ps1RetroMode();
        mode.setMaterialOverride("rock", true);
        assertTrue(mode.isEnabledFor("rock"));
        assertFalse(mode.isEnabledFor("glass"));
        assertEquals(2.0, mode.snapCoordinate("rock", 2.4, 1.0), 0.0);
        assertEquals(2.4, mode.snapCoordinate("glass", 2.4, 1.0), 0.0);

        mode.setGlobalEnabled(true);
        mode.setMaterialOverride("glass", false);
        assertFalse(mode.isEnabledFor("glass"));
        mode.setMaterialOverride("glass", null);
        assertTrue(mode.isEnabledFor("glass"), "entfernte Übersteuerung fällt auf global zurück");
    }

    @Test
    void affineModeIgnoresPerspectiveDivision() {
        Ps1RetroMode mode = new Ps1RetroMode();
        mode.setGlobalEnabled(true);
        assertEquals(0.5, mode.interpolateUv("rock", 0.0, 1.0, 1.0, 4.0, 0.5), 1e-12);
    }

    @Test
    void nonPositiveStepIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Ps1RetroMode().snapCoordinate("m", 1.0, 0.0));
    }
}
