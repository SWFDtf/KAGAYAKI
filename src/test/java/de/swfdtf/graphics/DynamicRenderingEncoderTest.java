package de.swfdtf.graphics;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.core.ShaderDialect;
import de.swfdtf.core.SoftwareRasterizer;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4627}: Der Vorwärts-Renderer läuft vollständig über Dynamic Rendering, ohne dass ein
 * einziges {@code VkRenderPass}- oder {@code VkFramebuffer}-Objekt entsteht; das Bild stimmt mit der GL-Referenz mit
 * PSNR über 45 dB überein.
 */
class DynamicRenderingEncoderTest {

    private static final int W = 320;
    private static final int H = 180;

    private static RenderCommandBuffer referenceScene() {
        SplittableRandom random = new SplittableRandom(4627);
        RenderCommandBuffer cb = new RenderCommandBuffer().clear(0.05f, 0.07f, 0.12f, 1f);
        RenderBlendMode[] modes = RenderBlendMode.values();
        for (int i = 0; i < 400; i++) {
            if (i % 50 == 0) {
                cb.blend(modes[(i / 50) % modes.length]);
            }
            if (i == 120) {
                cb.viewport(20, 10, 200, 120);
            }
            if (i == 200) {
                cb.viewport(0, 0, W, H).scissor(40, 30, 180, 100);
            }
            if (i == 280) {
                cb.disableScissor();
            }
            if (i == 350) {
                cb.clear(0.2f, 0.1f, 0.3f, 1f);
            }
            float[] v = new float[3 * RenderCommandBuffer.FLOATS_PER_VERTEX];
            for (int k = 0; k < 3; k++) {
                int o = k * RenderCommandBuffer.FLOATS_PER_VERTEX;
                float a = (float) random.nextDouble(0.3, 1.0);
                v[o] = (float) random.nextDouble(-1.2, 1.2);
                v[o + 1] = (float) random.nextDouble(-1.2, 1.2);
                v[o + 2] = (float) random.nextDouble() * a;
                v[o + 3] = (float) random.nextDouble() * a;
                v[o + 4] = (float) random.nextDouble() * a;
                v[o + 5] = a;
            }
            cb.drawTriangles(v);
        }
        return cb;
    }

    private static byte[] render(RenderDevice device, RenderTargetFormat format) {
        RenderTarget target = device.createRenderTarget(W, H, format);
        device.submit(referenceScene(), target);
        return target.toRgba8();
    }

    private static double psnr(byte[] a, byte[] b) {
        double mse = 0;
        for (int i = 0; i < a.length; i++) {
            double d = (a[i] & 0xFF) - (b[i] & 0xFF);
            mse += d * d;
        }
        mse /= a.length;
        return mse == 0 ? Double.POSITIVE_INFINITY : 10 * Math.log10(255.0 * 255.0 / mse);
    }

    @Test
    void forwardRendererRunsWithoutAnyRenderPassAndMatchesGlReferenceAboveFortyFiveDecibel() {
        HeadlessVulkanDriver driver = HeadlessVulkanDriver.lavapipe();
        try (VulkanDevice device = VulkanDevice.create(driver, "forward", VulkanDevice.DEFAULT_FEATURES, true)) {
            VulkanRenderDevice vk = new VulkanRenderDevice(device);
            assertEquals(ShaderDialect.GLSL_450_VULKAN, vk.shaderDialect());
            assertTrue(vk.translateShader("void main() {}").startsWith("#version 450\n"));
            for (RenderTargetFormat format : List.of(RenderTargetFormat.RGBA8, RenderTargetFormat.RGBA16F)) {
                byte[] gl = render(new Gl33RenderDevice(), format);
                byte[] vulkan = render(vk, format);
                double psnr = psnr(gl, vulkan);
                System.out.printf("Dynamic Rendering vs. GL (%s): PSNR %s dB%n", format, psnr);
                assertTrue(psnr > 45.0, "PSNR " + psnr);
                Set<Integer> colors = new HashSet<>();
                for (int i = 0; i < vulkan.length; i += 4) {
                    colors.add((vulkan[i] & 0xFF) << 16 | (vulkan[i + 1] & 0xFF) << 8 | (vulkan[i + 2] & 0xFF));
                }
                assertTrue(colors.size() > 200, "Szene muss nicht-trivial sein: " + colors.size());
            }
            List<DynamicRenderingEncoder.Command> cmds = vk.lastCommands();
            DynamicRenderingEncoder.BeginRendering begin = cmds.stream()
                    .filter(c -> c instanceof DynamicRenderingEncoder.BeginRendering)
                    .map(c -> (DynamicRenderingEncoder.BeginRendering) c).findFirst().orElseThrow();
            DynamicRenderingEncoder.AttachmentInfo color = begin.info().colorAttachments().get(0);
            assertEquals(DynamicRenderingEncoder.LoadOp.CLEAR, color.loadOp());
            assertEquals(DynamicRenderingEncoder.StoreOp.STORE, color.storeOp());
            assertEquals(1, cmds.stream().filter(c -> c instanceof DynamicRenderingEncoder.ClearAttachment).count());
            assertEquals(400, cmds.stream().filter(c -> c instanceof DynamicRenderingEncoder.Draw).count());
            assertEquals(RenderBlendMode.values().length, vk.pipelineCount());
            assertEquals(RenderBlendMode.values().length, driver.createdCount(VulkanObjectType.PIPELINE));
        }
        assertEquals(0, driver.createdCount(VulkanObjectType.RENDER_PASS), "kein einziger VkRenderPass");
        assertEquals(0, driver.createdCount(VulkanObjectType.FRAMEBUFFER), "kein einziger VkFramebuffer");
        assertEquals(List.of(), driver.validationMessages());
    }

    @Test
    void attachmentLoadStoreOpsAndBarriersComeFromRenderGraphLifetimes() {
        FrameGraph3D graph = new FrameGraph3D();
        FrameGraph2D.ResourceHandle depth = graph.createDepthTarget("depth", 64, 64, GpuTextureFormat.DEPTH32F);
        FrameGraph2D.ResourceHandle albedo = graph.createColorTarget("albedo", 64, 64, GpuTextureFormat.RGBA8);
        FrameGraph2D.ResourceHandle back = graph.importTarget("backbuffer", 64, 64, GpuTextureFormat.RGBA8);
        graph.addPass("gbuffer", FrameGraph3D.PassKind.GBUFFER, ctx -> { }).writes(albedo).writes(depth);
        graph.addPass("lighting", FrameGraph3D.PassKind.LIGHTING, ctx -> { }).reads(albedo).writes(back);
        FrameGraph3D.Compiled plan = graph.compile(EnumSet.of(GpuTextureFormat.RGBA8, GpuTextureFormat.DEPTH32F));

        DynamicRenderingEncoder enc = new DynamicRenderingEncoder(plan);
        DynamicRenderingEncoder.RenderingInfo gbuffer = enc.describe("gbuffer", 64, 64,
                Map.of(depth, new DynamicRenderingEncoder.ClearValue(0f, 0f, 0f, 0f)));
        DynamicRenderingEncoder.AttachmentInfo albedoInfo = gbuffer.colorAttachments().get(0);
        assertEquals(DynamicRenderingEncoder.LoadOp.DONT_CARE, albedoInfo.loadOp());
        assertEquals(DynamicRenderingEncoder.StoreOp.STORE, albedoInfo.storeOp(), "wird von lighting gelesen");
        assertTrue(albedoInfo.physicalImage() >= 0);
        assertEquals(DynamicRenderingEncoder.LoadOp.CLEAR, gbuffer.depthAttachment().loadOp());
        assertEquals(DynamicRenderingEncoder.StoreOp.DONT_CARE, gbuffer.depthAttachment().storeOp());
        assertEquals(DynamicRenderingEncoder.ImageLayout.DEPTH_ATTACHMENT_OPTIMAL, gbuffer.depthAttachment().layout());

        float[] tri = {-1, -1, 1, 0, 0, 1, 1, -1, 1, 0, 0, 1, -1, 1, 1, 0, 0, 1};
        enc.beginRendering("gbuffer", 64, 64, Map.of(depth, new DynamicRenderingEncoder.ClearValue(0, 0, 0, 0)))
                .setViewport(0, 64, 64, -64).setScissor(0, 0, 64, 64)
                .bindPipeline(7L, RenderBlendMode.REPLACE).draw(tri).endRendering();
        enc.beginRendering("lighting", 64, 64, Map.of()).setViewport(0, 64, 64, -64).setScissor(0, 0, 64, 64)
                .bindPipeline(8L, RenderBlendMode.ADDITIVE).draw(tri).endRendering();
        DynamicRenderingEncoder.RenderingInfo lighting = enc.commands().stream()
                .filter(c -> c instanceof DynamicRenderingEncoder.BeginRendering)
                .map(c -> ((DynamicRenderingEncoder.BeginRendering) c).info()).toList().get(1);
        assertEquals(DynamicRenderingEncoder.LoadOp.LOAD, lighting.colorAttachments().get(0).loadOp());
        assertEquals(-1, lighting.colorAttachments().get(0).physicalImage());
        assertTrue(enc.commands().stream().anyMatch(c -> c instanceof DynamicRenderingEncoder.ImageBarrier b
                && b.resource().equals("albedo")
                && b.newLayout() == DynamicRenderingEncoder.ImageLayout.SHADER_READ_ONLY_OPTIMAL));

        Gl33RenderDevice gl = new Gl33RenderDevice();
        RenderTarget albedoImage = gl.createRenderTarget(64, 64, RenderTargetFormat.RGBA8);
        RenderTarget backImage = gl.createRenderTarget(64, 64, RenderTargetFormat.RGBA8);
        gl.submit(new RenderCommandBuffer().clear(0f, 0.5f, 0f, 1f), backImage);
        int draws = DynamicRenderingEncoder.replay(enc.commands(),
                name -> name.equals("albedo") ? albedoImage : backImage, new SoftwareRasterizer(false), null);
        assertEquals(2, draws);
        // Unteres linkes Dreieck: Load erhält Grün, additives Rot kommt hinzu.
        assertEquals(1f, backImage.channel(2, 2, 0), 1e-6);
        assertEquals(0.5f, backImage.channel(2, 2, 1), 0.01);
        assertEquals(0f, backImage.channel(60, 60, 0), 1e-6);

        DynamicRenderingEncoder bad = new DynamicRenderingEncoder(plan);
        assertThrows(IllegalStateException.class, () -> bad.draw(tri));
        bad.beginRendering("lighting", 64, 64, Map.of());
        assertThrows(IllegalStateException.class, () -> bad.draw(tri), "Draw ohne Pipeline");
        assertThrows(IllegalStateException.class, () -> bad.beginRendering("gbuffer", 64, 64, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new DynamicRenderingEncoder(plan)
                .beginRendering("unknown", 64, 64, Map.of()));
    }
}
