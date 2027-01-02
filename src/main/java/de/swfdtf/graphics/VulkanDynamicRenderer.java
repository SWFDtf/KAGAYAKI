package de.swfdtf.graphics;

import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkBufferCreateInfo;
import org.lwjgl.vulkan.VkBufferImageCopy;
import org.lwjgl.vulkan.VkClearAttachment;
import org.lwjgl.vulkan.VkClearRect;
import org.lwjgl.vulkan.VkClearValue;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkCommandBufferSubmitInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkImageCreateInfo;
import org.lwjgl.vulkan.VkImageMemoryBarrier2;
import org.lwjgl.vulkan.VkImageViewCreateInfo;
import org.lwjgl.vulkan.VkMemoryAllocateInfo;
import org.lwjgl.vulkan.VkMemoryRequirements;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo;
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
import org.lwjgl.vulkan.VkSubmitInfo2;
import org.lwjgl.vulkan.VkVertexInputAttributeDescription;
import org.lwjgl.vulkan.VkVertexInputBindingDescription;
import org.lwjgl.vulkan.VkViewport;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Führt aufgezeichnete {@link DynamicRenderingEncoder.Command}s auf einem echten Vulkan-1.3-Gerät per
 * {@code vkCmdBeginRendering} ohne {@code VkRenderPass}- oder {@code VkFramebuffer}-Objekte aus ({@code #4627}).
 */
public final class VulkanDynamicRenderer implements AutoCloseable {

    private static final String VERTEX_GLSL = """
            #version 450
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec4 aColor;
            layout(location = 0) out vec4 vColor;
            void main() {
                vColor = aColor;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT_GLSL = """
            #version 450
            layout(location = 0) in vec4 vColor;
            layout(location = 0) out vec4 fragColor;
            void main() {
                fragColor = vColor;
            }
            """;

    private record PipelineKey(GpuTextureFormat format, RenderBlendMode blend) {
    }

    private final LwjglVulkanDriver driver;
    private final VkPhysicalDevice physicalDevice;
    private final VkDevice vkDevice;
    private final VkQueue graphicsQueue;
    private final long commandPool;
    private final VkCommandBuffer commandBuffer;
    private final long pipelineLayout;
    private final long vertexShader;
    private final long fragmentShader;
    private final Map<PipelineKey, Long> pipelines = new HashMap<>();

    private long colorImage;
    private long colorMemory;
    private long colorView;
    private int targetWidth;
    private int targetHeight;
    private GpuTextureFormat targetFormat;
    private int targetLayout = VK10.VK_IMAGE_LAYOUT_UNDEFINED;

    private long vertexBuffer;
    private long vertexMemory;
    private long vertexCapacity;

    private long readbackBuffer;
    private long readbackMemory;
    private long readbackCapacity;

    private boolean closed;

    /**
     * Erzeugt den Dynamic-Rendering-Ausführer für ein Vulkan-1.3-Gerät.
     *
     * @param device Gerät mit {@link LwjglVulkanDriver}, {@link VulkanFeature#DYNAMIC_RENDERING} und
     *               {@link VulkanFeature#SYNCHRONIZATION_2}
     */
    public VulkanDynamicRenderer(VulkanDevice device) {
        Objects.requireNonNull(device, "device");
        if (!(device.driver() instanceof LwjglVulkanDriver lwjgl)) {
            throw new IllegalArgumentException("VulkanDynamicRenderer benötigt LwjglVulkanDriver");
        }
        if (!device.isEnabled(VulkanFeature.DYNAMIC_RENDERING)
                || !device.isEnabled(VulkanFeature.SYNCHRONIZATION_2)) {
            throw new IllegalArgumentException("DYNAMIC_RENDERING und SYNCHRONIZATION_2 müssen aktiviert sein");
        }
        this.driver = lwjgl;
        this.physicalDevice = lwjgl.vkPhysicalDevice(device);
        this.vkDevice = lwjgl.vkDevice(device);
        this.graphicsQueue = lwjgl.vkQueue(device, device.queueFamilies().graphics(), 0);

        byte[] vsSpv = VulkanShaderCompiler.compileGlsl(VERTEX_GLSL, VulkanShaderCompiler.Stage.VERTEX,
                "forward.vert", true);
        byte[] fsSpv = VulkanShaderCompiler.compileGlsl(FRAGMENT_GLSL, VulkanShaderCompiler.Stage.FRAGMENT,
                "forward.frag", true);
        this.vertexShader = VulkanShaderCompiler.createShaderModule(vkDevice, vsSpv);
        this.fragmentShader = VulkanShaderCompiler.createShaderModule(vkDevice, fsSpv);
        lwjgl.recordCreated(VulkanObjectType.SHADER_MODULE);
        lwjgl.recordCreated(VulkanObjectType.SHADER_MODULE);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandPoolCreateInfo poolInfo = VkCommandPoolCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO)
                    .queueFamilyIndex(device.queueFamilies().graphics());
            LongBuffer pPool = stack.mallocLong(1);
            check(VK10.vkCreateCommandPool(vkDevice, poolInfo, null, pPool), "vkCreateCommandPool");
            this.commandPool = pPool.get(0);
            lwjgl.recordCreated(VulkanObjectType.COMMAND_POOL);

            VkCommandBufferAllocateInfo allocInfo = VkCommandBufferAllocateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO)
                    .commandPool(commandPool)
                    .level(VK10.VK_COMMAND_BUFFER_LEVEL_PRIMARY)
                    .commandBufferCount(1);
            PointerBuffer pCmd = stack.mallocPointer(1);
            check(VK10.vkAllocateCommandBuffers(vkDevice, allocInfo, pCmd), "vkAllocateCommandBuffers");
            this.commandBuffer = new VkCommandBuffer(pCmd.get(0), vkDevice);

            VkPipelineLayoutCreateInfo layoutInfo = VkPipelineLayoutCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO);
            LongBuffer pLayout = stack.mallocLong(1);
            check(VK10.vkCreatePipelineLayout(vkDevice, layoutInfo, null, pLayout), "vkCreatePipelineLayout");
            this.pipelineLayout = pLayout.get(0);
            lwjgl.recordCreated(VulkanObjectType.PIPELINE_LAYOUT);
        }
    }

    /**
     * Erzeugt bei Bedarf eine Dynamic-Rendering-Pipeline (mit {@code VkPipelineRenderingCreateInfo}, ohne
     * {@code VkRenderPass}) für Format und Mischmodus.
     *
     * @param format Farbziel-Format
     * @param blend  Mischmodus
     * @return {@code VkPipeline}-Handle
     */
    public long ensurePipeline(GpuTextureFormat format, RenderBlendMode blend) {
        requireOpen();
        return pipelines.computeIfAbsent(new PipelineKey(format, blend), this::createPipeline);
    }

    /**
     * Anzahl bisher erzeugter Vulkan-Pipelines.
     *
     * @return Anzahl
     */
    public int pipelineCount() {
        return pipelines.size();
    }

    /**
     * Führt die aufgezeichneten Dynamic-Rendering-Befehle auf der GPU aus und liest das Ergebnis in {@code target}
     * zurück (inklusive vertikalem Flip in die OpenGL-Konvention von {@link RenderTarget}).
     *
     * @param commands aufgezeichnete Befehle eines {@link DynamicRenderingEncoder}
     * @param target   Ausgabe-Ziel
     */
    public void execute(List<DynamicRenderingEncoder.Command> commands, RenderTarget target) {
        requireOpen();
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(target, "target");

        int w = target.width();
        int h = target.height();
        GpuTextureFormat format = target.format() == RenderTargetFormat.RGBA16F ? GpuTextureFormat.RGBA16F
                : GpuTextureFormat.RGBA8;
        ensureColorTarget(w, h, format);

        int drawCount = 0;
        int totalFloats = 0;
        for (DynamicRenderingEncoder.Command c : commands) {
            if (c instanceof DynamicRenderingEncoder.Draw d) {
                drawCount++;
                totalFloats += d.vertices().length;
            }
        }
        long[] drawByteOffsets = new long[drawCount];
        long requiredVertexBytes = Math.max(256L, (long) totalFloats * Float.BYTES);
        ensureVertexBuffer(requiredVertexBytes);
        if (totalFloats > 0) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer pp = stack.mallocPointer(1);
                check(VK10.vkMapMemory(vkDevice, vertexMemory, 0L, requiredVertexBytes, 0, pp), "vkMapMemory(vb)");
                FloatBuffer dst = MemoryUtil.memFloatBuffer(pp.get(0), totalFloats);
                int idx = 0;
                long byteOffset = 0L;
                for (DynamicRenderingEncoder.Command c : commands) {
                    if (c instanceof DynamicRenderingEncoder.Draw d) {
                        float[] verts = d.vertices();
                        drawByteOffsets[idx++] = byteOffset;
                        dst.put(verts);
                        byteOffset += (long) verts.length * Float.BYTES;
                    }
                }
                VK10.vkUnmapMemory(vkDevice, vertexMemory);
            }
        }

        int bytesPerPixel = format == GpuTextureFormat.RGBA16F ? 8 : 4;
        long readbackBytes = (long) w * h * bytesPerPixel;
        ensureReadbackBuffer(readbackBytes);

        check(VK10.vkResetCommandPool(vkDevice, commandPool, 0), "vkResetCommandPool");
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandBufferBeginInfo beginInfo = VkCommandBufferBeginInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO)
                    .flags(VK10.VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT);
            check(VK10.vkBeginCommandBuffer(commandBuffer, beginInfo), "vkBeginCommandBuffer");

            int drawIdx = 0;
            for (DynamicRenderingEncoder.Command c : commands) {
                switch (c) {
                    case DynamicRenderingEncoder.BeginRendering b -> {
                        DynamicRenderingEncoder.AttachmentInfo att = b.info().colorAttachments().get(0);
                        boolean preserve = att.loadOp() == DynamicRenderingEncoder.LoadOp.LOAD;
                        transitionColor(stack, preserve ? targetLayout : VK10.VK_IMAGE_LAYOUT_UNDEFINED,
                                VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL,
                                targetLayout == VK10.VK_IMAGE_LAYOUT_UNDEFINED
                                        ? VK13.VK_PIPELINE_STAGE_2_NONE
                                        : VK13.VK_PIPELINE_STAGE_2_COPY_BIT,
                                VK13.VK_ACCESS_2_NONE,
                                VK13.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT,
                                VK13.VK_ACCESS_2_COLOR_ATTACHMENT_READ_BIT
                                        | VK13.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT);
                        targetLayout = VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;

                        VkClearValue clearVal = VkClearValue.calloc(stack);
                        if (att.clearValue() != null) {
                            clearVal.color()
                                    .float32(0, att.clearValue().r())
                                    .float32(1, att.clearValue().g())
                                    .float32(2, att.clearValue().b())
                                    .float32(3, att.clearValue().a());
                        }
                        VkRenderingAttachmentInfo.Buffer colorAtt = VkRenderingAttachmentInfo.calloc(1, stack);
                        colorAtt.get(0)
                                .sType(VK13.VK_STRUCTURE_TYPE_RENDERING_ATTACHMENT_INFO)
                                .imageView(colorView)
                                .imageLayout(VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                                .loadOp(toVkLoadOp(att.loadOp()))
                                .storeOp(toVkStoreOp(att.storeOp()))
                                .clearValue(clearVal);

                        VkRenderingInfo renderInfo = VkRenderingInfo.calloc(stack)
                                .sType(VK13.VK_STRUCTURE_TYPE_RENDERING_INFO)
                                .renderArea(r -> r.offset(o -> o.set(0, 0)).extent(e -> e.set(w, h)))
                                .layerCount(1)
                                .pColorAttachments(colorAtt);
                        VK13.vkCmdBeginRendering(commandBuffer, renderInfo);
                    }
                    case DynamicRenderingEncoder.SetViewport v -> {
                        VkViewport.Buffer vp = VkViewport.calloc(1, stack);
                        vp.get(0)
                                .x(v.x())
                                .y(v.y())
                                .width(v.width())
                                .height(v.height())
                                .minDepth(0.0f)
                                .maxDepth(1.0f);
                        VK10.vkCmdSetViewport(commandBuffer, 0, vp);
                    }
                    case DynamicRenderingEncoder.SetScissor s -> {
                        int sx = Math.max(0, Math.min(w, s.x()));
                        int sy = Math.max(0, Math.min(h, s.y()));
                        int sw = Math.max(0, Math.min(w - sx, s.width()));
                        int sh = Math.max(0, Math.min(h - sy, s.height()));
                        VkRect2D.Buffer rect = VkRect2D.calloc(1, stack);
                        rect.get(0).offset(o -> o.set(sx, sy)).extent(e -> e.set(sw, sh));
                        VK10.vkCmdSetScissor(commandBuffer, 0, rect);
                    }
                    case DynamicRenderingEncoder.BindPipeline p -> {
                        long pipe = ensurePipeline(format, p.blend());
                        VK10.vkCmdBindPipeline(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, pipe);
                    }
                    case DynamicRenderingEncoder.ClearAttachment ca -> {
                        VkClearAttachment.Buffer clearAtt = VkClearAttachment.calloc(1, stack);
                        clearAtt.get(0)
                                .aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                                .colorAttachment(ca.attachment())
                                .clearValue(cv -> cv.color()
                                        .float32(0, ca.value().r())
                                        .float32(1, ca.value().g())
                                        .float32(2, ca.value().b())
                                        .float32(3, ca.value().a()));
                        VkClearRect.Buffer clearRect = VkClearRect.calloc(1, stack);
                        clearRect.get(0)
                                .rect(r -> r.offset(o -> o.set(0, 0)).extent(e -> e.set(w, h)))
                                .baseArrayLayer(0)
                                .layerCount(1);
                        VK10.vkCmdClearAttachments(commandBuffer, clearAtt, clearRect);
                    }
                    case DynamicRenderingEncoder.Draw d -> {
                        int vCount = d.vertexCount();
                        long offset = drawByteOffsets[drawIdx++];
                        if (vCount > 0) {
                            VK10.vkCmdBindVertexBuffers(commandBuffer, 0, stack.longs(vertexBuffer),
                                    stack.longs(offset));
                            VK10.vkCmdDraw(commandBuffer, vCount, 1, 0, 0);
                        }
                    }
                    case DynamicRenderingEncoder.EndRendering e -> VK13.vkCmdEndRendering(commandBuffer);
                    case DynamicRenderingEncoder.ImageBarrier ib -> {
                        // Übergang des Backbuffers wird am BeginRendering/Readback behandelt.
                    }
                    case DynamicRenderingEncoder.BindDescriptorSet ds -> {
                        // Vorwärtspfad nutzt keine Descriptor-Sets.
                    }
                    case DynamicRenderingEncoder.PushConstants pc -> {
                        // Vorwärtspfad nutzt keine Push-Constants.
                    }
                }
            }

            transitionColor(stack, VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL,
                    VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                    VK13.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT,
                    VK13.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT,
                    VK13.VK_PIPELINE_STAGE_2_COPY_BIT,
                    VK13.VK_ACCESS_2_TRANSFER_READ_BIT);
            targetLayout = VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;

            VkBufferImageCopy.Buffer region = VkBufferImageCopy.calloc(1, stack);
            region.get(0)
                    .bufferOffset(0L)
                    .bufferRowLength(0)
                    .bufferImageHeight(0)
                    .imageSubresource(s -> s.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                            .mipLevel(0).baseArrayLayer(0).layerCount(1))
                    .imageOffset(o -> o.set(0, 0, 0))
                    .imageExtent(e -> e.set(w, h, 1));
            VK10.vkCmdCopyImageToBuffer(commandBuffer, colorImage, VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                    readbackBuffer, region);

            check(VK10.vkEndCommandBuffer(commandBuffer), "vkEndCommandBuffer");

            VkCommandBufferSubmitInfo.Buffer cmdInfo = VkCommandBufferSubmitInfo.calloc(1, stack);
            cmdInfo.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_COMMAND_BUFFER_SUBMIT_INFO)
                    .commandBuffer(commandBuffer);
            VkSubmitInfo2.Buffer submit = VkSubmitInfo2.calloc(1, stack);
            submit.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_SUBMIT_INFO_2)
                    .pCommandBufferInfos(cmdInfo);
            check(VK13.vkQueueSubmit2(graphicsQueue, submit, VK10.VK_NULL_HANDLE), "vkQueueSubmit2");
            check(VK10.vkQueueWaitIdle(graphicsQueue), "vkQueueWaitIdle");

            readBackToTarget(stack, target, format, readbackBytes);
        }
    }

    private void readBackToTarget(MemoryStack stack, RenderTarget target, GpuTextureFormat format, long bytes) {
        int w = target.width();
        int h = target.height();
        PointerBuffer pp = stack.mallocPointer(1);
        check(VK10.vkMapMemory(vkDevice, readbackMemory, 0L, bytes, 0, pp), "vkMapMemory(readback)");
        ByteBuffer src = MemoryUtil.memByteBuffer(pp.get(0), (int) bytes);
        byte[] rgba = new byte[w * h * 4];
        if (format == GpuTextureFormat.RGBA8) {
            int rowBytes = w * 4;
            for (int y = 0; y < h; y++) {
                int dstRow = (h - 1 - y) * rowBytes;
                src.position(y * rowBytes);
                src.get(rgba, dstRow, rowBytes);
            }
        } else {
            for (int y = 0; y < h; y++) {
                int dstRow = (h - 1 - y) * w * 4;
                int srcRow = y * w * 8;
                for (int x = 0; x < w; x++) {
                    int sOff = srcRow + x * 8;
                    int dOff = dstRow + x * 4;
                    for (int c = 0; c < 4; c++) {
                        float val = Float.float16ToFloat(src.getShort(sOff + c * 2));
                        float clamped = Math.max(0.0f, Math.min(1.0f, val));
                        rgba[dOff + c] = (byte) Math.round(clamped * 255.0f);
                    }
                }
            }
        }
        VK10.vkUnmapMemory(vkDevice, readbackMemory);
        target.upload(rgba);
    }

    private void transitionColor(MemoryStack stack, int oldLayout, int newLayout, long srcStage, long srcAccess,
                                 long dstStage, long dstAccess) {
        VkImageMemoryBarrier2.Buffer barrier = VkImageMemoryBarrier2.calloc(1, stack);
        barrier.get(0)
                .sType(VK13.VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER_2)
                .srcStageMask(srcStage)
                .srcAccessMask(srcAccess)
                .dstStageMask(dstStage)
                .dstAccessMask(dstAccess)
                .oldLayout(oldLayout)
                .newLayout(newLayout)
                .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                .image(colorImage)
                .subresourceRange(r -> r.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                        .baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1));
        VkDependencyInfo dep = VkDependencyInfo.calloc(stack)
                .sType(VK13.VK_STRUCTURE_TYPE_DEPENDENCY_INFO)
                .pImageMemoryBarriers(barrier);
        VK13.vkCmdPipelineBarrier2(commandBuffer, dep);
    }

    private long createPipeline(PipelineKey key) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPipelineShaderStageCreateInfo.Buffer stages = VkPipelineShaderStageCreateInfo.calloc(2, stack);
            ByteBuffer main = stack.UTF8("main");
            stages.get(0)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
                    .stage(VK10.VK_SHADER_STAGE_VERTEX_BIT)
                    .module(vertexShader)
                    .pName(main);
            stages.get(1)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
                    .stage(VK10.VK_SHADER_STAGE_FRAGMENT_BIT)
                    .module(fragmentShader)
                    .pName(main);

            VkVertexInputBindingDescription.Buffer bindings = VkVertexInputBindingDescription.calloc(1, stack);
            bindings.get(0)
                    .binding(0)
                    .stride(RenderCommandBuffer.FLOATS_PER_VERTEX * Float.BYTES)
                    .inputRate(VK10.VK_VERTEX_INPUT_RATE_VERTEX);

            VkVertexInputAttributeDescription.Buffer attrs = VkVertexInputAttributeDescription.calloc(2, stack);
            attrs.get(0)
                    .location(0)
                    .binding(0)
                    .format(VK10.VK_FORMAT_R32G32_SFLOAT)
                    .offset(0);
            attrs.get(1)
                    .location(1)
                    .binding(0)
                    .format(VK10.VK_FORMAT_R32G32B32A32_SFLOAT)
                    .offset(2 * Float.BYTES);

            VkPipelineVertexInputStateCreateInfo vertexInput = VkPipelineVertexInputStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO)
                    .pVertexBindingDescriptions(bindings)
                    .pVertexAttributeDescriptions(attrs);

            VkPipelineInputAssemblyStateCreateInfo inputAssembly = VkPipelineInputAssemblyStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_INPUT_ASSEMBLY_STATE_CREATE_INFO)
                    .topology(VK10.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST);

            VkPipelineViewportStateCreateInfo viewportState = VkPipelineViewportStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_VIEWPORT_STATE_CREATE_INFO)
                    .viewportCount(1)
                    .scissorCount(1);

            VkPipelineRasterizationStateCreateInfo raster = VkPipelineRasterizationStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_RASTERIZATION_STATE_CREATE_INFO)
                    .polygonMode(VK10.VK_POLYGON_MODE_FILL)
                    .cullMode(VK10.VK_CULL_MODE_NONE)
                    .frontFace(VK10.VK_FRONT_FACE_COUNTER_CLOCKWISE)
                    .lineWidth(1.0f);

            VkPipelineMultisampleStateCreateInfo msaa = VkPipelineMultisampleStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_MULTISAMPLE_STATE_CREATE_INFO)
                    .rasterizationSamples(VK10.VK_SAMPLE_COUNT_1_BIT);

            VkPipelineColorBlendAttachmentState.Buffer blendAtt = VkPipelineColorBlendAttachmentState.calloc(1, stack);
            VkPipelineColorBlendAttachmentState att = blendAtt.get(0)
                    .colorWriteMask(VK10.VK_COLOR_COMPONENT_R_BIT | VK10.VK_COLOR_COMPONENT_G_BIT
                            | VK10.VK_COLOR_COMPONENT_B_BIT | VK10.VK_COLOR_COMPONENT_A_BIT);
            switch (key.blend()) {
                case REPLACE -> att.blendEnable(false);
                case PREMULTIPLIED_ALPHA -> att.blendEnable(true)
                        .srcColorBlendFactor(VK10.VK_BLEND_FACTOR_ONE)
                        .dstColorBlendFactor(VK10.VK_BLEND_FACTOR_ONE_MINUS_SRC_ALPHA)
                        .colorBlendOp(VK10.VK_BLEND_OP_ADD)
                        .srcAlphaBlendFactor(VK10.VK_BLEND_FACTOR_ONE)
                        .dstAlphaBlendFactor(VK10.VK_BLEND_FACTOR_ONE_MINUS_SRC_ALPHA)
                        .alphaBlendOp(VK10.VK_BLEND_OP_ADD);
                case ADDITIVE -> att.blendEnable(true)
                        .srcColorBlendFactor(VK10.VK_BLEND_FACTOR_ONE)
                        .dstColorBlendFactor(VK10.VK_BLEND_FACTOR_ONE)
                        .colorBlendOp(VK10.VK_BLEND_OP_ADD)
                        .srcAlphaBlendFactor(VK10.VK_BLEND_FACTOR_ONE)
                        .dstAlphaBlendFactor(VK10.VK_BLEND_FACTOR_ONE)
                        .alphaBlendOp(VK10.VK_BLEND_OP_ADD);
            }

            VkPipelineColorBlendStateCreateInfo blendState = VkPipelineColorBlendStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_COLOR_BLEND_STATE_CREATE_INFO)
                    .logicOpEnable(false)
                    .pAttachments(blendAtt);

            VkPipelineDynamicStateCreateInfo dynamicState = VkPipelineDynamicStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_DYNAMIC_STATE_CREATE_INFO)
                    .pDynamicStates(stack.ints(VK10.VK_DYNAMIC_STATE_VIEWPORT, VK10.VK_DYNAMIC_STATE_SCISSOR));

            VkPipelineRenderingCreateInfo renderingInfo = VkPipelineRenderingCreateInfo.calloc(stack)
                    .sType(VK13.VK_STRUCTURE_TYPE_PIPELINE_RENDERING_CREATE_INFO)
                    .pColorAttachmentFormats(stack.ints(toVkFormat(key.format())));

            VkGraphicsPipelineCreateInfo.Buffer pipeInfo = VkGraphicsPipelineCreateInfo.calloc(1, stack);
            pipeInfo.get(0)
                    .sType(VK10.VK_STRUCTURE_TYPE_GRAPHICS_PIPELINE_CREATE_INFO)
                    .pNext(renderingInfo.address())
                    .pStages(stages)
                    .pVertexInputState(vertexInput)
                    .pInputAssemblyState(inputAssembly)
                    .pViewportState(viewportState)
                    .pRasterizationState(raster)
                    .pMultisampleState(msaa)
                    .pColorBlendState(blendState)
                    .pDynamicState(dynamicState)
                    .layout(pipelineLayout)
                    .renderPass(VK10.VK_NULL_HANDLE)
                    .subpass(0);

            LongBuffer pPipe = stack.mallocLong(1);
            check(VK10.vkCreateGraphicsPipelines(vkDevice, VK10.VK_NULL_HANDLE, pipeInfo, null, pPipe),
                    "vkCreateGraphicsPipelines");
            driver.recordCreated(VulkanObjectType.PIPELINE);
            return pPipe.get(0);
        }
    }

    private void ensureColorTarget(int w, int h, GpuTextureFormat format) {
        if (colorImage != 0L && targetWidth == w && targetHeight == h && targetFormat == format) {
            return;
        }
        destroyColorTarget();
        int vkFmt = toVkFormat(format);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageCreateInfo imgInfo = VkImageCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO)
                    .imageType(VK10.VK_IMAGE_TYPE_2D)
                    .format(vkFmt)
                    .mipLevels(1)
                    .arrayLayers(1)
                    .samples(VK10.VK_SAMPLE_COUNT_1_BIT)
                    .tiling(VK10.VK_IMAGE_TILING_OPTIMAL)
                    .usage(VK10.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK10.VK_IMAGE_USAGE_TRANSFER_SRC_BIT)
                    .sharingMode(VK10.VK_SHARING_MODE_EXCLUSIVE)
                    .initialLayout(VK10.VK_IMAGE_LAYOUT_UNDEFINED);
            imgInfo.extent().set(w, h, 1);

            LongBuffer pImg = stack.mallocLong(1);
            check(VK10.vkCreateImage(vkDevice, imgInfo, null, pImg), "vkCreateImage");
            colorImage = pImg.get(0);
            driver.recordCreated(VulkanObjectType.IMAGE);

            VkMemoryRequirements req = VkMemoryRequirements.calloc(stack);
            VK10.vkGetImageMemoryRequirements(vkDevice, colorImage, req);
            int memType = LwjglVulkanDriver.findMemoryType(physicalDevice, req.memoryTypeBits(),
                    VK10.VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
            VkMemoryAllocateInfo allocInfo = VkMemoryAllocateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO)
                    .allocationSize(req.size())
                    .memoryTypeIndex(memType);
            LongBuffer pMem = stack.mallocLong(1);
            check(VK10.vkAllocateMemory(vkDevice, allocInfo, null, pMem), "vkAllocateMemory(image)");
            colorMemory = pMem.get(0);
            driver.recordCreated(VulkanObjectType.DEVICE_MEMORY);
            check(VK10.vkBindImageMemory(vkDevice, colorImage, colorMemory, 0L), "vkBindImageMemory");

            VkImageViewCreateInfo viewInfo = VkImageViewCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO)
                    .image(colorImage)
                    .viewType(VK10.VK_IMAGE_VIEW_TYPE_2D)
                    .format(vkFmt)
                    .subresourceRange(r -> r.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                            .baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1));
            LongBuffer pView = stack.mallocLong(1);
            check(VK10.vkCreateImageView(vkDevice, viewInfo, null, pView), "vkCreateImageView");
            colorView = pView.get(0);
            driver.recordCreated(VulkanObjectType.IMAGE_VIEW);

            targetWidth = w;
            targetHeight = h;
            targetFormat = format;
            targetLayout = VK10.VK_IMAGE_LAYOUT_UNDEFINED;
        }
    }

    private void ensureVertexBuffer(long bytes) {
        if (vertexBuffer != 0L && vertexCapacity >= bytes) {
            return;
        }
        destroyBuffer(vertexBuffer, vertexMemory);
        long[] created = createHostBuffer(bytes, VK10.VK_BUFFER_USAGE_VERTEX_BUFFER_BIT);
        vertexBuffer = created[0];
        vertexMemory = created[1];
        vertexCapacity = bytes;
    }

    private void ensureReadbackBuffer(long bytes) {
        if (readbackBuffer != 0L && readbackCapacity >= bytes) {
            return;
        }
        destroyBuffer(readbackBuffer, readbackMemory);
        long[] created = createHostBuffer(bytes, VK10.VK_BUFFER_USAGE_TRANSFER_DST_BIT);
        readbackBuffer = created[0];
        readbackMemory = created[1];
        readbackCapacity = bytes;
    }

    private long[] createHostBuffer(long bytes, int usage) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkBufferCreateInfo info = VkBufferCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO)
                    .size(bytes)
                    .usage(usage)
                    .sharingMode(VK10.VK_SHARING_MODE_EXCLUSIVE);
            LongBuffer pBuf = stack.mallocLong(1);
            check(VK10.vkCreateBuffer(vkDevice, info, null, pBuf), "vkCreateBuffer");
            long buf = pBuf.get(0);
            driver.recordCreated(VulkanObjectType.BUFFER);

            VkMemoryRequirements req = VkMemoryRequirements.calloc(stack);
            VK10.vkGetBufferMemoryRequirements(vkDevice, buf, req);
            int memType = LwjglVulkanDriver.findMemoryType(physicalDevice, req.memoryTypeBits(),
                    VK10.VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK10.VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
            VkMemoryAllocateInfo allocInfo = VkMemoryAllocateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO)
                    .allocationSize(req.size())
                    .memoryTypeIndex(memType);
            LongBuffer pMem = stack.mallocLong(1);
            check(VK10.vkAllocateMemory(vkDevice, allocInfo, null, pMem), "vkAllocateMemory(buffer)");
            long mem = pMem.get(0);
            driver.recordCreated(VulkanObjectType.DEVICE_MEMORY);
            check(VK10.vkBindBufferMemory(vkDevice, buf, mem, 0L), "vkBindBufferMemory");
            return new long[] {buf, mem};
        }
    }

    private void destroyColorTarget() {
        if (colorView != 0L) {
            VK10.vkDestroyImageView(vkDevice, colorView, null);
            colorView = 0L;
        }
        if (colorImage != 0L) {
            VK10.vkDestroyImage(vkDevice, colorImage, null);
            colorImage = 0L;
        }
        if (colorMemory != 0L) {
            VK10.vkFreeMemory(vkDevice, colorMemory, null);
            colorMemory = 0L;
        }
    }

    private void destroyBuffer(long buf, long mem) {
        if (buf != 0L) {
            VK10.vkDestroyBuffer(vkDevice, buf, null);
        }
        if (mem != 0L) {
            VK10.vkFreeMemory(vkDevice, mem, null);
        }
    }

    /** Gibt alle Pipelines, Shader, Puffer, Images und den Command-Pool frei. */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        VK10.vkDeviceWaitIdle(vkDevice);
        for (long pipe : pipelines.values()) {
            VK10.vkDestroyPipeline(vkDevice, pipe, null);
        }
        pipelines.clear();
        destroyColorTarget();
        destroyBuffer(vertexBuffer, vertexMemory);
        vertexBuffer = 0L;
        vertexMemory = 0L;
        destroyBuffer(readbackBuffer, readbackMemory);
        readbackBuffer = 0L;
        readbackMemory = 0L;
        VK10.vkDestroyPipelineLayout(vkDevice, pipelineLayout, null);
        VK10.vkDestroyShaderModule(vkDevice, fragmentShader, null);
        VK10.vkDestroyShaderModule(vkDevice, vertexShader, null);
        VK10.vkDestroyCommandPool(vkDevice, commandPool, null);
    }

    private static int toVkFormat(GpuTextureFormat format) {
        return format == GpuTextureFormat.RGBA16F ? VK10.VK_FORMAT_R16G16B16A16_SFLOAT : VK10.VK_FORMAT_R8G8B8A8_UNORM;
    }

    private static int toVkLoadOp(DynamicRenderingEncoder.LoadOp op) {
        return switch (op) {
            case LOAD -> VK10.VK_ATTACHMENT_LOAD_OP_LOAD;
            case CLEAR -> VK10.VK_ATTACHMENT_LOAD_OP_CLEAR;
            case DONT_CARE -> VK10.VK_ATTACHMENT_LOAD_OP_DONT_CARE;
        };
    }

    private static int toVkStoreOp(DynamicRenderingEncoder.StoreOp op) {
        return switch (op) {
            case STORE -> VK10.VK_ATTACHMENT_STORE_OP_STORE;
            case DONT_CARE -> VK10.VK_ATTACHMENT_STORE_OP_DONT_CARE;
        };
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("VulkanDynamicRenderer ist bereits geschlossen");
        }
    }

    private static void check(int result, String call) {
        if (result != VK10.VK_SUCCESS) {
            throw new VulkanDriver.VulkanException(call + " fehlgeschlagen: VkResult=" + result);
        }
    }
}
