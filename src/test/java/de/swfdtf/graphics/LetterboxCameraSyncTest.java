package de.swfdtf.graphics;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LetterboxCameraSyncTest {

    private static final float LOGICAL_W = LetterboxCameraSync.LOGICAL_WIDTH;
    private static final float LOGICAL_H = LetterboxCameraSync.LOGICAL_HEIGHT;

    @Test
    void cinemascopeBarsGiveTwoPointThreeNineToOne() {
        float bar = LetterboxCameraSync.CINEMASCOPE_BAR_HEIGHT;
        double visibleRatio = LOGICAL_W / (LOGICAL_H - 2.0 * bar);
        assertEquals(LetterboxCameraSync.CINEMASCOPE_RATIO, visibleRatio, 0.001);
    }

    @Test
    void textBoxAndSkipButtonNeverOverlapAnimatedBarsDuringAShot() {
        CinematicLetterboxController letterbox = new CinematicLetterboxController();
        CameraDirectorPresets camera = new CameraDirectorPresets();
        LetterboxCameraSync sync = new LetterboxCameraSync(letterbox, camera);
        sync.startShot(new CameraDirectorPresets.CameraState(120.0f, 40.0f, 1.6f, 0.0f), 0.5);

        int frames = 0;
        boolean sawAnimation = false;
        for (int frame = 0; frame < 120; frame++) {
            sync.update(1.0 / 60.0);
            frames++;
            Rect2f top = letterbox.getTopBarRect(LOGICAL_W);
            Rect2f bottom = letterbox.getBottomBarRect(LOGICAL_W, LOGICAL_H);
            Rect2f textBox = sync.textBoxRect(260.0f);
            Rect2f skip = sync.skipButtonRect(96.0f);
            assertFalse(textBox.intersects(top), "Textbox überlappt oberen Balken in Frame " + frame);
            assertFalse(textBox.intersects(bottom), "Textbox überlappt unteren Balken in Frame " + frame);
            assertFalse(skip.intersects(top), "Skip-Button überlappt oberen Balken in Frame " + frame);
            assertFalse(skip.intersects(bottom), "Skip-Button überlappt unteren Balken in Frame " + frame);
            if (letterbox.getCurrentBarHeight() > 0.0f && letterbox.getCurrentBarHeight()
                    < LetterboxCameraSync.CINEMASCOPE_BAR_HEIGHT) {
                sawAnimation = true;
            }
        }
        assertEquals(120, frames);
        assertTrue(sawAnimation, "Balken müssen während des Shots tatsächlich animiert werden");
        assertEquals(LetterboxCameraSync.CINEMASCOPE_BAR_HEIGHT, letterbox.getCurrentBarHeight(), 0.01f);
    }

    @Test
    void cameraAndBarsShareTheSameTransitionDuration() {
        CinematicLetterboxController letterbox = new CinematicLetterboxController();
        CameraDirectorPresets camera = new CameraDirectorPresets();
        LetterboxCameraSync sync = new LetterboxCameraSync(letterbox, camera);
        sync.startShot(new CameraDirectorPresets.CameraState(0.0f, 0.0f, 2.0f, 0.0f), 1.0);
        sync.update(0.5);
        assertTrue(camera.isTransitioning(), "Kamera läuft nach halber Dauer noch");
        assertTrue(letterbox.isActive(), "Balken laufen nach halber Dauer noch");
        sync.update(0.5);
        assertFalse(camera.isTransitioning(), "Kamera ist nach voller Dauer fertig");
        assertEquals(LetterboxCameraSync.CINEMASCOPE_BAR_HEIGHT, letterbox.getCurrentBarHeight(), 0.01f);
    }

    @Test
    void negativeDurationIsRejected() {
        LetterboxCameraSync sync = new LetterboxCameraSync(new CinematicLetterboxController(),
                new CameraDirectorPresets());
        assertThrows(IllegalArgumentException.class,
                () -> sync.startShot(new CameraDirectorPresets.CameraState(0, 0, 1, 0), -1.0));
    }
}
