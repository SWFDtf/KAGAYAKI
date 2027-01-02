package de.swfdtf.gpu;

import de.swfdtf.graphics.BarrierPlanner;
import de.swfdtf.graphics.BarrierPlanner.Pass;
import de.swfdtf.graphics.BarrierPlanner.Plan;
import de.swfdtf.graphics.BarrierPlanner.Usage;
import de.swfdtf.graphics.BarrierPlanner.Use;
import de.swfdtf.graphics.LwjglVulkanDriver;
import de.swfdtf.graphics.VulkanBarrierExecutor;
import de.swfdtf.graphics.VulkanDevice;
import de.swfdtf.graphics.VulkanFeature;
import de.swfdtf.graphics.VulkanObjectType;
import de.swfdtf.graphics.VulkanShaderCompiler;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkClearValue;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkComputePipelineCreateInfo;
import org.lwjgl.vulkan.VkDescriptorImageInfo;
import org.lwjgl.vulkan.VkDescriptorPoolCreateInfo;
import org.lwjgl.vulkan.VkDescriptorPoolSize;
import org.lwjgl.vulkan.VkDescriptorSetAllocateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBindingFlagsCreateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkImageCopy;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDepthStencilStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineInputAssemblyStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo;
import org.lwjgl.vulkan.VkPipelineMultisampleStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRenderingCreateInfo;
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo;
import org.lwjgl.vulkan.VkPipelineVertexInputStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineViewportStateCreateInfo;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderingAttachmentInfo;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.lwjgl.vulkan.VkSamplerCreateInfo;
import org.lwjgl.vulkan.VkViewport;
import org.lwjgl.vulkan.VkWriteDescriptorSet;

import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echter Vulkan-GPU-Test für {@code #4634}: Führt den kompletten 30-Pass-Testgraphen mit allen von
 * {@link BarrierPlanner} erzeugten Sync2-Barrieren und Split-Barrieren ({@code vkCmdPipelineBarrier2},
 * {@code vkCmdSetEvent2}, {@code vkCmdWaitEvents2}) auf Lavapipe unter aktivem
 * Khronos-Synchronization-Validation-Layer aus.
 */
class BarrierPlannerGpuTest {

    private static final int IMG_SIZE = 16;
    private static final int REFERENCE_BARRIER_COUNT = 61;
    private static final int MAX_SAMPLED_PER_PASS = 10;
    private static final int MAX_STORAGE_PER_PASS = 2;

    private static final String FULLSCREEN_VERT = """
            #version 450
            void main() {
                vec2 p[3] = vec2[](vec2(-1.0, -1.0), vec2(3.0, -1.0), vec2(-1.0, 3.0));
                gl_Position = vec4(p[gl_VertexIndex], 0.5, 1.0);
            }
            """;

    private static Use u(String resource, Usage usage) {
        return new Use(resource, usage);
    }

    /** Derselbe 30-Pass-Frame wie in {@code BarrierPlannerTest}. */
    private static List<Pass> thirtyPassFrame() {
        List<Pass> p = new ArrayList<>();
        p.add(Pass.of("particleSim", u("particles", Usage.COMPUTE_STORAGE_WRITE)));
        for (int i = 0; i < 4; i++) {
            p.add(Pass.of("shadow" + i, u("sh" + i, Usage.DEPTH_WRITE)));
        }
        p.add(Pass.of("gbuffer", u("gA", Usage.COLOR_WRITE), u("gB", Usage.COLOR_WRITE),
                u("gC", Usage.COLOR_WRITE), u("depth", Usage.DEPTH_WRITE)));
        p.add(Pass.of("decal", u("gA", Usage.COLOR_WRITE)));
        p.add(Pass.of("ssao", u("depth", Usage.FRAGMENT_SAMPLE), u("gB", Usage.FRAGMENT_SAMPLE),
                u("ssaoRaw", Usage.COLOR_WRITE)));
        p.add(Pass.of("ssaoBlurH", u("ssaoRaw", Usage.FRAGMENT_SAMPLE), u("ssaoTmp", Usage.COLOR_WRITE)));
        p.add(Pass.of("ssaoBlurV", u("ssaoTmp", Usage.FRAGMENT_SAMPLE), u("ssaoBlur", Usage.COLOR_WRITE)));
        p.add(Pass.of("lighting", u("gA", Usage.FRAGMENT_SAMPLE), u("gB", Usage.FRAGMENT_SAMPLE),
                u("gC", Usage.FRAGMENT_SAMPLE), u("depth", Usage.FRAGMENT_SAMPLE), u("sh0", Usage.FRAGMENT_SAMPLE),
                u("sh1", Usage.FRAGMENT_SAMPLE), u("sh2", Usage.FRAGMENT_SAMPLE), u("sh3", Usage.FRAGMENT_SAMPLE),
                u("ssaoBlur", Usage.FRAGMENT_SAMPLE), u("hdr", Usage.COLOR_WRITE)));
        p.add(Pass.of("sky", u("hdr", Usage.COLOR_WRITE), u("depth", Usage.DEPTH_READ)));
        p.add(Pass.of("transparent", u("hdr", Usage.COLOR_WRITE), u("depth", Usage.DEPTH_READ),
                u("particles", Usage.FRAGMENT_STORAGE_READ)));
        p.add(Pass.of("fog", u("hdr", Usage.COLOR_WRITE), u("depth", Usage.FRAGMENT_SAMPLE)));
        p.add(Pass.of("luminance", u("hdr", Usage.COMPUTE_SAMPLE), u("lum", Usage.COMPUTE_STORAGE_WRITE)));
        p.add(Pass.of("bloomThreshold", u("hdr", Usage.FRAGMENT_SAMPLE), u("bloom0", Usage.COLOR_WRITE)));
        for (int i = 1; i <= 4; i++) {
            p.add(Pass.of("down" + i, u("bloom" + (i - 1), Usage.FRAGMENT_SAMPLE),
                    u("bloom" + i, Usage.COLOR_WRITE)));
        }
        p.add(Pass.of("up3", u("bloom4", Usage.FRAGMENT_SAMPLE), u("bloom3", Usage.FRAGMENT_SAMPLE),
                u("up3", Usage.COLOR_WRITE)));
        p.add(Pass.of("up2", u("up3", Usage.FRAGMENT_SAMPLE), u("bloom2", Usage.FRAGMENT_SAMPLE),
                u("up2", Usage.COLOR_WRITE)));
        p.add(Pass.of("up1", u("up2", Usage.FRAGMENT_SAMPLE), u("bloom1", Usage.FRAGMENT_SAMPLE),
                u("up1", Usage.COLOR_WRITE)));
        p.add(Pass.of("up0", u("up1", Usage.FRAGMENT_SAMPLE), u("bloom0", Usage.FRAGMENT_SAMPLE),
                u("up0", Usage.COLOR_WRITE)));
        p.add(Pass.of("tonemap", u("hdr", Usage.FRAGMENT_SAMPLE), u("up0", Usage.FRAGMENT_SAMPLE),
                u("lum", Usage.FRAGMENT_STORAGE_READ), u("ldr", Usage.COLOR_WRITE)));
        p.add(Pass.of("fxaa", u("ldr", Usage.FRAGMENT_SAMPLE), u("aa", Usage.COLOR_WRITE)));
        p.add(Pass.of("ui", u("aa", Usage.COLOR_WRITE)));
        p.add(Pass.of("debug", u("aa", Usage.COLOR_WRITE)));
        p.add(Pass.of("blit", u("aa", Usage.TRANSFER_READ), u("back", Usage.TRANSFER_WRITE)));
        p.add(Pass.of("overlay", u("back", Usage.COLOR_WRITE)));
        return p;
    }

    private static final Map<String, Usage> FINAL = Map.of("back", Usage.PRESENT);

    private record GraphicsPipeKey(int colorCount, int depthMode, int sampleCount, boolean storageRead) {
    }

    private record ComputePipeKey(int sampleCount, boolean storageWrite) {
    }

    @Test
    void thirtyPassGraphRunsOnRealVulkanWithZeroSyncValidationErrors() {
        List<Pass> passes = thirtyPassFrame();
        assertEquals(30, passes.size());
        Plan plan = BarrierPlanner.plan(passes, FINAL);
        assertTrue(plan.barrierCount() <= REFERENCE_BARRIER_COUNT,
                plan.barrierCount() + " > " + REFERENCE_BARRIER_COUNT);
        assertTrue(plan.splitCount() > 0, "Split-Barrieren erwartet");
        assertEquals(List.of(), BarrierPlanner.validate(passes, FINAL, plan));

        LwjglVulkanDriver driver = new LwjglVulkanDriver(true, true, null);
        VulkanDevice device = VulkanTestSupport.requireDevice(driver, "BarrierPlannerGpuTest",
                EnumSet.of(VulkanFeature.DYNAMIC_RENDERING, VulkanFeature.SYNCHRONIZATION_2,
                        VulkanFeature.DESCRIPTOR_INDEXING), true);
        try {
            Assumptions.assumeTrue(driver.hasValidationLayer(device),
                    "VK_LAYER_KHRONOS_validation nicht installiert");
            Assumptions.assumeTrue(driver.hasSyncValidation(device),
                    "Synchronization-Validation (VK_EXT_validation_features) nicht verfügbar");

            VkPhysicalDevice phys = driver.vkPhysicalDevice(device);
            VkDevice vkDevice = driver.vkDevice(device);
            int graphicsFamily = device.queueFamilies().graphics();
            VkQueue queue = driver.vkQueue(device, graphicsFamily, 0);
            boolean swapchainEnabled = driver.hasSwapchainExtension(device);

            Set<String> depthNames = new HashSet<>();
            Set<String> allNames = new HashSet<>();
            for (Pass pass : passes) {
                for (Use use : pass.uses()) {
                    allNames.add(use.resource());
                    if (use.usage() == Usage.DEPTH_WRITE || use.usage() == Usage.DEPTH_READ) {
                        depthNames.add(use.resource());
                    }
                }
            }

            Map<String, VulkanTestSupport.GpuImage> gpuImages = new LinkedHashMap<>();
            Map<String, VulkanBarrierExecutor.ImageResource> barrierImages = new LinkedHashMap<>();
            long sampler = 0L;
            long setLayout = 0L;
            long descriptorPool = 0L;
            long pipelineLayout = 0L;
            long vertModule = 0L;
            long[] events = null;
            Map<GraphicsPipeKey, Long> graphicsPipes = new HashMap<>();
            Map<ComputePipeKey, Long> computePipes = new HashMap<>();
            List<Long> shaderModules = new ArrayList<>();

            try {
                for (String name : allNames) {
                    boolean isDepth = depthNames.contains(name);
                    int fmt = isDepth ? VK10.VK_FORMAT_D32_SFLOAT : VK10.VK_FORMAT_R8G8B8A8_UNORM;
                    int usage = isDepth
                            ? VK10.VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT | VK10.VK_IMAGE_USAGE_SAMPLED_BIT
                            : VK10.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK10.VK_IMAGE_USAGE_SAMPLED_BIT
                            | VK10.VK_IMAGE_USAGE_STORAGE_BIT | VK10.VK_IMAGE_USAGE_TRANSFER_SRC_BIT
                            | VK10.VK_IMAGE_USAGE_TRANSFER_DST_BIT;
                    int aspect = isDepth ? VK10.VK_IMAGE_ASPECT_DEPTH_BIT : VK10.VK_IMAGE_ASPECT_COLOR_BIT;
                    VulkanTestSupport.GpuImage img = VulkanTestSupport.createImage(phys, vkDevice, IMG_SIZE, IMG_SIZE,
                            fmt, usage, aspect);
                    driver.setObjectName(device, VulkanObjectType.IMAGE, img.image(), name);
                    gpuImages.put(name, img);
                    barrierImages.put(name, new VulkanBarrierExecutor.ImageResource(img.image(), aspect));
                }

                sampler = createNearestSampler(vkDevice);
                setLayout = createDescriptorSetLayout(vkDevice);
                descriptorPool = createDescriptorPool(vkDevice, passes.size());
                long[] passSets = allocateDescriptorSets(vkDevice, descriptorPool, setLayout, passes.size());
                pipelineLayout = createPipelineLayout(vkDevice, setLayout);
                vertModule = VulkanShaderCompiler.createShaderModule(vkDevice,
                        VulkanShaderCompiler.compileGlsl(FULLSCREEN_VERT, VulkanShaderCompiler.Stage.VERTEX,
                                "bp.vert", false));
                shaderModules.add(vertModule);

                // Pro Pass Descriptor-Set befüllen und benötigte Pipeline anlegen.
                for (int i = 0; i < passes.size(); i++) {
                    Pass pass = passes.get(i);
                    List<String> sampled = new ArrayList<>();
                    List<String> storage = new ArrayList<>();
                    int colorCount = 0;
                    int depthMode = 0; // 0 = keins, 1 = write, 2 = read-only
                    boolean isCompute = false;
                    boolean storageWrite = false;
                    for (Use use : pass.uses()) {
                        switch (use.usage()) {
                            case COLOR_WRITE -> colorCount++;
                            case DEPTH_WRITE -> depthMode = 1;
                            case DEPTH_READ -> depthMode = 2;
                            case FRAGMENT_SAMPLE -> sampled.add(use.resource());
                            case COMPUTE_SAMPLE -> {
                                sampled.add(use.resource());
                                isCompute = true;
                            }
                            case FRAGMENT_STORAGE_READ -> storage.add(use.resource());
                            case COMPUTE_STORAGE_READ -> {
                                storage.add(use.resource());
                                isCompute = true;
                            }
                            case COMPUTE_STORAGE_WRITE -> {
                                storage.add(use.resource());
                                isCompute = true;
                                storageWrite = true;
                            }
                            case TRANSFER_READ, TRANSFER_WRITE, PRESENT -> {
                                // Keine Descriptor-Bindung erforderlich.
                            }
                        }
                    }
                    writePassDescriptors(vkDevice, passSets[i], sampler, sampled, storage, gpuImages);
                    if (isCompute) {
                        ComputePipeKey key = new ComputePipeKey(sampled.size(), storageWrite);
                        if (!computePipes.containsKey(key)) {
                            long cs = VulkanShaderCompiler.createShaderModule(vkDevice,
                                    VulkanShaderCompiler.compileGlsl(buildComputeGlsl(sampled.size(), storageWrite),
                                            VulkanShaderCompiler.Stage.COMPUTE, "bp_" + pass.name() + ".comp", false));
                            shaderModules.add(cs);
                            computePipes.put(key, createComputePipeline(vkDevice, pipelineLayout, cs));
                        }
                    } else if (colorCount > 0 || depthMode > 0) {
                        GraphicsPipeKey key = new GraphicsPipeKey(colorCount, depthMode, sampled.size(),
                                !storage.isEmpty());
                        if (!graphicsPipes.containsKey(key)) {
                            long fs = VulkanShaderCompiler.createShaderModule(vkDevice,
                                    VulkanShaderCompiler.compileGlsl(
                                            buildFragmentGlsl(colorCount, sampled.size(), !storage.isEmpty()),
                                            VulkanShaderCompiler.Stage.FRAGMENT, "bp_" + pass.name() + ".frag", false));
                            shaderModules.add(fs);
                            graphicsPipes.put(key, createGraphicsPipeline(vkDevice, pipelineLayout, vertModule, fs,
                                    colorCount, depthMode));
                        }
                    }
                }

                events = VulkanBarrierExecutor.createEvents(vkDevice, plan);
                long[] finalEvents = events;
                long finalLayout = pipelineLayout;
                Set<String> initialized = new HashSet<>();
                VulkanTestSupport.submitAndWait(vkDevice, queue, graphicsFamily, cmd -> {
                    for (int i = 0; i < passes.size(); i++) {
                        VulkanBarrierExecutor.recordBeforePass(cmd, plan, i, barrierImages, finalEvents,
                                swapchainEnabled);
                        recordPass(cmd, passes.get(i), passSets[i], finalLayout, gpuImages, graphicsPipes,
                                computePipes, initialized);
                    }
                    VulkanBarrierExecutor.recordBeforePass(cmd, plan, passes.size(), barrierImages, finalEvents,
                            swapchainEnabled);
                });

                System.out.printf("[#4634 GPU] %s: 30 Pässe, %d Barrieren (%d Split) <= Referenz %d, "
                                + "Sync-Validation-Fehler=%d%n",
                        device.physicalDevice().name(), plan.barrierCount(), plan.splitCount(),
                        REFERENCE_BARRIER_COUNT, driver.validationMessages().size());
            } finally {
                VK10.vkDeviceWaitIdle(vkDevice);
                VulkanBarrierExecutor.destroyEvents(vkDevice, events);
                for (long pipe : graphicsPipes.values()) {
                    VK10.vkDestroyPipeline(vkDevice, pipe, null);
                }
                for (long pipe : computePipes.values()) {
                    VK10.vkDestroyPipeline(vkDevice, pipe, null);
                }
                for (long mod : shaderModules) {
                    VK10.vkDestroyShaderModule(vkDevice, mod, null);
                }
                if (pipelineLayout != 0L) {
                    VK10.vkDestroyPipelineLayout(vkDevice, pipelineLayout, null);
                }
                if (descriptorPool != 0L) {
                    VK10.vkDestroyDescriptorPool(vkDevice, descriptorPool, null);
                }
                if (setLayout != 0L) {
                    VK10.vkDestroyDescriptorSetLayout(vkDevice, setLayout, null);
                }
                if (sampler != 0L) {
                    VK10.vkDestroySampler(vkDevice, sampler, null);
                }
                for (VulkanTestSupport.GpuImage img : gpuImages.values()) {
                    VulkanTestSupport.destroyImage(vkDevice, img);
                }
            }
        } finally {
            device.close();
        }
        assertEquals(List.of(), driver.validationMessages(),
                "Sync-Validation-Fehler im 30-Pass-Graphen: " + driver.validationMessages());
    }

    @Test
    void missingBarrierTriggersRealValidationError() {
        LwjglVulkanDriver driver = new LwjglVulkanDriver(true, false, null);
        VulkanDevice device = VulkanTestSupport.requireDevice(driver, "BarrierPlannerNegativeGpuTest",
                EnumSet.of(VulkanFeature.DYNAMIC_RENDERING, VulkanFeature.SYNCHRONIZATION_2), true);
        try {
            Assumptions.assumeTrue(driver.hasValidationLayer(device) && driver.hasSyncValidation(device),
                    "Validation/Sync-Validation nicht verfügbar");
            VkPhysicalDevice phys = driver.vkPhysicalDevice(device);
            VkDevice vkDevice = driver.vkDevice(device);
            int graphicsFamily = device.queueFamilies().graphics();
            VkQueue queue = driver.vkQueue(device, graphicsFamily, 0);

            VulkanTestSupport.GpuImage a = VulkanTestSupport.createImage(phys, vkDevice, IMG_SIZE, IMG_SIZE,
                    VK10.VK_FORMAT_R8G8B8A8_UNORM,
                    VK10.VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK10.VK_IMAGE_USAGE_TRANSFER_SRC_BIT,
                    VK10.VK_IMAGE_ASPECT_COLOR_BIT);
            VulkanTestSupport.GpuImage b = VulkanTestSupport.createImage(phys, vkDevice, IMG_SIZE, IMG_SIZE,
                    VK10.VK_FORMAT_R8G8B8A8_UNORM,
                    VK10.VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK10.VK_IMAGE_USAGE_TRANSFER_SRC_BIT,
                    VK10.VK_IMAGE_ASPECT_COLOR_BIT);
            try {
                // Ohne Barriere zwischen Schreiben nach a und Lesen aus a muss der Layer melden.
                VulkanTestSupport.submitAndWait(vkDevice, queue, graphicsFamily, cmd -> {
                    try (MemoryStack stack = MemoryStack.stackPush()) {
                        VkImageCopy.Buffer copy = VkImageCopy.calloc(1, stack);
                        copy.get(0)
                                .srcSubresource(s -> s.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                                        .mipLevel(0).baseArrayLayer(0).layerCount(1))
                                .dstSubresource(s -> s.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                                        .mipLevel(0).baseArrayLayer(0).layerCount(1))
                                .extent(e -> e.set(IMG_SIZE, IMG_SIZE, 1));
                        VK10.vkCmdCopyImage(cmd, a.image(), VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                                b.image(), VK10.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, copy);
                    }
                });
                assertFalse(driver.validationMessages().isEmpty(),
                        "Fehlende Barriere muss vom Validation-Layer gemeldet werden");
            } finally {
                VulkanTestSupport.destroyImage(vkDevice, b);
                VulkanTestSupport.destroyImage(vkDevice, a);
            }
        } finally {
            device.close();
        }
    }

    private static void recordPass(VkCommandBuffer cmd, Pass pass, long descriptorSet, long pipelineLayout,
                                   Map<String, VulkanTestSupport.GpuImage> images,
                                   Map<GraphicsPipeKey, Long> graphicsPipes, Map<ComputePipeKey, Long> computePipes,
                                   Set<String> initialized) {
        List<String> colorWrites = new ArrayList<>();
        String depthResource = null;
        int depthMode = 0;
        String transferSrc = null;
        String transferDst = null;
        int sampleCount = 0;
        boolean storageRead = false;
        boolean storageWrite = false;
        boolean isCompute = false;

        for (Use use : pass.uses()) {
            switch (use.usage()) {
                case COLOR_WRITE -> colorWrites.add(use.resource());
                case DEPTH_WRITE -> {
                    depthResource = use.resource();
                    depthMode = 1;
                }
                case DEPTH_READ -> {
                    depthResource = use.resource();
                    depthMode = 2;
                }
                case TRANSFER_READ -> transferSrc = use.resource();
                case TRANSFER_WRITE -> transferDst = use.resource();
                case FRAGMENT_SAMPLE -> sampleCount++;
                case COMPUTE_SAMPLE -> {
                    sampleCount++;
                    isCompute = true;
                }
                case FRAGMENT_STORAGE_READ -> storageRead = true;
                case COMPUTE_STORAGE_READ -> {
                    storageRead = true;
                    isCompute = true;
                }
                case COMPUTE_STORAGE_WRITE -> {
                    storageWrite = true;
                    isCompute = true;
                }
                case PRESENT -> {
                    // Endzustand, kein Pass.
                }
            }
        }

        try (MemoryStack stack = MemoryStack.stackPush()) {
            if (transferSrc != null && transferDst != null) {
                VkImageCopy.Buffer region = VkImageCopy.calloc(1, stack);
                region.get(0)
                        .srcSubresource(s -> s.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                                .mipLevel(0).baseArrayLayer(0).layerCount(1))
                        .srcOffset(o -> o.set(0, 0, 0))
                        .dstSubresource(s -> s.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                                .mipLevel(0).baseArrayLayer(0).layerCount(1))
                        .dstOffset(o -> o.set(0, 0, 0))
                        .extent(e -> e.set(IMG_SIZE, IMG_SIZE, 1));
                VK10.vkCmdCopyImage(cmd, images.get(transferSrc).image(), VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                        images.get(transferDst).image(), VK10.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, region);
                initialized.add(transferDst);
                return;
            }
            if (isCompute) {
                long pipe = computePipes.get(new ComputePipeKey(sampleCount, storageWrite));
                VK10.vkCmdBindPipeline(cmd, VK10.VK_PIPELINE_BIND_POINT_COMPUTE, pipe);
                VK10.vkCmdBindDescriptorSets(cmd, VK10.VK_PIPELINE_BIND_POINT_COMPUTE, pipelineLayout, 0,
                        stack.longs(descriptorSet), null);
                VK10.vkCmdDispatch(cmd, 1, 1, 1);
                return;
            }

            VkRenderingAttachmentInfo.Buffer colorAtts = null;
            if (!colorWrites.isEmpty()) {
                colorAtts = VkRenderingAttachmentInfo.calloc(colorWrites.size(), stack);
                for (int i = 0; i < colorWrites.size(); i++) {
                    String name = colorWrites.get(i);
                    boolean first = initialized.add(name);
                    VkClearValue cv = VkClearValue.calloc(stack);
                    cv.color().float32(0, 0.2f).float32(1, 0.3f).float32(2, 0.4f).float32(3, 1.0f);
                    colorAtts.get(i)
                            .sType(VK13.VK_STRUCTURE_TYPE_RENDERING_ATTACHMENT_INFO)
                            .imageView(images.get(name).view())
                            .imageLayout(VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                            .loadOp(first ? VK10.VK_ATTACHMENT_LOAD_OP_CLEAR : VK10.VK_ATTACHMENT_LOAD_OP_LOAD)
                            .storeOp(VK10.VK_ATTACHMENT_STORE_OP_STORE)
                            .clearValue(cv);
                }
            }

            VkRenderingAttachmentInfo depthAtt = null;
            if (depthResource != null) {
                VkClearValue cv = VkClearValue.calloc(stack);
                cv.depthStencil().depth(1.0f).stencil(0);
                boolean write = depthMode == 1;
                boolean first = write && initialized.add(depthResource);
                depthAtt = VkRenderingAttachmentInfo.calloc(stack)
                        .sType(VK13.VK_STRUCTURE_TYPE_RENDERING_ATTACHMENT_INFO)
                        .imageView(images.get(depthResource).view())
                        .imageLayout(write ? VK12.VK_IMAGE_LAYOUT_DEPTH_ATTACHMENT_OPTIMAL
                                : VK12.VK_IMAGE_LAYOUT_DEPTH_READ_ONLY_OPTIMAL)
                        .loadOp(first ? VK10.VK_ATTACHMENT_LOAD_OP_CLEAR : VK10.VK_ATTACHMENT_LOAD_OP_LOAD)
                        .storeOp(write ? VK10.VK_ATTACHMENT_STORE_OP_STORE : VK13.VK_ATTACHMENT_STORE_OP_NONE)
                        .clearValue(cv);
            }

            VkRenderingInfo ri = VkRenderingInfo.calloc(stack)
                    .sType(VK13.VK_STRUCTURE_TYPE_RENDERING_INFO)
                    .renderArea(r -> r.offset(o -> o.set(0, 0)).extent(e -> e.set(IMG_SIZE, IMG_SIZE)))
                    .layerCount(1)
                    .pColorAttachments(colorAtts)
                    .pDepthAttachment(depthAtt);
            VK13.vkCmdBeginRendering(cmd, ri);

            VkViewport.Buffer vp = VkViewport.calloc(1, stack);
            vp.get(0).x(0f).y(0f).width(IMG_SIZE).height(IMG_SIZE).minDepth(0f).maxDepth(1f);
            VK10.vkCmdSetViewport(cmd, 0, vp);
            VkRect2D.Buffer sc = VkRect2D.calloc(1, stack);
            sc.get(0).offset(o -> o.set(0, 0)).extent(e -> e.set(IMG_SIZE, IMG_SIZE));
            VK10.vkCmdSetScissor(cmd, 0, sc);

            long pipe = graphicsPipes.get(new GraphicsPipeKey(colorWrites.size(), depthMode, sampleCount, storageRead));
            VK10.vkCmdBindPipeline(cmd, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, pipe);
            if (sampleCount > 0 || storageRead) {
                VK10.vkCmdBindDescriptorSets(cmd, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, pipelineLayout, 0,
                        stack.longs(descriptorSet), null);
            }
            VK10.vkCmdDraw(cmd, 3, 1, 0, 0);
            VK13.vkCmdEndRendering(cmd);
        }
    }

    private static String buildFragmentGlsl(int colorCount, int sampleCount, boolean storageRead) {
        StringBuilder sb = new StringBuilder("#version 450\n");
        if (sampleCount > 0) {
            sb.append("layout(set = 0, binding = 0) uniform sampler2D uTex[")
                    .append(MAX_SAMPLED_PER_PASS).append("];\n");
        }
        if (storageRead) {
            sb.append("layout(set = 0, binding = 1, rgba8) readonly uniform image2D uStorage[")
                    .append(MAX_STORAGE_PER_PASS).append("];\n");
        }
        for (int i = 0; i < colorCount; i++) {
            sb.append("layout(location = ").append(i).append(") out vec4 o").append(i).append(";\n");
        }
        sb.append("void main() {\n");
        if (colorCount > 0) {
            sb.append("    vec4 acc = vec4(0.1, 0.2, 0.3, 1.0);\n");
            for (int i = 0; i < sampleCount; i++) {
                sb.append("    acc += textureLod(uTex[").append(i).append("], vec2(0.5), 0.0);\n");
            }
            if (storageRead) {
                sb.append("    acc += imageLoad(uStorage[0], ivec2(0, 0));\n");
            }
            for (int i = 0; i < colorCount; i++) {
                sb.append("    o").append(i).append(" = acc;\n");
            }
        }
        sb.append("}\n");
        return sb.toString();
    }

    private static String buildComputeGlsl(int sampleCount, boolean storageWrite) {
        StringBuilder sb = new StringBuilder("#version 450\n");
        sb.append("layout(local_size_x = 1, local_size_y = 1, local_size_z = 1) in;\n");
        if (sampleCount > 0) {
            sb.append("layout(set = 0, binding = 0) uniform sampler2D uTex[")
                    .append(MAX_SAMPLED_PER_PASS).append("];\n");
        }
        sb.append("layout(set = 0, binding = 1, rgba8) ")
                .append(storageWrite ? "writeonly" : "readonly")
                .append(" uniform image2D uStorage[").append(MAX_STORAGE_PER_PASS).append("];\n");
        sb.append("void main() {\n");
        sb.append("    vec4 v = vec4(0.5, 0.5, 0.5, 1.0);\n");
        for (int i = 0; i < sampleCount; i++) {
            sb.append("    v += textureLod(uTex[").append(i).append("], vec2(0.5), 0.0);\n");
        }
        if (storageWrite) {
            sb.append("    imageStore(uStorage[0], ivec2(gl_GlobalInvocationID.xy), v);\n");
        }
        sb.append("}\n");
        return sb.toString();
    }

    private static void writePassDescriptors(VkDevice device, long set, long sampler, List<String> sampled,
                                             List<String> storage, Map<String, VulkanTestSupport.GpuImage> images) {
        if (sampled.isEmpty() && storage.isEmpty()) {
            return;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int writeCount = (sampled.isEmpty() ? 0 : 1) + (storage.isEmpty() ? 0 : 1);
            VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(writeCount, stack);
            int idx = 0;
            if (!sampled.isEmpty()) {
                VkDescriptorImageInfo.Buffer infos = VkDescriptorImageInfo.calloc(sampled.size(), stack);
                for (int i = 0; i < sampled.size(); i++) {
                    infos.get(i)
                            .sampler(sampler)
                            .imageView(images.get(sampled.get(i)).view())
                            .imageLayout(VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
                }
                writes.get(idx++)
                        .sType(VK10.VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
                        .dstSet(set)
                        .dstBinding(0)
                        .dstArrayElement(0)
                        .descriptorCount(sampled.size())
                        .descriptorType(VK10.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER)
                        .pImageInfo(infos);
            }
            if (!storage.isEmpty()) {
                VkDescriptorImageInfo.Buffer infos = VkDescriptorImageInfo.calloc(storage.size(), stack);
                for (int i = 0; i < storage.size(); i++) {
                    infos.get(i)
                            .sampler(VK10.VK_NULL_HANDLE)
                            .imageView(images.get(storage.get(i)).view())
                            .imageLayout(VK10.VK_IMAGE_LAYOUT_GENERAL);
                }
                writes.get(idx)
                        .sType(VK10.VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
                        .dstSet(set)
                        .dstBinding(1)
                        .dstArrayElement(0)
                        .descriptorCount(storage.size())
                        .descriptorType(VK10.VK_DESCRIPTOR_TYPE_STORAGE_IMAGE)
                        .pImageInfo(infos);
            }
            VK10.vkUpdateDescriptorSets(device, writes, null);
        }
    }

    private static long createNearestSampler(VkDevice device) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkSamplerCreateInfo info = VkSamplerCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_SAMPLER_CREATE_INFO)
                    .magFilter(VK10.VK_FILTER_NEAREST)
                    .minFilter(VK10.VK_FILTER_NEAREST)
                    .mipmapMode(VK10.VK_SAMPLER_MIPMAP_MODE_NEAREST)
                    .addressModeU(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                    .addressModeV(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                    .addressModeW(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE);
            LongBuffer pSampler = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkCreateSampler(device, info, null, pSampler), "vkCreateSampler");
            return pSampler.get(0);
        }
    }

    private static long createDescriptorSetLayout(VkDevice device) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int stages = VK10.VK_SHADER_STAGE_FRAGMENT_BIT | VK10.VK_SHADER_STAGE_COMPUTE_BIT;
            VkDescriptorSetLayoutBinding.Buffer bindings = VkDescriptorSetLayoutBinding.calloc(2, stack);
            bindings.get(0).binding(0).descriptorType(VK10.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER)
                    .descriptorCount(MAX_SAMPLED_PER_PASS).stageFlags(stages);
            bindings.get(1).binding(1).descriptorType(VK10.VK_DESCRIPTOR_TYPE_STORAGE_IMAGE)
                    .descriptorCount(MAX_STORAGE_PER_PASS).stageFlags(stages);
            VkDescriptorSetLayoutBindingFlagsCreateInfo flags = VkDescriptorSetLayoutBindingFlagsCreateInfo
                    .calloc(stack)
                    .sType(VK12.VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_BINDING_FLAGS_CREATE_INFO)
                    .pBindingFlags(stack.ints(VK12.VK_DESCRIPTOR_BINDING_PARTIALLY_BOUND_BIT,
                            VK12.VK_DESCRIPTOR_BINDING_PARTIALLY_BOUND_BIT));
            VkDescriptorSetLayoutCreateInfo info = VkDescriptorSetLayoutCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO)
                    .pNext(flags.address())
                    .pBindings(bindings);
            LongBuffer pLayout = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkCreateDescriptorSetLayout(device, info, null, pLayout),
                    "vkCreateDescriptorSetLayout");
            return pLayout.get(0);
        }
    }

    private static long createDescriptorPool(VkDevice device, int setCount) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkDescriptorPoolSize.Buffer sizes = VkDescriptorPoolSize.calloc(2, stack);
            sizes.get(0).type(VK10.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER)
                    .descriptorCount(setCount * MAX_SAMPLED_PER_PASS);
            sizes.get(1).type(VK10.VK_DESCRIPTOR_TYPE_STORAGE_IMAGE)
                    .descriptorCount(setCount * MAX_STORAGE_PER_PASS);
            VkDescriptorPoolCreateInfo info = VkDescriptorPoolCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO)
                    .maxSets(setCount)
                    .pPoolSizes(sizes);
            LongBuffer pPool = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkCreateDescriptorPool(device, info, null, pPool), "vkCreateDescriptorPool");
            return pPool.get(0);
        }
    }

    private static long[] allocateDescriptorSets(VkDevice device, long pool, long layout, int count) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer layouts = stack.mallocLong(count);
            for (int i = 0; i < count; i++) {
                layouts.put(i, layout);
            }
            VkDescriptorSetAllocateInfo info = VkDescriptorSetAllocateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO)
                    .descriptorPool(pool)
                    .pSetLayouts(layouts);
            LongBuffer pSets = stack.mallocLong(count);
            VulkanTestSupport.check(VK10.vkAllocateDescriptorSets(device, info, pSets), "vkAllocateDescriptorSets");
            long[] out = new long[count];
            for (int i = 0; i < count; i++) {
                out[i] = pSets.get(i);
            }
            return out;
        }
    }

    private static long createPipelineLayout(VkDevice device, long setLayout) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPipelineLayoutCreateInfo info = VkPipelineLayoutCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO)
                    .pSetLayouts(stack.longs(setLayout));
            LongBuffer pLayout = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkCreatePipelineLayout(device, info, null, pLayout),
                    "vkCreatePipelineLayout");
            return pLayout.get(0);
        }
    }

    private static long createComputePipeline(VkDevice device, long layout, long csModule) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkComputePipelineCreateInfo.Buffer info = VkComputePipelineCreateInfo.calloc(1, stack);
            info.get(0).sType(VK10.VK_STRUCTURE_TYPE_COMPUTE_PIPELINE_CREATE_INFO)
                    .layout(layout)
                    .stage(s -> s.sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
                            .stage(VK10.VK_SHADER_STAGE_COMPUTE_BIT)
                            .module(csModule)
                            .pName(stack.UTF8("main")));
            LongBuffer pPipe = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkCreateComputePipelines(device, VK10.VK_NULL_HANDLE, info, null, pPipe),
                    "vkCreateComputePipelines");
            return pPipe.get(0);
        }
    }

    private static long createGraphicsPipeline(VkDevice device, long layout, long vs, long fs,
                                               int colorCount, int depthMode) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer main = stack.UTF8("main");
            VkPipelineShaderStageCreateInfo.Buffer stages = VkPipelineShaderStageCreateInfo.calloc(2, stack);
            stages.get(0).sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
                    .stage(VK10.VK_SHADER_STAGE_VERTEX_BIT).module(vs).pName(main);
            stages.get(1).sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
                    .stage(VK10.VK_SHADER_STAGE_FRAGMENT_BIT).module(fs).pName(main);

            VkPipelineVertexInputStateCreateInfo vi = VkPipelineVertexInputStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO);
            VkPipelineInputAssemblyStateCreateInfo ia = VkPipelineInputAssemblyStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_INPUT_ASSEMBLY_STATE_CREATE_INFO)
                    .topology(VK10.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST);
            VkPipelineViewportStateCreateInfo vp = VkPipelineViewportStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_VIEWPORT_STATE_CREATE_INFO)
                    .viewportCount(1).scissorCount(1);
            VkPipelineRasterizationStateCreateInfo rs = VkPipelineRasterizationStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_RASTERIZATION_STATE_CREATE_INFO)
                    .polygonMode(VK10.VK_POLYGON_MODE_FILL).cullMode(VK10.VK_CULL_MODE_NONE)
                    .frontFace(VK10.VK_FRONT_FACE_COUNTER_CLOCKWISE).lineWidth(1.0f);
            VkPipelineMultisampleStateCreateInfo ms = VkPipelineMultisampleStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_MULTISAMPLE_STATE_CREATE_INFO)
                    .rasterizationSamples(VK10.VK_SAMPLE_COUNT_1_BIT);

            VkPipelineDepthStencilStateCreateInfo depthState = null;
            if (depthMode > 0) {
                depthState = VkPipelineDepthStencilStateCreateInfo.calloc(stack)
                        .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_DEPTH_STENCIL_STATE_CREATE_INFO)
                        .depthTestEnable(true)
                        .depthWriteEnable(depthMode == 1)
                        .depthCompareOp(depthMode == 1 ? VK10.VK_COMPARE_OP_ALWAYS
                                : VK10.VK_COMPARE_OP_LESS_OR_EQUAL);
            }

            VkPipelineColorBlendAttachmentState.Buffer blendAtts = null;
            if (colorCount > 0) {
                blendAtts = VkPipelineColorBlendAttachmentState.calloc(colorCount, stack);
                for (int i = 0; i < colorCount; i++) {
                    blendAtts.get(i).colorWriteMask(VK10.VK_COLOR_COMPONENT_R_BIT | VK10.VK_COLOR_COMPONENT_G_BIT
                            | VK10.VK_COLOR_COMPONENT_B_BIT | VK10.VK_COLOR_COMPONENT_A_BIT).blendEnable(false);
                }
            }
            VkPipelineColorBlendStateCreateInfo cb = VkPipelineColorBlendStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_COLOR_BLEND_STATE_CREATE_INFO)
                    .pAttachments(blendAtts);
            VkPipelineDynamicStateCreateInfo ds = VkPipelineDynamicStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_DYNAMIC_STATE_CREATE_INFO)
                    .pDynamicStates(stack.ints(VK10.VK_DYNAMIC_STATE_VIEWPORT, VK10.VK_DYNAMIC_STATE_SCISSOR));

            VkPipelineRenderingCreateInfo ri = VkPipelineRenderingCreateInfo.calloc(stack)
                    .sType(VK13.VK_STRUCTURE_TYPE_PIPELINE_RENDERING_CREATE_INFO);
            if (colorCount > 0) {
                int[] formats = new int[colorCount];
                Arrays.fill(formats, VK10.VK_FORMAT_R8G8B8A8_UNORM);
                ri.pColorAttachmentFormats(stack.ints(formats));
            }
            if (depthMode > 0) {
                ri.depthAttachmentFormat(VK10.VK_FORMAT_D32_SFLOAT);
            }

            VkGraphicsPipelineCreateInfo.Buffer pi = VkGraphicsPipelineCreateInfo.calloc(1, stack);
            pi.get(0).sType(VK10.VK_STRUCTURE_TYPE_GRAPHICS_PIPELINE_CREATE_INFO)
                    .pNext(ri.address())
                    .pStages(stages).pVertexInputState(vi).pInputAssemblyState(ia).pViewportState(vp)
                    .pRasterizationState(rs).pMultisampleState(ms).pDepthStencilState(depthState)
                    .pColorBlendState(cb).pDynamicState(ds)
                    .layout(layout).renderPass(VK10.VK_NULL_HANDLE).subpass(0);

            LongBuffer pPipe = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkCreateGraphicsPipelines(device, VK10.VK_NULL_HANDLE, pi, null, pPipe),
                    "vkCreateGraphicsPipelines");
            return pPipe.get(0);
        }
    }
}
