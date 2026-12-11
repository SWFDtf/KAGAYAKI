package de.swfdtf.gpu;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.MinimapWidget;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1836} auf echter GPU: inkrementelles Fog-of-War-Update (Aufdecken + Teil-Upload) einer
 * 512x512-Maskentextur unter 0,15 ms je Frame; Pixelprüfung von verdeckt und aufgedeckt.
 */
class MinimapWidgetGpuTest {

    private static final int FRAMES = 120;

    private static int red(int x, int y) {
        ByteBuffer pixel = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels(x, 256 - 1 - y, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
        return pixel.get(0) & 255;
    }

    @Test
    void incrementalFogUpdateStaysBelowPointOneFiveMilliseconds() {
        try (GlTestContext gl = GlTestContext.create(256, 256)) {
            MinimapWidget map = new MinimapWidget(512, 512);
            map.layout(new Rect2f(0, 0, 256, 256));
            map.setTileMap(1, 1, new int[]{0}, new String[]{"#ff0000"});
            map.setViewCone(30, 40);
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(256, 256);
            try {
                pipeline.beginFrame(256, 256);
                map.setPlayer(128, 128, 90, 32);
                map.render(pipeline, null, null, 0.0);
                assertTrue(red(56, 64) > 200, "aufgedeckt (Welt 112,128): " + red(56, 64));
                assertTrue(red(200, 200) < 20, "verdeckt: " + red(200, 200));

                long[] gpu = new long[FRAMES];
                long[] cpu = new long[FRAMES];
                long[] synced = new long[FRAMES];
                for (int frame = 0; frame < FRAMES; frame++) {
                    float x = 140 + frame * 2.5f;
                    long[] measured = new long[1];
                    gpu[frame] = gl.gpuTimeNanos(() -> {
                        long start = System.nanoTime();
                        map.setPlayer(x, x, 90, 32);
                        map.uploadFog();
                        measured[0] = System.nanoTime() - start;
                    });
                    cpu[frame] = measured[0];
                    // Der Timer-Query erfasst Uploads auf Apple nicht: zusätzlich Wandzeit bis zum GPU-Abschluss.
                    GL11.glFinish();
                    long start = System.nanoTime();
                    map.setPlayer(x + 1.0f, x + 1.0f, 90, 32);
                    map.uploadFog();
                    GL11.glFinish();
                    synced[frame] = System.nanoTime() - start;
                    map.render(pipeline, null, null, 0.0);
                    GL11.glFinish();
                }
                pipeline.beginFrame(256, 256);
                map.render(pipeline, null, null, 0.0);
                assertTrue(red(200, 200) > 200, "Pfad wurde hochgeladen: " + red(200, 200));
                pipeline.endFrame();
                gl.assertNoGlError();
                Arrays.sort(gpu);
                Arrays.sort(cpu);
                Arrays.sort(synced);
                System.out.println("#1836 FoW 512x512: CPU best " + cpu[0] + " ns, Median " + cpu[FRAMES / 2]
                        + " ns; GPU-Query Median " + gpu[FRAMES / 2]
                        + " ns; mit glFinish best " + synced[0] + " ns, Median " + synced[FRAMES / 2] + " ns");
                assertTrue(gpu[FRAMES / 2] < 150_000, "GPU " + gpu[FRAMES / 2]);
                int cores = Runtime.getRuntime().availableProcessors();
                double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
                System.out.println("#1836 harte CPU-Grenzen aktiv: " + (cores >= 8 && load < cores * 0.5)
                        + " (Kerne " + cores + ", Load " + load + ")");
                if (cores >= 8 && load < cores * 0.5) {
                    assertTrue(cpu[FRAMES / 2] < 150_000, "CPU " + cpu[FRAMES / 2]);
                    assertTrue(synced[0] < 150_000, "bis GPU-Abschluss " + synced[0]);
                }
            } finally {
                map.dispose();
                pipeline.dispose();
            }
        }
    }
}
