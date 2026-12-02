package de.swfdtf.platform;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Lädt {@code libMoltenVK.dylib} (Vulkan-auf-Metal) auf macOS und richtet Vulkan über die
 * Portability-Enumeration ein ({@code #4630}).
 *
 * <p>Ablauf von {@link #load(Path, Consumer)}: Die Bibliothek wird per FFM geöffnet ({@link ForeignFunctions},
 * ohne Preview-Schalter), die Instanz mit {@code VK_KHR_portability_enumeration} und dem Flag
 * {@code VK_INSTANCE_CREATE_ENUMERATE_PORTABILITY_BIT_KHR} erzeugt, damit Portability-Geräte sichtbar werden.
 * Für das erste Gerät wird {@code VK_KHR_portability_subset} als zu aktivierende Geräte-Extension vorgemerkt (die
 * Spezifikation verlangt das Aktivieren, sobald das Gerät sie anbietet) und über
 * {@code VkPhysicalDevicePortabilitySubsetFeaturesKHR} abgefragt, welche Teilmengen-Merkmale fehlen (z. B.
 * {@code triangleFans}, {@code events}). Die Liste der nicht unterstützten Merkmale geht als
 * {@link PortabilityReport} an den Renderer-Empfänger.</p>
 *
 * <p>{@link #smokeRender(int, int)} rendert (Clear) in ein Offscreen-Image und liest die Pixel zurück; das ist
 * der Kern des {@code MoltenVkSmokeTest}. Alle Strukturen werden als native {@link ByteBuffer} mit
 * LP64-Offsets (arm64/x86-64) gebaut. Nicht thread-sicher; {@link #close()} zerstört die Instanz.</p>
 */
public final class MoltenVkLoader implements AutoCloseable {

    /** Dateiname der MoltenVK-Bibliothek. */
    public static final String LIBRARY_NAME = "libMoltenVK.dylib";
    /** Instanz-Extension für die Portability-Enumeration. */
    public static final String PORTABILITY_ENUMERATION = "VK_KHR_portability_enumeration";
    /** Geräte-Extension, die bei Portability-Geräten aktiviert werden muss. */
    public static final String PORTABILITY_SUBSET = "VK_KHR_portability_subset";

    private static final int VK_SUCCESS = 0;
    private static final int API_VERSION_1_2 = (1 << 22) | (2 << 12);
    private static final int ENUMERATE_PORTABILITY_BIT = 1;
    private static final int FORMAT_RGBA8_UNORM = 37;
    private static final long FENCE_TIMEOUT_NANOS = 10_000_000_000L;
    private static final String[] SUBSET_FEATURES = {
        "constantAlphaColorBlendFactors", "events", "imageViewFormatReinterpretation",
        "imageViewFormatSwizzle", "imageView2DOn3DImage", "multisampleArrayImage",
        "mutableComparisonSamplers", "pointPolygons", "samplerMipLodBias", "separateStencilMaskRef",
        "shaderSampleRateInterpolationFunctions", "tessellationIsolines", "tessellationPointMode",
        "triangleFans", "vertexAttributeAccessBeyondStride"};

    /**
     * Fehler beim Laden oder Verwenden von MoltenVK.
     */
    public static final class MoltenVkException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt den Fehler.
         *
         * @param message Meldung
         */
        public MoltenVkException(String message) {
            super(message);
        }

        /**
         * Erzeugt den Fehler mit Ursache.
         *
         * @param message Meldung
         * @param cause   Ursache
         */
        public MoltenVkException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Ergebnis der Geräteprüfung, das an den Renderer gemeldet wird.
     *
     * @param library                Pfad der geladenen Bibliothek
     * @param viaVulkanLoader        {@code true}, wenn der Khronos-Loader ({@code libvulkan}) MoltenVK als ICD lädt
     * @param deviceName             Name des gewählten Geräts
     * @param apiVersion             vom Gerät gemeldete Vulkan-Version (gepackt)
     * @param portabilityEnumeration {@code true}, wenn die Instanz mit Portability-Enumeration erzeugt wurde
     * @param portabilitySubset      {@code true}, wenn das Gerät {@code VK_KHR_portability_subset} anbietet
     * @param enabledDeviceExtensions bei der Geräteerzeugung zu aktivierende Extensions
     * @param unsupportedFeatures    Namen der nicht unterstützten Portability-Teilmengen-Merkmale
     */
    public record PortabilityReport(Path library, boolean viaVulkanLoader, String deviceName, int apiVersion,
                                    boolean portabilityEnumeration, boolean portabilitySubset,
                                    List<String> enabledDeviceExtensions, List<String> unsupportedFeatures) {

        /**
         * Kopiert die Listen.
         *
         * @param library                Bibliothek
         * @param viaVulkanLoader        Khronos-Loader
         * @param deviceName             Gerätename
         * @param apiVersion             Version
         * @param portabilityEnumeration Enumeration aktiv
         * @param portabilitySubset      Subset angeboten
         * @param enabledDeviceExtensions aktivierte Extensions
         * @param unsupportedFeatures    fehlende Merkmale
         */
        public PortabilityReport {
            enabledDeviceExtensions = List.copyOf(enabledDeviceExtensions);
            unsupportedFeatures = List.copyOf(unsupportedFeatures);
        }

        /**
         * Gibt an, ob ein Merkmal fehlt.
         *
         * @param feature Merkmalsname (z. B. {@code triangleFans})
         * @return {@code true}, wenn nicht unterstützt
         */
        public boolean isUnsupported(String feature) {
            return unsupportedFeatures.contains(feature);
        }
    }

    /**
     * Ergebnis des Offscreen-Smoke-Renders.
     *
     * @param width         Breite in Pixeln
     * @param height        Höhe in Pixeln
     * @param firstPixel    erster Pixel als {@code 0xAARRGGBB}
     * @param uniformPixels {@code true}, wenn alle Pixel identisch sind
     */
    public record SmokeResult(int width, int height, int firstPixel, boolean uniformPixels) {
    }

    private final Path library;
    private final Object lookup;
    private final Object linker;
    private final Map<String, MethodHandle> handles = new HashMap<>();
    private final long instance;
    private final long physicalDevice;
    private final PortabilityReport report;
    private boolean closed;

    private MoltenVkLoader(Path library, Consumer<PortabilityReport> sink) {
        this.library = library;
        if (!ForeignFunctions.isAvailable()) {
            throw new MoltenVkException("java.lang.foreign nicht verfügbar");
        }
        try {
            this.lookup = ForeignFunctions.libraryLookup(library.toString());
        } catch (RuntimeException e) {
            throw new MoltenVkException("MoltenVK nicht ladbar: " + library, e);
        }
        this.linker = ForeignFunctions.nativeLinker();
        Mem mem = new Mem();
        List<String> instanceExtensions = enumerateInstanceExtensions(mem);
        boolean enumeration = instanceExtensions.contains(PORTABILITY_ENUMERATION);
        this.instance = createInstance(mem, enumeration);
        long[] devices = enumeratePhysicalDevices(mem);
        if (devices.length == 0) {
            destroyInstanceQuietly();
            throw new MoltenVkException("MoltenVK meldet kein Vulkan-Gerät");
        }
        this.physicalDevice = devices[0];
        this.report = inspect(mem, enumeration);
        mem.release();
        sink.accept(report);
    }

    /**
     * Sucht {@value #LIBRARY_NAME} in den Verzeichnissen.
     *
     * @param directories Suchverzeichnisse
     * @return erste gefundene Datei
     */
    public static Optional<Path> findLibrary(List<Path> directories) {
        for (Path dir : directories) {
            Path candidate = dir.resolve(LIBRARY_NAME);
            if (Files.isRegularFile(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    /**
     * Sucht den Khronos-Vulkan-Loader ({@code libvulkan.1.dylib}/{@code libvulkan.dylib}); nur er bietet
     * {@value #PORTABILITY_ENUMERATION} an und findet MoltenVK über die ICD-Manifeste.
     *
     * @param directories Suchverzeichnisse
     * @return erste gefundene Datei
     */
    public static Optional<Path> findVulkanLoader(List<Path> directories) {
        for (Path dir : directories) {
            for (String name : List.of("libvulkan.1.dylib", "libvulkan.dylib")) {
                if (Files.isRegularFile(dir.resolve(name))) {
                    return Optional.of(dir.resolve(name));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Lädt MoltenVK aus den üblichen Suchpfaden: bevorzugt über den Vulkan-Loader mit Portability-Enumeration,
     * sonst (Loader fehlt oder findet kein Gerät) direkt {@value #LIBRARY_NAME}.
     *
     * @param sink Empfänger des {@link PortabilityReport} (Renderer)
     * @return geladener Lader oder leer, wenn keine Bibliothek gefunden wird
     * @throws MoltenVkException wenn eine Bibliothek vorhanden, aber nicht nutzbar ist
     */
    public static Optional<MoltenVkLoader> loadDefault(Consumer<PortabilityReport> sink) {
        List<Path> dirs = RenderBackendSelector.defaultSearchDirectories();
        Optional<Path> loader = findVulkanLoader(dirs);
        if (loader.isPresent()) {
            try {
                return Optional.of(load(loader.get(), sink));
            } catch (MoltenVkException e) {
                // Loader ohne MoltenVK-ICD: direkter Weg
            }
        }
        return findLibrary(dirs).map(path -> load(path, sink));
    }

    private static boolean isLoader(Path library) {
        return library.getFileName().toString().startsWith("libvulkan");
    }

    /**
     * Lädt MoltenVK aus einer Datei, erzeugt die Instanz (mit Portability-Enumeration, wenn angeboten) und meldet
     * den Bericht.
     *
     * @param library Pfad zu {@code libMoltenVK.dylib} oder zum Vulkan-Loader {@code libvulkan.dylib}
     * @param sink    Empfänger des {@link PortabilityReport} (Renderer)
     * @return Lader
     * @throws MoltenVkException wenn Laden, Instanz- oder Geräteerzeugung scheitern
     */
    public static MoltenVkLoader load(Path library, Consumer<PortabilityReport> sink) {
        Objects.requireNonNull(library, "library");
        Objects.requireNonNull(sink, "sink");
        return new MoltenVkLoader(library, sink);
    }

    /**
     * Prüfung für den {@link RenderBackendSelector}: lädt MoltenVK testweise und schließt es wieder.
     *
     * @param directories Suchverzeichnisse
     * @return Prüfung
     */
    public static RenderBackendSelector.VulkanProbe probe(List<Path> directories) {
        return () -> {
            Optional<Path> path = findLibrary(directories);
            if (path.isEmpty()) {
                return RenderBackendSelector.VulkanAvailability.no(LIBRARY_NAME + " nicht gefunden");
            }
            try (MoltenVkLoader loader = load(path.get(), r -> { })) {
                return loader.report().apiVersion() >= API_VERSION_1_2
                        ? RenderBackendSelector.VulkanAvailability.yes()
                        : RenderBackendSelector.VulkanAvailability.no("Gerät unterstützt kein Vulkan 1.2");
            } catch (MoltenVkException e) {
                return RenderBackendSelector.VulkanAvailability.no(e.getMessage());
            }
        };
    }

    /**
     * Bericht über das gewählte Gerät.
     *
     * @return Bericht
     */
    public PortabilityReport report() {
        return report;
    }

    /**
     * Pfad der geladenen Bibliothek.
     *
     * @return Pfad
     */
    public Path library() {
        return library;
    }

    /**
     * Rendert ein Offscreen-Image (Clear auf Magenta {@code 0xFFFF00FF}) und liest es in einen Host-Puffer zurück.
     *
     * @param width  Breite
     * @param height Höhe
     * @return Ergebnis mit Pixelprüfung
     * @throws MoltenVkException bei Vulkan-Fehlern
     */
    public SmokeResult smokeRender(int width, int height) {
        Mem mem = new Mem();
        long device = 0;
        long pool = 0;
        long image = 0;
        long imageMemory = 0;
        long buffer = 0;
        long bufferMemory = 0;
        long fence = 0;
        try {
            int family = graphicsQueueFamily(mem);
            ByteBuffer priority = mem.alloc(4).putFloat(0, 1.0f);
            ByteBuffer queueInfo = mem.alloc(40);
            queueInfo.putInt(0, 2).putInt(20, family).putInt(24, 1).putLong(32, mem.addr(priority));
            ByteBuffer extensions = mem.pointers(report.enabledDeviceExtensions());
            ByteBuffer deviceInfo = mem.alloc(72);
            deviceInfo.putInt(0, 3).putInt(20, 1).putLong(24, mem.addr(queueInfo));
            deviceInfo.putInt(48, report.enabledDeviceExtensions().size()).putLong(56, mem.addr(extensions));
            ByteBuffer out = mem.alloc(8);
            check("vkCreateDevice", call("vkCreateDevice", "i:llll", physicalDevice, mem.addr(deviceInfo), 0L,
                    mem.addr(out)));
            device = out.getLong(0);
            call("vkGetDeviceQueue", "v:liil", device, family, 0, mem.addr(out));
            long queue = out.getLong(0);

            ByteBuffer poolInfo = mem.alloc(24);
            poolInfo.putInt(0, 39).putInt(20, family);
            check("vkCreateCommandPool", call("vkCreateCommandPool", "i:llll", device, mem.addr(poolInfo), 0L,
                    mem.addr(out)));
            pool = out.getLong(0);
            ByteBuffer allocInfo = mem.alloc(32);
            allocInfo.putInt(0, 40).putLong(16, pool).putInt(24, 0).putInt(28, 1);
            check("vkAllocateCommandBuffers", call("vkAllocateCommandBuffers", "i:lll", device,
                    mem.addr(allocInfo), mem.addr(out)));
            long cmd = out.getLong(0);

            long byteCount = (long) width * height * 4L;
            ByteBuffer imageInfo = mem.alloc(88);
            imageInfo.putInt(0, 14).putInt(20, 1).putInt(24, FORMAT_RGBA8_UNORM).putInt(28, width)
                    .putInt(32, height).putInt(36, 1).putInt(40, 1).putInt(44, 1).putInt(48, 1).putInt(52, 0)
                    .putInt(56, 3).putInt(60, 0).putInt(80, 0);
            check("vkCreateImage", call("vkCreateImage", "i:llll", device, mem.addr(imageInfo), 0L, mem.addr(out)));
            image = out.getLong(0);
            imageMemory = allocateFor(mem, device, "vkGetImageMemoryRequirements", image, 1);
            check("vkBindImageMemory", call("vkBindImageMemory", "i:llll", device, image, imageMemory, 0L));

            ByteBuffer bufferInfo = mem.alloc(56);
            bufferInfo.putInt(0, 12).putLong(24, byteCount).putInt(32, 2).putInt(36, 0);
            check("vkCreateBuffer", call("vkCreateBuffer", "i:llll", device, mem.addr(bufferInfo), 0L,
                    mem.addr(out)));
            buffer = out.getLong(0);
            bufferMemory = allocateFor(mem, device, "vkGetBufferMemoryRequirements", buffer, 6);
            check("vkBindBufferMemory", call("vkBindBufferMemory", "i:llll", device, buffer, bufferMemory, 0L));

            ByteBuffer fenceInfo = mem.alloc(24);
            fenceInfo.putInt(0, 8);
            check("vkCreateFence", call("vkCreateFence", "i:llll", device, mem.addr(fenceInfo), 0L,
                    mem.addr(out)));
            fence = out.getLong(0);

            recordClearAndCopy(mem, cmd, image, buffer, width, height);

            ByteBuffer cmdPtr = mem.alloc(8).putLong(0, cmd);
            ByteBuffer submit = mem.alloc(72);
            submit.putInt(0, 4).putInt(40, 1).putLong(48, mem.addr(cmdPtr));
            check("vkQueueSubmit", call("vkQueueSubmit", "i:lill", queue, 1, mem.addr(submit), fence));
            ByteBuffer fencePtr = mem.alloc(8).putLong(0, fence);
            check("vkWaitForFences", call("vkWaitForFences", "i:lilil", device, 1, mem.addr(fencePtr), 1,
                    FENCE_TIMEOUT_NANOS));

            check("vkMapMemory", call("vkMapMemory", "i:llllil", device, bufferMemory, 0L, byteCount, 0,
                    mem.addr(out)));
            ByteBuffer pixels = nativeView(out.getLong(0), byteCount);
            int first = argb(pixels, 0);
            boolean uniform = true;
            for (int i = 4; i < byteCount; i += 4) {
                if (argb(pixels, i) != first) {
                    uniform = false;
                    break;
                }
            }
            call("vkUnmapMemory", "v:ll", device, bufferMemory);
            return new SmokeResult(width, height, first, uniform);
        } finally {
            if (device != 0) {
                call("vkDeviceWaitIdle", "i:l", device);
                destroy("vkDestroyFence", device, fence);
                destroy("vkDestroyBuffer", device, buffer);
                destroy("vkFreeMemory", device, bufferMemory);
                destroy("vkDestroyImage", device, image);
                destroy("vkFreeMemory", device, imageMemory);
                destroy("vkDestroyCommandPool", device, pool);
                call("vkDestroyDevice", "v:ll", device, 0L);
            }
            mem.release();
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            destroyInstanceQuietly();
        }
    }

    private void destroyInstanceQuietly() {
        call("vkDestroyInstance", "v:ll", instance, 0L);
    }

    private List<String> enumerateInstanceExtensions(Mem mem) {
        ByteBuffer count = mem.alloc(4);
        check("vkEnumerateInstanceExtensionProperties",
                call("vkEnumerateInstanceExtensionProperties", "i:lll", 0L, mem.addr(count), 0L));
        return readExtensionNames(mem, count.getInt(0), (n, buf) -> call("vkEnumerateInstanceExtensionProperties",
                "i:lll", 0L, mem.addr(n), mem.addr(buf)));
    }

    private long createInstance(Mem mem, boolean enumeration) {
        ByteBuffer app = mem.alloc(48);
        app.putLong(16, mem.addr(mem.cstr("KAGAYAKI"))).putLong(32, mem.addr(mem.cstr("KAGAYAKI")))
                .putInt(44, API_VERSION_1_2);
        ByteBuffer info = mem.alloc(64);
        info.putInt(0, 1).putLong(24, mem.addr(app));
        if (enumeration) {
            info.putInt(16, ENUMERATE_PORTABILITY_BIT).putInt(48, 1)
                    .putLong(56, mem.addr(mem.pointers(List.of(PORTABILITY_ENUMERATION))));
        }
        ByteBuffer out = mem.alloc(8);
        check("vkCreateInstance", call("vkCreateInstance", "i:lll", mem.addr(info), 0L, mem.addr(out)));
        return out.getLong(0);
    }

    private long[] enumeratePhysicalDevices(Mem mem) {
        ByteBuffer count = mem.alloc(4);
        check("vkEnumeratePhysicalDevices", call("vkEnumeratePhysicalDevices", "i:lll", instance,
                mem.addr(count), 0L));
        int n = count.getInt(0);
        ByteBuffer devices = mem.alloc(Math.max(8, n * 8));
        check("vkEnumeratePhysicalDevices", call("vkEnumeratePhysicalDevices", "i:lll", instance,
                mem.addr(count), mem.addr(devices)));
        long[] result = new long[n];
        for (int i = 0; i < n; i++) {
            result[i] = devices.getLong(i * 8);
        }
        return result;
    }

    private PortabilityReport inspect(Mem mem, boolean enumeration) {
        ByteBuffer props = mem.alloc(1024);
        call("vkGetPhysicalDeviceProperties", "v:ll", physicalDevice, mem.addr(props));
        int apiVersion = props.getInt(0);
        String name = cString(props, 20);
        ByteBuffer count = mem.alloc(4);
        check("vkEnumerateDeviceExtensionProperties", call("vkEnumerateDeviceExtensionProperties", "i:llll",
                physicalDevice, 0L, mem.addr(count), 0L));
        List<String> deviceExtensions = readExtensionNames(mem, count.getInt(0), (n, buf) -> call(
                "vkEnumerateDeviceExtensionProperties", "i:llll", physicalDevice, 0L, mem.addr(n),
                mem.addr(buf)));
        boolean subset = deviceExtensions.contains(PORTABILITY_SUBSET);
        List<String> enabled = subset ? List.of(PORTABILITY_SUBSET) : List.of();
        List<String> unsupported = new ArrayList<>();
        if (subset) {
            ByteBuffer subsetFeatures = mem.alloc(80);
            subsetFeatures.putInt(0, 1000163000);
            ByteBuffer features2 = mem.alloc(512);
            features2.putInt(0, 1000059000).putLong(8, mem.addr(subsetFeatures));
            call("vkGetPhysicalDeviceFeatures2", "v:ll", physicalDevice, mem.addr(features2));
            for (int i = 0; i < SUBSET_FEATURES.length; i++) {
                if (subsetFeatures.getInt(16 + 4 * i) == 0) {
                    unsupported.add(SUBSET_FEATURES[i]);
                }
            }
        }
        return new PortabilityReport(library, isLoader(library), name, apiVersion, enumeration, subset, enabled,
                unsupported);
    }

    private interface Enumerator {
        int run(ByteBuffer count, ByteBuffer buffer);
    }

    private List<String> readExtensionNames(Mem mem, int count, Enumerator enumerator) {
        ByteBuffer n = mem.alloc(4).putInt(0, count);
        ByteBuffer buffer = mem.alloc(Math.max(260, count * 260));
        check("vkEnumerate*ExtensionProperties", enumerator.run(n, buffer));
        List<String> names = new ArrayList<>();
        for (int i = 0; i < n.getInt(0); i++) {
            names.add(cString(buffer, i * 260));
        }
        return names;
    }

    private int graphicsQueueFamily(Mem mem) {
        ByteBuffer count = mem.alloc(4);
        call("vkGetPhysicalDeviceQueueFamilyProperties", "v:lll", physicalDevice, mem.addr(count), 0L);
        int n = count.getInt(0);
        ByteBuffer families = mem.alloc(Math.max(24, n * 24));
        call("vkGetPhysicalDeviceQueueFamilyProperties", "v:lll", physicalDevice, mem.addr(count),
                mem.addr(families));
        for (int i = 0; i < n; i++) {
            if ((families.getInt(i * 24) & 1) != 0) {
                return i;
            }
        }
        throw new MoltenVkException("Keine Graphics-Queue-Familie");
    }

    private long allocateFor(Mem mem, long device, String requirementsFunction, long object, int flags) {
        ByteBuffer req = mem.alloc(24);
        call(requirementsFunction, "v:lll", device, object, mem.addr(req));
        ByteBuffer memProps = mem.alloc(1024);
        call("vkGetPhysicalDeviceMemoryProperties", "v:ll", physicalDevice, mem.addr(memProps));
        int typeBits = req.getInt(16);
        int typeIndex = -1;
        for (int i = 0; i < memProps.getInt(0) && typeIndex < 0; i++) {
            boolean allowed = (typeBits & (1 << i)) != 0;
            if (allowed && (memProps.getInt(4 + 8 * i) & flags) == flags) {
                typeIndex = i;
            }
        }
        if (typeIndex < 0) {
            throw new MoltenVkException("Kein passender Speichertyp (Flags " + flags + ")");
        }
        ByteBuffer info = mem.alloc(32);
        info.putInt(0, 5).putLong(16, req.getLong(0)).putInt(24, typeIndex);
        ByteBuffer out = mem.alloc(8);
        check("vkAllocateMemory", call("vkAllocateMemory", "i:llll", device, mem.addr(info), 0L, mem.addr(out)));
        return out.getLong(0);
    }

    private void recordClearAndCopy(Mem mem, long cmd, long image, long buffer, int width, int height) {
        ByteBuffer begin = mem.alloc(32);
        begin.putInt(0, 42);
        check("vkBeginCommandBuffer", call("vkBeginCommandBuffer", "i:ll", cmd, mem.addr(begin)));
        barrier(mem, cmd, image, 0, 0x1000, 0, 7, 1, 0x1000);
        ByteBuffer color = mem.alloc(16);
        color.putFloat(0, 1.0f).putFloat(4, 0.0f).putFloat(8, 1.0f).putFloat(12, 1.0f);
        ByteBuffer range = mem.alloc(20);
        range.putInt(0, 1).putInt(8, 1).putInt(16, 1);
        call("vkCmdClearColorImage", "v:llilil", cmd, image, 7, mem.addr(color), 1, mem.addr(range));
        barrier(mem, cmd, image, 0x1000, 0x800, 7, 6, 0x1000, 0x1000);
        ByteBuffer region = mem.alloc(56);
        region.putInt(16, 1).putInt(28, 1).putInt(44, width).putInt(48, height).putInt(52, 1);
        call("vkCmdCopyImageToBuffer", "v:llilil", cmd, image, 6, buffer, 1, mem.addr(region));
        check("vkEndCommandBuffer", call("vkEndCommandBuffer", "i:l", cmd));
    }

    private void barrier(Mem mem, long cmd, long image, int srcAccess, int dstAccess, int oldLayout,
                         int newLayout, int srcStage, int dstStage) {
        ByteBuffer b = mem.alloc(72);
        b.putInt(0, 45).putInt(16, srcAccess).putInt(20, dstAccess).putInt(24, oldLayout).putInt(28, newLayout)
                .putInt(32, -1).putInt(36, -1).putLong(40, image).putInt(48, 1).putInt(56, 1).putInt(64, 1);
        call("vkCmdPipelineBarrier", "v:liiiililil", cmd, srcStage, dstStage, 0, 0, 0L, 0, 0L,
                1, mem.addr(b));
    }

    private void destroy(String function, long device, long object) {
        if (object != 0) {
            call(function, "v:lll", device, object, 0L);
        }
    }

    private static int argb(ByteBuffer rgba, int offset) {
        int r = rgba.get(offset) & 0xFF;
        int g = rgba.get(offset + 1) & 0xFF;
        int b = rgba.get(offset + 2) & 0xFF;
        int a = rgba.get(offset + 3) & 0xFF;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static void check(String function, int result) {
        if (result != VK_SUCCESS) {
            throw new MoltenVkException(function + " lieferte VkResult " + result);
        }
    }

    private static String cString(ByteBuffer buffer, int offset) {
        int end = offset;
        while (buffer.get(end) != 0) {
            end++;
        }
        byte[] bytes = new byte[end - offset];
        buffer.get(offset, bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** Ruft eine Vulkan-Funktion; Signatur {@code <Ergebnis>:<Argumente>} mit {@code i}, {@code l}, {@code v}. */
    private int call(String function, String signature, Object... arguments) {
        try {
            Object result = handle(function, signature).invokeWithArguments(arguments);
            return result instanceof Integer i ? i : 0;
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new MoltenVkException(function + " fehlgeschlagen", t);
        }
    }

    private MethodHandle handle(String function, String signature) {
        return handles.computeIfAbsent(function, name -> {
            Object address = ForeignFunctions.find(lookup, name)
                    .orElseThrow(() -> new MoltenVkException("Symbol fehlt in MoltenVK: " + name));
            String[] parts = signature.split(":");
            Object[] args = new Object[parts[1].length()];
            for (int i = 0; i < args.length; i++) {
                args[i] = ForeignFunctions.layout(parts[1].charAt(i) == 'i' ? "int" : "long");
            }
            Object result = switch (parts[0]) {
                case "v" -> null;
                case "i" -> ForeignFunctions.layout("int");
                default -> ForeignFunctions.layout("long");
            };
            return ForeignFunctions.downcall(linker, address, result, args);
        });
    }

    private static ByteBuffer nativeView(long address, long size) {
        try {
            Class<?> segment = Class.forName("java.lang.foreign.MemorySegment");
            Object base = segment.getMethod("ofAddress", long.class).invoke(null, address);
            Object sized = segment.getMethod("reinterpret", long.class).invoke(base, size);
            return ((ByteBuffer) segment.getMethod("asByteBuffer").invoke(sized)).order(ByteOrder.nativeOrder());
        } catch (ReflectiveOperationException e) {
            throw new MoltenVkException("Native Sicht nicht erzeugbar", e);
        }
    }

    /** Hält native Direct-Buffer bis zum Ende eines Aufrufs am Leben und liefert ihre Adressen. */
    private static final class Mem {

        private final List<ByteBuffer> keep = new ArrayList<>();

        ByteBuffer alloc(int bytes) {
            ByteBuffer buffer = ByteBuffer.allocateDirect(bytes).order(ByteOrder.nativeOrder());
            keep.add(buffer);
            return buffer;
        }

        ByteBuffer cstr(String text) {
            byte[] raw = text.getBytes(StandardCharsets.UTF_8);
            ByteBuffer buffer = alloc(raw.length + 1);
            buffer.put(0, raw);
            return buffer;
        }

        ByteBuffer pointers(List<String> strings) {
            ByteBuffer array = alloc(Math.max(8, strings.size() * 8));
            for (int i = 0; i < strings.size(); i++) {
                array.putLong(i * 8, addr(cstr(strings.get(i))));
            }
            return array;
        }

        long addr(ByteBuffer buffer) {
            try {
                Class<?> segment = Class.forName("java.lang.foreign.MemorySegment");
                Method ofBuffer = segment.getMethod("ofBuffer", java.nio.Buffer.class);
                return (Long) segment.getMethod("address").invoke(ofBuffer.invoke(null, buffer));
            } catch (ReflectiveOperationException e) {
                throw new MoltenVkException("Adresse nicht ermittelbar", e);
            }
        }

        void release() {
            keep.clear();
        }
    }
}
