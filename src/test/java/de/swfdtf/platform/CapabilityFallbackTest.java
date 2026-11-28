package de.swfdtf.platform;

import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.InMemoryVfsSource;
import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.VfsSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5425}: Jede Einschränkung der {@link PlatformCapabilities} wird einzeln simuliert; die
 * Engine-Systeme (Job-Ausführung, HDR-Rendering, Spielstand-Speicherung, Cursor, Texturladen) schalten genau das
 * fehlende Merkmal ab und laufen ohne Absturz weiter.
 */
class CapabilityFallbackTest {

    @TempDir
    Path tmp;

    /** Ergebnis eines simulierten Engine-Starts. */
    private record BootResult(boolean threaded, RenderTargetFormat hdrFormat, boolean persistentSaves,
                              boolean cursorVisible, int skippedMips) {
    }

    @ParameterizedTest(name = "ohne {0}")
    @EnumSource(PlatformCapabilities.Feature.class)
    void eachRestrictionIsHandledIndividuallyWithoutCrash(PlatformCapabilities.Feature missing) {
        PlatformCapabilities caps = PlatformCapabilities.full().without(missing);
        assertEquals(Set.of(missing), caps.missingFeatures());
        assertFalse(caps.supports(missing));

        BootResult result = assertDoesNotThrow(() -> bootEngine(caps));

        assertEquals(missing != PlatformCapabilities.Feature.MULTITHREADING, result.threaded());
        assertEquals(missing == PlatformCapabilities.Feature.FLOAT_RENDER_TARGETS
                ? RenderTargetFormat.RGBA8 : RenderTargetFormat.RGBA16F, result.hdrFormat());
        assertEquals(missing != PlatformCapabilities.Feature.WRITABLE_STORAGE, result.persistentSaves());
        assertEquals(missing != PlatformCapabilities.Feature.CURSOR, result.cursorVisible());
        assertEquals(missing == PlatformCapabilities.Feature.LARGE_TEXTURES ? 2 : 0, result.skippedMips());
    }

    @Test
    void allRestrictionsAtOnceStillBoot() {
        PlatformCapabilities caps = PlatformCapabilities.full();
        for (PlatformCapabilities.Feature feature : PlatformCapabilities.Feature.values()) {
            caps = caps.without(feature);
        }
        PlatformCapabilities restricted = caps;
        assertEquals(EnumSet.allOf(PlatformCapabilities.Feature.class), restricted.missingFeatures());
        BootResult result = assertDoesNotThrow(() -> bootEngine(restricted));
        assertEquals(new BootResult(false, RenderTargetFormat.RGBA8, false, false, 2), result);
    }

    @Test
    void probeIsQueriedOnceAndClampsTextureSize() {
        int[] calls = {0};
        PlatformCapabilities caps = PlatformCapabilities.probe(new PlatformCapabilities.Probe() {
            @Override
            public boolean multithreading() {
                calls[0]++;
                return true;
            }

            @Override
            public boolean floatRenderTargets() {
                calls[0]++;
                return false;
            }

            @Override
            public boolean writableStorage() {
                calls[0]++;
                return true;
            }

            @Override
            public boolean cursor() {
                calls[0]++;
                return false;
            }

            @Override
            public int maxTextureSize() {
                calls[0]++;
                return 1024;
            }
        });
        assertEquals(5, calls[0]);
        assertEquals(new PlatformCapabilities(true, false, true, false, 2048), caps);
        assertThrows(IllegalArgumentException.class, () -> new PlatformCapabilities(true, true, true, true, 512));
        assertEquals(0, new CapabilityFallbacks(caps).textureLevelsToSkip(2048, 16));
        assertEquals(3, new CapabilityFallbacks(caps).textureLevelsToSkip(16_384, 4));
    }

    /** Simulierter Engine-Start, der alle fähigkeitsabhängigen Systeme benutzt. */
    private BootResult bootEngine(PlatformCapabilities caps) throws Exception {
        CapabilityFallbacks fallbacks = new CapabilityFallbacks(caps);

        boolean threaded;
        try (PlatformThreads threads = fallbacks.threads(4, "fallback-test")) {
            threaded = threads.supportsBackgroundThreads();
            List<CompletableFuture<Integer>> jobs = new ArrayList<>();
            for (int i = 1; i <= 32; i++) {
                int n = i;
                jobs.add(threads.submit(() -> n));
            }
            threads.runPending();
            assertEquals(528, jobs.stream().mapToInt(CompletableFuture::join).sum());
        }

        RenderDevice device = new Gl33RenderDevice();
        RenderTargetFormat hdr = fallbacks.hdrFormat(device);
        RenderTarget target = device.createRenderTarget(32, 32, hdr);
        device.submit(new RenderCommandBuffer().clear(0.6f, 0.6f, 0.6f, 1f).blend(RenderBlendMode.ADDITIVE)
                .drawTriangles(-1, -1, 0.6f, 0, 0, 0, 1, -1, 0.6f, 0, 0, 0, 0, 1, 0.6f, 0, 0, 0), target);
        assertTrue(target.channel(16, 8, 0) > 1.0f == (hdr == RenderTargetFormat.RGBA16F));

        Path userDir = tmp.resolve("user-" + System.nanoTime());
        Files.createDirectories(userDir);
        VfsSource persistent = new DirectoryVfsSource(userDir, caps.writableStorage());
        VfsSource saves = fallbacks.saveStorage(persistent);
        byte[] save = {4, 2};
        saves.write("saves/slot1.ksav", save);
        assertArrayEquals(save, saves.read("saves/slot1.ksav"));
        boolean persistentSaves = saves == persistent;
        if (persistentSaves) {
            assertSame(persistent, saves);
        } else {
            assertInstanceOf(InMemoryVfsSource.class, saves);
            assertFalse(Files.exists(userDir.resolve("saves/slot1.ksav")));
        }

        PlatformWindow window = new HeadlessPlatformWindow("test", 640, 360, caps.cursor());
        boolean cursorVisible = fallbacks.applyCursor(window, true);
        assertEquals(cursorVisible, window.cursorVisible());

        int skipped = fallbacks.textureLevelsToSkip(8192, 4096);
        int edge = 8192 >> skipped;
        assertTrue(edge <= caps.maxTextureSize());
        assertDoesNotThrow(() -> device.createRenderTarget(Math.min(edge, device.maxTextureSize()), 4,
                RenderTargetFormat.RGBA8));

        return new BootResult(threaded, hdr, persistentSaves, cursorVisible, skipped);
    }
}
