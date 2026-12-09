package de.swfdtf.graphics;

import de.swfdtf.graphics.RenderTargetPool.Desc;
import de.swfdtf.graphics.RenderTargetPool.Target;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1446}: Lebensdauer-Graph-Test der Speicherfreigabe nach 3 inaktiven Frames und Aliasing nicht
 * überlappender Lebensdauern.
 */
class RenderTargetPoolTest {

    private static final int W = 1920;
    private static final int H = 1080;
    private static final Set<GpuTextureFormat> DEVICE = EnumSet.of(GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16F);

    /** Zählendes Backend: erfasst jede lebende Zuteilung. */
    private static final class CountingBackend implements RenderTargetPool.Backend {
        final Map<Object, Desc> live = new IdentityHashMap<>();
        int creates;
        int destroys;

        @Override
        public Object create(Desc desc) {
            Object handle = new Object();
            live.put(handle, desc);
            creates++;
            return handle;
        }

        @Override
        public void destroy(Object handle) {
            assertTrue(live.remove(handle) != null, "doppelte oder fremde Freigabe");
            destroys++;
        }

        long liveBytes() {
            return live.values().stream().mapToLong(Desc::bytes).sum();
        }
    }

    private static final Desc HDR = new Desc(W, H, GpuTextureFormat.RGBA16F);

    @Test
    void disjointLifetimesShareOneBackingAndOverlappingOnesDoNot() {
        CountingBackend backend = new CountingBackend();
        try (RenderTargetPool pool = new RenderTargetPool(backend)) {
            pool.beginFrame();
            Target a = pool.acquire(HDR, 0, 1);
            Target b = pool.acquire(HDR, 2, 3);
            Target c = pool.acquire(HDR, 1, 2);
            Target d = pool.acquire(new Desc(W, H, GpuTextureFormat.RGBA8), 0, 5);
            assertEquals(a.backingId(), b.backingId(), "disjunkte Intervalle teilen Speicher");
            assertNotEquals(a.backingId(), c.backingId(), "[1,2] überlappt [0,1] und [2,3]");
            assertNotEquals(a.backingId(), d.backingId(), "anderes Format kann keinen Speicher teilen");
            assertEquals(3, pool.liveBackingCount());
            assertEquals(2L * HDR.bytes() + (long) W * H * 4, pool.allocatedBytes());
            assertEquals(3L * HDR.bytes() + (long) W * H * 4, pool.frameRequestedBytes());
            assertTrue(pool.allocatedBytes() < pool.frameRequestedBytes(), "Aliasing spart Speicher");
            pool.endFrame();
        }
    }

    @Test
    void renderGraphTargetsAreFullyReleasedAfterThreeInactiveFrames() {
        FrameGraph2D g = new FrameGraph2D();
        GpuTextureFormat hdr = GpuTextureFormat.RGBA16F;
        List<FrameGraph2D.ResourceHandle> transients = new ArrayList<>();
        for (String name : List.of("scene", "lit", "bright", "blurH", "blurV", "composite")) {
            transients.add(g.createTexture(name, W, H, hdr));
        }
        FrameGraph2D.ResourceHandle graded = g.createTexture("graded", W, H, GpuTextureFormat.RGBA8, hdr);
        transients.add(graded);
        FrameGraph2D.ResourceHandle back = g.importTexture("backbuffer", W, H, GpuTextureFormat.RGBA8);
        g.addPass("sprites", ctx -> { }).writes(transients.get(0));
        g.addPass("lighting", ctx -> { }).reads(transients.get(0)).writes(transients.get(1));
        g.addPass("bright", ctx -> { }).reads(transients.get(1)).writes(transients.get(2));
        g.addPass("blurH", ctx -> { }).reads(transients.get(2)).writes(transients.get(3));
        g.addPass("blurV", ctx -> { }).reads(transients.get(3)).writes(transients.get(4));
        g.addPass("composite", ctx -> { }).reads(transients.get(1)).reads(transients.get(4))
                .writes(transients.get(5));
        g.addPass("tonemap", ctx -> { }).reads(transients.get(5)).writes(graded);
        g.addPass("present", ctx -> { }).reads(graded).writes(back);
        FrameGraph2D.Compiled plan = g.compile(DEVICE);

        CountingBackend backend = new CountingBackend();
        RenderTargetPool pool = new RenderTargetPool(backend);
        assertEquals(3, pool.releaseAfterIdleFrames());

        pool.beginFrame();
        Map<FrameGraph2D.ResourceHandle, Target> targets = pool.acquire(plan, transients);
        pool.endFrame();
        assertEquals(transients.size(), targets.size());
        assertTrue(pool.liveBackingCount() <= plan.physicalTextureCount(), "Pool aliasiert mindestens wie der Graph");
        assertTrue(pool.liveBackingCount() < transients.size(), "weniger Backings als transiente Ressourcen");
        long used = pool.allocatedBytes();
        assertTrue(used > 0);
        assertEquals(used, backend.liveBytes());
        long peak = pool.peakBytes();
        assertEquals(used, peak);

        // 3 inaktive Frames: erst im dritten wird freigegeben (Lebensdauer-Graph des Backings).
        for (int inactive = 1; inactive <= 3; inactive++) {
            pool.beginFrame();
            int freed = pool.endFrame();
            if (inactive < 3) {
                assertEquals(0, freed, "nach " + inactive + " inaktivem Frame noch gehalten");
                assertEquals(used, pool.allocatedBytes());
                assertEquals(used, backend.liveBytes());
            } else {
                assertEquals((int) pool.createdCount(), freed, "alle Backings im dritten inaktiven Frame frei");
                assertEquals(0L, pool.allocatedBytes(), "vollständig freigegeben");
                assertEquals(0, pool.liveBackingCount());
                assertEquals(0L, backend.liveBytes(), "Backend hält keinen Speicher mehr");
                assertTrue(backend.live.isEmpty());
            }
        }
        assertEquals(pool.createdCount(), pool.releasedCount());
        assertEquals(backend.creates, backend.destroys);
        assertEquals(peak, pool.peakBytes(), "Spitze bleibt als Messwert erhalten");
    }

    @Test
    void onlyUnusedTargetsAreReleasedAndReuseResetsTheIdleCounter() {
        CountingBackend backend = new CountingBackend();
        RenderTargetPool pool = new RenderTargetPool(backend);
        Desc keep = new Desc(256, 256, GpuTextureFormat.RGBA8);
        Desc temp = new Desc(512, 512, GpuTextureFormat.RGBA16F);

        pool.beginFrame();
        Target kept = pool.acquire(keep, 0, 0);
        Target tmp = pool.acquire(temp, 0, 0);
        pool.endFrame();

        for (int frame = 1; frame <= 2; frame++) {
            pool.beginFrame();
            pool.acquire(keep, 0, 0);
            pool.endFrame();
            assertEquals(frame, pool.idleFrames(tmp.backingId()));
        }
        // Wiederverwendung im 3. Frame setzt den Zähler zurück: nichts wird freigegeben.
        pool.beginFrame();
        pool.acquire(keep, 0, 0);
        Target again = pool.acquire(temp, 0, 0);
        assertEquals(tmp.backingId(), again.backingId(), "Backing wird wiederverwendet statt neu angelegt");
        assertEquals(0, pool.endFrame());
        assertEquals(0, pool.idleFrames(tmp.backingId()));
        assertEquals(2, pool.liveBackingCount());

        // Jetzt 3 Frames nur mit 'keep': temp verschwindet, keep bleibt.
        for (int frame = 1; frame <= 3; frame++) {
            pool.beginFrame();
            pool.acquire(keep, 0, 0);
            int freed = pool.endFrame();
            assertEquals(frame == 3 ? 1 : 0, freed);
        }
        assertEquals(1, pool.liveBackingCount());
        assertEquals(keep.bytes(), pool.allocatedBytes());
        assertEquals(-1, pool.idleFrames(tmp.backingId()));
        assertEquals(0, pool.idleFrames(kept.backingId()));
        assertEquals(2, backend.creates);
        assertEquals(1, backend.destroys);
        pool.close();
        assertEquals(0L, pool.allocatedBytes());
        assertEquals(2, backend.destroys);
        assertTrue(backend.live.isEmpty());
    }

    @Test
    void randomizedLifetimesNeverAliasOverlappingIntervalsAndAlwaysDrainToZero() {
        Random random = new Random(1446L);
        CountingBackend backend = new CountingBackend();
        RenderTargetPool pool = new RenderTargetPool(backend);
        Desc[] descs = {new Desc(64, 64, GpuTextureFormat.RGBA8), new Desc(64, 64, GpuTextureFormat.RGBA16F),
            new Desc(128, 32, GpuTextureFormat.R32F)};
        for (int frame = 0; frame < 40; frame++) {
            pool.beginFrame();
            List<Target> granted = new ArrayList<>();
            int requests = random.nextInt(12);
            for (int i = 0; i < requests; i++) {
                int first = random.nextInt(10);
                granted.add(pool.acquire(descs[random.nextInt(descs.length)], first, first + random.nextInt(5)));
            }
            for (int i = 0; i < granted.size(); i++) {
                for (int j = i + 1; j < granted.size(); j++) {
                    Target x = granted.get(i);
                    Target y = granted.get(j);
                    boolean overlap = x.firstUse() <= y.lastUse() && y.firstUse() <= x.lastUse();
                    if (x.backingId() == y.backingId()) {
                        assertTrue(!overlap, "aliasierte Targets dürfen sich zeitlich nicht überlappen");
                        assertEquals(x.desc(), y.desc());
                    }
                }
            }
            pool.endFrame();
            assertEquals(pool.allocatedBytes(), backend.liveBytes());
        }
        for (int i = 0; i < pool.releaseAfterIdleFrames(); i++) {
            pool.beginFrame();
            pool.endFrame();
        }
        assertEquals(0L, pool.allocatedBytes());
        assertEquals(0L, backend.liveBytes());
        assertEquals(pool.createdCount(), pool.releasedCount());
    }

    @Test
    void misuseIsRejected() {
        RenderTargetPool pool = new RenderTargetPool(new CountingBackend(), 1);
        assertThrows(IllegalStateException.class, () -> pool.acquire(HDR, 0, 0));
        assertThrows(IllegalStateException.class, pool::endFrame);
        pool.beginFrame();
        assertThrows(IllegalStateException.class, pool::beginFrame);
        assertThrows(IllegalArgumentException.class, () -> pool.acquire(HDR, 3, 2));
        assertThrows(IllegalArgumentException.class, () -> new Desc(0, 4, GpuTextureFormat.RGBA8));
        assertThrows(IllegalArgumentException.class, () -> new RenderTargetPool(new CountingBackend(), 0));
        pool.close();
    }
}
