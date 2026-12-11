package de.swfdtf.gpu;

import de.swfdtf.graphics.ColorBlindnessFilter;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.StatusBadge;
import de.swfdtf.ui.StatusPalette;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Ziel {@code #1834} auf echter GPU: Das Badge zeichnet Form und Ersatzfarbe. */
class ColorBlindPaletteGpuTest {

    @Test
    void badgeRendersReplacementColourInItsSymbolShape() {
        try (GlTestContext gl = GlTestContext.create(70, 70)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(70, 70);
            try {
                StatusBadge badge = new StatusBadge(StatusPalette.Status.ERROR)
                        .setAccessibilityMode(ColorBlindnessFilter.AccessibilityMode.PROTANOPIA);
                badge.layout(new Rect2f(0, 0, 70, 70));
                pipeline.beginFrame(70, 70);
                badge.render(pipeline, null, null, 0.0);
                ByteBuffer pixel = BufferUtils.createByteBuffer(4);
                GL11.glReadPixels(35, 34, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                assertEquals(0xa4, pixel.get(0) & 255, 2);
                assertEquals(0x00, pixel.get(1) & 255, 2);
                assertEquals(0xbc, pixel.get(2) & 255, 2);
                pipeline.endFrame();
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }
}
