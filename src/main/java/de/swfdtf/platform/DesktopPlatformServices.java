package de.swfdtf.platform;

import de.swfdtf.core.BlockingLoopFrameDriver;
import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.core.FrameDriver;
import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.VfsPlatformPaths;
import de.swfdtf.core.VfsSource;
import de.swfdtf.core.VirtualFileSystem;

import java.nio.file.Path;

/**
 * Desktop-Backend (Windows, macOS, Linux) der {@link PlatformServices} ({@code #5422}).
 *
 * <p>{@code user://}/{@code cache://} liegen an den Konventionsorten des Betriebssystems
 * ({@link VfsPlatformPaths#currentDesktop(String)}), gerendert wird über GL 3.3 Core, getaktet von einer
 * blockierenden Schleife mit 60-Hz-Pacing.</p>
 */
public final class DesktopPlatformServices extends AbstractPlatformServices {

    /** Ziel-Frame-Dauer des Desktop-Treibers (60 Hz). */
    public static final long FRAME_NANOS = 16_666_667L;

    /**
     * Erzeugt das Backend.
     *
     * @param resources Ressourcenquelle für {@code res://}
     * @param paths     Orte für {@code user://} und {@code cache://}
     */
    public DesktopPlatformServices(VfsSource resources, VfsPlatformPaths paths) {
        this(resources, paths, new Gl33RenderDevice());
    }

    private DesktopPlatformServices(VfsSource resources, VfsPlatformPaths paths, RenderDevice device) {
        this(resources, paths, device, PlatformCapabilities.probe(fixedProbe(
                probeMultithreading(),
                device.supportsRenderTargetFormat(RenderTargetFormat.RGBA16F),
                probeWritable(paths.userDir()),
                true,
                device.maxTextureSize())));
    }

    private DesktopPlatformServices(VfsSource resources, VfsPlatformPaths paths, RenderDevice device,
                                    PlatformCapabilities caps) {
        super(VirtualFileSystem.standard(resources, paths),
                new HeadlessPlatformWindow("KAGAYAKI", 1920, 1080, caps.cursor()),
                MonotonicClock.system(),
                new CapabilityFallbacks(caps).threads(Runtime.getRuntime().availableProcessors() - 1,
                        "kagayaki-desktop"),
                new InMemoryPlatformClipboard(),
                caps,
                device);
    }

    /**
     * Backend für den aktuellen Nutzer mit Ressourcen aus einem Verzeichnis.
     *
     * @param resourceDir Ressourcenverzeichnis
     * @param appId       Anwendungskennung für die Nutzer-/Cache-Ordner
     * @return Backend
     */
    public static DesktopPlatformServices forCurrentUser(Path resourceDir, String appId) {
        return new DesktopPlatformServices(new DirectoryVfsSource(resourceDir, false),
                VfsPlatformPaths.currentDesktop(appId));
    }

    /**
     * Backend in einer Sandbox ({@code res/}, {@code user/}, {@code cache/} unterhalb von {@code root}).
     *
     * @param root Sandbox-Wurzel
     * @return Backend
     */
    public static DesktopPlatformServices forSandbox(Path root) {
        return new DesktopPlatformServices(new DirectoryVfsSource(root.resolve("res"), false),
                new VfsPlatformPaths(root.resolve("user"), root.resolve("cache")));
    }

    @Override
    public PlatformKind kind() {
        return PlatformKind.DESKTOP;
    }

    @Override
    public FrameDriver newFrameDriver() {
        return new BlockingLoopFrameDriver(FRAME_NANOS);
    }
}
