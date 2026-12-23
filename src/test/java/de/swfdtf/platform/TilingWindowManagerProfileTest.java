package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5590} nur teilweise: Erkennung und Mindestgrößen-Klemme für Sway und i3 sind getestet; das
 * Öffnen zweier Studio-Fenster unter einer echten Sway-Sitzung ist nicht belegt.
 */
class TilingWindowManagerProfileTest {

    @Test
    void swayIsDetectedFromSocketVariable() {
        Optional<TilingWindowManagerProfile.Profile> profile =
                TilingWindowManagerProfile.detect(Map.of("SWAYSOCK", "/run/user/1000/sway-ipc.sock"));

        assertEquals(Optional.of(TilingWindowManagerProfile.SWAY), profile);
        assertFalse(profile.get().focusFollowsMouse());
    }

    @Test
    void i3IsDetectedAndFollowsMouseFocus() {
        Optional<TilingWindowManagerProfile.Profile> profile =
                TilingWindowManagerProfile.detect(Map.of("I3SOCK", "/run/user/1000/i3.sock"));

        assertEquals("i3", profile.orElseThrow().name());
        assertTrue(profile.get().focusFollowsMouse());
    }

    @Test
    void otherEnvironmentsDetectNothing() {
        assertTrue(TilingWindowManagerProfile.detect(Map.of("HOME", "/home/user")).isEmpty());
    }

    @Test
    void requestedSizeIsClampedToMinimumWithoutShrinking() {
        TilingWindowManagerProfile.Profile sway = TilingWindowManagerProfile.SWAY;

        assertEquals(800, sway.clampWidth(300));
        assertEquals(600, sway.clampHeight(200));
        assertEquals(1280, sway.clampWidth(1280));
        assertEquals(720, sway.clampHeight(720));
    }
}
