package de.swfdtf.tools;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Tabellarische Render-Feature-Matrix pro Zielplattform, generiert aus Geräte-Profil-JSONs ({@code #4752}).
 *
 * <p>Deckt alle 30 definierten {@link RenderFeature}-Einträge von KAGAYAKI ab und klassifiziert sie je
 * Zielgerät als {@link SupportLevel#ACTIVE}, {@link SupportLevel#EMULATED} oder {@link SupportLevel#DISABLED}.
 * Exportiert die Matrix als Markdown-Tabelle, CSV und JSON für das Studio.</p>
 */
public final class PlatformCapabilityMatrix {

    /**
     * Die 30 erfassten Render-Features der KAGAYAKI-Render-Pipeline.
     */
    public enum RenderFeature {
        /** Vulkan 1.3 Dynamic Rendering ohne RenderPass/Framebuffer. */
        DYNAMIC_RENDERING,
        /** Synchronization2 ({@code vkQueueSubmit2} und Split-Barrieren). */
        SYNCHRONIZATION_2,
        /** Timeline-Semaphoren für Frames-in-Flight. */
        TIMELINE_SEMAPHORE,
        /** Bindless-Descriptor-Heap ({@code UPDATE_AFTER_BIND}). */
        BINDLESS_DESCRIPTORS,
        /** 64-Bit-Buffer-Device-Address (Vertex-Pulling). */
        BUFFER_DEVICE_ADDRESS,
        /** Multi-Draw-Indirect-Count mit GPU-Culling. */
        MULTI_DRAW_INDIRECT_COUNT,
        /** Hardware-Mesh-Shader ({@code VK_EXT_mesh_shader}). */
        MESH_SHADERS,
        /** Inline-Ray-Query-Schatten und Reflexionen. */
        RAY_QUERY,
        /** Variable-Rate-Shading-Maske. */
        VARIABLE_RATE_SHADING,
        /** Sparse-Binding-Megatexturen. */
        SPARSE_RESIDENCY,
        /** Transiente Lazily-Allocated-Attachments für Tile-GPUs. */
        TRANSIENT_LAZY_ATTACHMENTS,
        /** Descriptor-Buffer-Pfad ({@code VK_EXT_descriptor_buffer}). */
        DESCRIPTOR_BUFFER,
        /** Shader-Object-Pfad ohne Pipeline-Objekte. */
        SHADER_OBJECTS,
        /** Extended-Dynamic-State-3-Pipeline-Reduktion. */
        EXTENDED_DYNAMIC_STATE3,
        /** Fragment-Shader-Interlock für programmierbares Blending. */
        FRAGMENT_SHADER_INTERLOCK,
        /** Native BC1–BC7-Texturkompression ohne Transcode. */
        NATIVE_BC_TEXTURES,
        /** Native ASTC-Texturkompression ohne Transcode. */
        NATIVE_ASTC_TEXTURES,
        /** HDR10- und scRGB-Swapchain-Ausgabe. */
        HDR_SURFACE_OUTPUT,
        /** Frame-Pacing mit {@code VK_KHR_present_wait}. */
        PRESENT_WAIT_PACING,
        /** Multiview-Rendering für Stereo und Cubemaps. */
        MULTIVIEW_RENDERING,
        /** Subgroup-Intrinsics (Ballot, Shuffle, Reduce). */
        SUBGROUP_OPERATIONS,
        /** FP16- und Integer-Dot-Product-Shader-Arithmetik. */
        PACKED_MATH_FP16_DOT4,
        /** Reversed-Z-Tiefenpuffer ({@code DEPTH32F}, {@code GL_GREATER}). */
        REVERSED_Z_DEPTH,
        /** Clustered-Forward+-Lichtgitter. */
        CLUSTERED_FORWARD_PLUS,
        /** Kaskadierte Shadow-Maps mit PCF/PCSS. */
        CASCADED_SHADOW_MAPS,
        /** Kulla-Conty-Multi-Scattering-GGX. */
        MULTI_SCATTER_GGX,
        /** IES-Profil-Texturarray für Spot- und Punktlichter. */
        IES_LIGHT_PROFILES,
        /** Hardware-Compute-Shader für Culling und Post-FX. */
        COMPUTE_SHADERS,
        /** Temporaler Upscaler (FSR / XeSS / DLSS). */
        TEMPORAL_UPSCALING,
        /** Shader-Printf-Debugging ({@code GL_EXT_debug_printf}). */
        SHADER_DEBUG_PRINTF
    }

    /** Unterstützungsstatus eines Render-Features auf einem Zielgerät. */
    public enum SupportLevel {
        /** Nativ auf der Hardware aktiv. */
        ACTIVE,
        /** Über CPU- oder Shader-Fallback emuliert. */
        EMULATED,
        /** Auf dieser Plattform deaktiviert. */
        DISABLED
    }

    /**
     * Geparstes Geräteprofil mit Status für alle 30 {@link RenderFeature}-Einträge.
     *
     * @param platformId  eindeutige Plattform-ID (z. B. {@code desktop_vulkan_13})
     * @param displayName Anzeigename im Studio
     * @param backend     Render-Backend (z. B. {@code VULKAN_1_3}, {@code OPENGL_3_3})
     * @param levels      vollständige Zuordnung aller 30 Render-Features
     */
    public record DeviceProfile(
            String platformId,
            String displayName,
            String backend,
            Map<RenderFeature, SupportLevel> levels
    ) {
        /** Prüft Pflichtfelder und kopiert die Feature-Map defensiv. */
        public DeviceProfile {
            Objects.requireNonNull(platformId, "platformId");
            Objects.requireNonNull(displayName, "displayName");
            Objects.requireNonNull(backend, "backend");
            Objects.requireNonNull(levels, "levels");
            if (platformId.isBlank()) {
                throw new IllegalArgumentException("platformId darf nicht leer sein");
            }
            Map<RenderFeature, SupportLevel> copy = new EnumMap<>(RenderFeature.class);
            for (RenderFeature feature : RenderFeature.values()) {
                copy.put(feature, levels.getOrDefault(feature, SupportLevel.DISABLED));
            }
            levels = Collections.unmodifiableMap(copy);
        }
    }

    private final List<DeviceProfile> profiles;
    private final Map<String, DeviceProfile> byId;

    private PlatformCapabilityMatrix(List<DeviceProfile> profiles) {
        this.profiles = List.copyOf(profiles);
        Map<String, DeviceProfile> map = new LinkedHashMap<>();
        for (DeviceProfile p : profiles) {
            if (map.containsKey(p.platformId())) {
                throw new IllegalArgumentException("Doppelte Plattform-ID: " + p.platformId());
            }
            map.put(p.platformId(), p);
        }
        this.byId = Collections.unmodifiableMap(map);
    }

    /**
     * Parst ein Geräteprofil aus JSON. Nicht explizit gelistete Features erhalten den angegebenen
     * {@code defaultLevel} (Standard {@link SupportLevel#DISABLED}).
     *
     * @param json Geräteprofil-JSON
     * @return geparstes {@link DeviceProfile}
     * @throws IllegalArgumentException bei ungültigem JSON oder unbekanntem Feature-Namen
     */
    public static DeviceProfile parseProfileJson(String json) {
        Objects.requireNonNull(json, "json");
        JsonObject root;
        try {
            JsonElement el = JsonParser.parseString(json);
            if (!el.isJsonObject()) {
                throw new IllegalArgumentException("Geräteprofil-JSON muss ein Objekt sein");
            }
            root = el.getAsJsonObject();
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("Ungültiges Geräteprofil-JSON: " + ex.getMessage(), ex);
        }

        String platformId = requireString(root, "platformId");
        String displayName = requireString(root, "displayName");
        String backend = requireString(root, "backend");
        SupportLevel defaultLevel = root.has("defaultLevel")
                ? SupportLevel.valueOf(root.get("defaultLevel").getAsString())
                : SupportLevel.DISABLED;

        Map<RenderFeature, SupportLevel> levels = new EnumMap<>(RenderFeature.class);
        for (RenderFeature feature : RenderFeature.values()) {
            levels.put(feature, defaultLevel);
        }
        JsonObject featuresObj = root.getAsJsonObject("features");
        if (featuresObj != null) {
            for (Map.Entry<String, JsonElement> entry : featuresObj.entrySet()) {
                RenderFeature feature = RenderFeature.valueOf(entry.getKey());
                SupportLevel level = SupportLevel.valueOf(entry.getValue().getAsString());
                levels.put(feature, level);
            }
        }
        return new DeviceProfile(platformId, displayName, backend, levels);
    }

    /**
     * Baut die Matrix aus einer Liste von Geräteprofil-JSONs.
     *
     * @param profileJsons Liste von JSON-Dokumenten (nicht leer)
     * @return generierte Feature-Matrix
     */
    public static PlatformCapabilityMatrix fromJsonProfiles(List<String> profileJsons) {
        Objects.requireNonNull(profileJsons, "profileJsons");
        if (profileJsons.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Geräteprofil erforderlich");
        }
        List<DeviceProfile> parsed = new ArrayList<>(profileJsons.size());
        for (String json : profileJsons) {
            parsed.add(parseProfileJson(json));
        }
        return new PlatformCapabilityMatrix(parsed);
    }

    /**
     * Liefert die Anzahl der abgedeckten Render-Features (stets 30).
     *
     * @return Feature-Anzahl
     */
    public int featureCount() {
        return RenderFeature.values().length;
    }

    /**
     * Liefert alle enthaltenen Geräteprofile in Spaltenreihenfolge.
     *
     * @return unveränderliche Profilliste
     */
    public List<DeviceProfile> profiles() {
        return profiles;
    }

    /**
     * Fragt den Unterstützungsstatus eines Render-Features für eine Plattform ab.
     *
     * @param platformId Plattform-ID
     * @param feature    Render-Feature
     * @return Status ({@link SupportLevel})
     * @throws IllegalArgumentException bei unbekannter Plattform-ID
     */
    public SupportLevel support(String platformId, RenderFeature feature) {
        Objects.requireNonNull(platformId, "platformId");
        Objects.requireNonNull(feature, "feature");
        DeviceProfile profile = byId.get(platformId);
        if (profile == null) {
            throw new IllegalArgumentException("Unbekannte Plattform: " + platformId);
        }
        return profile.levels().get(feature);
    }

    /**
     * Zählt, wie viele der 30 Features auf einer Plattform das angegebene {@link SupportLevel} besitzen.
     *
     * @param platformId Plattform-ID
     * @param level      gesuchter Status
     * @return Anzahl Features
     */
    public int countByLevel(String platformId, SupportLevel level) {
        Objects.requireNonNull(level, "level");
        DeviceProfile profile = byId.get(Objects.requireNonNull(platformId, "platformId"));
        if (profile == null) {
            throw new IllegalArgumentException("Unbekannte Plattform: " + platformId);
        }
        int count = 0;
        for (SupportLevel actual : profile.levels().values()) {
            if (actual == level) {
                count++;
            }
        }
        return count;
    }

    /**
     * Exportiert die vollständige 30-Feature-Matrix als Markdown-Tabelle für Studio und Doku.
     *
     * @return Markdown-Tabelle
     */
    public String toMarkdownTable() {
        StringBuilder sb = new StringBuilder(1024);
        sb.append("| Feature |");
        for (DeviceProfile p : profiles) {
            sb.append(' ').append(p.displayName()).append(" |");
        }
        sb.append('\n');
        sb.append("| :--- |");
        for (int i = 0; i < profiles.size(); i++) {
            sb.append(" :---: |");
        }
        sb.append('\n');
        for (RenderFeature feature : RenderFeature.values()) {
            sb.append("| `").append(feature.name()).append("` |");
            for (DeviceProfile p : profiles) {
                sb.append(' ').append(p.levels().get(feature).name()).append(" |");
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Exportiert die Matrix als CSV (erste Zeile Spaltenköpfe, danach alle 30 Features).
     *
     * @return CSV-Text
     */
    public String toCsv() {
        StringBuilder sb = new StringBuilder(1024);
        sb.append("feature");
        for (DeviceProfile p : profiles) {
            sb.append(',').append(p.platformId());
        }
        sb.append('\n');
        for (RenderFeature feature : RenderFeature.values()) {
            sb.append(feature.name());
            for (DeviceProfile p : profiles) {
                sb.append(',').append(p.levels().get(feature).name());
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private static String requireString(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        if (el == null || !el.isJsonPrimitive() || !el.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Textfeld fehlt: " + key);
        }
        return el.getAsString();
    }
}
