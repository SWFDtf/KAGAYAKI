package de.swfdtf.platform;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTargetFormat;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Wählt beim Start das Render-Backend per {@code --renderer=gl|vk} ({@code #4626}).
 *
 * <p>{@code gl} (Standard) liefert das OpenGL-3.3-Gerät. Bei {@code vk} wird zuerst die {@link VulkanProbe}
 * befragt (Loader-Bibliothek {@code libvulkan}/{@code vulkan-1.dll}/MoltenVK vorhanden, Vulkan-1.3-fähiges Gerät);
 * fehlt etwas oder scheitert die Geräteerzeugung, fällt der Selektor mit einer Log-Warnung auf OpenGL 3.3 zurück.
 * Die Geräte entstehen über Fabriken, damit {@code platform} nicht von den Vulkan-Typen in {@code graphics}
 * abhängt.</p>
 */
public final class RenderBackendSelector {

    /** Präfix des Startflags. */
    public static final String FLAG = "--renderer=";
    /** Log-Kategorie. */
    public static final String LOG_CATEGORY = "Renderer";

    /** Render-Backend. */
    public enum Backend {
        /** OpenGL 3.3 Core. */
        GL,
        /** Vulkan 1.3. */
        VK;

        /**
         * Parst den Flag-Wert ({@code gl}, {@code opengl}, {@code vk}, {@code vulkan}).
         *
         * @param value Wert
         * @return Backend
         * @throws IllegalArgumentException bei unbekanntem Wert
         */
        public static Backend parse(String value) {
            return switch (value.trim().toLowerCase(Locale.ROOT)) {
                case "gl", "opengl" -> GL;
                case "vk", "vulkan" -> VK;
                default -> throw new IllegalArgumentException("Unbekannter Renderer '" + value
                        + "' (erlaubt: gl, vk)");
            };
        }
    }

    /**
     * Ergebnis einer Vulkan-Verfügbarkeitsprüfung.
     *
     * @param available verfügbar
     * @param reason    Grund bei Nichtverfügbarkeit (sonst leer)
     */
    public record VulkanAvailability(boolean available, String reason) {

        /**
         * Vulkan ist verfügbar.
         *
         * @return Ergebnis
         */
        public static VulkanAvailability yes() {
            return new VulkanAvailability(true, "");
        }

        /**
         * Vulkan ist nicht verfügbar.
         *
         * @param reason Grund
         * @return Ergebnis
         */
        public static VulkanAvailability no(String reason) {
            return new VulkanAvailability(false, reason);
        }
    }

    /** Prüft, ob der Vulkan-Pfad gestartet werden kann. */
    @FunctionalInterface
    public interface VulkanProbe {

        /**
         * Führt die Prüfung durch.
         *
         * @return Ergebnis
         */
        VulkanAvailability probe();
    }

    /**
     * Ergebnis der Auswahl.
     *
     * @param requested angefordertes Backend
     * @param selected  tatsächlich gewähltes Backend
     * @param device    erzeugtes Render-Gerät
     * @param warnings  ausgegebene Warnungen
     */
    public record Selection(Backend requested, Backend selected, RenderDevice device, List<String> warnings) {

        /**
         * Kopiert die Warnungen.
         *
         * @param requested angefordertes Backend
         * @param selected  gewähltes Backend
         * @param device    Gerät
         * @param warnings  Warnungen
         */
        public Selection {
            warnings = List.copyOf(warnings);
        }

        /**
         * Gibt an, ob auf OpenGL zurückgefallen wurde.
         *
         * @return {@code true} bei Fallback
         */
        public boolean fellBack() {
            return requested != selected;
        }

        /**
         * Gleicht eine Fähigkeitsmatrix an das gewählte Gerät an (Texturgröße, Float-Render-Targets).
         *
         * @param capabilities Plattform-Fähigkeiten
         * @return angepasste Matrix
         */
        public PlatformCapabilities applyTo(PlatformCapabilities capabilities) {
            return new PlatformCapabilities(capabilities.multithreading(),
                    capabilities.floatRenderTargets() && device.supportsRenderTargetFormat(RenderTargetFormat.RGBA16F),
                    capabilities.writableStorage(), capabilities.cursor(),
                    Math.max(PlatformCapabilities.MIN_TEXTURE_SIZE,
                            Math.min(capabilities.maxTextureSize(), device.maxTextureSize())));
        }
    }

    private final VulkanProbe probe;
    private final Supplier<RenderDevice> glFactory;
    private final Supplier<RenderDevice> vkFactory;
    private final EngineLogger logger;

    /**
     * Erzeugt den Selektor.
     *
     * @param probe     Vulkan-Prüfung
     * @param glFactory Fabrik des OpenGL-3.3-Geräts
     * @param vkFactory Fabrik des Vulkan-Geräts (darf werfen)
     * @param logger    Logger für Fallback-Warnungen
     */
    public RenderBackendSelector(VulkanProbe probe, Supplier<RenderDevice> glFactory,
                                 Supplier<RenderDevice> vkFactory, EngineLogger logger) {
        this.probe = Objects.requireNonNull(probe, "probe");
        this.glFactory = Objects.requireNonNull(glFactory, "glFactory");
        this.vkFactory = Objects.requireNonNull(vkFactory, "vkFactory");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Liest das angeforderte Backend aus den Startargumenten (letztes {@code --renderer=} gewinnt).
     *
     * @param args Startargumente
     * @return Backend ({@link Backend#GL} ohne Flag)
     * @throws IllegalArgumentException bei unbekanntem Wert
     */
    public static Backend requestedBackend(String[] args) {
        Backend backend = Backend.GL;
        for (String arg : args) {
            if (arg.startsWith(FLAG)) {
                backend = Backend.parse(arg.substring(FLAG.length()));
            }
        }
        return backend;
    }

    /**
     * Wählt das Backend gemäß Startargumenten.
     *
     * @param args Startargumente
     * @return Auswahl
     */
    public Selection select(String[] args) {
        return select(requestedBackend(args));
    }

    /**
     * Wählt das Backend.
     *
     * @param requested angefordertes Backend
     * @return Auswahl
     */
    public Selection select(Backend requested) {
        List<String> warnings = new ArrayList<>();
        if (requested == Backend.VK) {
            VulkanAvailability availability = probe.probe();
            if (availability.available()) {
                try {
                    RenderDevice vk = vkFactory.get();
                    logger.info(LOG_CATEGORY, "Render-Backend: Vulkan (" + vk.backendName() + ")");
                    return new Selection(requested, Backend.VK, vk, warnings);
                } catch (RuntimeException e) {
                    warn(warnings, "Vulkan-Gerät konnte nicht erzeugt werden (" + e.getMessage()
                            + ") — Fallback auf OpenGL 3.3");
                }
            } else {
                warn(warnings, "Vulkan nicht verfügbar: " + availability.reason() + " — Fallback auf OpenGL 3.3");
            }
        }
        RenderDevice gl = glFactory.get();
        logger.info(LOG_CATEGORY, "Render-Backend: OpenGL (" + gl.backendName() + ")");
        return new Selection(requested, Backend.GL, gl, warnings);
    }

    private void warn(List<String> warnings, String message) {
        warnings.add(message);
        logger.warn(LOG_CATEGORY, message);
    }

    /**
     * Dateinamen der Vulkan-Loader-Bibliothek je Betriebssystem (auf macOS zusätzlich MoltenVK).
     *
     * @param osName Wert von {@code os.name}
     * @return Kandidaten
     */
    public static List<String> loaderLibraryNames(String osName) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.contains("mac") || os.contains("darwin")) {
            return List.of("libvulkan.1.dylib", "libvulkan.dylib", "libMoltenVK.dylib");
        }
        if (os.contains("win")) {
            return List.of("vulkan-1.dll");
        }
        return List.of("libvulkan.so.1", "libvulkan.so");
    }

    /**
     * Standard-Suchpfade: {@code java.library.path} plus übliche Systemverzeichnisse.
     *
     * @return Verzeichnisse
     */
    public static List<Path> defaultSearchDirectories() {
        List<Path> dirs = new ArrayList<>();
        String libraryPath = System.getProperty("java.library.path", "");
        for (String entry : libraryPath.split(File.pathSeparator)) {
            if (!entry.isBlank()) {
                dirs.add(Path.of(entry));
            }
        }
        for (String d : List.of("/usr/lib", "/usr/lib64", "/usr/local/lib", "/usr/lib/x86_64-linux-gnu",
                "/usr/lib/aarch64-linux-gnu", "/opt/homebrew/lib", "C:\\Windows\\System32")) {
            dirs.add(Path.of(d));
        }
        return dirs;
    }

    /**
     * Prüfung per Dateisuche nach der Loader-Bibliothek und anschließender Geräteprüfung (ohne native Aufrufe).
     *
     * @param osName              Betriebssystem ({@code os.name})
     * @param searchDirectories   Suchverzeichnisse
     * @param vulkan13DeviceCheck prüft nach gefundenem Loader, ob ein Vulkan-1.3-Gerät existiert
     * @return Prüfung
     */
    public static VulkanProbe librarySearch(String osName, List<Path> searchDirectories,
                                            BooleanSupplier vulkan13DeviceCheck) {
        List<String> names = loaderLibraryNames(osName);
        List<Path> dirs = List.copyOf(searchDirectories);
        return () -> {
            boolean found = false;
            for (Path dir : dirs) {
                for (String name : names) {
                    found |= Files.isRegularFile(dir.resolve(name));
                }
            }
            if (!found) {
                return VulkanAvailability.no("Loader-Bibliothek nicht gefunden (" + String.join(", ", names) + ")");
            }
            if (!vulkan13DeviceCheck.getAsBoolean()) {
                return VulkanAvailability.no("kein Vulkan-1.3-fähiges Gerät");
            }
            return VulkanAvailability.yes();
        };
    }
}
