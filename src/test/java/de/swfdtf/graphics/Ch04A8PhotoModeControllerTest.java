package de.swfdtf.graphics;

import de.swfdtf.core.GameClock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link PhotoModeController} (Kapitel 4, Ziel #1781). */
class Ch04A8PhotoModeControllerTest {

    @Test
    void ch04a81781EnterFreezesRealSimulationClockAndExitRestoresPriorState() {
        GameClock clock = new GameClock();
        clock.advanceFrame(0.5);
        double before = clock.getTotalTimeSeconds();
        PhotoModeController photo = new PhotoModeController(clock);

        photo.enter();
        assertTrue(clock.isPaused());
        clock.advanceFrame(3.0);
        assertEquals(before, clock.getTotalTimeSeconds(), 0.0, "Simulationszeit darf im Fotomodus nicht laufen");

        photo.exit();
        assertFalse(clock.isPaused());
        clock.advanceFrame(0.1);
        assertTrue(clock.getTotalTimeSeconds() > before);
    }

    @Test
    void ch04a81781ExitKeepsClockPausedIfItWasPausedBeforeEntering() {
        GameClock clock = new GameClock();
        clock.setPaused(true);
        PhotoModeController photo = new PhotoModeController(clock);
        photo.enter();
        photo.exit();
        assertTrue(clock.isPaused());
    }

    @Test
    void ch04a81781OrbitPitchAndRadiusStayWithinLimits() {
        GameClock clock = new GameClock();
        PhotoModeController photo = new PhotoModeController(clock);
        photo.enter();

        photo.orbit(0.0, 10.0);
        double[] high = photo.orbitOffset();
        assertEquals(4.0 * Math.sin(PhotoModeController.MAX_PITCH), high[1], 1.0e-9);

        photo.zoom(100.0);
        double[] far = photo.orbitOffset();
        double length = Math.sqrt(far[0] * far[0] + far[1] * far[1] + far[2] * far[2]);
        assertEquals(PhotoModeController.MAX_RADIUS, length, 1.0e-9);

        photo.zoom(-100.0);
        double[] near = photo.orbitOffset();
        double nearLength = Math.sqrt(near[0] * near[0] + near[1] * near[1] + near[2] * near[2]);
        assertEquals(PhotoModeController.MIN_RADIUS, nearLength, 1.0e-9);
    }

    @Test
    void ch04a81781YawWrapsAroundAndOrbitIsIgnoredOutsidePhotoMode() {
        PhotoModeController photo = new PhotoModeController(new GameClock());
        photo.orbit(Math.PI, 0.0);
        assertEquals(4.0, photo.orbitOffset()[2], 1.0e-9, "außerhalb des Fotomodus keine Drehung");

        photo.enter();
        photo.orbit(7.0 * Math.PI, 0.0);
        double[] offset = photo.orbitOffset();
        assertEquals(-4.0, offset[2], 1.0e-9, "Gier 7π entspricht π");
        assertEquals(0.0, offset[0], 1.0e-9);
    }

    @Test
    void ch04a81781ApertureIsClampedAndThirdsGridSitsAtOneThirdAndTwoThirds() {
        PhotoModeController photo = new PhotoModeController(new GameClock());
        photo.setFStop(0.5);
        assertEquals(PhotoModeController.MIN_F_STOP, photo.fStop(), 0.0);
        photo.setFStop(50.0);
        assertEquals(PhotoModeController.MAX_F_STOP, photo.fStop(), 0.0);

        double[] grid = PhotoModeController.thirdsGrid(1920, 1080);
        assertEquals(640.0, grid[0], 1.0e-9);
        assertEquals(1280.0, grid[1], 1.0e-9);
        assertEquals(360.0, grid[2], 1.0e-9);
        assertEquals(720.0, grid[3], 1.0e-9);
    }

    @Test
    void ch04a81781CaptureUsesFullRenderResolutionWithoutHud() {
        PhotoModeController.CaptureRequest request = PhotoModeController.captureRequest(3840, 2160);
        assertEquals(3840, request.width());
        assertEquals(2160, request.height());
        assertFalse(request.hud());
        assertThrows(IllegalArgumentException.class, () -> PhotoModeController.captureRequest(0, 2160));
    }
}
