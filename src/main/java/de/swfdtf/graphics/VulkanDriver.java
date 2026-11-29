package de.swfdtf.graphics;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Service-Provider-Schnittstelle zum Vulkan-Loader ({@code #4622}).
 *
 * <p>Ein natives Backend (LWJGL-{@code vulkan}-Bindings bzw. FFM gegen {@code libvulkan}/MoltenVK) bildet diese
 * Aufrufe eins zu eins auf {@code vkCreateInstance}, {@code vkEnumeratePhysicalDevices}, {@code vkCreateDevice},
 * {@code vkCreate*}/{@code vkDestroy*} und den {@code VK_EXT_debug_utils}-Messenger ab. Der Build enthält bewusst keine
 * {@code lwjgl-vulkan}-Abhängigkeit; mitgeliefert wird die headless Referenz {@link HeadlessVulkanDriver}.</p>
 */
public interface VulkanDriver {

    /**
     * Anforderung von Queues einer Familie ({@code VkDeviceQueueCreateInfo}).
     *
     * @param familyIndex Familienindex
     * @param queueCount  Anzahl Queues
     */
    record QueueRequest(int familyIndex, int queueCount) {
    }

    /**
     * Ein Glied der {@code pNext}-Feature-Chain von {@code VkDeviceCreateInfo}.
     *
     * @param structure Strukturname (z. B. {@code VkPhysicalDeviceVulkan13Features})
     * @param enabled   in dieser Struktur eingeschaltete Merkmale
     */
    record FeatureStruct(String structure, Set<VulkanFeature> enabled) {

        /**
         * Validiert und kopiert die Werte.
         *
         * @param structure Strukturname
         * @param enabled   Merkmale
         */
        public FeatureStruct {
            Objects.requireNonNull(structure, "structure");
            enabled = Set.copyOf(enabled);
        }
    }

    /** Fehler eines Vulkan-Aufrufs ({@code VkResult} ungleich {@code VK_SUCCESS}). */
    final class VulkanException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Beschreibung inkl. {@code VkResult}
         */
        public VulkanException(String message) {
            super(message);
        }
    }

    /**
     * Name des Loaders bzw. der Implementierung.
     *
     * @return Name
     */
    String loaderName();

    /**
     * Gibt an, ob die Loader-Bibliothek ({@code libvulkan}, {@code vulkan-1.dll}, MoltenVK) geladen werden konnte.
     *
     * @return {@code true}, wenn verfügbar
     */
    boolean loaderAvailable();

    /**
     * Erzeugt eine Instance.
     *
     * @param applicationName Anwendungsname
     * @param apiVersion      angeforderte API-Version
     * @param validation      ob die Validation-Layer (inkl. Synchronization-Validation) aktiviert werden
     * @return Instance-Handle
     * @throws VulkanException wenn kein Loader vorhanden ist ({@code VK_ERROR_INCOMPATIBLE_DRIVER})
     */
    long createInstance(String applicationName, int apiVersion, boolean validation);

    /**
     * Zählt die physischen Geräte auf.
     *
     * @param instance Instance
     * @return Geräte
     */
    List<VulkanPhysicalDeviceInfo> enumeratePhysicalDevices(long instance);

    /**
     * Erzeugt ein logisches Gerät.
     *
     * @param instance     Instance
     * @param physical     physisches Gerät
     * @param queues       Queue-Anforderungen
     * @param featureChain Feature-Chain
     * @param extensions   Geräte-Extensions
     * @return Device-Handle
     * @throws VulkanException bei {@code VK_ERROR_FEATURE_NOT_PRESENT} u. ä.
     */
    long createDevice(long instance, VulkanPhysicalDeviceInfo physical, List<QueueRequest> queues,
                      List<FeatureStruct> featureChain, List<String> extensions);

    /**
     * Erzeugt ein Kind-Objekt eines Geräts.
     *
     * @param device Gerät
     * @param type   Objekttyp
     * @return Handle
     */
    long createObject(long device, VulkanObjectType type);

    /**
     * Zerstört ein Kind-Objekt.
     *
     * @param device Gerät
     * @param handle Objekt-Handle
     */
    void destroyObject(long device, long handle);

    /**
     * Zerstört ein logisches Gerät ({@code vkDestroyDevice}).
     *
     * @param device Gerät
     */
    void destroyDevice(long device);

    /**
     * Zerstört eine Instance.
     *
     * @param instance Instance
     */
    void destroyInstance(long instance);

    /**
     * Bisher gemeldete Validation-Meldungen (Fehler und Warnungen der Validation-Layer).
     *
     * @return Meldungen in Meldungsreihenfolge
     */
    List<String> validationMessages();
}
