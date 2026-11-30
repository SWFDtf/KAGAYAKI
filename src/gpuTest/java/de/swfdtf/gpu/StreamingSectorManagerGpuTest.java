package de.swfdtf.gpu;

import de.swfdtf.core.StreamingSectorManager;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL32;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1649} auf echter GPU (OpenGL 4.1): 20 Sektoren (96–160 MiB, zusammen ~2,5 GiB) werden als echte
 * GL-Puffer ({@code glBufferData}) gestreamt. Nach jedem Frame wird die Summe der {@code GL_BUFFER_SIZE} aller
 * lebenden Sektor-Puffer direkt beim Treiber abgefragt; sie überschreitet das 512-MiB-Budget bei schneller Fahrt
 * durch alle 20 Sektoren zu keinem Zeitpunkt.
 */
class StreamingSectorManagerGpuTest {

    private static final long MIB = 1024L * 1024L;
    private static final long BUDGET = 512 * MIB;

    @Test
    void fastFlightThroughTwentyGlSectorsStaysWithin512MiB() throws Exception {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            List<StreamingSectorManager.Sector> sectors = new ArrayList<>();
            SplittableRandom rnd = new SplittableRandom(20);
            for (int i = 0; i < 20; i++) {
                sectors.add(new StreamingSectorManager.Sector(i, i * 100f, 0f, (i % 3) * 20f,
                        (96 + rnd.nextInt(65)) * MIB));
            }
            Map<Integer, Integer> buffers = new HashMap<>();
            long[] maxDriverBytes = new long[1];
            int[] uploads = new int[1];
            StreamingSectorManager.SectorBackend backend = new StreamingSectorManager.SectorBackend() {
                @Override
                public Object loadCpu(StreamingSectorManager.Sector sector) throws Exception {
                    Thread.sleep(1);
                    return sector.vramBytes();
                }

                @Override
                public void upload(StreamingSectorManager.Sector sector, Object cpuData) {
                    int buf = GL15.glGenBuffers();
                    GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buf);
                    GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (Long) cpuData, GL15.GL_STATIC_DRAW);
                    buffers.put(sector.id(), buf);
                    uploads[0]++;
                    long live = driverBytes(buffers);
                    maxDriverBytes[0] = Math.max(maxDriverBytes[0], live);
                    assertTrue(live <= BUDGET, "Treiber meldet " + live / MIB + " MiB");
                }

                @Override
                public void release(StreamingSectorManager.Sector sector) {
                    GL15.glDeleteBuffers(buffers.remove(sector.id()));
                }
            };
            ExecutorService io = Executors.newFixedThreadPool(4);
            try {
                StreamingSectorManager mgr = new StreamingSectorManager(sectors, BUDGET, 260f, io, backend);
                for (float x = -100; x <= 2000; x += 25) {
                    mgr.update(x, 0f, 0f);
                    assertTrue(driverBytes(buffers) <= BUDGET);
                    Thread.sleep(1);
                }
                for (float x = 2000; x >= -100; x -= 40) {
                    mgr.update(x, 0f, 0f);
                    assertTrue(driverBytes(buffers) <= BUDGET);
                    Thread.sleep(1);
                }
                gl.assertNoGlError();
                System.out.printf("#1649 GPU: %d GL-Uploads, max. %d MiB laut GL_BUFFER_SIZE (Budget %d MiB),"
                        + " %d Entladungen%n", uploads[0], maxDriverBytes[0] / MIB, BUDGET / MIB, mgr.evictions());
                assertTrue(uploads[0] >= 20);
                assertTrue(maxDriverBytes[0] <= BUDGET);
                mgr.releaseAll();
                assertEquals(0, buffers.size());
            } finally {
                io.shutdownNow();
                assertTrue(io.awaitTermination(5, TimeUnit.SECONDS));
            }
            gl.assertNoGlError();
        }
    }

    private static long driverBytes(Map<Integer, Integer> buffers) {
        long sum = 0;
        for (int buf : buffers.values()) {
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buf);
            sum += GL32.glGetBufferParameteri64(GL15.GL_ARRAY_BUFFER, GL15.GL_BUFFER_SIZE);
        }
        return sum;
    }
}
