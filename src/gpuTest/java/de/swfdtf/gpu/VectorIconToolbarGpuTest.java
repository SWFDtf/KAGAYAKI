package de.swfdtf.gpu;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.IconThemeManager;
import de.swfdtf.ui.IconToolbar;
import de.swfdtf.ui.VectorIcon;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1357} auf echter GPU: Alle Toolbar-Icons bei 100 % und 250 % ohne Treppenstufen. */
class VectorIconToolbarGpuTest {

    private static final int LOGICAL_W = 460;
    private static final int LOGICAL_H = 44;
    private static final int SUPER = 8;

    /** Flächendeckung eines Gerätepixels durch Überabtastung des Vektorpfads (Referenz, unabhängig vom Raster). */
    private static double coverage(List<double[]> lines, int x, int y, int pixels) {
        double unit = VectorIcon.GRID / pixels;
        int hit = 0;
        for (int sy = 0; sy < SUPER; sy++) {
            for (int sx = 0; sx < SUPER; sx++) {
                double px = (x + (sx + 0.5) / SUPER) * unit;
                double py = (y + (sy + 0.5) / SUPER) * unit;
                hit += VectorIcon.distance(lines, px, py) <= VectorIcon.STROKE / 2.0 ? 1 : 0;
            }
        }
        return hit / (double) (SUPER * SUPER);
    }

    @Test
    void iconsMatchSupersampledCoverageWhileUpscaledBitmapsDoNot() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            for (float scale : new float[] {1.0f, 2.5f}) {
                try (IconThemeManager theme = new IconThemeManager()) {
                    theme.setColor(0xFFFFFF);
                    render(gl, theme, scale);
                }
            }
        }
    }

    private static void render(GlTestContext gl, IconThemeManager theme, float scale) {
        IconToolbar toolbar = new IconToolbar(theme);
        for (VectorIcon icon : VectorIcon.values()) {
            toolbar.add(icon, () -> { });
        }
        toolbar.setScale(scale);
        toolbar.layout(new Rect2f(0, 0, LOGICAL_W, LOGICAL_H));
        int width = Math.round(LOGICAL_W * scale);
        int height = Math.round(LOGICAL_H * scale);
        RenderPipeline2D pipeline = new RenderPipeline2D();
        pipeline.setPixelDensity(scale);
        pipeline.init(LOGICAL_W, LOGICAL_H);
        try {
            pipeline.beginFrame(width, height);
            toolbar.render(pipeline, null, null, 0.0);
            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
            GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
            gl.assertNoGlError();
            pipeline.endFrame();

            List<Rect2f> bounds = toolbar.iconBounds();
            int size = IconThemeManager.devicePixels(IconToolbar.ICON, scale);
            double background = (pixels.get(0) & 255) / 255.0;
            for (int i = 0; i < VectorIcon.values().length; i++) {
                VectorIcon icon = VectorIcon.values()[i];
                List<double[]> lines = icon.polylines();
                int left = Math.round(bounds.get(i).x() * scale);
                int top = Math.round(bounds.get(i).y() * scale);
                double error = 0;
                int edges = 0;
                double naiveError = 0;
                byte[] small = icon.rasterize(24, 0xFFFFFF);
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) {
                        double reference = coverage(lines, x, y, size);
                        if (reference <= 0.0 || reference >= 1.0) {
                            continue;
                        }
                        int at = ((height - 1 - (top + y)) * width + left + x) * 4;
                        double shown = ((pixels.get(at) & 255) / 255.0 - background) / (1.0 - background);
                        int sx = x * 24 / size;
                        int sy = y * 24 / size;
                        double naive = (small[(sy * 24 + sx) * 4 + 3] & 255) / 255.0;
                        error += Math.abs(shown - reference);
                        naiveError += Math.abs(naive - reference);
                        edges++;
                    }
                }
                double mean = edges == 0 ? 0 : error / edges;
                double naiveMean = edges == 0 ? 0 : naiveError / edges;
                System.out.println("#1357 " + icon + " scale " + scale + " Kantenfehler " + mean
                        + " (hochskaliert " + naiveMean + ", Kantenpixel " + edges + ")");
                assertTrue(mean < 0.12, icon + " @" + scale + " Kantenfehler " + mean);
                if (scale > 1.0f) {
                    assertTrue(naiveMean > 0.12, icon + " Gegenprobe " + naiveMean);
                }
            }
        } finally {
            pipeline.dispose();
        }
    }
}
