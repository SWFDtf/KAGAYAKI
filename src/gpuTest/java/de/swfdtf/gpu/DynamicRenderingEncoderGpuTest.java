package de.swfdtf.gpu;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.NativeGlRenderDevice;
import de.swfdtf.core.RenderBlendMode;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.graphics.LwjglVulkanDriver;
import de.swfdtf.graphics.VulkanDevice;
import de.swfdtf.graphics.VulkanFeature;
import de.swfdtf.graphics.VulkanObjectType;
import de.swfdtf.graphics.VulkanRenderDevice;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echter Vulkan-GPU-Test für {@code #4627}: Der gesamte Vorwärts-Renderer läuft per Dynamic Rendering
 * ({@code vkCmdBeginRendering}) ohne ein einziges {@code VkRenderPass}- oder {@code VkFramebuffer}-Objekt; der
 * Bildvergleich gegen die OpenGL-Referenz erreicht einen PSNR über 45 dB.
 */
class DynamicRenderingEncoderGpuTest {

    private static final int W = 320;
    private static final int H = 180;

    /** Pixelgenau ausgerichtete Vorwärts-Szene über alle Blend-Modi, Viewport, Scissor und Zwischen-Clear. */
    private static RenderCommandBuffer alignedForwardScene() {
        SplittableRandom rng = new SplittableRandom(46270);
        RenderCommandBuffer cb = new RenderCommandBuffer().clear(0.05f, 0.08f, 0.14f, 1.0f);
        RenderBlendMode[] modes = RenderBlendMode.values();
        for (int i = 0; i < 180; i++) {
            if (i % 30 == 0) {
                cb.blend(modes[(i / 30) % modes.length]);
            }
            if (i == 60) {
                cb.viewport(20, 10, 200, 120);
            }
            if (i == 100) {
                cb.viewport(0, 0, W, H).scissor(40, 30, 180, 100);
            }
            if (i == 140) {
                cb.disableScissor();
            }
            if (i == 110) {
                cb.clear(0.18f, 0.10f, 0.28f, 1.0f);
            }
            int x0 = rng.nextInt(0, (W - 24) / 8) * 8;
            int y0 = rng.nextInt(0, (H - 24) / 6) * 6;
            int rw = rng.nextInt(2, 7) * 8;
            int rh = rng.nextInt(2, 9) * 6;
            float ndcX0 = (x0 / (float) W) * 2.0f - 1.0f;
            float ndcY0 = (y0 / (float) H) * 2.0f - 1.0f;
            float ndcX1 = (Math.min(W, x0 + rw) / (float) W) * 2.0f - 1.0f;
            float ndcY1 = (Math.min(H, y0 + rh) / (float) H) * 2.0f - 1.0f;
            float a0 = (float) rng.nextDouble(0.35, 1.0);
            float a1 = (float) rng.nextDouble(0.35, 1.0);
            float r0 = (float) rng.nextDouble() * a0;
            float g0 = (float) rng.nextDouble() * a0;
            float b0 = (float) rng.nextDouble() * a0;
            float r1 = (float) rng.nextDouble() * a1;
            float g1 = (float) rng.nextDouble() * a1;
            float b1 = (float) rng.nextDouble() * a1;
            cb.drawTriangles(
                    ndcX0, ndcY0, r0, g0, b0, a0,
                    ndcX1, ndcY0, r1, g0, b1, a1,
                    ndcX1, ndcY1, r1, g1, b1, a1,
                    ndcX0, ndcY0, r0, g0, b0, a0,
                    ndcX1, ndcY1, r1, g1, b1, a1,
                    ndcX0, ndcY1, r0, g1, b0, a0);
        }
        return cb;
    }

    /** 400-Dreiecks-Szene identisch zu {@code DynamicRenderingEncoderTest}. */
    private static RenderCommandBuffer randomTrianglesScene() {
        SplittableRandom random = new SplittableRandom(4627);
        RenderCommandBuffer cb = new RenderCommandBuffer().clear(0.05f, 0.07f, 0.12f, 1.0f);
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
                cb.clear(0.2f, 0.1f, 0.3f, 1.0f);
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

    private static byte[] render(RenderDevice device, RenderCommandBuffer scene, RenderTargetFormat format) {
        RenderTarget target = device.createRenderTarget(W, H, format);
        device.submit(scene, target);
        return target.toRgba8();
    }

    private static double psnr(byte[] a, byte[] b) {
        double mse = 0.0;
        for (int i = 0; i < a.length; i++) {
            double d = (a[i] & 0xFF) - (b[i] & 0xFF);
            mse += d * d;
        }
        mse /= a.length;
        return mse == 0.0 ? Double.POSITIVE_INFINITY : 10.0 * Math.log10(255.0 * 255.0 / mse);
    }

    @Test
    void dynamicRenderingForwardPathMatchesGlReferenceAbove45DbWithoutRenderPass() {
        LwjglVulkanDriver driver = new LwjglVulkanDriver(true, false, null);
        VulkanDevice device = VulkanTestSupport.requireDevice(driver, "DynamicRenderingEncoderGpuTest",
                EnumSet.of(VulkanFeature.DYNAMIC_RENDERING, VulkanFeature.SYNCHRONIZATION_2), true);
        try {
            Assumptions.assumeTrue(driver.hasValidationLayer(device),
                    "VK_LAYER_KHRONOS_validation nicht installiert");
            RenderCommandBuffer aligned = alignedForwardScene();
            Gl33RenderDevice glRef = new Gl33RenderDevice();

            try (VulkanRenderDevice vk = new VulkanRenderDevice(device)) {
                for (RenderTargetFormat format : List.of(RenderTargetFormat.RGBA8, RenderTargetFormat.RGBA16F)) {
                    byte[] refPixels = render(glRef, aligned, format);
                    byte[] vkPixels = render(vk, aligned, format);
                    double value = psnr(refPixels, vkPixels);
                    System.out.printf("[#4627 GPU] %s vs. GL33-Referenz (%s): PSNR=%.2f dB%n",
                            device.physicalDevice().name(), format, value);
                    assertTrue(value > 45.0, "PSNR unter 45 dB (" + format + "): " + value);
                    Set<Integer> colors = new HashSet<>();
                    for (int i = 0; i < vkPixels.length; i += 4) {
                        colors.add(((vkPixels[i] & 0xFF) << 16)
                                | ((vkPixels[i + 1] & 0xFF) << 8)
                                | (vkPixels[i + 2] & 0xFF));
                    }
                    assertTrue(colors.size() > 100, "Szene muss nicht-trivial sein: " + colors.size());
                }

                // Falls ein nativer OpenGL-Kontext verfügbar ist, zusätzlich Vergleich auf 400 Zufallsdreiecken.
                GlTestContext glCtx = tryCreateGlContext();
                if (glCtx != null) {
                    try (GlTestContext activeGl = glCtx) {
                        NativeGlRenderDevice nativeGl = new NativeGlRenderDevice();
                        try {
                            RenderCommandBuffer triScene = randomTrianglesScene();
                            for (RenderTargetFormat format : List.of(RenderTargetFormat.RGBA8,
                                    RenderTargetFormat.RGBA16F)) {
                                byte[] glPixels = render(nativeGl, triScene, format);
                                byte[] vkPixels = render(vk, triScene, format);
                                double value = psnr(glPixels, vkPixels);
                                System.out.printf("[#4627 GPU] %s vs. NativeGL %s (%s): PSNR=%.2f dB%n",
                                        device.physicalDevice().name(), activeGl.renderer(), format, value);
                                assertTrue(value > 45.0, "PSNR gegen NativeGL unter 45 dB (" + format + "): " + value);
                            }
                            activeGl.assertNoGlError();
                        } finally {
                            nativeGl.dispose();
                        }
                    }
                }
                assertTrue(vk.pipelineCount() >= RenderBlendMode.values().length);
            }
            assertEquals(0, driver.createdCount(VulkanObjectType.RENDER_PASS), "kein einziger VkRenderPass");
            assertEquals(0, driver.createdCount(VulkanObjectType.FRAMEBUFFER), "kein einziger VkFramebuffer");
        } finally {
            device.close();
        }
        assertEquals(List.of(), driver.validationMessages(),
                "Validation-Fehler: " + driver.validationMessages());
    }

    private static GlTestContext tryCreateGlContext() {
        try {
            return GlTestContext.create(64, 64);
        } catch (Throwable t) {
            return null;
        }
    }
}
