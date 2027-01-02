package de.swfdtf.tools;

import de.swfdtf.tools.PlatformCapabilityMatrix.RenderFeature;
import de.swfdtf.tools.PlatformCapabilityMatrix.SupportLevel;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4752}: {@link PlatformCapabilityMatrix} generiert die Plattform-Matrix aus
 * Geräte-Profil-JSONs und deckt alle 30 Render-Features vollständig ab.
 */
class PlatformCapabilityMatrixTest {

    @Test
    void generatesMatrixFromDeviceProfileJsonsCoveringAllThirtyRenderFeatures() {
        String desktopVulkanJson = """
                {
                  "platformId": "desktop_vulkan_13",
                  "displayName": "Desktop Vulkan 1.3",
                  "backend": "VULKAN_1_3",
                  "defaultLevel": "ACTIVE",
                  "features": {
                    "TRANSIENT_LAZY_ATTACHMENTS": "DISABLED",
                    "NATIVE_ASTC_TEXTURES": "DISABLED",
                    "DESCRIPTOR_BUFFER": "EMULATED"
                  }
                }
                """;
        String desktopGlJson = """
                {
                  "platformId": "desktop_gl_33",
                  "displayName": "Desktop OpenGL 3.3",
                  "backend": "OPENGL_3_3",
                  "defaultLevel": "DISABLED",
                  "features": {
                    "REVERSED_Z_DEPTH": "EMULATED",
                    "CLUSTERED_FORWARD_PLUS": "ACTIVE",
                    "CASCADED_SHADOW_MAPS": "ACTIVE",
                    "MULTI_SCATTER_GGX": "ACTIVE",
                    "IES_LIGHT_PROFILES": "ACTIVE",
                    "NATIVE_BC_TEXTURES": "ACTIVE"
                  }
                }
                """;
        String androidVulkanJson = """
                {
                  "platformId": "android_vulkan_mobile",
                  "displayName": "Android Mobile",
                  "backend": "VULKAN_1_3",
                  "defaultLevel": "DISABLED",
                  "features": {
                    "DYNAMIC_RENDERING": "ACTIVE",
                    "SYNCHRONIZATION_2": "ACTIVE",
                    "TIMELINE_SEMAPHORE": "ACTIVE",
                    "BINDLESS_DESCRIPTORS": "ACTIVE",
                    "TRANSIENT_LAZY_ATTACHMENTS": "ACTIVE",
                    "NATIVE_ASTC_TEXTURES": "ACTIVE",
                    "REVERSED_Z_DEPTH": "ACTIVE",
                    "CASCADED_SHADOW_MAPS": "ACTIVE",
                    "MULTI_SCATTER_GGX": "ACTIVE",
                    "IES_LIGHT_PROFILES": "ACTIVE",
                    "COMPUTE_SHADERS": "ACTIVE",
                    "SUBGROUP_OPERATIONS": "EMULATED"
                  }
                }
                """;

        PlatformCapabilityMatrix matrix = PlatformCapabilityMatrix.fromJsonProfiles(
                List.of(desktopVulkanJson, desktopGlJson, androidVulkanJson));

        assertEquals(30, matrix.featureCount(), "Matrix muss exakt alle 30 Render-Features abdecken");
        assertEquals(3, matrix.profiles().size());

        // Alle 30 Features sind je Plattform vollständig klassifiziert.
        for (PlatformCapabilityMatrix.DeviceProfile profile : matrix.profiles()) {
            assertEquals(30, profile.levels().size());
            int total = matrix.countByLevel(profile.platformId(), SupportLevel.ACTIVE)
                    + matrix.countByLevel(profile.platformId(), SupportLevel.EMULATED)
                    + matrix.countByLevel(profile.platformId(), SupportLevel.DISABLED);
            assertEquals(30, total);
        }

        assertEquals(SupportLevel.ACTIVE, matrix.support("desktop_vulkan_13", RenderFeature.RAY_QUERY));
        assertEquals(SupportLevel.EMULATED, matrix.support("desktop_vulkan_13", RenderFeature.DESCRIPTOR_BUFFER));
        assertEquals(SupportLevel.DISABLED, matrix.support("desktop_gl_33", RenderFeature.RAY_QUERY));
        assertEquals(SupportLevel.EMULATED, matrix.support("desktop_gl_33", RenderFeature.REVERSED_Z_DEPTH));
        assertEquals(SupportLevel.ACTIVE,
                matrix.support("android_vulkan_mobile", RenderFeature.TRANSIENT_LAZY_ATTACHMENTS));

        // Markdown- und CSV-Export enthalten alle 30 Render-Features.
        String markdown = matrix.toMarkdownTable();
        for (RenderFeature feature : RenderFeature.values()) {
            assertTrue(markdown.contains("`" + feature.name() + "`"),
                    "Markdown-Tabelle fehlt Feature " + feature.name());
        }
        String[] csvLines = matrix.toCsv().trim().split("\\r?\\n");
        assertEquals(31, csvLines.length, "CSV muss Kopfzeile + 30 Feature-Zeilen enthalten");
    }
}
