package de.swfdtf.gpu;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.CodeMinimap;
import de.swfdtf.ui.FoldingCodeView;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1250} auf echter GPU: Minimap eines 100.000-Zeilen-Dokuments mit tausenden Markern, während des
 * Ziehens gerendert; GPU-Zeit und CPU-Übergabezeit je unter 0,4 ms.
 */
class CodeMinimapGpuTest {

    @Test
    void dragRenderingStaysBelowPointFourMilliseconds() {
        try (GlTestContext gl = GlTestContext.create(256, 256)) {
            FoldingCodeView editor = new FoldingCodeView();
            editor.layout(new Rect2f(0, 0, 600, 900));
            editor.setDocument(null, "label big:\n" + "    \"Zeile\"\n".repeat(99_998));
            CodeMinimap minimap = new CodeMinimap(editor);
            minimap.layout(new Rect2f(0, 0, 90, 900));
            List<CodeMinimap.Marker> markers = new ArrayList<>();
            for (int line = 1000; line < 100_000; line += 40) {
                markers.add(new CodeMinimap.Marker(line, CodeMinimap.MarkerKind.GIT_MODIFIED));
            }
            markers.add(new CodeMinimap.Marker(50_000, CodeMinimap.MarkerKind.ERROR));
            minimap.setMarkers(markers);

            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(90, 900);
            try {
                pipeline.beginFrame(90, 900);
                long bakeStart = System.nanoTime();
                minimap.render(pipeline, null, null, 0.0);
                long bakeNanos = System.nanoTime() - bakeStart;
                ByteBuffer pixel = BufferUtils.createByteBuffer(4);
                // FBO-Ursprung unten links: Dokumentzeile 50.000 liegt in Pixelzeile 449 von oben.
                GL11.glReadPixels(87, 900 - 1 - 449, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                assertEquals(0xF8, pixel.get(0) & 255, "Fehlermarker rot");
                assertEquals(0x51, pixel.get(1) & 255);

                minimap.dispatchMouseDown(20, 10, GLFW.GLFW_MOUSE_BUTTON_LEFT);
                long bestGpu = Long.MAX_VALUE;
                long bestCpu = Long.MAX_VALUE;
                for (int run = 0; run < 60; run++) {
                    float y = 10 + run * 14;
                    long[] cpu = new long[1];
                    long gpu = gl.gpuTimeNanos(() -> {
                        long start = System.nanoTime();
                        minimap.dispatchMouseMove(20, y);
                        minimap.render(pipeline, null, null, 0.0);
                        cpu[0] = System.nanoTime() - start;
                    });
                    GL11.glFinish();
                    bestGpu = Math.min(bestGpu, gpu);
                    bestCpu = Math.min(bestCpu, cpu[0]);
                }
                markers.add(new CodeMinimap.Marker(1, CodeMinimap.MarkerKind.ERROR));
                minimap.setMarkers(markers);
                long rebakeStart = System.nanoTime();
                minimap.render(pipeline, null, null, 0.0);
                System.out.println("Neu-Rastern nach Markeränderung: " + (System.nanoTime() - rebakeStart) + " ns");
                minimap.setMarkers(markers.subList(0, markers.size() - 1));
                minimap.render(pipeline, null, null, 0.0);
                pipeline.endFrame();
                gl.assertNoGlError();
                System.out.println("Minimap 100k: GPU best " + bestGpu + " ns, CPU best (Drag+Render) " + bestCpu
                        + " ns, einmaliges Rastern " + bakeNanos + " ns");
                assertEquals(3, minimap.bakeCount(), "nur Markeränderungen rastern neu, Scrollen nicht");
                assertTrue(editor.firstShownLine() > 80_000, "Drag hat gescrollt: " + editor.firstShownLine());
                assertTrue(bestGpu < 400_000, "GPU " + bestGpu);
                int cores = Runtime.getRuntime().availableProcessors();
                double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
                if (cores >= 8 && load < cores * 0.5) {
                    assertTrue(bestCpu < 400_000, "CPU " + bestCpu);
                }
            } finally {
                minimap.dispose();
                pipeline.dispose();
            }
        }
    }
}
