package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Vulkan-1.3-Backend-Kern: Instance, Wahl des physischen Geräts, Queue-Familien (Graphics/Compute/Transfer) und
 * logisches Gerät mit Feature-Chain ({@code #4622}).
 *
 * <p>Die Auswahl- und Aufbaulogik ist reines Java und arbeitet gegen die SPI {@link VulkanDriver}; der Build
 * liefert nur die headless Referenz {@link HeadlessVulkanDriver} mit. Ablauf von {@link #create}:</p>
 * <ol>
 *   <li>{@code vkCreateInstance} mit API 1.3 (optional mit Validation-Layern),</li>
 *   <li>Gerätewahl: Vulkan ≥ 1.3, alle geforderten Merkmale, mindestens eine Grafik-Queue; Präferenz diskret →
 *       integriert → virtuell → CPU, bei Gleichstand höhere API-Version,</li>
 *   <li>Queue-Familien: Grafik; Compute bevorzugt asynchron (ohne Grafik-Bit); Transfer bevorzugt dediziert (weder
 *       Grafik noch Compute) — sonst Rückfall auf eine gemeinsame Familie,</li>
 *   <li>Feature-Chain nach Struktur gruppiert ({@code VkPhysicalDeviceVulkan12Features} →
 *       {@code VkPhysicalDeviceVulkan13Features}) plus Extensions wie {@code VK_EXT_memory_budget}.</li>
 * </ol>
 * <p>{@link #close()} zerstört alle über {@link #createObject} angelegten Objekte, dann Gerät und Instance.</p>
 */
public final class VulkanDevice implements AutoCloseable {

    /** {@code VK_API_VERSION_1_3}. */
    public static final int API_VERSION_1_3 = VulkanPhysicalDeviceInfo.apiVersion(1, 3, 0);

    /** Standardmerkmale des KAGAYAKI-Vulkan-Pfads. */
    public static final Set<VulkanFeature> DEFAULT_FEATURES = Collections.unmodifiableSet(EnumSet.of(
            VulkanFeature.DYNAMIC_RENDERING, VulkanFeature.SYNCHRONIZATION_2, VulkanFeature.TIMELINE_SEMAPHORE,
            VulkanFeature.DESCRIPTOR_INDEXING));

    /** Kein passendes Gerät bzw. kein Loader vorhanden. */
    public static final class VulkanUnavailableException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Grund
         * @param cause   Ursache oder {@code null}
         */
        public VulkanUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Gewählte Queue-Familien.
     *
     * @param graphics Grafik-Familie
     * @param compute  Compute-Familie
     * @param transfer Transfer-Familie
     */
    public record QueueFamilies(int graphics, int compute, int transfer) {

        /**
         * Gibt an, ob Compute auf einer eigenen Familie läuft.
         *
         * @return {@code true} bei asynchronem Compute
         */
        public boolean asyncCompute() {
            return compute != graphics;
        }

        /**
         * Gibt an, ob Transfers auf einer eigenen Familie laufen.
         *
         * @return {@code true} bei dedizierter Transfer-Familie
         */
        public boolean dedicatedTransfer() {
            return transfer != graphics && transfer != compute;
        }

        /**
         * Liefert die verschiedenen Familien in der Reihenfolge Grafik, Compute, Transfer.
         *
         * @return eindeutige Familienindizes
         */
        public List<Integer> distinct() {
            return List.copyOf(new LinkedHashSet<>(List.of(graphics, compute, transfer)));
        }
    }

    private final VulkanDriver driver;
    private final long instance;
    private final long device;
    private final VulkanPhysicalDeviceInfo physicalDevice;
    private final QueueFamilies queueFamilies;
    private final Set<VulkanFeature> enabledFeatures;
    private final List<VulkanDriver.FeatureStruct> featureChain;
    private final List<String> extensions;
    private final Set<Long> ownedObjects = new LinkedHashSet<>();
    private boolean closed;

    private VulkanDevice(VulkanDriver driver, long instance, long device, VulkanPhysicalDeviceInfo physicalDevice,
                         QueueFamilies queueFamilies, Set<VulkanFeature> enabledFeatures,
                         List<VulkanDriver.FeatureStruct> featureChain, List<String> extensions) {
        this.driver = driver;
        this.instance = instance;
        this.device = device;
        this.physicalDevice = physicalDevice;
        this.queueFamilies = queueFamilies;
        this.enabledFeatures = enabledFeatures;
        this.featureChain = featureChain;
        this.extensions = extensions;
    }

    /**
     * Initialisiert Instance und logisches Gerät.
     *
     * @param driver          Loader-SPI
     * @param applicationName Anwendungsname
     * @param required        geforderte Merkmale
     * @param validation      Validation-Layer aktivieren
     * @return Gerät
     * @throws VulkanUnavailableException ohne Loader oder ohne geeignetes Gerät
     */
    public static VulkanDevice create(VulkanDriver driver, String applicationName, Set<VulkanFeature> required,
                                      boolean validation) {
        Objects.requireNonNull(driver, "driver");
        Set<VulkanFeature> features = required.isEmpty() ? EnumSet.noneOf(VulkanFeature.class)
                : EnumSet.copyOf(required);
        if (!driver.loaderAvailable()) {
            throw new VulkanUnavailableException("Vulkan-Loader nicht verfügbar: " + driver.loaderName(), null);
        }
        long instance;
        try {
            instance = driver.createInstance(applicationName, API_VERSION_1_3, validation);
        } catch (VulkanDriver.VulkanException e) {
            throw new VulkanUnavailableException(e.getMessage(), e);
        }
        try {
            VulkanPhysicalDeviceInfo physical = selectPhysicalDevice(driver.enumeratePhysicalDevices(instance),
                    features);
            if (physical == null) {
                throw new VulkanUnavailableException("Kein Vulkan-1.3-Gerät mit " + features, null);
            }
            QueueFamilies families = selectQueueFamilies(physical);
            List<VulkanDriver.QueueRequest> queues = new ArrayList<>();
            for (int family : families.distinct()) {
                queues.add(new VulkanDriver.QueueRequest(family, 1));
            }
            List<VulkanDriver.FeatureStruct> chain = buildFeatureChain(features);
            List<String> extensions = new ArrayList<>();
            for (VulkanFeature f : features) {
                if (f.extension() != null) {
                    extensions.add(f.extension());
                }
            }
            long device = driver.createDevice(instance, physical, queues, chain, extensions);
            return new VulkanDevice(driver, instance, device, physical, families,
                    Collections.unmodifiableSet(features), chain, List.copyOf(extensions));
        } catch (RuntimeException e) {
            driver.destroyInstance(instance);
            if (e instanceof VulkanUnavailableException u) {
                throw u;
            }
            throw new VulkanUnavailableException(e.getMessage(), e);
        }
    }

    /**
     * Wählt das beste geeignete physische Gerät.
     *
     * @param candidates Geräte
     * @param required   geforderte Merkmale
     * @return Gerät oder {@code null}, wenn keines geeignet ist
     */
    public static VulkanPhysicalDeviceInfo selectPhysicalDevice(List<VulkanPhysicalDeviceInfo> candidates,
                                                                Set<VulkanFeature> required) {
        VulkanPhysicalDeviceInfo best = null;
        for (VulkanPhysicalDeviceInfo c : candidates) {
            boolean hasGraphics = c.queueFamilies().stream().anyMatch(VulkanPhysicalDeviceInfo.QueueFamily::graphics);
            if (!c.supportsVulkan13() || !c.features().containsAll(required) || !hasGraphics) {
                continue;
            }
            if (best == null || c.type().ordinal() < best.type().ordinal()
                    || (c.type() == best.type() && Integer.compareUnsigned(c.apiVersion(), best.apiVersion()) > 0)) {
                best = c;
            }
        }
        return best;
    }

    /**
     * Wählt Grafik-, Compute- und Transfer-Familie.
     *
     * @param device physisches Gerät
     * @return Familien
     * @throws IllegalArgumentException ohne Grafik-Familie
     */
    public static QueueFamilies selectQueueFamilies(VulkanPhysicalDeviceInfo device) {
        int graphics = -1;
        int asyncCompute = -1;
        int dedicatedTransfer = -1;
        int nonGraphicsTransfer = -1;
        for (VulkanPhysicalDeviceInfo.QueueFamily f : device.queueFamilies()) {
            if (f.graphics() && graphics < 0) {
                graphics = f.index();
            }
            if (f.compute() && !f.graphics() && asyncCompute < 0) {
                asyncCompute = f.index();
            }
            if (f.transfer() && !f.graphics() && !f.compute() && dedicatedTransfer < 0) {
                dedicatedTransfer = f.index();
            }
            if (f.transfer() && !f.graphics() && nonGraphicsTransfer < 0) {
                nonGraphicsTransfer = f.index();
            }
        }
        if (graphics < 0) {
            throw new IllegalArgumentException("Gerät ohne Grafik-Queue: " + device.name());
        }
        int compute = asyncCompute >= 0 ? asyncCompute : graphics;
        int transfer = dedicatedTransfer >= 0 ? dedicatedTransfer
                : nonGraphicsTransfer >= 0 ? nonGraphicsTransfer : compute;
        return new QueueFamilies(graphics, compute, transfer);
    }

    /**
     * Baut die {@code pNext}-Feature-Chain, gruppiert nach Struktur in aufsteigender Kern-Version.
     *
     * @param features Merkmale
     * @return Chain (ohne reine Extensions)
     */
    public static List<VulkanDriver.FeatureStruct> buildFeatureChain(Set<VulkanFeature> features) {
        Map<String, Set<VulkanFeature>> grouped = new LinkedHashMap<>();
        List<VulkanFeature> sorted = new ArrayList<>(features);
        sorted.sort((a, b) -> a.minMinorVersion() != b.minMinorVersion()
                ? Integer.compare(a.minMinorVersion(), b.minMinorVersion()) : a.compareTo(b));
        for (VulkanFeature f : sorted) {
            if (f.featureStructure() != null) {
                grouped.computeIfAbsent(f.featureStructure(), k -> EnumSet.noneOf(VulkanFeature.class)).add(f);
            }
        }
        List<VulkanDriver.FeatureStruct> chain = new ArrayList<>();
        grouped.forEach((structure, enabled) -> chain.add(new VulkanDriver.FeatureStruct(structure, enabled)));
        return List.copyOf(chain);
    }

    /**
     * Erzeugt ein Kind-Objekt, das beim {@link #close()} automatisch zerstört wird.
     *
     * @param type Objekttyp
     * @return Handle
     */
    public synchronized long createObject(VulkanObjectType type) {
        requireOpen();
        long handle = driver.createObject(device, type);
        ownedObjects.add(handle);
        return handle;
    }

    /**
     * Zerstört ein Kind-Objekt vorzeitig.
     *
     * @param handle Handle
     */
    public synchronized void destroyObject(long handle) {
        requireOpen();
        ownedObjects.remove(handle);
        driver.destroyObject(device, handle);
    }

    /**
     * Treiber-SPI.
     *
     * @return Treiber
     */
    public VulkanDriver driver() {
        return driver;
    }

    /**
     * Gewähltes physisches Gerät.
     *
     * @return Gerät
     */
    public VulkanPhysicalDeviceInfo physicalDevice() {
        return physicalDevice;
    }

    /**
     * Gewählte Queue-Familien.
     *
     * @return Familien
     */
    public QueueFamilies queueFamilies() {
        return queueFamilies;
    }

    /**
     * Aktivierte Merkmale.
     *
     * @return Merkmale
     */
    public Set<VulkanFeature> enabledFeatures() {
        return enabledFeatures;
    }

    /**
     * Prüft ein aktiviertes Merkmal.
     *
     * @param feature Merkmal
     * @return {@code true}, wenn aktiviert
     */
    public boolean isEnabled(VulkanFeature feature) {
        return enabledFeatures.contains(feature);
    }

    /**
     * Verwendete Feature-Chain.
     *
     * @return Chain
     */
    public List<VulkanDriver.FeatureStruct> featureChain() {
        return featureChain;
    }

    /**
     * Aktivierte Geräte-Extensions.
     *
     * @return Extensions
     */
    public List<String> extensions() {
        return extensions;
    }

    /**
     * Logisches Geräte-Handle.
     *
     * @return Handle
     */
    public long handle() {
        return device;
    }

    /**
     * Gibt an, ob das Gerät bereits zerstört ist.
     *
     * @return {@code true} nach {@link #close()}
     */
    public synchronized boolean isClosed() {
        return closed;
    }

    /** Zerstört Kind-Objekte (in umgekehrter Erzeugungsreihenfolge), Gerät und Instance. */
    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        List<Long> reverse = new ArrayList<>(ownedObjects);
        Collections.reverse(reverse);
        for (long handle : reverse) {
            driver.destroyObject(device, handle);
        }
        ownedObjects.clear();
        driver.destroyDevice(device);
        driver.destroyInstance(instance);
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("VulkanDevice ist bereits zerstört");
        }
    }
}
