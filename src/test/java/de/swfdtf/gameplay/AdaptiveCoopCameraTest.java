package de.swfdtf.gameplay;

import de.swfdtf.tools.CoopGateStarter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link AdaptiveCoopCamera} ({@code #3064}, {@code COOP_LOCAL_ONLINE}):
 * gemeinsames Herauszoomen naher Koop-Spieler, weicher Auto-Split-Übergang und flackerfreie Hysterese
 * an der Grenzdistanz.
 */
class AdaptiveCoopCameraTest {

    @Test
    void sharedCameraZoomsOutSmoothlyAndTransitionsSoftlyIntoSplitscreen() {
        CoopSplitScreenDirector director = new CoopSplitScreenDirector(1920, 1080);
        AdaptiveCoopCamera.Config config = new AdaptiveCoopCamera.Config(150.0, 450.0, 600.0, 0.5, 1.0, 0.4);
        AdaptiveCoopCamera camera = new AdaptiveCoopCamera(director, config);

        // Nahe Spieler -> voller Zoom, Shared-Modus
        AdaptiveCoopCamera.FrameState close = camera.update(100.0, 500.0, 200.0, 500.0, 0.016);
        assertEquals(AdaptiveCoopCamera.Mode.SHARED, close.mode());
        assertEquals(1.0, close.sharedZoom(), 1e-9);
        assertEquals(0.0, close.splitWeight(), 1e-9);
        assertEquals(150.0, close.sharedX(), 1e-9);

        // Mittlere Distanz -> herausgezoomt, noch Shared
        AdaptiveCoopCamera.FrameState mid = camera.update(100.0, 500.0, 475.0, 500.0, 0.016);
        assertEquals(AdaptiveCoopCamera.Mode.SHARED, mid.mode());
        assertTrue(mid.sharedZoom() < close.sharedZoom() && mid.sharedZoom() > config.minZoom());
        assertEquals(0.0, mid.splitWeight(), 1e-9);

        // Ab Eintrittsschwelle -> weicher Übergang in den Splitscreen (nicht sprunghaft)
        AdaptiveCoopCamera.FrameState enter = camera.update(0.0, 500.0, 650.0, 500.0, 0.1);
        assertEquals(AdaptiveCoopCamera.Mode.SPLITSCREEN, enter.mode());
        assertEquals(0.25, enter.splitWeight(), 1e-9);
        assertTrue(enter.blendFactor() > 0.0 && enter.blendFactor() < 1.0);

        AdaptiveCoopCamera.FrameState settled = camera.update(0.0, 500.0, 650.0, 500.0, 0.5);
        assertEquals(1.0, settled.splitWeight(), 1e-9);
        assertEquals(1.0, settled.blendFactor(), 1e-9);
        assertEquals(1, settled.modeSwitchCount());
    }

    @Test
    void hysteresisBandPreventsFlickeringBetweenSharedAndSplitscreenAtBoundary() {
        CoopSplitScreenDirector director = new CoopSplitScreenDirector(1920, 1080);
        AdaptiveCoopCamera.Config config = new AdaptiveCoopCamera.Config(180.0, 480.0, 600.0, 0.55, 1.0, 0.35);
        AdaptiveCoopCamera camera = new AdaptiveCoopCamera(director, config);

        // 1. Im SHARED-Modus: Oszillation im Hystereseband (490..595) löst keinen Wechsel aus
        for (int i = 0; i < 100; i++) {
            double dist = (i % 2 == 0) ? 595.0 : 490.0;
            AdaptiveCoopCamera.FrameState frame = camera.update(0.0, 500.0, dist, 500.0, 1.0 / 60.0);
            assertEquals(AdaptiveCoopCamera.Mode.SHARED, frame.mode());
        }
        assertEquals(0, camera.modeSwitchCount());

        // 2. Einmaliges Überschreiten von 600 wechselt in SPLITSCREEN
        camera.update(0.0, 500.0, 605.0, 500.0, 1.0 / 60.0);
        assertEquals(AdaptiveCoopCamera.Mode.SPLITSCREEN, camera.mode());
        assertEquals(1, camera.modeSwitchCount());

        // 3. Oszillation an der Grenzdistanz (485..610) bleibt stabil im SPLITSCREEN ohne Flackern
        for (int i = 0; i < 200; i++) {
            double dist = (i % 2 == 0) ? 485.0 : 610.0;
            AdaptiveCoopCamera.FrameState frame = camera.update(0.0, 500.0, dist, 500.0, 1.0 / 60.0);
            assertEquals(AdaptiveCoopCamera.Mode.SPLITSCREEN, frame.mode());
        }
        assertEquals(1, camera.modeSwitchCount(), "Hysterese muss Flackern an der Grenzdistanz verhindern");

        // 4. Erst unterhalb splitExitDistance (480) erfolgt der Rückwechsel in SHARED
        camera.update(0.0, 500.0, 475.0, 500.0, 1.0 / 60.0);
        assertEquals(AdaptiveCoopCamera.Mode.SHARED, camera.mode());
        assertEquals(2, camera.modeSwitchCount());
    }

    @Test
    void coopGateStarterSessionDrivesAdaptiveCamera() {
        CoopGateStarter.Session session = new CoopGateStarter.Session(CoopGateStarter.Mode.LOCAL_SPLITSCREEN);
        // Startabstand ist 1000 px -> Splitscreen
        assertEquals(AdaptiveCoopCamera.Mode.SPLITSCREEN, session.adaptiveCamera().mode());
        session.advanceTicks(30);
        assertTrue(session.adaptiveCamera().splitWeight() > 0.0);
        assertTrue(session.viewportsNonOverlapping());
    }
}
