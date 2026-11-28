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
 * Android-Backend der {@link PlatformServices} ({@code #5422}).
 *
 * <p>{@code res://} aus den APK-Assets, {@code user://} unter {@code Context.getFilesDir()}, {@code cache://} unter
 * {@code Context.getCacheDir()}; GLES 3, kein Cursor, Takt durch {@code Choreographer}.</p>
 */
public final class AndroidPlatformServices extends AbstractPlatformServices {

    /**
     * Erzeugt das Backend.
     *
     * @param resources Ressourcenquelle für {@code res://}
     * @param paths     Sandbox-Orte für {@code user://} und {@code cache://}
     */
    public AndroidPlatformServices(VfsSource resources, VfsPlatformPaths paths) {
        this(resources, paths, new Gles3RenderDevice());
    }

    private AndroidPlatformServices(VfsSource resources, VfsPlatformPaths paths, RenderDevice device) {
        this(resources, paths, device, PlatformCapabilities.probe(fixedProbe(
                probeMultithreading(),
                device.supportsRenderTargetFormat(RenderTargetFormat.RGBA16F),
                probeWritable(paths.userDir()),
                false,
                device.maxTextureSize())));
    }

    private AndroidPlatformServices(VfsSource resources, VfsPlatformPaths paths, RenderDevice device,
                    PlatformCapabilities caps) {
        super(VirtualFileSystem.standard(resources, paths),
                new HeadlessPlatformWindow("KAGAYAKI", 1920, 1080, caps.cursor()),
                MonotonicClock.system(),
                new CapabilityFallbacks(caps).threads(Runtime.getRuntime().availableProcessors() - 1,
                        "kagayaki-android"),
                new InMemoryPlatformClipboard(),
                caps,
                device);
    }

    /**
     * Backend in einer Sandbox: {@code res/} als Ressourcen, {@code files} und {@code cache}
     * unterhalb von {@code root}.
     *
     * @param root Sandbox-Wurzel
     * @return Backend
     */
    public static AndroidPlatformServices forSandbox(Path root) {
        return new AndroidPlatformServices(new DirectoryVfsSource(root.resolve("res"), false),
                new VfsPlatformPaths(root.resolve("files"), root.resolve("cache")));
    }

    @Override
    public PlatformKind kind() {
        return PlatformKind.ANDROID;
    }

    @Override
    public FrameDriver newFrameDriver() {
        return new HostCallbackFrameDriver();
    }
}
