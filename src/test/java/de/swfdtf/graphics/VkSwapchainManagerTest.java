package de.swfdtf.graphics;

import de.swfdtf.graphics.SwapchainDriver.ColorSpace;
import de.swfdtf.graphics.SwapchainDriver.PresentMode;
import de.swfdtf.graphics.SwapchainDriver.SurfaceFormat;
import de.swfdtf.graphics.VkSwapchainManager.Frame;
import de.swfdtf.graphics.VkSwapchainManager.Status;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4632}: Ein automatisierter Resize-Sturm mit 500 Größenänderungen läuft ohne Crash und ohne
 * Speicherleck (gebuchte Swapchains, Images und Bytes des headless {@link SimulatedSwapchainDriver}); Minimierung
 * ({@code 0×0}) blockiert nicht.
 */
class VkSwapchainManagerTest {

    private static final int RESIZES = 500;
    private static final int IMAGES = 3;

    private static long expectedBytes(int w, int h, int bytesPerPixel) {
        return (long) w * h * bytesPerPixel * IMAGES;
    }

    @Test
    void singleThreadedStormOf500ResizesNeitherCrashesNorLeaks() {
        SimulatedSwapchainDriver driver = SimulatedSwapchainDriver.desktop(1280, 720);
        Random rnd = new Random(4632);
        int lastW = 1280;
        int lastH = 720;
        int minimized = 0;
        try (VkSwapchainManager manager = new VkSwapchainManager(driver, PresentMode.MAILBOX, false)) {
            Frame first = manager.acquire();
            manager.present(first);
            for (int i = 0; i < RESIZES; i++) {
                boolean minimize = i % 37 == 36;
                int w = minimize ? 0 : 1 + rnd.nextInt(3840);
                int h = minimize ? 0 : 1 + rnd.nextInt(2160);
                driver.setSurfaceExtent(w, h);
                manager.requestResize();
                Frame frame = manager.acquire();
                if (minimize) {
                    minimized++;
                    assertEquals(Status.SKIPPED, frame.status());
                    continue;
                }
                assertEquals(Status.RENDER, frame.status());
                assertEquals(w, frame.width());
                assertEquals(h, frame.height());
                manager.present(frame);
                lastW = w;
                lastH = h;
                assertEquals(1, driver.liveSwapchains(), "nie mehr als eine Swapchain lebt (Iteration " + i + ")");
            }
            assertEquals(IMAGES, driver.liveImages());
            assertEquals(expectedBytes(lastW, lastH, 4), driver.liveBytes(),
                    "nur die letzte Swapchain belegt Speicher");
            assertEquals(driver.createdCount() - 1, driver.destroyedCount());
            assertTrue(manager.recreateCount() >= RESIZES - minimized);
            System.out.printf("[#4632] %d Resizes (davon %d Minimierungen): %d Swapchains erzeugt, lebend %d, "
                    + "Spitze %d MiB, aktuell %d KiB%n", RESIZES, minimized, driver.createdCount(),
                    driver.liveSwapchains(), driver.peakBytes() >> 20, driver.liveBytes() >> 10);
        }
        assertEquals(0, driver.liveSwapchains());
        assertEquals(0, driver.liveImages());
        assertEquals(0L, driver.liveBytes());
        assertEquals(driver.createdCount(), driver.destroyedCount());
    }

    @Test
    void concurrentResizeStormWithMinimisationNeitherDeadlocksNorLeaks() {
        SimulatedSwapchainDriver driver = SimulatedSwapchainDriver.desktop(800, 600);
        AtomicBoolean done = new AtomicBoolean();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        VkSwapchainManager manager = new VkSwapchainManager(driver, PresentMode.FIFO, false);
        Thread renderer = new Thread(() -> {
            try {
                while (!done.get()) {
                    Frame frame = manager.acquire();
                    if (frame.status() == Status.RENDER) {
                        manager.present(frame);
                    } else {
                        Thread.onSpinWait();
                    }
                }
            } catch (Throwable t) {
                failure.set(t);
            }
        }, "renderer");
        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
            renderer.start();
            Random rnd = new Random(500);
            for (int i = 0; i < RESIZES; i++) {
                boolean minimize = i % 50 == 49;
                driver.setSurfaceExtent(minimize ? 0 : 1 + rnd.nextInt(2000), minimize ? 0 : 1 + rnd.nextInt(1200));
                manager.requestResize();
                if (i % 10 == 0) {
                    Thread.yield();
                }
            }
            driver.setSurfaceExtent(1024, 768);
            manager.requestResize();
            Thread.sleep(50);
            done.set(true);
            renderer.join();
        });
        assertNull(failure.get(), () -> "Render-Thread: " + failure.get());
        Frame last = manager.acquire();
        assertEquals(Status.RENDER, last.status());
        assertEquals(1024, last.width());
        assertEquals(768, last.height());
        assertEquals(1, driver.liveSwapchains());
        assertEquals(expectedBytes(1024, 768, 4), driver.liveBytes());
        manager.close();
        assertEquals(0, driver.liveSwapchains());
        assertEquals(0L, driver.liveBytes());
    }

    @Test
    void minimisedWindowSkipsFramesWithoutBlockingAndRecoversOnRestore() {
        SimulatedSwapchainDriver driver = SimulatedSwapchainDriver.desktop(640, 480);
        try (VkSwapchainManager manager = new VkSwapchainManager(driver, PresentMode.FIFO, false)) {
            assertEquals(Status.RENDER, manager.acquire().status());
            driver.setSurfaceExtent(0, 0);
            for (int i = 0; i < 100; i++) {
                assertEquals(Status.SKIPPED, manager.acquire().status());
            }
            assertEquals(0, driver.timeoutCount(), "bei 0x0 wird gar nicht erst acquired");
            long probe = driver.createSwapchain(new SwapchainDriver.SwapchainCreateInfo(64, 64, 2,
                    driver.surfaceFormats().get(0), PresentMode.FIFO, 0));
            assertThrows(IllegalStateException.class, () -> driver.acquire(probe, Long.MAX_VALUE),
                    "unendliches Warten auf minimierter Surface würde hängen");
            assertEquals(SwapchainDriver.Result.TIMEOUT, driver.acquire(probe, 1_000L).result());
            driver.destroySwapchain(probe);
            driver.setSurfaceExtent(640, 480);
            Frame back = manager.acquire();
            assertEquals(Status.RENDER, back.status());
            assertEquals(640, back.width());
        }
    }

    @Test
    void outOfDateAndSuboptimalPresentResultsTriggerRecreation() {
        SimulatedSwapchainDriver driver = SimulatedSwapchainDriver.desktop(640, 480);
        try (VkSwapchainManager manager = new VkSwapchainManager(driver, PresentMode.FIFO, false)) {
            Frame f = manager.acquire();
            int created = manager.recreateCount();
            driver.setSurfaceExtent(700, 500);
            manager.present(f);
            Frame g = manager.acquire();
            assertEquals(700, g.width());
            assertTrue(g.recreated());
            assertEquals(created + 1, manager.recreateCount());

            driver.setSuboptimalOnPresent(true);
            manager.present(g);
            Frame h = manager.acquire();
            assertTrue(h.recreated(), "SUBOPTIMAL erzeugt vor dem nächsten Frame neu");
            driver.setSuboptimalOnPresent(false);
            manager.present(h);
            assertEquals(1, driver.liveSwapchains());
            assertThrows(IllegalArgumentException.class,
                    () -> manager.present(new Frame(Status.SKIPPED, -1, 0, 0, false)));
        }
    }

    @Test
    void presentModeFallsBackToFifoAndHdrFormatsArePreferredWhenRequested() {
        SurfaceFormat sdr = new SurfaceFormat("B8G8R8A8_UNORM", ColorSpace.SRGB_NONLINEAR, 4);
        SurfaceFormat hdr10 = new SurfaceFormat("A2B10G10R10_UNORM_PACK32", ColorSpace.HDR10_ST2084, 4);
        SurfaceFormat scrgb = new SurfaceFormat("R16G16B16A16_SFLOAT", ColorSpace.EXTENDED_SRGB_LINEAR, 8);

        SimulatedSwapchainDriver all = SimulatedSwapchainDriver.desktop(64, 64);
        try (VkSwapchainManager m = new VkSwapchainManager(all, PresentMode.MAILBOX, true)) {
            m.acquire();
            assertEquals(PresentMode.MAILBOX, m.presentMode());
            assertEquals(hdr10, m.format());
        }
        try (VkSwapchainManager m = new VkSwapchainManager(all, PresentMode.IMMEDIATE, false)) {
            m.acquire();
            assertEquals(PresentMode.IMMEDIATE, m.presentMode());
            assertEquals(sdr, m.format());
        }
        SimulatedSwapchainDriver limited = new SimulatedSwapchainDriver(List.of(sdr, scrgb),
                EnumSet.of(PresentMode.FIFO), 64, 64);
        try (VkSwapchainManager m = new VkSwapchainManager(limited, PresentMode.MAILBOX, true)) {
            m.acquire();
            assertEquals(PresentMode.FIFO, m.presentMode(), "Mailbox fehlt: Rückfall auf FIFO");
            assertEquals(scrgb, m.format(), "kein HDR10: scRGB");
        }
        SimulatedSwapchainDriver sdrOnly = new SimulatedSwapchainDriver(List.of(sdr), EnumSet.of(PresentMode.FIFO),
                64, 64);
        try (VkSwapchainManager m = new VkSwapchainManager(sdrOnly, PresentMode.FIFO, true)) {
            m.acquire();
            assertEquals(sdr, m.format(), "kein HDR: SDR");
        }
    }
}
