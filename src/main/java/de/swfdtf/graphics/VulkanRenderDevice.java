package de.swfdtf.graphics;

import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.ShaderDialect;
import de.swfdtf.core.SoftwareRasterizer;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Vulkan-1.3-Implementierung von {@link RenderDevice} auf Basis von {@link VulkanDevice} und
 * {@link DynamicRenderingEncoder} ({@code #4626}, {@code #4627}).
 *
 * <p>Jeder {@link #submit} baut einen {@link FrameGraph3D} mit dem importierten Ziel als Color-Attachment eines
 * {@link FrameGraph3D.PassKind#FORWARD_PLUS}-Passes, übersetzt den backend-neutralen Befehlspuffer in
 * Dynamic-Rendering-Befehle (führender Clear → {@code LOAD_OP_CLEAR}, späterer Clear →
 * {@code vkCmdClearAttachments}, GL-Viewport → Vulkan-Viewport mit negativer Höhe, Blend-Modus → Pipeline) und führt
 * sie aus. Pipelines werden je Blend-Modus einmal über das Gerät erzeugt; {@code VkRenderPass}- oder
 * {@code VkFramebuffer}-Objekte entstehen nie. Headless läuft die Ausführung über
 * {@link DynamicRenderingEncoder#replay} auf dem {@link SoftwareRasterizer} mit voller Float-Genauigkeit.</p>
 */
public final class VulkanRenderDevice implements RenderDevice {

    private final VulkanDevice device;
    private final SoftwareRasterizer rasterizer = new SoftwareRasterizer(false);
    private final Map<RenderBlendMode, Long> pipelines = new EnumMap<>(RenderBlendMode.class);
    private List<DynamicRenderingEncoder.Command> lastCommands = List.of();

    /**
     * Erzeugt das Render-Gerät.
     *
     * @param device Vulkan-Gerät mit {@link VulkanFeature#DYNAMIC_RENDERING}
     * @throws IllegalArgumentException ohne Dynamic Rendering
     */
    public VulkanRenderDevice(VulkanDevice device) {
        this.device = Objects.requireNonNull(device, "device");
        if (!device.isEnabled(VulkanFeature.DYNAMIC_RENDERING)) {
            throw new IllegalArgumentException("VulkanRenderDevice benötigt dynamicRendering");
        }
    }

    @Override
    public String backendName() {
        return "VK13";
    }

    @Override
    public ShaderDialect shaderDialect() {
        return ShaderDialect.GLSL_450_VULKAN;
    }

    @Override
    public int maxTextureSize() {
        return device.physicalDevice().maxImageDimension2D();
    }

    @Override
    public boolean supportsRenderTargetFormat(RenderTargetFormat format) {
        return format == RenderTargetFormat.RGBA8 || format == RenderTargetFormat.RGBA16F;
    }

    @Override
    public void submit(RenderCommandBuffer commands, RenderTarget target) {
        int w = target.width();
        int h = target.height();
        GpuTextureFormat format = target.format() == RenderTargetFormat.RGBA16F ? GpuTextureFormat.RGBA16F
                : GpuTextureFormat.RGBA8;
        FrameGraph3D graph = new FrameGraph3D();
        FrameGraph2D.ResourceHandle backbuffer = graph.importTarget("backbuffer", w, h, format);
        graph.addPass("forward", FrameGraph3D.PassKind.FORWARD_PLUS, ctx -> { }).writes(backbuffer);
        FrameGraph3D.Compiled plan = graph.compile(EnumSet.of(GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16F));

        List<RenderCommandBuffer.Command> list = commands.commands();
        int start = 0;
        Map<FrameGraph2D.ResourceHandle, DynamicRenderingEncoder.ClearValue> clears = Map.of();
        if (!list.isEmpty() && list.get(0) instanceof RenderCommandBuffer.Clear c) {
            clears = Map.of(backbuffer, new DynamicRenderingEncoder.ClearValue(c.r(), c.g(), c.b(), c.a()));
            start = 1;
        }
        DynamicRenderingEncoder enc = new DynamicRenderingEncoder(plan);
        enc.beginRendering("forward", w, h, clears);
        setViewport(enc, h, 0, 0, w, h);
        enc.setScissor(0, 0, w, h);
        enc.bindPipeline(pipeline(RenderBlendMode.REPLACE), RenderBlendMode.REPLACE);
        for (int i = start; i < list.size(); i++) {
            switch (list.get(i)) {
                case RenderCommandBuffer.Clear c -> enc.clearAttachment(0,
                        new DynamicRenderingEncoder.ClearValue(c.r(), c.g(), c.b(), c.a()));
                case RenderCommandBuffer.Viewport v -> setViewport(enc, h, v.x(), v.y(), v.width(), v.height());
                case RenderCommandBuffer.Scissor s -> {
                    if (s.enabled()) {
                        enc.setScissor(s.x(), h - s.y() - s.height(), s.width(), s.height());
                    } else {
                        enc.setScissor(0, 0, w, h);
                    }
                }
                case RenderCommandBuffer.Blend b -> enc.bindPipeline(pipeline(b.mode()), b.mode());
                case RenderCommandBuffer.DrawTriangles d -> enc.draw(d.vertices());
            }
        }
        enc.endRendering();
        lastCommands = enc.commands();
        DynamicRenderingEncoder.replay(lastCommands, name -> target, rasterizer, null);
    }

    private static void setViewport(DynamicRenderingEncoder enc, int targetHeight, int x, int y, int w, int h) {
        float top = targetHeight - y - h;
        enc.setViewport(x, top + h, w, -h);
    }

    private long pipeline(RenderBlendMode mode) {
        return pipelines.computeIfAbsent(mode, m -> device.createObject(VulkanObjectType.PIPELINE));
    }

    /**
     * Befehle des letzten {@link #submit}.
     *
     * @return Befehle
     */
    public List<DynamicRenderingEncoder.Command> lastCommands() {
        return lastCommands;
    }

    /**
     * Anzahl erzeugter Pipelines.
     *
     * @return Anzahl
     */
    public int pipelineCount() {
        return pipelines.size();
    }

    /**
     * Zugrunde liegendes Vulkan-Gerät.
     *
     * @return Gerät
     */
    public VulkanDevice device() {
        return device;
    }
}
