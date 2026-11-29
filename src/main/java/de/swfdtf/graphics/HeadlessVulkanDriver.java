package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Headless Referenz-Implementierung von {@link VulkanDriver} ({@code #4622}).
 *
 * <p>Bildet den Lebenszyklus von Instance, Gerät und Kind-Objekten mit den Prüfungen nach, die die
 * Khronos-Validation-Layer an diesen Stellen vornehmen: nicht unterstützte Merkmale/Extensions, ungültige
 * Queue-Familien, nicht zerstörte Kind-Objekte beim {@code vkDestroyDevice}, nicht zerstörte Geräte beim
 * {@code vkDestroyInstance}, doppelte oder unbekannte Handles. Verstöße landen in {@link #validationMessages()}.
 * Zusätzlich zählt der Treiber je {@link VulkanObjectType} erzeugte und lebende Objekte.</p>
 *
 * <p>{@link #lavapipe()} beschreibt ein Mesa-Lavapipe-artiges CPU-Gerät (Vulkan 1.3, eine Queue-Familie für
 * Grafik/Compute/Transfer); {@link #missingLoader()} simuliert ein System ohne {@code libvulkan}. Es wird nichts
 * gerendert und keine native Bibliothek geladen.</p>
 */
public final class HeadlessVulkanDriver implements VulkanDriver {

    private final String loaderName;
    private final boolean loaderAvailable;
    private final List<VulkanPhysicalDeviceInfo> devices;
    private final List<String> messages = new ArrayList<>();
    private final Set<Long> instances = new HashSet<>();
    private final Map<Long, Long> deviceOwner = new HashMap<>();
    private final Map<Long, Map<Long, VulkanObjectType>> objects = new HashMap<>();
    private final Map<VulkanObjectType, Integer> created = new EnumMap<>(VulkanObjectType.class);
    private long nextHandle = 0x1000;

    /**
     * Erzeugt einen Treiber mit frei gewählten Geräten.
     *
     * @param loaderName      Name des simulierten Loaders
     * @param loaderAvailable ob die Loader-Bibliothek „gefunden“ wird
     * @param devices         physische Geräte
     */
    public HeadlessVulkanDriver(String loaderName, boolean loaderAvailable, List<VulkanPhysicalDeviceInfo> devices) {
        this.loaderName = Objects.requireNonNull(loaderName, "loaderName");
        this.loaderAvailable = loaderAvailable;
        this.devices = List.copyOf(devices);
    }

    /**
     * Lavapipe-artiges CPU-Gerät mit Vulkan 1.3 und allen {@link VulkanFeature}s.
     *
     * @return Treiber
     */
    public static HeadlessVulkanDriver lavapipe() {
        return new HeadlessVulkanDriver("headless-lavapipe", true, List.of(lavapipeDevice()));
    }

    /**
     * Beschreibung des Lavapipe-artigen CPU-Geräts.
     *
     * @return Gerät
     */
    public static VulkanPhysicalDeviceInfo lavapipeDevice() {
        return new VulkanPhysicalDeviceInfo("llvmpipe (headless reference)", VulkanPhysicalDeviceInfo.DeviceType.CPU,
                VulkanPhysicalDeviceInfo.apiVersion(1, 3, 255),
                List.of(new VulkanPhysicalDeviceInfo.QueueFamily(0, 1, true, true, true)),
                EnumSet.allOf(VulkanFeature.class), 16384);
    }

    /**
     * Simuliert ein System ohne Vulkan-Loader.
     *
     * @return Treiber, dessen {@link #createInstance} fehlschlägt
     */
    public static HeadlessVulkanDriver missingLoader() {
        return new HeadlessVulkanDriver("libvulkan (nicht gefunden)", false, List.of());
    }

    @Override
    public String loaderName() {
        return loaderName;
    }

    @Override
    public boolean loaderAvailable() {
        return loaderAvailable;
    }

    @Override
    public synchronized long createInstance(String applicationName, int apiVersion, boolean validation) {
        if (!loaderAvailable) {
            throw new VulkanException("VK_ERROR_INCOMPATIBLE_DRIVER: Vulkan-Loader nicht verfügbar (" + loaderName
                    + ")");
        }
        long handle = nextHandle++;
        instances.add(handle);
        return handle;
    }

    @Override
    public synchronized List<VulkanPhysicalDeviceInfo> enumeratePhysicalDevices(long instance) {
        requireInstance(instance, "vkEnumeratePhysicalDevices");
        return devices;
    }

    @Override
    public synchronized long createDevice(long instance, VulkanPhysicalDeviceInfo physical,
                                          List<QueueRequest> queues, List<FeatureStruct> featureChain,
                                          List<String> extensions) {
        requireInstance(instance, "vkCreateDevice");
        if (!devices.contains(physical)) {
            throw new VulkanException("VK_ERROR_INITIALIZATION_FAILED: unbekanntes physisches Gerät");
        }
        Set<Integer> families = new HashSet<>();
        for (QueueRequest q : queues) {
            if (q.familyIndex() < 0 || q.familyIndex() >= physical.queueFamilies().size()) {
                messages.add("VUID-VkDeviceQueueCreateInfo-queueFamilyIndex-00381: Familie " + q.familyIndex());
                throw new VulkanException("VK_ERROR_INITIALIZATION_FAILED: ungültige Queue-Familie");
            }
            if (q.queueCount() < 1 || q.queueCount() > physical.queueFamilies().get(q.familyIndex()).queueCount()) {
                messages.add("VUID-VkDeviceQueueCreateInfo-queueCount-00382: " + q.queueCount());
            }
            if (!families.add(q.familyIndex())) {
                messages.add("VUID-VkDeviceCreateInfo-queueFamilyIndex-02802: Familie doppelt angefordert");
            }
        }
        Set<String> structures = new HashSet<>();
        for (FeatureStruct fs : featureChain) {
            if (!structures.add(fs.structure())) {
                messages.add("VUID-VkDeviceCreateInfo-pNext-pNext: Struktur doppelt in der Chain: " + fs.structure());
            }
            for (VulkanFeature f : fs.enabled()) {
                if (!fs.structure().equals(f.featureStructure())) {
                    messages.add("VUID-VkDeviceCreateInfo-pNext: " + f + " gehört nicht in " + fs.structure());
                }
                if (VulkanPhysicalDeviceInfo.minor(physical.apiVersion()) < f.minMinorVersion()) {
                    messages.add("VUID-VkDeviceCreateInfo-pNext-02830: " + fs.structure()
                            + " erfordert Vulkan 1." + f.minMinorVersion());
                }
                if (!physical.features().contains(f)) {
                    throw new VulkanException("VK_ERROR_FEATURE_NOT_PRESENT: " + f);
                }
            }
        }
        for (String ext : extensions) {
            boolean known = false;
            for (VulkanFeature f : physical.features()) {
                known |= ext.equals(f.extension());
            }
            if (!known) {
                throw new VulkanException("VK_ERROR_EXTENSION_NOT_PRESENT: " + ext);
            }
        }
        long handle = nextHandle++;
        deviceOwner.put(handle, instance);
        objects.put(handle, new HashMap<>());
        return handle;
    }

    @Override
    public synchronized long createObject(long device, VulkanObjectType type) {
        Map<Long, VulkanObjectType> children = requireDevice(device, "vkCreate" + type);
        long handle = nextHandle++;
        children.put(handle, type);
        created.merge(type, 1, Integer::sum);
        return handle;
    }

    @Override
    public synchronized void destroyObject(long device, long handle) {
        Map<Long, VulkanObjectType> children = requireDevice(device, "vkDestroy*");
        if (children.remove(handle) == null) {
            messages.add("VUID-vkDestroy-object-parameter: unbekanntes oder bereits zerstörtes Handle 0x"
                    + Long.toHexString(handle));
        }
    }

    @Override
    public synchronized void destroyDevice(long device) {
        Map<Long, VulkanObjectType> children = requireDevice(device, "vkDestroyDevice");
        for (Map.Entry<Long, VulkanObjectType> e : children.entrySet()) {
            messages.add("VUID-vkDestroyDevice-device-05137: " + e.getValue() + " 0x"
                    + Long.toHexString(e.getKey()) + " wurde nicht zerstört");
        }
        objects.remove(device);
        deviceOwner.remove(device);
    }

    @Override
    public synchronized void destroyInstance(long instance) {
        requireInstance(instance, "vkDestroyInstance");
        for (Map.Entry<Long, Long> e : deviceOwner.entrySet()) {
            if (e.getValue() == instance) {
                messages.add("VUID-vkDestroyInstance-instance-00629: VkDevice 0x" + Long.toHexString(e.getKey())
                        + " wurde nicht zerstört");
            }
        }
        instances.remove(instance);
    }

    @Override
    public synchronized List<String> validationMessages() {
        return List.copyOf(messages);
    }

    /**
     * Anzahl der seit Start erzeugten Objekte eines Typs.
     *
     * @param type Objekttyp
     * @return Anzahl
     */
    public synchronized int createdCount(VulkanObjectType type) {
        return created.getOrDefault(type, 0);
    }

    /**
     * Anzahl der lebenden Objekte eines Typs über alle Geräte.
     *
     * @param type Objekttyp
     * @return Anzahl
     */
    public synchronized int liveCount(VulkanObjectType type) {
        int n = 0;
        for (Map<Long, VulkanObjectType> children : objects.values()) {
            for (VulkanObjectType t : children.values()) {
                if (t == type) {
                    n++;
                }
            }
        }
        return n;
    }

    /**
     * Anzahl lebender logischer Geräte.
     *
     * @return Anzahl
     */
    public synchronized int liveDeviceCount() {
        return deviceOwner.size();
    }

    /**
     * Anzahl lebender Instances.
     *
     * @return Anzahl
     */
    public synchronized int liveInstanceCount() {
        return instances.size();
    }

    private void requireInstance(long instance, String call) {
        if (!instances.contains(instance)) {
            messages.add("VUID-" + call + "-instance-parameter: ungültige Instance 0x" + Long.toHexString(instance));
            throw new VulkanException("VK_ERROR_INITIALIZATION_FAILED: ungültige Instance");
        }
    }

    private Map<Long, VulkanObjectType> requireDevice(long device, String call) {
        Map<Long, VulkanObjectType> children = objects.get(device);
        if (children == null) {
            messages.add("VUID-" + call + "-device-parameter: ungültiges Gerät 0x" + Long.toHexString(device));
            throw new VulkanException("VK_ERROR_DEVICE_LOST: ungültiges Gerät");
        }
        return children;
    }
}
