package de.swfdtf.platform;

import de.swfdtf.core.FrameDriver;
import de.swfdtf.core.HostCallbackFrameDriver;
import de.swfdtf.core.HttpVfsSource;
import de.swfdtf.core.InMemoryVfsSource;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.VfsSource;
import de.swfdtf.core.VirtualFileSystem;
import de.swfdtf.core.WebGl2RenderDevice;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Web-Backend (WebAssembly im Browser) der {@link PlatformServices} ({@code #5422}).
 *
 * <p>{@code res://} wird per HTTP-Fetch relativ zur Spiel-URL geladen, {@code user://} und {@code cache://} liegen
 * im Speicher (Stellvertreter für IndexedDB/OPFS, daher kein persistenter Schreibzugriff). Ohne
 * Cross-Origin-Isolation gibt es keine Threads: Aufgaben laufen kooperativ. Den Takt gibt
 * {@code requestAnimationFrame} über den {@link HostCallbackFrameDriver} vor.</p>
 */
public final class WebPlatformServices extends AbstractPlatformServices {

    /**
     * Erzeugt das Backend.
     *
     * @param resources Ressourcenquelle (typisch {@link HttpVfsSource})
     */
    public WebPlatformServices(VfsSource resources) {
        this(resources, new WebGl2RenderDevice());
    }

    private WebPlatformServices(VfsSource resources, RenderDevice device) {
        this(resources, device, PlatformCapabilities.probe(fixedProbe(
                false,
                device.supportsRenderTargetFormat(RenderTargetFormat.RGBA16F),
                false,
                true,
                device.maxTextureSize())));
    }

    private WebPlatformServices(VfsSource resources, RenderDevice device, PlatformCapabilities caps) {
        super(new VirtualFileSystem()
                        .mount(VirtualFileSystem.RES, resources)
                        .mount(VirtualFileSystem.USER, new InMemoryVfsSource("web-user"))
                        .mount(VirtualFileSystem.CACHE, new InMemoryVfsSource("web-cache")),
                new HeadlessPlatformWindow("KAGAYAKI", 1280, 720, caps.cursor()),
                MonotonicClock.system(),
                new CapabilityFallbacks(caps).threads(1, "kagayaki-web"),
                new InMemoryPlatformClipboard(),
                caps,
                device);
    }

    /**
     * Backend, dessen HTTP-Quelle aus {@code root/res} bedient wird (simulierter Webserver für Tests und
     * Vorschau ohne Netzwerk).
     *
     * @param root Sandbox-Wurzel
     * @return Backend
     */
    public static WebPlatformServices forSandbox(Path root) {
        Path served = root.resolve("res").toAbsolutePath().normalize();
        URI base = URI.create("https://game.invalid/");
        return new WebPlatformServices(new HttpVfsSource(base, uri -> {
            Path file = served.resolve(base.relativize(uri).getPath()).normalize();
            if (!file.startsWith(served) || !Files.isRegularFile(file)) {
                return Optional.empty();
            }
            try {
                return Optional.of(Files.readAllBytes(file));
            } catch (IOException e) {
                throw new IOException("Simulierter Fetch fehlgeschlagen: " + uri, e);
            }
        }));
    }

    @Override
    public PlatformKind kind() {
        return PlatformKind.WEB;
    }

    @Override
    public FrameDriver newFrameDriver() {
        return new HostCallbackFrameDriver();
    }
}
