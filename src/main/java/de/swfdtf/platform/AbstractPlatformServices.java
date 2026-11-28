package de.swfdtf.platform;

import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.VirtualFileSystem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Gemeinsame Basis der mitgelieferten {@link PlatformServices}-Backends ({@code #5422}): hält die Dienste, die die
 * jeweilige Unterklasse plattformspezifisch zusammenstellt.
 */
public abstract class AbstractPlatformServices implements PlatformServices {

    private final VirtualFileSystem fileSystem;
    private final PlatformWindow window;
    private final MonotonicClock clock;
    private final PlatformThreads threads;
    private final PlatformClipboard clipboard;
    private final PlatformCapabilities capabilities;
    private final RenderDevice renderDevice;

    /**
     * Erzeugt die Basis.
     *
     * @param fileSystem   VFS
     * @param window       Fenster
     * @param clock        Uhr
     * @param threads      Threads
     * @param clipboard    Zwischenablage
     * @param capabilities Fähigkeiten
     * @param renderDevice Render-Gerät
     */
    protected AbstractPlatformServices(VirtualFileSystem fileSystem, PlatformWindow window, MonotonicClock clock,
                                       PlatformThreads threads, PlatformClipboard clipboard,
                                       PlatformCapabilities capabilities, RenderDevice renderDevice) {
        this.fileSystem = fileSystem;
        this.window = window;
        this.clock = clock;
        this.threads = threads;
        this.clipboard = clipboard;
        this.capabilities = capabilities;
        this.renderDevice = renderDevice;
    }

    @Override
    public final VirtualFileSystem fileSystem() {
        return fileSystem;
    }

    @Override
    public final PlatformWindow window() {
        return window;
    }

    @Override
    public final MonotonicClock clock() {
        return clock;
    }

    @Override
    public final PlatformThreads threads() {
        return threads;
    }

    @Override
    public final PlatformClipboard clipboard() {
        return clipboard;
    }

    @Override
    public final PlatformCapabilities capabilities() {
        return capabilities;
    }

    @Override
    public final RenderDevice renderDevice() {
        return renderDevice;
    }

    @Override
    public void close() {
        threads.close();
    }

    /**
     * Statische Probe aus festen Werten (für Backends, deren Werte aus der Plattformspezifikation folgen).
     *
     * @param multithreading     Threads
     * @param floatRenderTargets Float-Targets
     * @param writableStorage    Schreibzugriff
     * @param cursor             Cursor
     * @param maxTextureSize     maximale Texturgröße
     * @return Probe
     */
    protected static PlatformCapabilities.Probe fixedProbe(boolean multithreading, boolean floatRenderTargets,
                                                           boolean writableStorage, boolean cursor,
                                                           int maxTextureSize) {
        return new PlatformCapabilities.Probe() {
            @Override
            public boolean multithreading() {
                return multithreading;
            }

            @Override
            public boolean floatRenderTargets() {
                return floatRenderTargets;
            }

            @Override
            public boolean writableStorage() {
                return writableStorage;
            }

            @Override
            public boolean cursor() {
                return cursor;
            }

            @Override
            public int maxTextureSize() {
                return maxTextureSize;
            }
        };
    }

    /**
     * Prüft Schreibzugriff, indem das Verzeichnis angelegt und eine Probedatei geschrieben und gelöscht wird.
     *
     * @param directory zu prüfendes Verzeichnis
     * @return {@code true}, wenn Schreiben gelingt
     */
    protected static boolean probeWritable(Path directory) {
        try {
            Files.createDirectories(directory);
            Path probe = Files.createTempFile(directory, ".probe-", ".tmp");
            Files.delete(probe);
            return true;
        } catch (IOException | SecurityException | UnsupportedOperationException e) {
            return false;
        }
    }

    /**
     * Gibt an, ob mehr als ein Prozessor verfügbar ist.
     *
     * @return {@code true} bei mehreren Prozessoren
     */
    protected static boolean probeMultithreading() {
        return Runtime.getRuntime().availableProcessors() > 1;
    }
}
