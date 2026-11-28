package de.swfdtf.platform;

import de.swfdtf.core.FrameDriver;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.VirtualFileSystem;

/**
 * Service-Provider-Interface für alle Plattformdienste ({@code #5422}).
 *
 * <p>Bündelt Dateisystem ({@link VirtualFileSystem} mit {@code res://}, {@code user://}, {@code cache://}),
 * Fenster, Monotonuhr, Threads, Zwischenablage, Fähigkeitsmatrix und Frame-Treiber. Getrennte Implementierungen:
 * {@link DesktopPlatformServices}, {@link WebPlatformServices}, {@link AndroidPlatformServices},
 * {@link IosPlatformServices}; registriert über {@link PlatformServicesRegistry}.</p>
 */
public interface PlatformServices extends AutoCloseable {

    /**
     * Plattformfamilie.
     *
     * @return Art
     */
    PlatformKind kind();

    /**
     * Virtuelles Dateisystem dieser Plattform.
     *
     * @return VFS
     */
    VirtualFileSystem fileSystem();

    /**
     * Fenster bzw. Zeichenfläche.
     *
     * @return Fenster
     */
    PlatformWindow window();

    /**
     * Monotone Uhr.
     *
     * @return Uhr
     */
    MonotonicClock clock();

    /**
     * Thread-Dienst.
     *
     * @return Threads
     */
    PlatformThreads threads();

    /**
     * Zwischenablage.
     *
     * @return Zwischenablage
     */
    PlatformClipboard clipboard();

    /**
     * Render-Gerät dieser Plattform ({@code Gl33RenderDevice}, {@code Gles3RenderDevice}, {@code WebGl2RenderDevice}).
     *
     * @return Render-Gerät
     */
    RenderDevice renderDevice();

    /**
     * Beim Start abgefragte Fähigkeiten.
     *
     * @return Fähigkeitsmatrix
     */
    PlatformCapabilities capabilities();

    /**
     * Frame-Treiber, der den Takt dieser Plattform vorgibt.
     *
     * @return neuer Treiber
     */
    FrameDriver newFrameDriver();

    /** Gibt Threads und andere Ressourcen frei. */
    @Override
    void close();
}
