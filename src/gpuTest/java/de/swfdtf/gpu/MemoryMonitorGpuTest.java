package de.swfdtf.gpu;

import de.swfdtf.core.VramTracker;
import de.swfdtf.graphics.Texture;
import de.swfdtf.tools.MemoryMonitor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1246}: eine echte 16-MiB-Textur erscheint im gesampelten VRAM-Zähler. */
@Timeout(30)
class MemoryMonitorGpuTest {

    private static final long SIXTEEN_MIB = 16_777_216L;

    @Test
    void sixteenMegabyteTextureShowsUpWithin500Milliseconds() throws InterruptedException {
        try (GlTestContext gl = GlTestContext.create(64, 64);
                MemoryMonitor monitor = new MemoryMonitor(VramTracker.global(), 100)) {
            byte[] pixels = new byte[(int) SIXTEEN_MIB];
            long baseline = VramTracker.global().bytes(VramTracker.Kind.TEXTURE);
            CountDownLatch seen = new CountDownLatch(1);
            AtomicLong seenAt = new AtomicLong();
            monitor.addListener(sample -> {
                if (sample.textureBytes() - baseline == SIXTEEN_MIB && seenAt.compareAndSet(0, System.nanoTime())) {
                    seen.countDown();
                }
            });
            monitor.start(100);
            long start = System.nanoTime();
            Texture texture = Texture.createFromRgba(2048, 2048, pixels, true, "monitor-16mib");
            gl.assertNoGlError();
            assertTrue(seen.await(5, TimeUnit.SECONDS), "Textur nie im Monitor erschienen");
            long latency = seenAt.get() - start;
            System.out.printf("MemoryMonitor: 16 MiB nach %.1f ms sichtbar (%s)%n", latency / 1e6, gl.renderer());
            assertTrue(latency < 500_000_000L, "Latenz " + latency + " ns");
            texture.dispose();
            assertEquals(baseline, monitor.sample().textureBytes(), "Freigabe sichtbar");
        }
    }
}
