package de.swfdtf.platform;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.graphics.HeadlessVulkanDriver;
import de.swfdtf.graphics.VulkanDevice;
import de.swfdtf.graphics.VulkanRenderDevice;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4626}: Bei fehlendem {@code libvulkan} startet {@code --renderer=vk} sauber im GL-Pfad und
 * protokolliert eine Warnung.
 */
class BackendFallbackTest {

    private static EngineLogger quietLogger() {
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);
        return logger;
    }

    private static Supplier<RenderDevice> lavapipeFactory(AtomicInteger calls) {
        return () -> {
            calls.incrementAndGet();
            return new VulkanRenderDevice(VulkanDevice.create(HeadlessVulkanDriver.lavapipe(), "kagayaki",
                    VulkanDevice.DEFAULT_FEATURES, true));
        };
    }

    @Test
    void missingLibvulkanFallsBackToGlPathWithLogWarning(@TempDir Path emptyLibDir) {
        EngineLogger logger = quietLogger();
        AtomicInteger vkCalls = new AtomicInteger();
        RenderBackendSelector selector = new RenderBackendSelector(
                RenderBackendSelector.librarySearch("Linux", List.of(emptyLibDir), () -> true),
                Gl33RenderDevice::new, lavapipeFactory(vkCalls), logger);

        RenderBackendSelector.Selection selection = selector.select(new String[] {"--fullscreen", "--renderer=vk"});

        assertEquals(RenderBackendSelector.Backend.VK, selection.requested());
        assertEquals(RenderBackendSelector.Backend.GL, selection.selected());
        assertTrue(selection.fellBack());
        assertInstanceOf(Gl33RenderDevice.class, selection.device());
        assertEquals(0, vkCalls.get(), "ohne Loader wird kein Vulkan-Gerät versucht");
        assertEquals(1, selection.warnings().size());
        assertTrue(selection.warnings().get(0).contains("libvulkan.so.1"), selection.warnings().get(0));
        List<EngineLogger.LogEntry> warns = logger.getRecentEntries(10).stream()
                .filter(e -> e.level() == EngineLogger.Level.WARN).toList();
        assertEquals(1, warns.size());
        assertEquals(RenderBackendSelector.LOG_CATEGORY, warns.get(0).category());
        assertTrue(warns.get(0).message().contains("Fallback auf OpenGL 3.3"));

        // „startet sauber“: der GL-Pfad rendert.
        RenderTarget target = selection.device().createRenderTarget(8, 8, RenderTargetFormat.RGBA8);
        selection.device().submit(new RenderCommandBuffer().clear(1f, 0f, 0f, 1f), target);
        assertEquals(1f, target.channel(4, 4, 0));
    }

    @Test
    void vulkanIsSelectedWhenLoaderAndDeviceAreAvailable(@TempDir Path libDir) throws IOException {
        Files.createFile(libDir.resolve("libMoltenVK.dylib"));
        EngineLogger logger = quietLogger();
        AtomicInteger vkCalls = new AtomicInteger();
        RenderBackendSelector selector = new RenderBackendSelector(
                RenderBackendSelector.librarySearch("Mac OS X", List.of(libDir), () -> true),
                Gl33RenderDevice::new, lavapipeFactory(vkCalls), logger);
        RenderBackendSelector.Selection selection = selector.select(new String[] {"--renderer=vk"});
        assertEquals(RenderBackendSelector.Backend.VK, selection.selected());
        assertFalse(selection.fellBack());
        assertEquals("VK13", selection.device().backendName());
        assertEquals(List.of(), selection.warnings());
        ((VulkanRenderDevice) selection.device()).device().close();

        PlatformCapabilities caps = selection.applyTo(new PlatformCapabilities(true, true, true, true, 32768));
        assertEquals(16384, caps.maxTextureSize());
        assertTrue(caps.floatRenderTargets());
    }

    @Test
    void noVulkan13DeviceOrFailingDeviceCreationAlsoFallsBack(@TempDir Path libDir) throws IOException {
        Files.createFile(libDir.resolve("vulkan-1.dll"));
        EngineLogger logger = quietLogger();
        RenderBackendSelector noDevice = new RenderBackendSelector(
                RenderBackendSelector.librarySearch("Windows 11", List.of(libDir), () -> false),
                Gl33RenderDevice::new, lavapipeFactory(new AtomicInteger()), logger);
        RenderBackendSelector.Selection a = noDevice.select(RenderBackendSelector.Backend.VK);
        assertEquals(RenderBackendSelector.Backend.GL, a.selected());
        assertTrue(a.warnings().get(0).contains("Vulkan-1.3"));

        RenderBackendSelector failing = new RenderBackendSelector(RenderBackendSelector.VulkanAvailability::yes,
                Gl33RenderDevice::new, () -> new VulkanRenderDevice(VulkanDevice.create(
                        HeadlessVulkanDriver.missingLoader(), "x", VulkanDevice.DEFAULT_FEATURES, false)), logger);
        RenderBackendSelector.Selection b = failing.select(new String[] {"--renderer=vulkan"});
        assertEquals(RenderBackendSelector.Backend.GL, b.selected());
        assertTrue(b.warnings().get(0).contains("konnte nicht erzeugt werden"));
        assertEquals(2, logger.getRecentEntries(20).stream().filter(e -> e.level() == EngineLogger.Level.WARN)
                .count());
    }

    @Test
    void parsesRendererFlag() {
        assertEquals(RenderBackendSelector.Backend.GL, RenderBackendSelector.requestedBackend(new String[0]));
        assertEquals(RenderBackendSelector.Backend.GL,
                RenderBackendSelector.requestedBackend(new String[] {"--renderer=vk", "--renderer=GL"}));
        assertThrows(IllegalArgumentException.class,
                () -> RenderBackendSelector.requestedBackend(new String[] {"--renderer=dx12"}));
        RenderBackendSelector.Selection gl = new RenderBackendSelector(() -> RenderBackendSelector.VulkanAvailability
                .no("unbenutzt"), Gl33RenderDevice::new, () -> {
                    throw new AssertionError("darf nicht aufgerufen werden");
                }, quietLogger()).select(new String[0]);
        assertFalse(gl.fellBack());
        assertEquals(List.of(), gl.warnings());
        assertEquals(List.of("libvulkan.so.1", "libvulkan.so"), RenderBackendSelector.loaderLibraryNames("Linux"));
        assertFalse(RenderBackendSelector.defaultSearchDirectories().isEmpty());
    }
}
