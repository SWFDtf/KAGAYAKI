package de.swfdtf.platform;

import de.swfdtf.core.FrameDriver;
import de.swfdtf.core.HostCallbackFrameDriver;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.VirtualFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5422}: parametrisierter Vertragstest gegen alle registrierten
 * {@link PlatformServices}-Backends (Dateisystem, Fenster, Monotonuhr, Threads, Clipboard, Fähigkeiten,
 * Render-Gerät, Frame-Treiber).
 */
class PlatformServicesContractTest {

    @TempDir
    Path sandbox;

    static List<PlatformServicesProvider> providers() {
        return PlatformServicesRegistry.withBuiltIns().providers();
    }

    @Test
    void everyPlatformKindHasARegisteredBackend() {
        Set<PlatformKind> kinds = providers().stream().map(PlatformServicesProvider::kind)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(PlatformKind.class)));
        assertEquals(EnumSet.allOf(PlatformKind.class), kinds);
        assertEquals(PlatformKind.ANDROID, PlatformServicesRegistry.detect("Linux", "The Android Project"));
        assertEquals(PlatformKind.IOS, PlatformServicesRegistry.detect("iOS", "Gluon"));
        assertEquals(PlatformKind.DESKTOP, PlatformServicesRegistry.detect("Mac OS X", "Oracle Corporation"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("providers")
    void fileSystemContract(PlatformServicesProvider provider) throws IOException {
        Files.createDirectories(sandbox.resolve("res/data"));
        Files.writeString(sandbox.resolve("res/data/hello.txt"), "hallo", StandardCharsets.UTF_8);
        try (PlatformServices services = provider.create(sandbox)) {
            assertEquals(provider.kind(), services.kind());
            VirtualFileSystem vfs = services.fileSystem();
            assertEquals("hallo", new String(vfs.read("res://data/hello.txt"), StandardCharsets.UTF_8));
            assertFalse(vfs.exists("res://data/missing.txt"));
            assertThrows(IOException.class, () -> vfs.write("res://data/x.txt", new byte[1]));

            byte[] save = {1, 2, 3, 4};
            vfs.write("user://saves/slot1.ksav", save);
            assertArrayEquals(save, vfs.read("user://saves/slot1.ksav"));
            assertEquals(List.of("saves/slot1.ksav"), vfs.list("user://saves"));
            vfs.write("cache://tmp.bin", new byte[] {7});
            assertTrue(vfs.delete("cache://tmp.bin"));
            assertFalse(vfs.exists("cache://tmp.bin"));
            assertThrows(IllegalArgumentException.class, () -> vfs.read("user://../escape"));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("providers")
    void windowClockAndClipboardContract(PlatformServicesProvider provider) {
        try (PlatformServices services = provider.create(sandbox)) {
            PlatformWindow window = services.window();
            window.setTitle("Vertrag");
            assertEquals("Vertrag", window.title());
            window.onResize(800, 600);
            assertEquals(800, window.width());
            assertEquals(600, window.height());
            assertThrows(IllegalArgumentException.class, () -> window.onResize(0, 10));
            assertEquals(services.capabilities().cursor(), window.setCursorVisible(true));
            assertFalse(window.setCursorVisible(false));

            long previous = services.clock().nanoTime();
            for (int i = 0; i < 1000; i++) {
                long now = services.clock().nanoTime();
                assertTrue(now >= previous, "Uhr muss monoton sein");
                previous = now;
            }

            assertTrue(services.clipboard().getText().isEmpty());
            services.clipboard().setText("こんにちは");
            assertEquals("こんにちは", services.clipboard().getText().orElseThrow());
            assertThrows(NullPointerException.class, () -> services.clipboard().setText(null));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("providers")
    void threadsContract(PlatformServicesProvider provider) {
        try (PlatformServices services = provider.create(sandbox)) {
            PlatformThreads threads = services.threads();
            assertEquals(services.capabilities().multithreading(), threads.supportsBackgroundThreads());
            assertEquals(threads.supportsBackgroundThreads(), threads.workerCount() > 0);
            Set<String> threadNames = ConcurrentHashMap.newKeySet();
            List<CompletableFuture<Integer>> futures = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                int value = i;
                futures.add(threads.submit(() -> {
                    threadNames.add(Thread.currentThread().getName());
                    return value * value;
                }));
            }
            CompletableFuture<Integer> failing = threads.submit(() -> {
                throw new IllegalStateException("boom");
            });
            threads.runPending();
            int sum = 0;
            for (CompletableFuture<Integer> future : futures) {
                sum += future.join();
            }
            assertEquals(85_344, sum);
            assertTrue(failing.isCompletedExceptionally() || awaitFailure(failing));
            if (!threads.supportsBackgroundThreads()) {
                assertEquals(Set.of(Thread.currentThread().getName()), threadNames);
            }
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("providers")
    void capabilitiesRenderDeviceAndFrameDriverContract(PlatformServicesProvider provider) {
        try (PlatformServices services = provider.create(sandbox)) {
            PlatformCapabilities caps = services.capabilities();
            assertTrue(caps.maxTextureSize() >= PlatformCapabilities.MIN_TEXTURE_SIZE);
            assertEquals(services.renderDevice().maxTextureSize(), caps.maxTextureSize());
            assertEquals(services.renderDevice().supportsRenderTargetFormat(RenderTargetFormat.RGBA16F),
                    caps.floatRenderTargets());

            RenderTarget target = services.renderDevice().createRenderTarget(8, 8,
                    new CapabilityFallbacks(caps).hdrFormat(services.renderDevice()));
            services.renderDevice().submit(new RenderCommandBuffer().clear(0.2f, 0.4f, 0.6f, 1f), target);
            assertEquals(0.4f, target.channel(3, 3, 1), 0.01f);

            FrameDriver driver = services.newFrameDriver();
            assertNotNull(driver);
            int[] frames = {0};
            FrameDriver.FrameCallback callback = ts -> ++frames[0] < 3;
            if (driver instanceof HostCallbackFrameDriver host) {
                host.start(callback);
                long t = 0;
                while (host.onChoreographerFrame(t)) {
                    t += 16_666_667L;
                }
            } else {
                driver.start(callback);
            }
            assertEquals(3, frames[0]);
            assertEquals(3, driver.frameCount());
            assertFalse(driver.isRunning());
        }
    }

    private static boolean awaitFailure(CompletableFuture<?> future) {
        try {
            future.join();
            return false;
        } catch (RuntimeException e) {
            return true;
        }
    }
}
