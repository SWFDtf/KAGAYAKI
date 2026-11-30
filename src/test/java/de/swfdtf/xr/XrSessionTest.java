package de.swfdtf.xr;

import de.swfdtf.core.BlockingLoopFrameDriver;
import de.swfdtf.core.HostCallbackFrameDriver;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sitzungszustandsautomat von {@link XrSession} über den {@link de.swfdtf.core.FrameDriver} gegen die
 * headless Referenz-Laufzeit {@link SimulatedXrRuntime} ({@code #6023}).
 */
class XrSessionTest {

    private static final List<StereoMesh> SCENE = List.of(
            new StereoMesh(1, new float[] {-0.5f, 1.2f, -2f, 0.5f, 1.2f, -2f, 0f, 2f, -2f}),
            new StereoMesh(2, new float[] {-3f, 0f, -6f, 3f, 0f, -6f, 0f, 3f, -6f}));

    @Test
    void testSceneRunsThroughAllRegularSessionStatesWithoutErrors() {
        SimulatedXrRuntime runtime = new SimulatedXrRuntime();
        HeadlessStereoBackend backend = new HeadlessStereoBackend(true, true);
        StereoRenderer stereo = new StereoRenderer(backend, StereoMode.MULTIVIEW);
        XrSession[] holder = new XrSession[1];
        XrSession session = new XrSession(runtime, "KAGAYAKI XR-Testszene", (frame, views, image) -> {
            assertEquals(2, views.size());
            assertTrue(image >= 0 && image < 3);
            stereo.renderStereo(SCENE, views, 0.05f, 100f);
            if (frame == 59) {
                holder[0].requestExit();
            }
        });
        holder[0] = session;
        AtomicLong clock = new AtomicLong();
        BlockingLoopFrameDriver driver = new BlockingLoopFrameDriver(
                () -> clock.addAndGet(SimulatedXrRuntime.FRAME_PERIOD_NANOS), nanos -> { }, 0);

        session.run(driver);

        assertEquals(List.of(XrSessionState.IDLE, XrSessionState.READY, XrSessionState.SYNCHRONIZED,
                XrSessionState.VISIBLE, XrSessionState.FOCUSED, XrSessionState.VISIBLE,
                XrSessionState.SYNCHRONIZED, XrSessionState.STOPPING, XrSessionState.IDLE,
                XrSessionState.EXITING), session.stateHistory());
        assertEquals(0, runtime.errorCount(), "OpenXR-Aufruffehler");
        assertFalse(runtime.hasLiveHandles(), "Instanz/Sitzung/Swapchain nicht abgebaut");
        assertTrue(session.ended());
        assertFalse(session.lost());
        assertTrue(session.renderedFrames() >= 60, "gerenderte Frames: " + session.renderedFrames());
        assertTrue(session.submittedFrames() > session.renderedFrames(), "auch unsichtbare Frames abgeben");
        assertEquals(session.renderedFrames(), backend.passes());
        assertFalse(driver.isRunning());
        assertEquals(2, session.system().viewCount());
    }

    @Test
    void sessionLossEndsDriverAndReleasesHandles() {
        SimulatedXrRuntime runtime = new SimulatedXrRuntime();
        runtime.scheduleSessionLoss(20);
        XrSession session = new XrSession(runtime, "Verlust", (frame, views, image) -> { });
        session.run(new BlockingLoopFrameDriver(() -> 0L, nanos -> { }, 0));

        assertEquals(XrSessionState.LOSS_PENDING, session.state());
        assertTrue(session.lost());
        assertEquals(0, runtime.errorCount());
        assertFalse(runtime.hasLiveHandles());
    }

    @Test
    void allOpenXrSessionStatesAreCoveredByTheTwoScenarios() {
        Set<XrSessionState> seen = EnumSet.noneOf(XrSessionState.class);
        SimulatedXrRuntime regular = new SimulatedXrRuntime();
        XrSession[] holder = new XrSession[1];
        holder[0] = new XrSession(regular, "a", (frame, views, image) -> holder[0].requestExit());
        holder[0].run(new BlockingLoopFrameDriver(() -> 0L, nanos -> { }, 0));
        seen.addAll(holder[0].stateHistory());
        SimulatedXrRuntime losing = new SimulatedXrRuntime();
        losing.scheduleSessionLoss(5);
        XrSession lost = new XrSession(losing, "b", (frame, views, image) -> { });
        lost.run(new BlockingLoopFrameDriver(() -> 0L, nanos -> { }, 0));
        seen.addAll(lost.stateHistory());
        assertEquals(EnumSet.complementOf(EnumSet.of(XrSessionState.UNKNOWN)), seen);
        assertEquals(0, regular.errorCount() + losing.errorCount());
    }

    @Test
    void hostDrivenFramesAdvanceTheSameStateMachine() {
        SimulatedXrRuntime runtime = new SimulatedXrRuntime();
        XrSession[] holder = new XrSession[1];
        holder[0] = new XrSession(runtime, "host", (frame, views, image) -> {
            if (frame == 9) {
                holder[0].requestExit();
            }
        });
        HostCallbackFrameDriver host = new HostCallbackFrameDriver();
        holder[0].run(host);
        int frames = 0;
        while (host.onDisplayLink(frames / 90.0)) {
            frames++;
            assertTrue(frames < 1000, "Sitzung endet nicht");
        }
        assertEquals(XrSessionState.EXITING, holder[0].state());
        assertTrue(holder[0].renderedFrames() >= 10);
        assertFalse(host.isRunning());
        assertEquals(0, runtime.errorCount());
    }

    @Test
    void simulatorReportsCallOrderViolations() {
        SimulatedXrRuntime runtime = new SimulatedXrRuntime();
        long instance = runtime.createInstance("x", List.of());
        long session = runtime.createSession(instance, runtime.getSystem(instance).systemId());
        XrException notReady = assertThrows(XrException.class, () -> runtime.beginSession(session));
        assertEquals("XR_ERROR_SESSION_NOT_READY", notReady.result());
        runtime.pollEvent(session);
        runtime.pollEvent(session);
        runtime.beginSession(session);
        assertEquals("XR_ERROR_CALL_ORDER_INVALID",
                assertThrows(XrException.class, () -> runtime.beginFrame(session)).result());
        assertEquals("XR_ERROR_SESSION_NOT_STOPPING",
                assertThrows(XrException.class, () -> runtime.endSession(session)).result());
        assertEquals("XR_ERROR_EXTENSION_NOT_PRESENT", assertThrows(XrException.class,
                () -> new SimulatedXrRuntime().createInstance("y", List.of("XR_FB_unknown"))).result());
        assertEquals(3, runtime.errorCount());
    }
}
