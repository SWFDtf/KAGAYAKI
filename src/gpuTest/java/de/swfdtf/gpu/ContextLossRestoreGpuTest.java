package de.swfdtf.gpu;

import de.swfdtf.core.GpuRecipeRegistry;
import de.swfdtf.graphics.GpuTextureFormat;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.RenderTargetPool;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Erzwungener Kontextverlust und rezeptbasierter Wiederaufbau aller Render-Targets ({@code #5560}). */
class ContextLossRestoreGpuTest {

    private static void renderFrame(RenderPipeline2D pipeline) {
        pipeline.beginFrame(64, 64);
        pipeline.endFrame();
    }

    private static void assertPoolComplete(RenderTargetPool pool) {
        for (Object handle : pool.liveHandles()) {
            RenderTargetPool.GlBackend.GlTarget target = (RenderTargetPool.GlBackend.GlTarget) handle;
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, target.fbo());
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            assertTrue(GL11.glIsTexture(target.texture()));
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    @Test
    void forcedContextLossRestoresAllRenderTargetsWithin500Millis() {
        RenderPipeline2D pipeline = new RenderPipeline2D();
        RenderTargetPool pool = new RenderTargetPool(new RenderTargetPool.GlBackend());
        GpuRecipeRegistry registry = new GpuRecipeRegistry();
        registry.register("pipeline2d", pipeline::forgetContextResources,
                () -> pipeline.init(RenderPipeline2D.DEFAULT_LOGICAL_WIDTH, RenderPipeline2D.DEFAULT_LOGICAL_HEIGHT));
        registry.register("pool", () -> { }, pool::restoreAfterContextLoss);
        byte[] before;
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            pipeline.init(RenderPipeline2D.DEFAULT_LOGICAL_WIDTH, RenderPipeline2D.DEFAULT_LOGICAL_HEIGHT);
            pool.beginFrame();
            pool.acquire(new RenderTargetPool.Desc(1920, 1080, GpuTextureFormat.RGBA16F), 0, 1);
            pool.acquire(new RenderTargetPool.Desc(960, 540, GpuTextureFormat.RGBA8), 0, 1);
            pool.acquire(new RenderTargetPool.Desc(1920, 1080, GpuTextureFormat.DEPTH24_STENCIL8), 0, 1);
            pool.endFrame();
            renderFrame(pipeline);
            before = pipeline.getOffscreenFramebuffer().readPixelsRgba();
            gl.assertNoGlError();
        }
        // Der Kontext ist zerstört: alle GL-Objekte sind verloren.
        long start = System.nanoTime();
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            assertEquals(false, GL11.glIsTexture(1), "neuer Kontext ohne alte Objekte");
            GpuRecipeRegistry.Report report = registry.restoreAfterContextLoss();
            renderFrame(pipeline);
            GL11.glFinish();
            long totalMillis = (System.nanoTime() - start) / 1_000_000L;
            assertEquals(List.of("pipeline2d", "pool"), report.restored());
            assertTrue(report.failures().isEmpty(), report.failures().toString());
            assertEquals(3, pool.liveHandles().size());
            assertPoolComplete(pool);
            org.junit.jupiter.api.Assertions.assertArrayEquals(before,
                    pipeline.getOffscreenFramebuffer().readPixelsRgba());
            gl.assertNoGlError();
            System.out.println(String.format(Locale.ROOT, "#5560 restore=%.2f ms, inkl. Kontext+Frame=%d ms",
                    report.durationNanos() / 1e6, totalMillis));
            assertTrue(totalMillis < 500, "Wiederaufbau dauerte " + totalMillis + " ms");
            pool.close();
            pipeline.dispose();
        }
    }
}
