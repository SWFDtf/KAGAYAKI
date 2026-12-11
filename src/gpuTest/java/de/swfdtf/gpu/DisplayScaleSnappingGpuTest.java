package de.swfdtf.gpu;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.DisplayScaleContext;
import de.swfdtf.ui.Fixed;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1828} auf echter GPU: ein 1-px-Rahmen eines echten {@code UiNode} wird bei 125 %, 150 % und 200 %
 * über {@link RenderPipeline2D} bis in den Fensterpuffer gerendert; dort dürfen nur reine Rahmen- und reine
 * Hintergrundpixel vorkommen.
 */
class DisplayScaleSnappingGpuTest {

    private static final int WIDTH = 161;
    private static final int HEIGHT = 90;
    private static final int BORDER = 0xFF0000;
    private static final int FILL = 0x0000FF;

    private record Image(int width, int height, ByteBuffer pixels) {
        int rgb(int x, int yFromTop) {
            int at = ((height - 1 - yFromTop) * width + x) * 4;
            return (pixels.get(at) & 255) << 16 | (pixels.get(at + 1) & 255) << 8 | pixels.get(at + 2) & 255;
        }

        Set<Integer> colors() {
            Set<Integer> colors = new HashSet<>();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    colors.add(rgb(x, y));
                }
            }
            return colors;
        }
    }

    private static Image render(GlTestContext gl, DisplayScaleContext context, boolean snapped) {
        float scale = context.scale();
        int width = Math.round(WIDTH * scale);
        int height = Math.round(HEIGHT * scale);
        Fixed box = new Fixed();
        box.setBackgroundColorHex("#0000ff");
        box.setBorderColorHex("#ff0000");
        box.setBorderThickness(1.0f);
        box.layout(new Rect2f(10.3f, 7.7f, 101.2f, 33.4f));

        RenderPipeline2D pipeline = new RenderPipeline2D();
        if (snapped) {
            context.configure(pipeline);
        }
        pipeline.init(WIDTH, HEIGHT);
        try {
            pipeline.beginFrame(width, height);
            if (snapped) {
                try (var active = context.activate()) {
                    box.render(pipeline, null, null, 0.0);
                }
            } else {
                box.render(pipeline, null, null, 0.0);
            }
            pipeline.endFrame();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
            GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            gl.assertNoGlError();
            return new Image(width, height, pixels);
        } finally {
            pipeline.dispose();
        }
    }

    @Test
    void oneUnitBordersStayCrispAt125And150And200Percent() {
        try (GlTestContext gl = GlTestContext.create(400, 240)) {
            DisplayScaleContext real = DisplayScaleContext.fromWindow(GLFW.glfwGetCurrentContext());
            System.out.println("glfwGetWindowContentScale = " + real.scale());
            assertTrue(real.scale() >= 1.0f);
            DisplayScaleContext twice = real.scale() == 2.0f ? real : DisplayScaleContext.of(2.0f);

            for (DisplayScaleContext context : new DisplayScaleContext[]{
                    DisplayScaleContext.of(1.25f), DisplayScaleContext.of(1.5f), twice}) {
                float scale = context.scale();
                Image image = render(gl, context, true);
                int background = image.rgb(0, 0);
                assertEquals(Set.of(background, BORDER, FILL), image.colors(), "Mischfarben bei " + scale);

                int left = Math.round(10.3f * scale);
                int right = Math.round(111.5f * scale);
                int top = Math.round(7.7f * scale);
                int bottom = Math.round(41.1f * scale);
                int stroke = Math.max(1, Math.round(scale));
                for (int y = 0; y < image.height(); y++) {
                    for (int x = 0; x < image.width(); x++) {
                        boolean inside = x >= left && x < right && y >= top && y < bottom;
                        boolean onBorder = inside && (x < left + stroke || x >= right - stroke || y < top + stroke
                                || y >= bottom - stroke);
                        int expected = onBorder ? BORDER : inside ? FILL : background;
                        assertEquals(expected, image.rgb(x, y), "Pixel " + x + "," + y + " bei " + scale);
                    }
                }

                int frayed = render(gl, context, false).colors().size();
                System.out.println("Skalierung " + scale + ": " + frayed + " Farben ohne Snapping, 3 mit Snapping");
                assertTrue(frayed > 3, "Gegenprobe: ohne Snapping muss das Bild ausfransen");
            }
        }
    }
}
