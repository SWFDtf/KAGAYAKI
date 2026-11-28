package de.swfdtf.platform;

import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.core.FrameDriver;
import de.swfdtf.core.Gles3RenderDevice;
import de.swfdtf.core.HostCallbackFrameDriver;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.VfsPlatformPaths;
import de.swfdtf.core.VfsSource;
import de.swfdtf.core.VirtualFileSystem;

import java.nio.file.Path;

/**
 * iOS-Backend der {@link PlatformServices} ({@code #5422}).
 *
 * <p>{@code res://} aus dem App-Bundle, {@code user://} unter {@code Library/Application Support}, {@code cache://}
 * unter {@code Library/Caches} des App-Containers; GLES 3 (ANGLE auf Metal), kein Cursor, Takt durch
 * {@code CADisplayLink}.</p>
 */
public final class IosPlatformServices extends AbstractPlatformServices {

    /**
     * Erzeugt das Backend.
     *
     * @param resources Ressourcenquelle für {@code res://}
     * @param paths     Sandbox-Orte für {@code user://} und {@code cache://}
     */
    public IosPlatformServices(VfsSource resources, VfsPlatformPaths paths) {
        this(resources, paths, new Gles3RenderDevice());
    }

    private IosPlatformServices(VfsSource resources, VfsPlatformPaths paths, RenderDevice device) {
        this(resources, paths, device, PlatformCapabilities.probe(fixedProbe(
                probeMultithreading(),
                device.supportsRenderTargetFormat(RenderTargetFormat.RGBA16F),
                probeWritable(paths.userDir()),
                false,
                device.maxTextureSize())));
    }

    private IosPlatformServices(VfsSource resources, VfsPlatformPaths paths, RenderDevice device,
                    PlatformCapabilities caps) {
        super(VirtualFileSystem.standard(resources, paths),
                new HeadlessPlatformWindow("KAGAYAKI", 2532, 1170, caps.cursor()),
                MonotonicClock.system(),
                new CapabilityFallbacks(caps).threads(Runtime.getRuntime().availableProcessors() - 1,
                        "kagayaki-ios"),
                new InMemoryPlatformClipboard(),
                caps,
                device);
    }

    /**
     * Backend in einer Sandbox: {@code res/} als Ressourcen, {@code Library/Application Support} und
     * {@code Library/Caches} unterhalb von {@code root}.
     *
     * @param root Sandbox-Wurzel
     * @return Backend
     */
    public static IosPlatformServices forSandbox(Path root) {
        return new IosPlatformServices(new DirectoryVfsSource(root.resolve("res"), false),
                new VfsPlatformPaths(root.resolve("Library/Application Support"), root.resolve("Library/Caches")));
    }

    @Override
    public PlatformKind kind() {
        return PlatformKind.IOS;
    }

    @Override
    public FrameDriver newFrameDriver() {
        return new HostCallbackFrameDriver();
    }
}
