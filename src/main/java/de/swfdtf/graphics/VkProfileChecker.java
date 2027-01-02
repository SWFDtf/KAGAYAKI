package de.swfdtf.graphics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Validierung physischer Vulkan-Geräte gegen Vulkan-Profiles-JSON ({@code VP_KHR_roadmap_2022} oder das
 * KAGAYAKI-Mindestprofil) ({@code #4753}).
 *
 * <p>Liest eine JSON-Profildefinition im Stil des Khronos-Vulkan-Profiles-Schemas (API-Version, benötigte
 * {@link VulkanFeature}-Merkmale, minimale 2D-Texturgröße, Queue-Anforderungen) und prüft ein
 * {@link VulkanPhysicalDeviceInfo} beim Start. Fehlt z. B. {@link VulkanFeature#DESCRIPTOR_INDEXING}, wird das
 * Gerät mit einer klaren, deutschsprachigen Fehlermeldung abgewiesen.</p>
 */
public final class VkProfileChecker {

    /** Eingebautes JSON-Profil für {@code VP_KHR_roadmap_2022} (Vulkan 1.3 + Kernmerkmale). */
    public static final String VP_KHR_ROADMAP_2022_JSON = """
            {
              "profile": "VP_KHR_roadmap_2022",
              "apiVersion": "1.3.204",
              "minMaxImageDimension2D": 4096,
              "requireGraphicsQueue": true,
              "requireComputeQueue": true,
              "features": [
                "DYNAMIC_RENDERING",
                "SYNCHRONIZATION_2",
                "TIMELINE_SEMAPHORE",
                "DESCRIPTOR_INDEXING",
                "BUFFER_DEVICE_ADDRESS"
              ]
            }
            """;

    /** Eingebautes KAGAYAKI-Mindestprofil für Vulkan 1.3. */
    public static final String KAGAYAKI_MIN_1_3_JSON = """
            {
              "profile": "KAGAYAKI_MIN_1_3",
              "apiVersion": "1.3.0",
              "minMaxImageDimension2D": 4096,
              "requireGraphicsQueue": true,
              "requireComputeQueue": true,
              "features": [
                "DYNAMIC_RENDERING",
                "SYNCHRONIZATION_2",
                "TIMELINE_SEMAPHORE",
                "DESCRIPTOR_INDEXING"
              ]
            }
            """;

    /**
     * Geparstes Vulkan-Anforderungsprofil.
     *
     * @param name                   Profilname (z. B. {@code VP_KHR_roadmap_2022})
     * @param minApiVersion          gepackte Mindest-API-Version
     * @param minMaxImageDimension2D geforderte Mindest-2D-Bildkantenlänge
     * @param requireGraphicsQueue   ob mindestens eine Grafik-Queue-Familie vorhanden sein muss
     * @param requireComputeQueue    ob mindestens eine Compute-Queue-Familie vorhanden sein muss
     * @param requiredFeatures       geforderte Vulkan-Merkmale
     */
    public record Profile(
            String name,
            int minApiVersion,
            int minMaxImageDimension2D,
            boolean requireGraphicsQueue,
            boolean requireComputeQueue,
            Set<VulkanFeature> requiredFeatures
    ) {
        /** Validiert Profilname und kopiert die Merkmalsmenge defensiv. */
        public Profile {
            Objects.requireNonNull(name, "name");
            if (name.isBlank()) {
                throw new IllegalArgumentException("Profilname darf nicht leer sein");
            }
            if (minMaxImageDimension2D <= 0) {
                throw new IllegalArgumentException("minMaxImageDimension2D muss > 0 sein");
            }
            Objects.requireNonNull(requiredFeatures, "requiredFeatures");
            requiredFeatures = requiredFeatures.isEmpty()
                    ? Set.of()
                    : Collections.unmodifiableSet(EnumSet.copyOf(requiredFeatures));
        }
    }

    /**
     * Einzelner Verstoß eines physischen Geräts gegen das geprüfte Profil.
     *
     * @param category    Prüfbereich ({@code API_VERSION}, {@code FEATURE}, {@code LIMIT}, {@code QUEUE})
     * @param requirement geforderte Eigenschaft
     * @param actual      tatsächlicher Wert auf dem Gerät
     * @param message     verständliche deutschsprachige Fehlerbeschreibung
     */
    public record Violation(String category, String requirement, String actual, String message) {
        /** Validiert alle Felder. */
        public Violation {
            Objects.requireNonNull(category, "category");
            Objects.requireNonNull(requirement, "requirement");
            Objects.requireNonNull(actual, "actual");
            Objects.requireNonNull(message, "message");
        }
    }

    /**
     * Ergebnis der Profilprüfung.
     *
     * @param profileName    geprüftes Profil
     * @param deviceName     geprüftes Gerät
     * @param supported      {@code true}, wenn alle Profilanforderungen erfüllt sind
     * @param violations     Liste aller Verstöße (leer bei Erfolg)
     * @param summaryMessage zusammenfassende Startmeldung
     */
    public record ValidationResult(
            String profileName,
            String deviceName,
            boolean supported,
            List<Violation> violations,
            String summaryMessage
    ) {
        /** Kopiert die Verstoßliste defensiv. */
        public ValidationResult {
            Objects.requireNonNull(profileName, "profileName");
            Objects.requireNonNull(deviceName, "deviceName");
            violations = List.copyOf(Objects.requireNonNull(violations, "violations"));
            Objects.requireNonNull(summaryMessage, "summaryMessage");
        }
    }

    /**
     * Ausnahme beim Start, wenn das gewählte Vulkan-Gerät das geforderte Mindestprofil nicht erfüllt.
     */
    public static final class UnsupportedDeviceException extends IllegalStateException {

        private static final long serialVersionUID = 1L;
        private final transient ValidationResult result;

        /**
         * Erzeugt die Ausnahme mit dem vollständigen Prüfbericht.
         *
         * @param result fehlgeschlagenes Validierungsergebnis
         */
        public UnsupportedDeviceException(ValidationResult result) {
            super(Objects.requireNonNull(result, "result").summaryMessage());
            this.result = result;
        }

        /**
         * Liefert den zugehörigen Validierungsbericht.
         *
         * @return Validierungsbericht
         */
        public ValidationResult result() {
            return result;
        }
    }

    private final Profile profile;

    /**
     * Erzeugt einen Prüfer für das übergebene Vulkan-Profil.
     *
     * @param profile zu prüfendes Profil
     */
    public VkProfileChecker(Profile profile) {
        this.profile = Objects.requireNonNull(profile, "profile");
    }

    /**
     * Erzeugt einen Prüfer für das Standardprofil {@code VP_KHR_roadmap_2022}.
     *
     * @return Profilprüfer für {@code VP_KHR_roadmap_2022}
     */
    public static VkProfileChecker roadmap2022() {
        return new VkProfileChecker(parseProfile(VP_KHR_ROADMAP_2022_JSON));
    }

    /**
     * Erzeugt einen Prüfer für das KAGAYAKI-Mindestprofil.
     *
     * @return Profilprüfer für {@code KAGAYAKI_MIN_1_3}
     */
    public static VkProfileChecker kagayakiMinimum() {
        return new VkProfileChecker(parseProfile(KAGAYAKI_MIN_1_3_JSON));
    }

    /**
     * Parst ein Vulkan-Profil aus einer JSON-Zeichenkette.
     *
     * @param json JSON-Profildefinition
     * @return geparstes Profil
     * @throws IllegalArgumentException bei Syntax- oder Schemafehlern
     */
    public static Profile parseProfile(String json) {
        Objects.requireNonNull(json, "json");
        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (!parsed.isJsonObject()) {
                throw new IllegalArgumentException("Profil-JSON muss ein Objekt sein");
            }
            root = parsed.getAsJsonObject();
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Ungültiges Profil-JSON: " + ex.getMessage(), ex);
        }

        String name = requireString(root, "profile");
        int apiVersion = parseVersionString(requireString(root, "apiVersion"));
        int minDim = root.has("minMaxImageDimension2D") ? root.get("minMaxImageDimension2D").getAsInt() : 4096;
        boolean reqGraphics = !root.has("requireGraphicsQueue") || root.get("requireGraphicsQueue").getAsBoolean();
        boolean reqCompute = root.has("requireComputeQueue") && root.get("requireComputeQueue").getAsBoolean();

        Set<VulkanFeature> features = EnumSet.noneOf(VulkanFeature.class);
        JsonArray featArr = root.getAsJsonArray("features");
        if (featArr != null) {
            for (JsonElement el : featArr) {
                features.add(VulkanFeature.valueOf(el.getAsString()));
            }
        }
        return new Profile(name, apiVersion, minDim, reqGraphics, reqCompute, features);
    }

    /**
     * Liefert das konfigurierte Profil.
     *
     * @return Profil
     */
    public Profile profile() {
        return profile;
    }

    /**
     * Prüft das physische Vulkan-Gerät gegen alle Anforderungen des Profils.
     *
     * @param device zu prüfendes Gerät
     * @return detaillierter Validierungsbericht
     */
    public ValidationResult validate(VulkanPhysicalDeviceInfo device) {
        Objects.requireNonNull(device, "device");
        List<Violation> violations = new ArrayList<>();

        if (Integer.compareUnsigned(device.apiVersion(), profile.minApiVersion()) < 0) {
            String reqStr = formatVersion(profile.minApiVersion());
            String actStr = formatVersion(device.apiVersion());
            violations.add(new Violation(
                    "API_VERSION",
                    reqStr,
                    actStr,
                    "Vulkan-API-Version " + actStr
                            + " unterschreitet die geforderte Profilversion " + reqStr + "."));
        }

        for (VulkanFeature required : profile.requiredFeatures()) {
            if (!device.features().contains(required)) {
                violations.add(new Violation(
                        "FEATURE",
                        required.name(),
                        "nicht unterstützt",
                        "Erforderliches Vulkan-Merkmal " + required.name() + " (" + describeFeature(required)
                                + ") wird vom Gerät nicht unterstützt."));
            }
        }

        if (device.maxImageDimension2D() < profile.minMaxImageDimension2D()) {
            violations.add(new Violation(
                    "LIMIT",
                    "maxImageDimension2D >= " + profile.minMaxImageDimension2D(),
                    String.valueOf(device.maxImageDimension2D()),
                    "Maximale 2D-Texturgröße " + device.maxImageDimension2D() + " unterschreitet "
                            + profile.minMaxImageDimension2D() + "."));
        }

        boolean hasGraphics = device.queueFamilies().stream()
                .anyMatch(VulkanPhysicalDeviceInfo.QueueFamily::graphics);
        boolean hasCompute = device.queueFamilies().stream()
                .anyMatch(VulkanPhysicalDeviceInfo.QueueFamily::compute);
        if (profile.requireGraphicsQueue() && !hasGraphics) {
            violations.add(new Violation(
                    "QUEUE",
                    "VK_QUEUE_GRAPHICS_BIT",
                    "keine Grafik-Queue",
                    "Gerät bietet keine Grafik-Queue-Familie."));
        }
        if (profile.requireComputeQueue() && !hasCompute) {
            violations.add(new Violation(
                    "QUEUE",
                    "VK_QUEUE_COMPUTE_BIT",
                    "keine Compute-Queue",
                    "Gerät bietet keine Compute-Queue-Familie."));
        }

        boolean ok = violations.isEmpty();
        String summary;
        if (ok) {
            summary = "Gerät '" + device.name() + "' erfüllt Vulkan-Profil " + profile.name() + ".";
        } else {
            StringBuilder sb = new StringBuilder(256);
            sb.append("Gerät '").append(device.name())
                    .append("' erfüllt Vulkan-Profil ").append(profile.name()).append(" nicht:");
            for (Violation v : violations) {
                sb.append("\n - ").append(v.message());
            }
            summary = sb.toString();
        }
        return new ValidationResult(profile.name(), device.name(), ok, violations, summary);
    }

    /**
     * Prüft das Gerät beim Engine-Start und wirft bei fehlenden Anforderungen eine
     * {@link UnsupportedDeviceException} mit verständlicher Fehlermeldung.
     *
     * @param device zu prüfendes Gerät
     * @return erfolgreiches Validierungsergebnis
     * @throws UnsupportedDeviceException wenn mindestens eine Profilanforderung verletzt ist
     */
    public ValidationResult requireSupported(VulkanPhysicalDeviceInfo device) {
        ValidationResult result = validate(device);
        if (!result.supported()) {
            throw new UnsupportedDeviceException(result);
        }
        return result;
    }

    private static String describeFeature(VulkanFeature feature) {
        return switch (feature) {
            case DESCRIPTOR_INDEXING -> "Descriptor-Indexing / Bindless";
            case DYNAMIC_RENDERING -> "Dynamic Rendering ohne VkRenderPass";
            case SYNCHRONIZATION_2 -> "Synchronization2 / vkQueueSubmit2";
            case TIMELINE_SEMAPHORE -> "Timeline-Semaphoren";
            case BUFFER_DEVICE_ADDRESS -> "Buffer-Device-Address (64-Bit-Zeiger)";
            case MEMORY_BUDGET -> "VK_EXT_memory_budget";
        };
    }

    private static int parseVersionString(String version) {
        String[] parts = version.trim().split("\\.");
        if (parts.length < 2 || parts.length > 3) {
            throw new IllegalArgumentException("Ungültige Vulkan-Version: " + version);
        }
        int major = Integer.parseInt(parts[0]);
        int minor = Integer.parseInt(parts[1]);
        int patch = parts.length == 3 ? Integer.parseInt(parts[2]) : 0;
        return VulkanPhysicalDeviceInfo.apiVersion(major, minor, patch);
    }

    private static String formatVersion(int packed) {
        int major = VulkanPhysicalDeviceInfo.major(packed);
        int minor = VulkanPhysicalDeviceInfo.minor(packed);
        int patch = packed & 0xFFF;
        return major + "." + minor + "." + patch;
    }

    private static String requireString(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        if (el == null || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Textfeld fehlt: " + key);
        }
        return el.getAsString();
    }
}
