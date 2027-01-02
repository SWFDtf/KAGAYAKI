package de.swfdtf.graphics;

import de.swfdtf.graphics.VkProfileChecker.Profile;
import de.swfdtf.graphics.VkProfileChecker.UnsupportedDeviceException;
import de.swfdtf.graphics.VkProfileChecker.ValidationResult;
import de.swfdtf.graphics.VulkanPhysicalDeviceInfo.DeviceType;
import de.swfdtf.graphics.VulkanPhysicalDeviceInfo.QueueFamily;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4753}: {@link VkProfileChecker} prüft physische Vulkan-Geräte gegen
 * {@code VP_KHR_roadmap_2022} und das KAGAYAKI-Mindestprofil aus Vulkan-Profiles-JSON und weist ein Gerät ohne
 * {@link VulkanFeature#DESCRIPTOR_INDEXING} beim Start mit verständlicher Meldung ab.
 */
class VkProfileCheckerTest {

    @Test
    void rejectsDeviceWithoutDescriptorIndexingWithClearStartupMessage() {
        List<QueueFamily> queues = List.of(new QueueFamily(0, 1, true, true, true));

        // Gerät mit Vulkan 1.3, aber ohne DESCRIPTOR_INDEXING.
        Set<VulkanFeature> withoutIndexing = EnumSet.of(
                VulkanFeature.DYNAMIC_RENDERING,
                VulkanFeature.SYNCHRONIZATION_2,
                VulkanFeature.TIMELINE_SEMAPHORE,
                VulkanFeature.BUFFER_DEVICE_ADDRESS);
        VulkanPhysicalDeviceInfo legacyGpu = new VulkanPhysicalDeviceInfo(
                "LegacyGPU-NoBindless",
                DeviceType.INTEGRATED_GPU,
                VulkanPhysicalDeviceInfo.apiVersion(1, 3, 250),
                queues,
                withoutIndexing,
                16384);

        VkProfileChecker roadmapChecker = VkProfileChecker.roadmap2022();
        ValidationResult roadmapResult = roadmapChecker.validate(legacyGpu);

        assertFalse(roadmapResult.supported());
        assertEquals(1, roadmapResult.violations().size());
        assertEquals("FEATURE", roadmapResult.violations().get(0).category());
        assertEquals("DESCRIPTOR_INDEXING", roadmapResult.violations().get(0).requirement());
        assertTrue(roadmapResult.summaryMessage().contains("DESCRIPTOR_INDEXING"));
        assertTrue(roadmapResult.summaryMessage().contains("Descriptor-Indexing"));
        assertTrue(roadmapResult.summaryMessage().contains("VP_KHR_roadmap_2022"));

        // Beim Start wirft requireSupported eine verständliche Ausnahme.
        UnsupportedDeviceException ex = assertThrows(
                UnsupportedDeviceException.class, () -> roadmapChecker.requireSupported(legacyGpu));
        assertTrue(ex.getMessage().contains("DESCRIPTOR_INDEXING"));
        assertEquals(roadmapResult, ex.result());

        // Auch das KAGAYAKI-Mindestprofil weist das Gerät ab.
        VkProfileChecker minChecker = VkProfileChecker.kagayakiMinimum();
        assertThrows(UnsupportedDeviceException.class, () -> minChecker.requireSupported(legacyGpu));
    }

    @Test
    void acceptsCompliantDeviceAndParsesCustomProfileJson() {
        List<QueueFamily> queues = List.of(new QueueFamily(0, 2, true, true, true));
        Set<VulkanFeature> fullFeatures = EnumSet.allOf(VulkanFeature.class);
        VulkanPhysicalDeviceInfo modernGpu = new VulkanPhysicalDeviceInfo(
                "ModernVulkan13GPU",
                DeviceType.DISCRETE_GPU,
                VulkanPhysicalDeviceInfo.apiVersion(1, 3, 280),
                queues,
                fullFeatures,
                16384);

        ValidationResult ok = VkProfileChecker.roadmap2022().requireSupported(modernGpu);
        assertTrue(ok.supported());
        assertTrue(ok.violations().isEmpty());

        String customJson = """
                {
                  "profile": "KAGAYAKI_ULTRA_8K",
                  "apiVersion": "1.3.204",
                  "minMaxImageDimension2D": 32768,
                  "requireGraphicsQueue": true,
                  "requireComputeQueue": true,
                  "features": ["DYNAMIC_RENDERING", "DESCRIPTOR_INDEXING"]
                }
                """;
        Profile custom = VkProfileChecker.parseProfile(customJson);
        ValidationResult limitViolation = new VkProfileChecker(custom).validate(modernGpu);
        assertFalse(limitViolation.supported());
        assertEquals("LIMIT", limitViolation.violations().get(0).category());
    }
}
