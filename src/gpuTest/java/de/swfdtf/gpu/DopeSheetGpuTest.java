package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.DopeSheetView;
import de.swfdtf.ui.SceneTimeline;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Echte GL-Framezeit beim Verschieben von 50 Keyframes im Dope-Sheet ({@code #1233}). */
class DopeSheetGpuTest {

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void movingFiftyKeyframesStaysAboveSixtyFramesPerSecond() {
        // Eigener FontManager: der Fallback-Atlas wäre an den Kontext eines früheren Tests gebunden.
        try (GlTestContext gl = GlTestContext.create(1280, 720); FontManager fonts = new FontManager()) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(1280, 720);
            try {
                SceneTimeline timeline = new SceneTimeline();
                String[] properties = {"xpos", "zoom", null, "alpha", null};
                SceneTimeline.TrackKind[] kinds = SceneTimeline.TrackKind.values();
                for (int t = 0; t < kinds.length; t++) {
                    SceneTimeline.Track track = timeline.addTrack(kinds[t], "t" + t, properties[t]);
                    for (int i = 0; i < 10; i++) {
                        track.add(i * 0.5, i / 10.0f);
                    }
                }
                DopeSheetView sheet = new DopeSheetView(timeline);
                sheet.layout(new Rect2f(0.0f, 0.0f, 1280.0f, 720.0f));
                sheet.dispatchMouseDown(5.0f, DopeSheetView.RULER_HEIGHT + 1.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
                sheet.dispatchMouseMove(1200.0f, 300.0f);
                sheet.dispatchMouseUp(1200.0f, 300.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
                assertEquals(50, sheet.selection().size());

                float grabX = sheet.keyX(0.0);
                float y = sheet.rowY(0);
                sheet.dispatchMouseDown(grabX, y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
                long[] frames = new long[180];
                for (int i = -10; i < frames.length; i++) {
                    long start = System.nanoTime();
                    sheet.dispatchMouseMove(grabX + Math.max(0, i), y);
                    pipeline.beginFrame(1280, 720);
                    sheet.render(pipeline, fonts, null, 0.0);
                    pipeline.endFrame();
                    GL11.glFinish();
                    if (i >= 0) {
                        frames[i] = System.nanoTime() - start;
                    }
                }

                // Die erste Raute liegt sichtbar an ihrer neuen Position (ausgewählt = orange).
                pipeline.beginFrame(1280, 720);
                sheet.render(pipeline, fonts, null, 0.0);
                ByteBuffer pixel = ByteBuffer.allocateDirect(4);
                GL11.glReadPixels(Math.round(sheet.keyX(timeline.tracks().get(0).keys().get(0).time())),
                        720 - Math.round(y) - 1, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                pipeline.endFrame();
                assertTrue((pixel.get(0) & 0xff) > 200 && (pixel.get(2) & 0xff) < 120, "orange Raute erwartet");
                gl.assertNoGlError();

                Arrays.sort(frames);
                long median = frames[frames.length / 2];
                long p99 = frames[frames.length * 99 / 100];
                int cores = Runtime.getRuntime().availableProcessors();
                double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
                boolean strict = cores >= 8 && load >= 0 && load < cores * 0.5;
                System.out.println("#1233 GL-Framezeit (50 Keys, " + gl.renderer() + "): median=" + median
                        + " ns, p99=" + p99 + " ns, Grenze aktiv=" + strict + " (Load " + load + ")");
                if (strict) {
                    assertTrue(p99 < 16_666_667L, "p99-Frame " + p99 + " ns > 16,7 ms");
                }
            } finally {
                pipeline.dispose();
            }
        }
    }
}
