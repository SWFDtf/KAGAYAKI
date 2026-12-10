package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4648}: Ein injizierter TDR-Fehler ({@code VK_ERROR_DEVICE_LOST}) in einem Render-Graph-Pass führt zu
 * einem Crash-Report mit dem letzten Pass-Namen und zum automatischen Neustart des Renderers. Der Geräteverlust wird
 * in der headless Simulation injiziert (kein echtes TDR auf Apple-GL 4.1 möglich).
 */
class DeviceLostHandlerTest {

    @TempDir
    Path crashDir;

    /** Renderer mit echtem (headless) {@link VulkanDevice}, der sich neu aufbauen kann. */
    private static final class TestRenderer implements DeviceLostHandler.RendererControl {
        final HeadlessVulkanDriver driver = HeadlessVulkanDriver.lavapipe();
        VulkanDevice device = VulkanDevice.create(driver, "tdr", VulkanDevice.DEFAULT_FEATURES, false);
        final AtomicInteger reinitializations = new AtomicInteger();
        final AtomicBoolean glFallback = new AtomicBoolean();
        boolean reinitFails;
        final AtomicInteger framesRendered = new AtomicInteger();

        @Override
        public void reinitialize() {
            reinitializations.incrementAndGet();
            device.close();
            if (reinitFails) {
                throw new VulkanDriver.VulkanException("VK_ERROR_DEVICE_LOST: Treiber meldet weiter Verlust");
            }
            device = VulkanDevice.create(driver, "tdr", VulkanDevice.DEFAULT_FEATURES, false);
        }

        @Override
        public boolean activateGlFallback() {
            glFallback.set(true);
            return true;
        }
    }

    private static FrameGraph3D graph(BreadcrumbTrail trail, String failingPass, TestRenderer r,
                                      AtomicBoolean injectTdr) {
        FrameGraph3D g = new FrameGraph3D();
        FrameGraph2D.ResourceHandle depth = g.createDepthTarget("depth", 32, 32, GpuTextureFormat.DEPTH32F);
        FrameGraph2D.ResourceHandle color = g.createColorTarget("color", 32, 32, GpuTextureFormat.RGBA8);
        g.addPass("ShadowCascade", FrameGraph3D.PassKind.SHADOW, trail.tracked(c -> { })).writes(depth);
        g.addPass(failingPass, FrameGraph3D.PassKind.LIGHTING, trail.tracked(c -> {
            if (injectTdr.getAndSet(false)) {
                throw new VulkanDriver.VulkanException("VK_ERROR_DEVICE_LOST: injected TDR in " + c.passName());
            }
        })).reads(depth).writes(color);
        g.addPass("Present", FrameGraph3D.PassKind.PRESENT, trail.tracked(c -> r.framesRendered.incrementAndGet()))
                .reads(color).sideEffect();
        return g;
    }

    private static FrameGraph3D.Compiled compile(FrameGraph3D g) {
        return g.compile(Set.of(GpuTextureFormat.DEPTH32F, GpuTextureFormat.RGBA8));
    }

    @Test
    void injectedTdrProducesCrashReportWithLastPassAndRestartsRenderer() throws IOException {
        TestRenderer renderer = new TestRenderer();
        BreadcrumbTrail trail = new BreadcrumbTrail(BreadcrumbTrail.Backend.select(
                List.of("VK_KHR_swapchain", "VK_AMD_buffer_marker")));
        assertEquals(BreadcrumbTrail.Backend.AMD_BUFFER_MARKER, trail.backend());
        AtomicBoolean inject = new AtomicBoolean(true);
        FrameGraph3D.Compiled frame = compile(graph(trail, "DeferredLighting", renderer, inject));
        DeviceLostHandler handler = new DeviceLostHandler(crashDir, trail, renderer, 2);

        DeviceLostHandler.Outcome lost = handler.runFrame(frame::execute);

        assertEquals(DeviceLostHandler.Status.RESTARTED, lost.status());
        assertEquals(1, renderer.reinitializations.get(), "automatischer Neustart des Renderers");
        assertFalse(renderer.glFallback.get());
        assertEquals(1, renderer.driver.liveDeviceCount(), "altes Gerät zerstört, neues angelegt");
        DeviceLostReport report = lost.report();
        assertEquals("DeferredLighting", report.lastPass());
        assertEquals("ShadowCascade", report.lastCompletedPass());
        assertEquals("RESTART", report.recovery());
        assertTrue(report.message().contains("VK_ERROR_DEVICE_LOST"));
        assertEquals(List.of("begin ShadowCascade", "end ShadowCascade", "begin DeferredLighting"),
                report.recentMarkers());
        assertNotNull(lost.reportFile());
        String text = Files.readString(lost.reportFile());
        assertTrue(text.contains("last-pass: DeferredLighting"), text);
        assertTrue(text.contains("marker-backend: AMD_BUFFER_MARKER"), text);

        // Der Renderer läuft nach dem Neustart wieder (kein weiterer Fehler injiziert).
        DeviceLostHandler.Outcome next = handler.runFrame(frame::execute);
        assertEquals(DeviceLostHandler.Status.OK, next.status());
        assertNull(next.report());
        assertEquals(1, renderer.framesRendered.get());
    }

    @Test
    void fallsBackToOpenGlWhenReinitializationKeepsFailing() {
        TestRenderer renderer = new TestRenderer();
        renderer.reinitFails = true;
        BreadcrumbTrail trail = new BreadcrumbTrail(BreadcrumbTrail.Backend.NV_CHECKPOINTS);
        AtomicBoolean inject = new AtomicBoolean(true);
        FrameGraph3D.Compiled frame = compile(graph(trail, "Lighting", renderer, inject));
        DeviceLostHandler handler = new DeviceLostHandler(crashDir, trail, renderer, 2);
        DeviceLostHandler.Outcome out = handler.runFrame(frame::execute);
        assertEquals(DeviceLostHandler.Status.GL_FALLBACK, out.status());
        assertEquals(2, renderer.reinitializations.get());
        assertTrue(renderer.glFallback.get());
        assertEquals("GL_FALLBACK", out.report().recovery());
        assertEquals(2, out.report().restartAttempts());
        assertEquals("Lighting", out.report().lastPass());
    }

    @Test
    void ordinaryErrorsPropagateAndNoReportIsWritten() throws IOException {
        TestRenderer renderer = new TestRenderer();
        BreadcrumbTrail trail = new BreadcrumbTrail(BreadcrumbTrail.Backend.CPU_SUBMISSION);
        DeviceLostHandler handler = new DeviceLostHandler(crashDir, trail, renderer, 1);
        assertThrows(IllegalStateException.class, () -> handler.runFrame(() -> {
            throw new IllegalStateException("kein Geräteverlust");
        }));
        assertThrows(VulkanDriver.VulkanException.class, () -> handler.runFrame(() -> {
            throw new VulkanDriver.VulkanException("VK_ERROR_OUT_OF_DEVICE_MEMORY");
        }));
        try (var files = Files.list(crashDir)) {
            assertEquals(0, files.count());
        }
        assertEquals(0, renderer.reinitializations.get());
        assertTrue(DeviceLostHandler.isDeviceLost(new RuntimeException("x",
                new VulkanDriver.VulkanException("VK_ERROR_DEVICE_LOST"))));
    }

    @Test
    void markerBackendPrefersAmdThenNvThenCpu() {
        assertEquals(BreadcrumbTrail.Backend.AMD_BUFFER_MARKER, BreadcrumbTrail.Backend.select(
                List.of("VK_NV_device_diagnostic_checkpoints", "VK_AMD_buffer_marker")));
        assertEquals(BreadcrumbTrail.Backend.NV_CHECKPOINTS, BreadcrumbTrail.Backend.select(
                List.of("VK_NV_device_diagnostic_checkpoints")));
        assertEquals(BreadcrumbTrail.Backend.CPU_SUBMISSION, BreadcrumbTrail.Backend.select(List.of()));
    }
}
