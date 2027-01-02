package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link DisplayScaleTracker} ({@code #5430}) mit simulierten Monitorwechseln 1x ↔ 2x.
 */
class DisplayScaleTrackerTest {

    @Test
    void movingBetween1xAnd2xMonitorRescalesEverythingWithinOneFrame() {
        DisplayScaleTracker tracker = new DisplayScaleTracker(1280, 720, 1.0f, 16);
        List<String> events = new ArrayList<>();
        tracker.addListener((previous, current) -> events.add(previous.scale() + "->" + current.scale() + " fb="
                + current.framebufferWidth() + "x" + current.framebufferHeight() + " ui=" + current.uiScale()
                + " font=" + current.fontRasterPixels()));
        DisplayScaleTracker.State frame1 = tracker.beginFrame();
        assertEquals(1280, frame1.framebufferWidth());
        assertEquals(16, frame1.fontRasterPixels());
        assertTrue(events.isEmpty());

        // Fenster wandert auf den Retina-Monitor: GLFW-Callback zwischen zwei Frames.
        tracker.onContentScaleChanged(2.0f, 2.0f);
        DisplayScaleTracker.State frame2 = tracker.beginFrame();
        assertEquals(2.0f, frame2.scale());
        assertEquals(2560, frame2.framebufferWidth());
        assertEquals(1440, frame2.framebufferHeight());
        assertEquals(32, frame2.fontRasterPixels(), "Glyphen werden in 2x neu gerastert, nicht hochskaliert");
        assertEquals(2.0f, frame2.uiScale());
        assertTrue(frame2.pixelExact(), "Framebuffer 1:1 auf physische Pixel => keine Unschärfe");
        assertEquals(1, tracker.lastChangeLatencyFrames(), "Umstellung im ersten Frame nach dem Callback");
        assertEquals(List.of("1.0->2.0 fb=2560x1440 ui=2.0 font=32"), events);

        // Rückweg auf den Standardmonitor.
        tracker.onContentScaleChanged(1.0f, 1.0f);
        DisplayScaleTracker.State frame3 = tracker.beginFrame();
        assertEquals(1280, frame3.framebufferWidth());
        assertEquals(16, frame3.fontRasterPixels());
        assertTrue(frame3.pixelExact());
        assertEquals(2, events.size());
        assertEquals(2, frame3.generation());
    }

    @Test
    void unchangedOrJitteringScaleDoesNotTriggerListeners() {
        DisplayScaleTracker tracker = new DisplayScaleTracker(800, 600, 2.0f, 12);
        int[] calls = {0};
        tracker.addListener((p, c) -> calls[0]++);
        DisplayScaleTracker.State first = tracker.beginFrame();
        tracker.onContentScaleChanged(2.0f, 2.0f);
        tracker.onContentScaleChanged(2.004f, 2.004f);
        assertSame(first, tracker.beginFrame());
        assertEquals(0, calls[0]);
    }

    @Test
    void severalCallbacksInOneFrameAreCoalescedAndMaxAxisWins() {
        DisplayScaleTracker tracker = new DisplayScaleTracker(1000, 500, 1.0f, 10);
        int[] calls = {0};
        tracker.addListener((p, c) -> calls[0]++);
        tracker.beginFrame();
        tracker.onContentScaleChanged(1.5f, 1.25f);
        tracker.onContentScaleChanged(2.0f, 1.75f);
        DisplayScaleTracker.State state = tracker.beginFrame();
        assertEquals(1, calls[0]);
        assertEquals(2.0f, state.scale());
        assertEquals(2000, state.framebufferWidth());
        assertEquals(1000, state.framebufferHeight());
    }

    @Test
    void fractionalScalesStayPixelExactAndResizeKeepsScale() {
        DisplayScaleTracker tracker = new DisplayScaleTracker(1280, 720, 1.0f, 16);
        tracker.onContentScaleChanged(1.25f, 1.25f);
        tracker.onWindowSizeChanged(1001, 333);
        DisplayScaleTracker.State state = tracker.beginFrame();
        assertEquals(Math.round(1001 * 1.25f), state.framebufferWidth());
        assertEquals(Math.round(333 * 1.25f), state.framebufferHeight());
        assertEquals(20, state.fontRasterPixels());
        assertTrue(state.pixelExact());
        assertEquals(state, tracker.state());
    }

    @Test
    void rejectsInvalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new DisplayScaleTracker(0, 10, 1f, 10));
        DisplayScaleTracker tracker = new DisplayScaleTracker(10, 10, 1f, 10);
        tracker.onContentScaleChanged(0f, Float.NaN);
        assertEquals(0, tracker.beginFrame().generation());
    }

    @Test
    void concurrentScaleCallbacksAlwaysYieldPixelExactStates() throws InterruptedException {
        DisplayScaleTracker tracker = new DisplayScaleTracker(1280, 720, 1.0f, 16);
        AtomicBoolean done = new AtomicBoolean(false);
        CountDownLatch started = new CountDownLatch(1);
        Thread callbackThread = new Thread(() -> {
            started.countDown();
            for (int i = 0; i < 500; i++) {
                float s = (i % 2 == 0) ? 2.0f : 1.0f;
                tracker.onContentScaleChanged(s, s);
            }
            done.set(true);
        }, "scale-callback-test");
        callbackThread.start();
        started.await();
        while (!done.get()) {
            DisplayScaleTracker.State current = tracker.beginFrame();
            assertTrue(current.pixelExact());
            assertEquals(Math.max(1, Math.round(16 * current.scale())), current.fontRasterPixels());
        }
        callbackThread.join();
        assertTrue(tracker.beginFrame().pixelExact());
    }
}
