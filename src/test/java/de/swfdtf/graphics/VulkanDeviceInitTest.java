package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4622}: Auf dem (headless simulierten) Lavapipe-Gerät entsteht ein Vulkan-1.3-Device mit
 * Dynamic Rendering und Synchronization2, das ohne Validation-Meldung zerstört wird.
 */
class VulkanDeviceInitTest {

    @Test
    void createsLavapipeDeviceWithDynamicRenderingAndSync2AndDestroysItWithoutValidationErrors() {
        HeadlessVulkanDriver driver = HeadlessVulkanDriver.lavapipe();
        VulkanDevice device = VulkanDevice.create(driver, "VulkanDeviceInitTest",
                EnumSet.of(VulkanFeature.DYNAMIC_RENDERING, VulkanFeature.SYNCHRONIZATION_2), true);
        assertTrue(device.isEnabled(VulkanFeature.DYNAMIC_RENDERING));
        assertTrue(device.isEnabled(VulkanFeature.SYNCHRONIZATION_2));
        assertEquals(VulkanPhysicalDeviceInfo.DeviceType.CPU, device.physicalDevice().type());
        assertTrue(device.physicalDevice().supportsVulkan13());
        assertEquals(List.of(new VulkanDriver.FeatureStruct("VkPhysicalDeviceVulkan13Features",
                Set.of(VulkanFeature.DYNAMIC_RENDERING, VulkanFeature.SYNCHRONIZATION_2))), device.featureChain());
        assertEquals(new VulkanDevice.QueueFamilies(0, 0, 0), device.queueFamilies());
        assertEquals(1, driver.liveDeviceCount());

        device.createObject(VulkanObjectType.PIPELINE);
        device.createObject(VulkanObjectType.SEMAPHORE);
        device.close();
        device.close();

        assertTrue(device.isClosed());
        assertEquals(0, driver.liveDeviceCount());
        assertEquals(0, driver.liveInstanceCount());
        assertEquals(List.of(), driver.validationMessages());
    }

    @Test
    void validationReportsLeakedObjectsAndUnsupportedFeatures() {
        HeadlessVulkanDriver driver = HeadlessVulkanDriver.lavapipe();
        long instance = driver.createInstance("leak", VulkanDevice.API_VERSION_1_3, true);
        VulkanPhysicalDeviceInfo gpu = driver.enumeratePhysicalDevices(instance).get(0);
        long dev = driver.createDevice(instance, gpu, List.of(new VulkanDriver.QueueRequest(0, 1)),
                VulkanDevice.buildFeatureChain(EnumSet.of(VulkanFeature.DYNAMIC_RENDERING)), List.of());
        driver.createObject(dev, VulkanObjectType.IMAGE);
        driver.destroyDevice(dev);
        driver.destroyInstance(instance);
        assertEquals(1, driver.validationMessages().size());
        assertTrue(driver.validationMessages().get(0).contains("VUID-vkDestroyDevice"));

        VulkanPhysicalDeviceInfo old = new VulkanPhysicalDeviceInfo("old", VulkanPhysicalDeviceInfo.DeviceType.CPU,
                VulkanPhysicalDeviceInfo.apiVersion(1, 2, 0),
                List.of(new VulkanPhysicalDeviceInfo.QueueFamily(0, 1, true, true, true)),
                EnumSet.of(VulkanFeature.TIMELINE_SEMAPHORE), 4096);
        HeadlessVulkanDriver oldDriver = new HeadlessVulkanDriver("old", true, List.of(old));
        assertThrows(VulkanDevice.VulkanUnavailableException.class,
                () -> VulkanDevice.create(oldDriver, "x", VulkanDevice.DEFAULT_FEATURES, true));
        assertEquals(0, oldDriver.liveInstanceCount(), "Instance muss nach Fehlschlag zerstört sein");
        assertThrows(VulkanDevice.VulkanUnavailableException.class,
                () -> VulkanDevice.create(HeadlessVulkanDriver.missingLoader(), "x", Set.of(), false));
    }

    @Test
    void prefersDiscreteGpuAndPicksAsyncComputeAndDedicatedTransferFamilies() {
        VulkanPhysicalDeviceInfo igpu = new VulkanPhysicalDeviceInfo("igpu",
                VulkanPhysicalDeviceInfo.DeviceType.INTEGRATED_GPU, VulkanPhysicalDeviceInfo.apiVersion(1, 3, 280),
                List.of(new VulkanPhysicalDeviceInfo.QueueFamily(0, 1, true, true, true)),
                EnumSet.allOf(VulkanFeature.class), 16384);
        VulkanPhysicalDeviceInfo dgpu = new VulkanPhysicalDeviceInfo("dgpu",
                VulkanPhysicalDeviceInfo.DeviceType.DISCRETE_GPU, VulkanPhysicalDeviceInfo.apiVersion(1, 3, 250),
                List.of(new VulkanPhysicalDeviceInfo.QueueFamily(0, 16, true, true, true),
                        new VulkanPhysicalDeviceInfo.QueueFamily(1, 2, false, false, true),
                        new VulkanPhysicalDeviceInfo.QueueFamily(2, 8, false, true, true)),
                EnumSet.allOf(VulkanFeature.class), 32768);
        VulkanPhysicalDeviceInfo noSync2 = new VulkanPhysicalDeviceInfo("dgpu-alt",
                VulkanPhysicalDeviceInfo.DeviceType.DISCRETE_GPU, VulkanPhysicalDeviceInfo.apiVersion(1, 3, 290),
                List.of(new VulkanPhysicalDeviceInfo.QueueFamily(0, 1, true, true, true)),
                EnumSet.of(VulkanFeature.DYNAMIC_RENDERING), 16384);
        HeadlessVulkanDriver driver = new HeadlessVulkanDriver("multi", true, List.of(igpu, noSync2, dgpu));
        try (VulkanDevice device = VulkanDevice.create(driver, "x", VulkanDevice.DEFAULT_FEATURES, true)) {
            assertEquals("dgpu", device.physicalDevice().name());
            assertEquals(new VulkanDevice.QueueFamilies(0, 2, 1), device.queueFamilies());
            assertTrue(device.queueFamilies().asyncCompute());
            assertTrue(device.queueFamilies().dedicatedTransfer());
            assertEquals(List.of("VkPhysicalDeviceVulkan12Features", "VkPhysicalDeviceVulkan13Features"),
                    device.featureChain().stream().map(VulkanDriver.FeatureStruct::structure).toList());
            assertFalse(device.isEnabled(VulkanFeature.MEMORY_BUDGET));
        }
        assertEquals(List.of(), driver.validationMessages());
    }
}
