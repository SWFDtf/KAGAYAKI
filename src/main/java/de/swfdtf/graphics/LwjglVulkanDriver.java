package de.swfdtf.graphics;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.EXTDebugUtils;
import org.lwjgl.vulkan.EXTValidationFeatures;
import org.lwjgl.vulkan.KHRPortabilityEnumeration;
import org.lwjgl.vulkan.KHRSurface;
import org.lwjgl.vulkan.KHRSwapchain;
import org.lwjgl.vulkan.VK;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK11;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkApplicationInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCallbackDataEXT;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCallbackEXT;
import org.lwjgl.vulkan.VkDebugUtilsMessengerCreateInfoEXT;
import org.lwjgl.vulkan.VkDebugUtilsObjectNameInfoEXT;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkDeviceQueueCreateInfo;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkInstanceCreateInfo;
import org.lwjgl.vulkan.VkLayerProperties;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan12Features;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan13Features;
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkQueueFamilyProperties;
import org.lwjgl.vulkan.VkSamplerCreateInfo;
import org.lwjgl.vulkan.VkSemaphoreCreateInfo;
import org.lwjgl.vulkan.VkValidationFeaturesEXT;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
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
 * Echte LWJGL-Vulkan-1.3-Implementierung von {@link VulkanDriver} ({@code #4622}, {@code #4631}).
 *
 * <p>Bindet {@code vkCreateInstance}, {@code vkEnumeratePhysicalDevices}, {@code vkCreateDevice} mit
 * Vulkan-1.2-/1.3-Feature-Chain, {@code VK_LAYER_KHRONOS_validation} inklusive optionaler
 * Synchronization-Validation ({@code VK_EXT_validation_features}) sowie den
 * {@code VK_EXT_debug_utils}-Messenger mit Weiterleitung an {@link VkDebugMessenger} an.</p>
 */
public final class LwjglVulkanDriver implements VulkanDriver {

    /** Name des Khronos-Validation-Layers. */
    public static final String VALIDATION_LAYER = "VK_LAYER_KHRONOS_validation";

    private static final String PORTABILITY_SUBSET = "VK_KHR_portability_subset";

    private static final int ALL_SEVERITIES = EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_VERBOSE_BIT_EXT
            | EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_INFO_BIT_EXT
            | EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_WARNING_BIT_EXT
            | EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_ERROR_BIT_EXT;

    private static final int ALL_TYPES = EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_GENERAL_BIT_EXT
            | EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_VALIDATION_BIT_EXT
            | EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_PERFORMANCE_BIT_EXT;

    private static final class PhysicalState {
        final VkPhysicalDevice physicalDevice;
        final Set<String> extensions;
        final boolean sampledImageDynamicIndexing;
        final boolean storageBufferDynamicIndexing;
        final boolean storageBufferNonUniformIndexing;

        PhysicalState(VkPhysicalDevice physicalDevice, Set<String> extensions, boolean sampledImageDynamicIndexing,
                      boolean storageBufferDynamicIndexing, boolean storageBufferNonUniformIndexing) {
            this.physicalDevice = physicalDevice;
            this.extensions = extensions;
            this.sampledImageDynamicIndexing = sampledImageDynamicIndexing;
            this.storageBufferDynamicIndexing = storageBufferDynamicIndexing;
            this.storageBufferNonUniformIndexing = storageBufferNonUniformIndexing;
        }
    }

    private static final class InstanceState {
        final VkInstance instance;
        final VkDebugUtilsMessengerCallbackEXT callback;
        final long messengerHandle;
        final boolean validationLayerEnabled;
        final boolean syncValidationEnabled;
        final boolean debugUtilsEnabled;
        final boolean surfaceExtensionEnabled;
        final Map<VulkanPhysicalDeviceInfo, PhysicalState> physicalDevices = new HashMap<>();

        InstanceState(VkInstance instance, VkDebugUtilsMessengerCallbackEXT callback, long messengerHandle,
                      boolean validationLayerEnabled, boolean syncValidationEnabled, boolean debugUtilsEnabled,
                      boolean surfaceExtensionEnabled) {
            this.instance = instance;
            this.callback = callback;
            this.messengerHandle = messengerHandle;
            this.validationLayerEnabled = validationLayerEnabled;
            this.syncValidationEnabled = syncValidationEnabled;
            this.debugUtilsEnabled = debugUtilsEnabled;
            this.surfaceExtensionEnabled = surfaceExtensionEnabled;
        }
    }

    private static final class DeviceState {
        final InstanceState instance;
        final VkPhysicalDevice physicalDevice;
        final VkDevice device;
        final int graphicsFamily;
        final boolean swapchainExtensionEnabled;
        final Map<Long, VulkanObjectType> ownedObjects = new HashMap<>();
        final Map<Long, VkQueue> queues = new HashMap<>();

        DeviceState(InstanceState instance, VkPhysicalDevice physicalDevice, VkDevice device, int graphicsFamily,
                    boolean swapchainExtensionEnabled) {
            this.instance = instance;
            this.physicalDevice = physicalDevice;
            this.device = device;
            this.graphicsFamily = graphicsFamily;
            this.swapchainExtensionEnabled = swapchainExtensionEnabled;
        }
    }

    private final boolean requestSyncValidation;
    private final boolean requestSwapchainExtension;
    private volatile VkDebugMessenger debugMessenger;
    private final List<String> messages = new ArrayList<>();
    private final Map<Long, InstanceState> instances = new HashMap<>();
    private final Map<Long, DeviceState> devices = new HashMap<>();
    private final Map<VulkanObjectType, Integer> created = new EnumMap<>(VulkanObjectType.class);

    /** Erzeugt einen Treiber mit aktivierter Synchronization-Validation (wenn Validation angefordert wird). */
    public LwjglVulkanDriver() {
        this(true, false, null);
    }

    /**
     * Erzeugt einen Treiber mit angebundenem {@link VkDebugMessenger}.
     *
     * @param debugMessenger Router für {@code VK_EXT_debug_utils}-Meldungen oder {@code null}
     */
    public LwjglVulkanDriver(VkDebugMessenger debugMessenger) {
        this(true, false, debugMessenger);
    }

    /**
     * Erzeugt einen konfigurierbaren Treiber.
     *
     * @param requestSyncValidation    Synchronization-Validation via {@code VK_EXT_validation_features} anfordern
     * @param requestSwapchainExtension {@code VK_KHR_surface}/{@code VK_KHR_swapchain} anfordern, falls verfügbar
     * @param debugMessenger           Router für {@code VK_EXT_debug_utils}-Meldungen oder {@code null}
     */
    public LwjglVulkanDriver(boolean requestSyncValidation, boolean requestSwapchainExtension,
                             VkDebugMessenger debugMessenger) {
        this.requestSyncValidation = requestSyncValidation;
        this.requestSwapchainExtension = requestSwapchainExtension;
        this.debugMessenger = debugMessenger;
    }

    /**
     * Setzt oder ersetzt den {@link VkDebugMessenger} für eingehende Debug-Utils-Meldungen.
     *
     * @param messenger Router oder {@code null}
     */
    public void setDebugMessenger(VkDebugMessenger messenger) {
        this.debugMessenger = messenger;
    }

    @Override
    public String loaderName() {
        return "lwjgl-vulkan";
    }

    @Override
    public boolean loaderAvailable() {
        try {
            return VK.getFunctionProvider() != null;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public synchronized long createInstance(String applicationName, int apiVersion, boolean validation) {
        if (!loaderAvailable()) {
            throw new VulkanException("VK_ERROR_INCOMPATIBLE_DRIVER: Vulkan-Loader nicht verfügbar");
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            Set<String> availableLayers = enumerateInstanceLayers(stack);
            boolean enableValidation = validation && availableLayers.contains(VALIDATION_LAYER);
            Set<String> availableExtensions = enumerateInstanceExtensions(stack, null);
            if (enableValidation) {
                availableExtensions.addAll(enumerateInstanceExtensions(stack, VALIDATION_LAYER));
            }

            List<String> enabledLayers = new ArrayList<>();
            if (enableValidation) {
                enabledLayers.add(VALIDATION_LAYER);
            }
            List<String> enabledExtensions = new ArrayList<>();
            boolean debugUtils = (enableValidation || debugMessenger != null)
                    && availableExtensions.contains(EXTDebugUtils.VK_EXT_DEBUG_UTILS_EXTENSION_NAME);
            if (debugUtils) {
                enabledExtensions.add(EXTDebugUtils.VK_EXT_DEBUG_UTILS_EXTENSION_NAME);
            }
            boolean syncVal = enableValidation && requestSyncValidation
                    && availableExtensions.contains(EXTValidationFeatures.VK_EXT_VALIDATION_FEATURES_EXTENSION_NAME);
            if (syncVal) {
                enabledExtensions.add(EXTValidationFeatures.VK_EXT_VALIDATION_FEATURES_EXTENSION_NAME);
            }
            boolean portability = availableExtensions.contains(
                    KHRPortabilityEnumeration.VK_KHR_PORTABILITY_ENUMERATION_EXTENSION_NAME);
            if (portability) {
                enabledExtensions.add(KHRPortabilityEnumeration.VK_KHR_PORTABILITY_ENUMERATION_EXTENSION_NAME);
            }
            boolean surfaceExt = requestSwapchainExtension
                    && availableExtensions.contains(KHRSurface.VK_KHR_SURFACE_EXTENSION_NAME);
            if (surfaceExt) {
                enabledExtensions.add(KHRSurface.VK_KHR_SURFACE_EXTENSION_NAME);
            }

            VkApplicationInfo appInfo = VkApplicationInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_APPLICATION_INFO)
                    .pApplicationName(stack.UTF8(applicationName == null ? "KAGAYAKI" : applicationName))
                    .applicationVersion(VK10.VK_MAKE_VERSION(1, 0, 0))
                    .pEngineName(stack.UTF8("KAGAYAKI"))
                    .engineVersion(VK10.VK_MAKE_VERSION(1, 0, 0))
                    .apiVersion(apiVersion);

            long pNext = 0L;
            if (syncVal) {
                VkValidationFeaturesEXT valFeatures = VkValidationFeaturesEXT.calloc(stack)
                        .sType(EXTValidationFeatures.VK_STRUCTURE_TYPE_VALIDATION_FEATURES_EXT)
                        .pNext(pNext)
                        .pEnabledValidationFeatures(stack.ints(
                                EXTValidationFeatures.VK_VALIDATION_FEATURE_ENABLE_SYNCHRONIZATION_VALIDATION_EXT));
                pNext = valFeatures.address();
            }

            VkDebugUtilsMessengerCallbackEXT callback = null;
            VkDebugUtilsMessengerCreateInfoEXT messengerInfo = null;
            if (debugUtils) {
                callback = createDebugCallback();
                messengerInfo = VkDebugUtilsMessengerCreateInfoEXT.calloc(stack)
                        .sType(EXTDebugUtils.VK_STRUCTURE_TYPE_DEBUG_UTILS_MESSENGER_CREATE_INFO_EXT)
                        .pNext(pNext)
                        .messageSeverity(ALL_SEVERITIES)
                        .messageType(ALL_TYPES)
                        .pfnUserCallback(callback);
                pNext = messengerInfo.address();
            }

            VkInstanceCreateInfo createInfo = VkInstanceCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO)
                    .pNext(pNext)
                    .flags(portability ? KHRPortabilityEnumeration.VK_INSTANCE_CREATE_ENUMERATE_PORTABILITY_BIT_KHR : 0)
                    .pApplicationInfo(appInfo)
                    .ppEnabledLayerNames(toPointerBuffer(stack, enabledLayers))
                    .ppEnabledExtensionNames(toPointerBuffer(stack, enabledExtensions));

            PointerBuffer pInstance = stack.mallocPointer(1);
            int res = VK10.vkCreateInstance(createInfo, null, pInstance);
            if (res != VK10.VK_SUCCESS) {
                if (callback != null) {
                    callback.free();
                }
                throw new VulkanException("vkCreateInstance fehlgeschlagen: VkResult=" + res);
            }
            long handle = pInstance.get(0);
            VkInstance vkInstance = new VkInstance(handle, createInfo);

            long messengerHandle = VK10.VK_NULL_HANDLE;
            if (debugUtils && messengerInfo != null) {
                messengerInfo.pNext(0L);
                LongBuffer pMessenger = stack.mallocLong(1);
                int mRes = EXTDebugUtils.vkCreateDebugUtilsMessengerEXT(vkInstance, messengerInfo, null, pMessenger);
                if (mRes == VK10.VK_SUCCESS) {
                    messengerHandle = pMessenger.get(0);
                }
            }
            instances.put(handle, new InstanceState(vkInstance, callback, messengerHandle, enableValidation, syncVal,
                    debugUtils, surfaceExt));
            return handle;
        }
    }

    @Override
    public synchronized List<VulkanPhysicalDeviceInfo> enumeratePhysicalDevices(long instance) {
        InstanceState inst = requireInstance(instance);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer pCount = stack.mallocInt(1);
            int res = VK10.vkEnumeratePhysicalDevices(inst.instance, pCount, null);
            if (res != VK10.VK_SUCCESS) {
                throw new VulkanException("vkEnumeratePhysicalDevices fehlgeschlagen: VkResult=" + res);
            }
            int count = pCount.get(0);
            if (count == 0) {
                return List.of();
            }
            PointerBuffer pDevices = stack.mallocPointer(count);
            res = VK10.vkEnumeratePhysicalDevices(inst.instance, pCount, pDevices);
            if (res != VK10.VK_SUCCESS && res != VK10.VK_INCOMPLETE) {
                throw new VulkanException("vkEnumeratePhysicalDevices fehlgeschlagen: VkResult=" + res);
            }
            List<VulkanPhysicalDeviceInfo> result = new ArrayList<>(count);
            for (int i = 0; i < pCount.get(0); i++) {
                VkPhysicalDevice phys = new VkPhysicalDevice(pDevices.get(i), inst.instance);
                VulkanPhysicalDeviceInfo info = inspectPhysicalDevice(stack, inst, phys);
                result.add(info);
            }
            return List.copyOf(result);
        }
    }

    private VulkanPhysicalDeviceInfo inspectPhysicalDevice(MemoryStack stack, InstanceState inst,
                                                           VkPhysicalDevice phys) {
        VkPhysicalDeviceProperties props = VkPhysicalDeviceProperties.calloc(stack);
        VK10.vkGetPhysicalDeviceProperties(phys, props);
        String name = props.deviceNameString();
        int apiVersion = props.apiVersion();
        VulkanPhysicalDeviceInfo.DeviceType type = mapDeviceType(props.deviceType());
        int maxImage2D = props.limits().maxImageDimension2D();

        IntBuffer pQueueCount = stack.mallocInt(1);
        VK10.vkGetPhysicalDeviceQueueFamilyProperties(phys, pQueueCount, null);
        int qCount = pQueueCount.get(0);
        VkQueueFamilyProperties.Buffer qProps = VkQueueFamilyProperties.calloc(qCount, stack);
        VK10.vkGetPhysicalDeviceQueueFamilyProperties(phys, pQueueCount, qProps);
        List<VulkanPhysicalDeviceInfo.QueueFamily> families = new ArrayList<>(qCount);
        for (int i = 0; i < qCount; i++) {
            VkQueueFamilyProperties q = qProps.get(i);
            int flags = q.queueFlags();
            boolean graphics = (flags & VK10.VK_QUEUE_GRAPHICS_BIT) != 0;
            boolean compute = (flags & VK10.VK_QUEUE_COMPUTE_BIT) != 0;
            boolean transfer = (flags & (VK10.VK_QUEUE_TRANSFER_BIT | VK10.VK_QUEUE_GRAPHICS_BIT
                    | VK10.VK_QUEUE_COMPUTE_BIT)) != 0;
            families.add(new VulkanPhysicalDeviceInfo.QueueFamily(i, q.queueCount(), graphics, compute, transfer));
        }

        Set<String> deviceExts = enumerateDeviceExtensions(stack, phys);
        EnumSet<VulkanFeature> supported = EnumSet.noneOf(VulkanFeature.class);
        boolean sampledImgDynamic = false;
        boolean storageBufDynamic = false;
        boolean storageBufNonUniform = false;
        if (Integer.compareUnsigned(apiVersion, VulkanPhysicalDeviceInfo.apiVersion(1, 1, 0)) >= 0) {
            boolean has12 = Integer.compareUnsigned(apiVersion, VulkanPhysicalDeviceInfo.apiVersion(1, 2, 0)) >= 0;
            boolean has13 = Integer.compareUnsigned(apiVersion, VulkanPhysicalDeviceInfo.apiVersion(1, 3, 0)) >= 0;
            long pNext = 0L;
            VkPhysicalDeviceVulkan13Features v13 = null;
            if (has13) {
                v13 = VkPhysicalDeviceVulkan13Features.calloc(stack)
                        .sType(VK13.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_3_FEATURES)
                        .pNext(pNext);
                pNext = v13.address();
            }
            VkPhysicalDeviceVulkan12Features v12 = null;
            if (has12) {
                v12 = VkPhysicalDeviceVulkan12Features.calloc(stack)
                        .sType(VK12.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_FEATURES)
                        .pNext(pNext);
                pNext = v12.address();
            }
            VkPhysicalDeviceFeatures2 features2 = VkPhysicalDeviceFeatures2.calloc(stack)
                    .sType(VK11.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2)
                    .pNext(pNext);
            VK11.vkGetPhysicalDeviceFeatures2(phys, features2);
            sampledImgDynamic = features2.features().shaderSampledImageArrayDynamicIndexing();
            storageBufDynamic = features2.features().shaderStorageBufferArrayDynamicIndexing();
            if (v13 != null) {
                if (v13.dynamicRendering()) {
                    supported.add(VulkanFeature.DYNAMIC_RENDERING);
                }
                if (v13.synchronization2()) {
                    supported.add(VulkanFeature.SYNCHRONIZATION_2);
                }
            }
            if (v12 != null) {
                if (v12.timelineSemaphore()) {
                    supported.add(VulkanFeature.TIMELINE_SEMAPHORE);
                }
                if (v12.descriptorIndexing()
                        && v12.descriptorBindingSampledImageUpdateAfterBind()
                        && v12.descriptorBindingStorageBufferUpdateAfterBind()
                        && v12.descriptorBindingUpdateUnusedWhilePending()
                        && v12.descriptorBindingPartiallyBound()
                        && v12.runtimeDescriptorArray()
                        && v12.shaderSampledImageArrayNonUniformIndexing()) {
                    supported.add(VulkanFeature.DESCRIPTOR_INDEXING);
                }
                storageBufNonUniform = v12.shaderStorageBufferArrayNonUniformIndexing();
                if (v12.bufferDeviceAddress()) {
                    supported.add(VulkanFeature.BUFFER_DEVICE_ADDRESS);
                }
            }
        }
        if (deviceExts.contains(VulkanFeature.MEMORY_BUDGET.extension())) {
            supported.add(VulkanFeature.MEMORY_BUDGET);
        }
        VulkanPhysicalDeviceInfo info = new VulkanPhysicalDeviceInfo(name, type, apiVersion, families, supported,
                maxImage2D);
        inst.physicalDevices.put(info, new PhysicalState(phys, deviceExts, sampledImgDynamic, storageBufDynamic,
                storageBufNonUniform));
        return info;
    }

    @Override
    public synchronized long createDevice(long instance, VulkanPhysicalDeviceInfo physical, List<QueueRequest> queues,
                                          List<FeatureStruct> featureChain, List<String> extensions) {
        InstanceState inst = requireInstance(instance);
        PhysicalState physState = inst.physicalDevices.get(physical);
        if (physState == null) {
            throw new VulkanException("VK_ERROR_INITIALIZATION_FAILED: unbekanntes physisches Gerät");
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkDeviceQueueCreateInfo.Buffer queueInfos = VkDeviceQueueCreateInfo.calloc(queues.size(), stack);
            for (int i = 0; i < queues.size(); i++) {
                QueueRequest q = queues.get(i);
                FloatBuffer priorities = stack.mallocFloat(q.queueCount());
                for (int k = 0; k < q.queueCount(); k++) {
                    priorities.put(k, 1.0f);
                }
                queueInfos.get(i)
                        .sType(VK10.VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO)
                        .queueFamilyIndex(q.familyIndex())
                        .pQueuePriorities(priorities);
            }

            long pNext = 0L;
            boolean enableDescriptorIndexing = false;
            for (int i = featureChain.size() - 1; i >= 0; i--) {
                FeatureStruct fs = featureChain.get(i);
                if ("VkPhysicalDeviceVulkan13Features".equals(fs.structure())) {
                    VkPhysicalDeviceVulkan13Features v13 = VkPhysicalDeviceVulkan13Features.calloc(stack)
                            .sType(VK13.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_3_FEATURES)
                            .pNext(pNext);
                    if (fs.enabled().contains(VulkanFeature.DYNAMIC_RENDERING)) {
                        v13.dynamicRendering(true);
                    }
                    if (fs.enabled().contains(VulkanFeature.SYNCHRONIZATION_2)) {
                        v13.synchronization2(true);
                    }
                    pNext = v13.address();
                } else if ("VkPhysicalDeviceVulkan12Features".equals(fs.structure())) {
                    VkPhysicalDeviceVulkan12Features v12 = VkPhysicalDeviceVulkan12Features.calloc(stack)
                            .sType(VK12.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_VULKAN_1_2_FEATURES)
                            .pNext(pNext);
                    if (fs.enabled().contains(VulkanFeature.TIMELINE_SEMAPHORE)) {
                        v12.timelineSemaphore(true);
                    }
                    if (fs.enabled().contains(VulkanFeature.DESCRIPTOR_INDEXING)) {
                        enableDescriptorIndexing = true;
                        v12.descriptorIndexing(true)
                                .descriptorBindingSampledImageUpdateAfterBind(true)
                                .descriptorBindingStorageBufferUpdateAfterBind(true)
                                .descriptorBindingUpdateUnusedWhilePending(true)
                                .descriptorBindingPartiallyBound(true)
                                .runtimeDescriptorArray(true)
                                .shaderSampledImageArrayNonUniformIndexing(true);
                        if (physState.storageBufferNonUniformIndexing) {
                            v12.shaderStorageBufferArrayNonUniformIndexing(true);
                        }
                    }
                    if (fs.enabled().contains(VulkanFeature.BUFFER_DEVICE_ADDRESS)) {
                        v12.bufferDeviceAddress(true);
                    }
                    pNext = v12.address();
                }
            }

            VkPhysicalDeviceFeatures coreFeatures = null;
            if (enableDescriptorIndexing) {
                coreFeatures = VkPhysicalDeviceFeatures.calloc(stack);
                if (physState.sampledImageDynamicIndexing) {
                    coreFeatures.shaderSampledImageArrayDynamicIndexing(true);
                }
                if (physState.storageBufferDynamicIndexing) {
                    coreFeatures.shaderStorageBufferArrayDynamicIndexing(true);
                }
            }

            List<String> enabledExts = new ArrayList<>(extensions);
            if (physState.extensions.contains(PORTABILITY_SUBSET) && !enabledExts.contains(PORTABILITY_SUBSET)) {
                enabledExts.add(PORTABILITY_SUBSET);
            }
            boolean swapchainEnabled = false;
            if (requestSwapchainExtension && inst.surfaceExtensionEnabled
                    && physState.extensions.contains(KHRSwapchain.VK_KHR_SWAPCHAIN_EXTENSION_NAME)) {
                if (!enabledExts.contains(KHRSwapchain.VK_KHR_SWAPCHAIN_EXTENSION_NAME)) {
                    enabledExts.add(KHRSwapchain.VK_KHR_SWAPCHAIN_EXTENSION_NAME);
                }
                swapchainEnabled = true;
            }

            VkDeviceCreateInfo createInfo = VkDeviceCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO)
                    .pNext(pNext)
                    .pQueueCreateInfos(queueInfos)
                    .pEnabledFeatures(coreFeatures)
                    .ppEnabledExtensionNames(toPointerBuffer(stack, enabledExts));

            PointerBuffer pDevice = stack.mallocPointer(1);
            int res = VK10.vkCreateDevice(physState.physicalDevice, createInfo, null, pDevice);
            if (res != VK10.VK_SUCCESS) {
                throw new VulkanException("vkCreateDevice fehlgeschlagen: VkResult=" + res);
            }
            long handle = pDevice.get(0);
            VkDevice vkDevice = new VkDevice(handle, physState.physicalDevice, createInfo);
            int graphicsFamily = queues.isEmpty() ? 0 : queues.get(0).familyIndex();
            devices.put(handle, new DeviceState(inst, physState.physicalDevice, vkDevice, graphicsFamily,
                    swapchainEnabled));
            return handle;
        }
    }

    @Override
    public synchronized long createObject(long device, VulkanObjectType type) {
        DeviceState state = requireDevice(device);
        if (type == VulkanObjectType.RENDER_PASS || type == VulkanObjectType.FRAMEBUFFER) {
            throw new UnsupportedOperationException("Dynamic Rendering erlaubt kein " + type);
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer pHandle = stack.mallocLong(1);
            int res;
            switch (type) {
                case SEMAPHORE -> {
                    VkSemaphoreCreateInfo info = VkSemaphoreCreateInfo.calloc(stack)
                            .sType(VK10.VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO);
                    res = VK10.vkCreateSemaphore(state.device, info, null, pHandle);
                }
                case COMMAND_POOL -> {
                    VkCommandPoolCreateInfo info = VkCommandPoolCreateInfo.calloc(stack)
                            .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO)
                            .flags(VK10.VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT)
                            .queueFamilyIndex(state.graphicsFamily);
                    res = VK10.vkCreateCommandPool(state.device, info, null, pHandle);
                }
                case SAMPLER -> {
                    VkSamplerCreateInfo info = VkSamplerCreateInfo.calloc(stack)
                            .sType(VK10.VK_STRUCTURE_TYPE_SAMPLER_CREATE_INFO)
                            .magFilter(VK10.VK_FILTER_NEAREST)
                            .minFilter(VK10.VK_FILTER_NEAREST)
                            .mipmapMode(VK10.VK_SAMPLER_MIPMAP_MODE_NEAREST)
                            .addressModeU(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                            .addressModeV(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                            .addressModeW(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE);
                    res = VK10.vkCreateSampler(state.device, info, null, pHandle);
                }
                case DESCRIPTOR_SET_LAYOUT -> {
                    VkDescriptorSetLayoutCreateInfo info = VkDescriptorSetLayoutCreateInfo.calloc(stack)
                            .sType(VK10.VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO);
                    res = VK10.vkCreateDescriptorSetLayout(state.device, info, null, pHandle);
                }
                case PIPELINE_LAYOUT -> {
                    VkPipelineLayoutCreateInfo info = VkPipelineLayoutCreateInfo.calloc(stack)
                            .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO);
                    res = VK10.vkCreatePipelineLayout(state.device, info, null, pHandle);
                }
                default -> throw new UnsupportedOperationException("Generisches createObject nicht für " + type);
            }
            if (res != VK10.VK_SUCCESS) {
                throw new VulkanException("vkCreate" + type + " fehlgeschlagen: VkResult=" + res);
            }
            long handle = pHandle.get(0);
            state.ownedObjects.put(handle, type);
            created.merge(type, 1, Integer::sum);
            return handle;
        }
    }

    @Override
    public synchronized void destroyObject(long device, long handle) {
        DeviceState state = requireDevice(device);
        VulkanObjectType type = state.ownedObjects.remove(handle);
        if (type == null) {
            return;
        }
        switch (type) {
            case SEMAPHORE -> VK10.vkDestroySemaphore(state.device, handle, null);
            case COMMAND_POOL -> VK10.vkDestroyCommandPool(state.device, handle, null);
            case SAMPLER -> VK10.vkDestroySampler(state.device, handle, null);
            case DESCRIPTOR_SET_LAYOUT -> VK10.vkDestroyDescriptorSetLayout(state.device, handle, null);
            case PIPELINE_LAYOUT -> VK10.vkDestroyPipelineLayout(state.device, handle, null);
            default -> {
                // Kein generischer Destruktor für diesen Typ.
            }
        }
    }

    @Override
    public synchronized void destroyDevice(long device) {
        DeviceState state = devices.remove(device);
        if (state == null) {
            return;
        }
        VK10.vkDeviceWaitIdle(state.device);
        VK10.vkDestroyDevice(state.device, null);
    }

    @Override
    public synchronized void destroyInstance(long instance) {
        InstanceState state = instances.remove(instance);
        if (state == null) {
            return;
        }
        if (state.messengerHandle != VK10.VK_NULL_HANDLE) {
            EXTDebugUtils.vkDestroyDebugUtilsMessengerEXT(state.instance, state.messengerHandle, null);
        }
        VK10.vkDestroyInstance(state.instance, null);
        if (state.callback != null) {
            state.callback.free();
        }
    }

    @Override
    public List<String> validationMessages() {
        synchronized (messages) {
            return List.copyOf(messages);
        }
    }

    /** Löscht bisher gesammelte Validation-Meldungen. */
    public void clearValidationMessages() {
        synchronized (messages) {
            messages.clear();
        }
    }

    /**
     * Liefert die LWJGL-{@link VkInstance} zu einem {@link VulkanDevice}.
     *
     * @param device Gerät
     * @return Instance
     */
    public synchronized VkInstance vkInstance(VulkanDevice device) {
        return requireDevice(device.handle()).instance.instance;
    }

    /**
     * Liefert das LWJGL-{@link VkPhysicalDevice} zu einem {@link VulkanDevice}.
     *
     * @param device Gerät
     * @return physisches Gerät
     */
    public synchronized VkPhysicalDevice vkPhysicalDevice(VulkanDevice device) {
        return requireDevice(device.handle()).physicalDevice;
    }

    /**
     * Liefert das LWJGL-{@link VkDevice} zu einem {@link VulkanDevice}.
     *
     * @param device Gerät
     * @return logisches Gerät
     */
    public synchronized VkDevice vkDevice(VulkanDevice device) {
        return requireDevice(device.handle()).device;
    }

    /**
     * Liefert eine {@link VkQueue} des Geräts.
     *
     * @param device      Gerät
     * @param familyIndex Queue-Familie
     * @param queueIndex  Queue-Index innerhalb der Familie
     * @return Queue
     */
    public synchronized VkQueue vkQueue(VulkanDevice device, int familyIndex, int queueIndex) {
        DeviceState state = requireDevice(device.handle());
        long key = (((long) familyIndex) << 32) | (queueIndex & 0xFFFFFFFFL);
        return state.queues.computeIfAbsent(key, ignored -> {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer pQueue = stack.mallocPointer(1);
                VK10.vkGetDeviceQueue(state.device, familyIndex, queueIndex, pQueue);
                return new VkQueue(pQueue.get(0), state.device);
            }
        });
    }

    /**
     * Vergibt einen Debug-Namen via {@code vkSetDebugUtilsObjectNameEXT} und aktualisiert den angeschlossenen
     * {@link VkDebugMessenger}.
     *
     * @param device Gerät
     * @param type   Objekttyp
     * @param handle Vulkan-Handle
     * @param name   Objektname
     */
    public synchronized void setObjectName(VulkanDevice device, VulkanObjectType type, long handle, String name) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(name, "name");
        VkDebugMessenger router = debugMessenger;
        if (router != null) {
            router.setObjectName(handle, name);
        }
        DeviceState state = requireDevice(device.handle());
        if (!state.instance.debugUtilsEnabled) {
            return;
        }
        int vkType = toVkObjectType(type);
        if (vkType == VK10.VK_OBJECT_TYPE_UNKNOWN) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkDebugUtilsObjectNameInfoEXT info = VkDebugUtilsObjectNameInfoEXT.calloc(stack)
                    .sType(EXTDebugUtils.VK_STRUCTURE_TYPE_DEBUG_UTILS_OBJECT_NAME_INFO_EXT)
                    .objectType(vkType)
                    .objectHandle(handle)
                    .pObjectName(stack.UTF8(name));
            EXTDebugUtils.vkSetDebugUtilsObjectNameEXT(state.device, info);
        }
    }

    /**
     * Gibt an, ob der Khronos-Validation-Layer auf der Instance dieses Geräts aktiv ist.
     *
     * @param device Gerät
     * @return {@code true}, wenn aktiv
     */
    public synchronized boolean hasValidationLayer(VulkanDevice device) {
        return requireDevice(device.handle()).instance.validationLayerEnabled;
    }

    /**
     * Gibt an, ob Synchronization-Validation auf der Instance dieses Geräts aktiv ist.
     *
     * @param device Gerät
     * @return {@code true}, wenn aktiv
     */
    public synchronized boolean hasSyncValidation(VulkanDevice device) {
        return requireDevice(device.handle()).instance.syncValidationEnabled;
    }

    /**
     * Gibt an, ob {@code VK_EXT_debug_utils} auf der Instance dieses Geräts aktiv ist.
     *
     * @param device Gerät
     * @return {@code true}, wenn aktiv
     */
    public synchronized boolean hasDebugUtils(VulkanDevice device) {
        return requireDevice(device.handle()).instance.debugUtilsEnabled;
    }

    /**
     * Gibt an, ob {@code VK_KHR_swapchain} auf diesem Gerät aktiv ist.
     *
     * @param device Gerät
     * @return {@code true}, wenn aktiv
     */
    public synchronized boolean hasSwapchainExtension(VulkanDevice device) {
        return requireDevice(device.handle()).swapchainExtensionEnabled;
    }

    /**
     * Vermerkt die Erzeugung eines direkt über LWJGL angelegten Objekts für die Buchführung.
     *
     * @param type Objekttyp
     */
    public synchronized void recordCreated(VulkanObjectType type) {
        created.merge(type, 1, Integer::sum);
    }

    /**
     * Anzahl bisher erzeugter Objekte eines Typs.
     *
     * @param type Objekttyp
     * @return Anzahl
     */
    public synchronized int createdCount(VulkanObjectType type) {
        return created.getOrDefault(type, 0);
    }

    /**
     * Anzahl lebender logischer Geräte.
     *
     * @return Anzahl
     */
    public synchronized int liveDeviceCount() {
        return devices.size();
    }

    /**
     * Anzahl lebender Instances.
     *
     * @return Anzahl
     */
    public synchronized int liveInstanceCount() {
        return instances.size();
    }

    /**
     * Sucht einen geeigneten Speicher-Typ-Index für {@code typeFilter} und geforderte Flags.
     *
     * @param physicalDevice physisches Gerät
     * @param typeFilter     Bitmaske aus {@code VkMemoryRequirements.memoryTypeBits}
     * @param properties     geforderte {@code VkMemoryPropertyFlagBits}
     * @return Speicher-Typ-Index
     * @throws VulkanException wenn kein passender Speicher-Typ existiert
     */
    public static int findMemoryType(VkPhysicalDevice physicalDevice, int typeFilter, int properties) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceMemoryProperties memProps = VkPhysicalDeviceMemoryProperties.calloc(stack);
            VK10.vkGetPhysicalDeviceMemoryProperties(physicalDevice, memProps);
            for (int i = 0; i < memProps.memoryTypeCount(); i++) {
                if ((typeFilter & (1 << i)) != 0
                        && (memProps.memoryTypes(i).propertyFlags() & properties) == properties) {
                    return i;
                }
            }
            throw new VulkanException("Kein passender Speicher-Typ für Filter 0x" + Integer.toHexString(typeFilter)
                    + " und Flags 0x" + Integer.toHexString(properties));
        }
    }

    private VkDebugUtilsMessengerCallbackEXT createDebugCallback() {
        return VkDebugUtilsMessengerCallbackEXT.create((severityBits, typeBits, pCallbackData, pUserData) -> {
            VkDebugUtilsMessengerCallbackDataEXT data = VkDebugUtilsMessengerCallbackDataEXT.create(pCallbackData);
            String idName = data.pMessageIdNameString();
            if (idName == null) {
                idName = "";
            }
            String text = data.pMessageString();
            if (text == null) {
                text = "";
            }
            boolean isError = (severityBits & EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_ERROR_BIT_EXT) != 0;
            boolean isWarning = (severityBits & EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_WARNING_BIT_EXT) != 0;
            boolean isValidation = (typeBits & EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_VALIDATION_BIT_EXT) != 0;
            if (isError || (isWarning && isValidation)) {
                synchronized (messages) {
                    messages.add(idName + ": " + text);
                }
            }
            VkDebugMessenger router = debugMessenger;
            if (router != null) {
                VkDebugMessenger.Severity severity = mapSeverity(severityBits);
                VkDebugMessenger.MessageType msgType = mapMessageType(typeBits);
                List<VkDebugMessenger.ObjectRef> refs = new ArrayList<>();
                int objCount = data.objectCount();
                VkDebugUtilsObjectNameInfoEXT.Buffer objs = data.pObjects();
                if (objs != null && objCount > 0) {
                    for (int i = 0; i < objCount; i++) {
                        VkDebugUtilsObjectNameInfoEXT obj = objs.get(i);
                        long objHandle = obj.objectHandle();
                        String objName = obj.pObjectNameString();
                        if (objName != null && !objName.isEmpty()) {
                            router.setObjectName(objHandle, objName);
                        }
                        VulkanObjectType mappedType = fromVkObjectType(obj.objectType());
                        if (mappedType != null) {
                            refs.add(new VkDebugMessenger.ObjectRef(mappedType, objHandle));
                        }
                    }
                }
                router.onMessage(new VkDebugMessenger.Message(severity, msgType, idName, text, refs));
            }
            return VK10.VK_FALSE;
        });
    }

    private static Set<String> enumerateInstanceLayers(MemoryStack stack) {
        IntBuffer pCount = stack.mallocInt(1);
        int res = VK10.vkEnumerateInstanceLayerProperties(pCount, null);
        if (res != VK10.VK_SUCCESS || pCount.get(0) == 0) {
            return Set.of();
        }
        VkLayerProperties.Buffer layers = VkLayerProperties.calloc(pCount.get(0), stack);
        res = VK10.vkEnumerateInstanceLayerProperties(pCount, layers);
        if (res != VK10.VK_SUCCESS && res != VK10.VK_INCOMPLETE) {
            return Set.of();
        }
        Set<String> names = new HashSet<>();
        for (int i = 0; i < pCount.get(0); i++) {
            names.add(layers.get(i).layerNameString());
        }
        return names;
    }

    private static Set<String> enumerateInstanceExtensions(MemoryStack stack, String layerName) {
        ByteBuffer layerBuf = layerName == null ? null : stack.UTF8(layerName);
        IntBuffer pCount = stack.mallocInt(1);
        int res = VK10.vkEnumerateInstanceExtensionProperties(layerBuf, pCount, null);
        if (res != VK10.VK_SUCCESS || pCount.get(0) == 0) {
            return new HashSet<>();
        }
        VkExtensionProperties.Buffer exts = VkExtensionProperties.calloc(pCount.get(0), stack);
        res = VK10.vkEnumerateInstanceExtensionProperties(layerBuf, pCount, exts);
        if (res != VK10.VK_SUCCESS && res != VK10.VK_INCOMPLETE) {
            return new HashSet<>();
        }
        Set<String> names = new HashSet<>();
        for (int i = 0; i < pCount.get(0); i++) {
            names.add(exts.get(i).extensionNameString());
        }
        return names;
    }

    private static Set<String> enumerateDeviceExtensions(MemoryStack stack, VkPhysicalDevice phys) {
        IntBuffer pCount = stack.mallocInt(1);
        int res = VK10.vkEnumerateDeviceExtensionProperties(phys, (ByteBuffer) null, pCount, null);
        if (res != VK10.VK_SUCCESS || pCount.get(0) == 0) {
            return Set.of();
        }
        VkExtensionProperties.Buffer exts = VkExtensionProperties.calloc(pCount.get(0), stack);
        res = VK10.vkEnumerateDeviceExtensionProperties(phys, (ByteBuffer) null, pCount, exts);
        if (res != VK10.VK_SUCCESS && res != VK10.VK_INCOMPLETE) {
            return Set.of();
        }
        Set<String> names = new HashSet<>();
        for (int i = 0; i < pCount.get(0); i++) {
            names.add(exts.get(i).extensionNameString());
        }
        return names;
    }

    private static PointerBuffer toPointerBuffer(MemoryStack stack, List<String> strings) {
        if (strings.isEmpty()) {
            return null;
        }
        PointerBuffer buf = stack.mallocPointer(strings.size());
        for (int i = 0; i < strings.size(); i++) {
            buf.put(i, stack.UTF8(strings.get(i)));
        }
        return buf;
    }

    private static VulkanPhysicalDeviceInfo.DeviceType mapDeviceType(int vkType) {
        return switch (vkType) {
            case VK10.VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU -> VulkanPhysicalDeviceInfo.DeviceType.DISCRETE_GPU;
            case VK10.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU -> VulkanPhysicalDeviceInfo.DeviceType.INTEGRATED_GPU;
            case VK10.VK_PHYSICAL_DEVICE_TYPE_VIRTUAL_GPU -> VulkanPhysicalDeviceInfo.DeviceType.VIRTUAL_GPU;
            case VK10.VK_PHYSICAL_DEVICE_TYPE_CPU -> VulkanPhysicalDeviceInfo.DeviceType.CPU;
            default -> VulkanPhysicalDeviceInfo.DeviceType.OTHER;
        };
    }

    private static VkDebugMessenger.Severity mapSeverity(int bits) {
        if ((bits & EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_ERROR_BIT_EXT) != 0) {
            return VkDebugMessenger.Severity.ERROR;
        }
        if ((bits & EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_WARNING_BIT_EXT) != 0) {
            return VkDebugMessenger.Severity.WARNING;
        }
        if ((bits & EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_INFO_BIT_EXT) != 0) {
            return VkDebugMessenger.Severity.INFO;
        }
        return VkDebugMessenger.Severity.VERBOSE;
    }

    private static VkDebugMessenger.MessageType mapMessageType(int bits) {
        if ((bits & EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_VALIDATION_BIT_EXT) != 0) {
            return VkDebugMessenger.MessageType.VALIDATION;
        }
        if ((bits & EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_PERFORMANCE_BIT_EXT) != 0) {
            return VkDebugMessenger.MessageType.PERFORMANCE;
        }
        return VkDebugMessenger.MessageType.GENERAL;
    }

    private static int toVkObjectType(VulkanObjectType type) {
        return switch (type) {
            case IMAGE -> VK10.VK_OBJECT_TYPE_IMAGE;
            case IMAGE_VIEW -> VK10.VK_OBJECT_TYPE_IMAGE_VIEW;
            case BUFFER -> VK10.VK_OBJECT_TYPE_BUFFER;
            case DEVICE_MEMORY -> VK10.VK_OBJECT_TYPE_DEVICE_MEMORY;
            case SAMPLER -> VK10.VK_OBJECT_TYPE_SAMPLER;
            case PIPELINE -> VK10.VK_OBJECT_TYPE_PIPELINE;
            case PIPELINE_LAYOUT -> VK10.VK_OBJECT_TYPE_PIPELINE_LAYOUT;
            case DESCRIPTOR_SET_LAYOUT -> VK10.VK_OBJECT_TYPE_DESCRIPTOR_SET_LAYOUT;
            case DESCRIPTOR_POOL -> VK10.VK_OBJECT_TYPE_DESCRIPTOR_POOL;
            case DESCRIPTOR_SET -> VK10.VK_OBJECT_TYPE_DESCRIPTOR_SET;
            case SEMAPHORE -> VK10.VK_OBJECT_TYPE_SEMAPHORE;
            case COMMAND_POOL -> VK10.VK_OBJECT_TYPE_COMMAND_POOL;
            case COMMAND_BUFFER -> VK10.VK_OBJECT_TYPE_COMMAND_BUFFER;
            case QUEUE -> VK10.VK_OBJECT_TYPE_QUEUE;
            case EVENT -> VK10.VK_OBJECT_TYPE_EVENT;
            case SHADER_MODULE -> VK10.VK_OBJECT_TYPE_SHADER_MODULE;
            case RENDER_PASS -> VK10.VK_OBJECT_TYPE_RENDER_PASS;
            case FRAMEBUFFER -> VK10.VK_OBJECT_TYPE_FRAMEBUFFER;
        };
    }

    private static VulkanObjectType fromVkObjectType(int vkType) {
        return switch (vkType) {
            case VK10.VK_OBJECT_TYPE_IMAGE -> VulkanObjectType.IMAGE;
            case VK10.VK_OBJECT_TYPE_IMAGE_VIEW -> VulkanObjectType.IMAGE_VIEW;
            case VK10.VK_OBJECT_TYPE_BUFFER -> VulkanObjectType.BUFFER;
            case VK10.VK_OBJECT_TYPE_DEVICE_MEMORY -> VulkanObjectType.DEVICE_MEMORY;
            case VK10.VK_OBJECT_TYPE_SAMPLER -> VulkanObjectType.SAMPLER;
            case VK10.VK_OBJECT_TYPE_PIPELINE -> VulkanObjectType.PIPELINE;
            case VK10.VK_OBJECT_TYPE_PIPELINE_LAYOUT -> VulkanObjectType.PIPELINE_LAYOUT;
            case VK10.VK_OBJECT_TYPE_DESCRIPTOR_SET_LAYOUT -> VulkanObjectType.DESCRIPTOR_SET_LAYOUT;
            case VK10.VK_OBJECT_TYPE_DESCRIPTOR_POOL -> VulkanObjectType.DESCRIPTOR_POOL;
            case VK10.VK_OBJECT_TYPE_DESCRIPTOR_SET -> VulkanObjectType.DESCRIPTOR_SET;
            case VK10.VK_OBJECT_TYPE_SEMAPHORE -> VulkanObjectType.SEMAPHORE;
            case VK10.VK_OBJECT_TYPE_COMMAND_POOL -> VulkanObjectType.COMMAND_POOL;
            case VK10.VK_OBJECT_TYPE_COMMAND_BUFFER -> VulkanObjectType.COMMAND_BUFFER;
            case VK10.VK_OBJECT_TYPE_QUEUE -> VulkanObjectType.QUEUE;
            case VK10.VK_OBJECT_TYPE_EVENT -> VulkanObjectType.EVENT;
            case VK10.VK_OBJECT_TYPE_SHADER_MODULE -> VulkanObjectType.SHADER_MODULE;
            case VK10.VK_OBJECT_TYPE_RENDER_PASS -> VulkanObjectType.RENDER_PASS;
            case VK10.VK_OBJECT_TYPE_FRAMEBUFFER -> VulkanObjectType.FRAMEBUFFER;
            default -> null;
        };
    }

    private InstanceState requireInstance(long instance) {
        InstanceState state = instances.get(instance);
        if (state == null) {
            throw new VulkanException("VK_ERROR_INITIALIZATION_FAILED: ungültige Instance");
        }
        return state;
    }

    private DeviceState requireDevice(long device) {
        DeviceState state = devices.get(device);
        if (state == null) {
            throw new VulkanException("VK_ERROR_DEVICE_LOST: ungültiges Gerät");
        }
        return state;
    }
}
