package de.swfdtf.gpu;

import de.swfdtf.graphics.GpuTextureFormat;
import de.swfdtf.graphics.RenderTargetPool;
import de.swfdtf.graphics.RenderTargetPool.Desc;
import de.swfdtf.graphics.RenderTargetPool.GlBackend;
import de.swfdtf.graphics.RenderTargetPool.GlBackend.GlTarget;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1446} auf echter GPU: Der Pool legt echte GL-Texturen und FBOs an, aliasiert disjunkte Lebensdauern
 * auf dasselbe GL-Objekt und gibt unbenutzte Targets nach 3 inaktiven Frames nachweislich frei
 * ({@code glIsTexture}/{@code glIsFramebuffer} liefern {@code false}).
 */
class RenderTargetPoolGpuTest {

    @Test
    void glTexturesAndFbosAreAliasedAndReleasedAfterThreeInactiveFrames() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            RenderTargetPool pool = new RenderTargetPool(new GlBackend());
            Desc color = new Desc(256, 256, GpuTextureFormat.RGBA16F);
            Desc depth = new Desc(256, 256, GpuTextureFormat.DEPTH24_STENCIL8);
            Desc single = new Desc(128, 128, GpuTextureFormat.R32F);

            pool.beginFrame();
            RenderTargetPool.Target a = pool.acquire(color, 0, 1);
            RenderTargetPool.Target b = pool.acquire(color, 2, 3);
            RenderTargetPool.Target d = pool.acquire(depth, 0, 3);
            RenderTargetPool.Target s = pool.acquire(single, 1, 2);
            pool.endFrame();
            gl.assertNoGlError();

            assertEquals(a.handle(), b.handle(), "disjunkte Lebensdauern teilen dasselbe GL-Objekt");
            GlTarget ga = (GlTarget) a.handle();
            GlTarget gd = (GlTarget) d.handle();
            GlTarget gs = (GlTarget) s.handle();
            for (GlTarget t : new GlTarget[]{ga, gd, gs}) {
                assertTrue(GL11.glIsTexture(t.texture()), "Textur lebt");
                assertTrue(GL30.glIsFramebuffer(t.fbo()), "FBO lebt");
            }
            // Das aliasierte FBO ist wirklich renderbar: Clear und Rücklesen.
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, ga.fbo());
            GL11.glClearColor(0.25f, 0.5f, 0.75f, 1.0f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            float[] px = new float[4];
            GL11.glReadPixels(10, 10, 1, 1, GL11.GL_RGBA, GL11.GL_FLOAT, px);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            assertEquals(0.5f, px[1], 1e-3f);
            assertEquals(3, pool.liveBackingCount());
            assertEquals(color.bytes() + depth.bytes() + single.bytes(), pool.allocatedBytes());

            for (int inactive = 1; inactive <= 3; inactive++) {
                pool.beginFrame();
                pool.endFrame();
                boolean freed = inactive == 3;
                for (GlTarget t : new GlTarget[]{ga, gd, gs}) {
                    assertEquals(!freed, GL11.glIsTexture(t.texture()), "Textur nach " + inactive + " Frames");
                    assertEquals(!freed, GL30.glIsFramebuffer(t.fbo()), "FBO nach " + inactive + " Frames");
                }
            }
            assertEquals(0L, pool.allocatedBytes());
            assertFalse(GL11.glIsTexture(ga.texture()));
            gl.assertNoGlError();
            System.out.printf("[#1446 GPU] %s: 3 Backings fuer 4 Targets, nach 3 inaktiven Frames 0 Byte, "
                    + "alle GL-Texturen/FBOs geloescht%n", gl.renderer());
        }
    }
}
