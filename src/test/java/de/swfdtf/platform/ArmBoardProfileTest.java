package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Qualitätswahl für Einplatinenrechner ({@code #5533}) rein rechnerisch. Die 60-FPS-Messung auf einem
 * Raspberry Pi 5 ist damit nicht belegt.
 */
class ArmBoardProfileTest {

    @Test
    void gles31BoardGetsSixtyHertzAtFullScale() {
        var quality = ArmBoardProfile.select("linux-arm64", "OpenGL ES 3.1 Mesa 24.2.8").orElseThrow();
        assertEquals(60, quality.targetFps());
        assertEquals(1.0f, quality.renderScale());
        assertTrue(quality.gles31());
    }

    @Test
    void boardWithoutGles31FallsBackToThirtyHertz() {
        var quality = ArmBoardProfile.select("linux-arm64", "OpenGL ES 2.0 Mesa").orElseThrow();
        assertEquals(30, quality.targetFps());
        assertFalse(quality.gles31());
        assertEquals(ArmBoardProfile.select("linux-arm64", null).orElseThrow(), quality);
    }

    @Test
    void nonBoardPlatformsGetNoProfile() {
        assertFalse(ArmBoardProfile.select("linux-x64", "OpenGL ES 3.1 Mesa").isPresent());
        assertFalse(ArmBoardProfile.select("macos-arm64", "OpenGL ES 3.1").isPresent());
    }
}
