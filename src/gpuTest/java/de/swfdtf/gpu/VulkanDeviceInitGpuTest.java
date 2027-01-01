package de.swfdtf.gpu;

import de.swfdtf.graphics.LwjglVulkanDriver;
import de.swfdtf.graphics.VulkanDevice;
import de.swfdtf.graphics.VulkanDriver;
import de.swfdtf.graphics.VulkanFeature;
import de.swfdtf.graphics.VulkanObjectType;
import de.swfdtf.graphics.VulkanPhysicalDeviceInfo;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echter Vulkan-GPU-Test für {@code #4622}: Erzeugt über {@link LwjglVulkanDriver} auf Lavapipe (oder einer
 * vorhandenen Vulkan-1.3-GPU) ein Device mit Dynamic Rendering und Synchronization2 und zerstört es samt
 * Kind-Objekten ohne Validation-Fehler.
 */
class VulkanDeviceInitGpuTest {

    @Test
    void createsVulkan13DeviceWithDynamicRenderingAndSync2AndDestroysWithoutValidationErrors() {
        LwjglVulkanDriver driver = new LwjglVulkanDriver(true, false, null);
        VulkanDevice device = VulkanTestSupport.requireDevice(driver, "VulkanDeviceInitGpuTest",
                EnumSet.of(VulkanFeature.DYNAMIC_RENDERING, VulkanFeature.SYNCHRONIZATION_2), true);
        try {
            Assumptions.assumeTrue(driver.hasValidationLayer(device),
                    "VK_LAYER_KHRONOS_validation nicht installiert");
            VulkanPhysicalDeviceInfo phys = device.physicalDevice();
            System.out.printf("[#4622 GPU] %s (%s, Vulkan %d.%d, validation=%b, syncVal=%b)%n",
                    phys.name(), phys.type(),
                    VulkanPhysicalDeviceInfo.major(phys.apiVersion()),
                    VulkanPhysicalDeviceInfo.minor(phys.apiVersion()),
                    driver.hasValidationLayer(device), driver.hasSyncValidation(device));

            assertTrue(phys.supportsVulkan13(), "Vulkan >= 1.3 erwartet");
            assertTrue(device.isEnabled(VulkanFeature.DYNAMIC_RENDERING));
            assertTrue(device.isEnabled(VulkanFeature.SYNCHRONIZATION_2));
            assertEquals(List.of(new VulkanDriver.FeatureStruct("VkPhysicalDeviceVulkan13Features",
                    Set.of(VulkanFeature.DYNAMIC_RENDERING, VulkanFeature.SYNCHRONIZATION_2))),
                    device.featureChain());
            assertNotNull(driver.vkInstance(device));
            assertNotNull(driver.vkPhysicalDevice(device));
            assertNotNull(driver.vkDevice(device));
            assertNotNull(driver.vkQueue(device, device.queueFamilies().graphics(), 0));
            assertEquals(1, driver.liveDeviceCount());
            assertEquals(1, driver.liveInstanceCount());

            long sem = device.createObject(VulkanObjectType.SEMAPHORE);
            long pool = device.createObject(VulkanObjectType.COMMAND_POOL);
            long sampler = device.createObject(VulkanObjectType.SAMPLER);
            assertTrue(sem != 0L && pool != 0L && sampler != 0L);
        } finally {
            device.close();
        }
        assertTrue(device.isClosed());
        assertEquals(0, driver.liveDeviceCount());
        assertEquals(0, driver.liveInstanceCount());
        assertEquals(List.of(), driver.validationMessages(),
                "Validation-Fehler: " + driver.validationMessages());
    }
}
