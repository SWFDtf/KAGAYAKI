package de.swfdtf.core;

import de.swfdtf.core.RenderBudgetSwitcher.PassTarget;
import de.swfdtf.core.RenderBudgetSwitcher.TargetAllocator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link RenderBudgetProfile} und {@link RenderBudgetSwitcher} ({@code #1791}). */
class RenderBudgetSwitcherTest {

    /** Zählt erzeugte und freigegebene Ziele, damit Leaks sichtbar werden. */
    private static final class CountingAllocator implements TargetAllocator {
        private final Set<Object> outstanding = new HashSet<>();
        private int created;
        private int failAfter = Integer.MAX_VALUE;

        @Override
        public Object create(String pass, int width, int height) {
            if (created >= failAfter) {
                throw new IllegalStateException("GPU-Speicher voll");
            }
            created++;
            Object handle = new Object();
            outstanding.add(handle);
            return handle;
        }

        @Override
        public void release(Object handle) {
            if (!outstanding.remove(handle)) {
                throw new IllegalStateException("Doppelte Freigabe");
            }
        }
    }

    private static List<PassTarget> passes() {
        List<PassTarget> passes = new ArrayList<>();
        passes.add(new PassTarget("hdr", 1920, 1080));
        passes.add(new PassTarget("shadow", 2048, 2048));
        return passes;
    }

    @Test
    void profilesBundleClusterVolumetricCascadeAndLodValues() {
        assertEquals(8, RenderBudgetProfile.HANDHELD.clusterTilesX());
        assertEquals(128, RenderBudgetProfile.DESKTOP_ULTRA.volumetricSamples());
        assertEquals(4, RenderBudgetProfile.DESKTOP_ULTRA.shadowCascades());
        assertEquals(1.5f, RenderBudgetProfile.HANDHELD.lodBias());
        assertEquals(48, RenderBudgetProfile.DESKTOP_ULTRA.clusterDepthSlices());
    }

    @Test
    void switchAppliesAllPassResolutionsInOneCallAndKeepsOneLiveTargetPerPass() {
        CountingAllocator allocator = new CountingAllocator();
        try (RenderBudgetSwitcher switcher = new RenderBudgetSwitcher(passes(), allocator,
                RenderBudgetProfile.LAPTOP)) {
            assertArrayEquals(new int[] {1440, 810}, switcher.sizeOf("hdr"));

            int reallocated = switcher.apply(RenderBudgetProfile.HANDHELD);
            assertEquals(2, reallocated);
            assertArrayEquals(new int[] {960, 540}, switcher.sizeOf("hdr"));
            assertArrayEquals(new int[] {1024, 1024}, switcher.sizeOf("shadow"));
            assertEquals(RenderBudgetProfile.HANDHELD, switcher.active());

            assertEquals(0, switcher.apply(RenderBudgetProfile.HANDHELD));
            assertEquals(2, allocator.outstanding.size());
        }
        assertTrue(allocator.outstanding.isEmpty());
    }

    @Test
    void repeatedSwitchingDoesNotLeakGpuTargets() {
        CountingAllocator allocator = new CountingAllocator();
        RenderBudgetProfile[] cycle = {
            RenderBudgetProfile.HANDHELD, RenderBudgetProfile.LAPTOP, RenderBudgetProfile.DESKTOP_ULTRA};
        try (RenderBudgetSwitcher switcher = new RenderBudgetSwitcher(passes(), allocator,
                RenderBudgetProfile.LAPTOP)) {
            for (int i = 0; i < 300; i++) {
                switcher.apply(cycle[i % cycle.length]);
                assertEquals(2, allocator.outstanding.size(), "live targets after switch " + i);
            }
            assertArrayEquals(new int[] {1920, 1080}, switcher.sizeOf("hdr"));
        }
        assertTrue(allocator.outstanding.isEmpty());
    }

    @Test
    void failedAllocationKeepsPreviousProfileAndReleasesPartialTargets() {
        CountingAllocator allocator = new CountingAllocator();
        RenderBudgetSwitcher switcher = new RenderBudgetSwitcher(passes(), allocator, RenderBudgetProfile.LAPTOP);
        allocator.failAfter = allocator.created + 1;

        assertThrows(IllegalStateException.class, () -> switcher.apply(RenderBudgetProfile.DESKTOP_ULTRA));
        assertEquals(RenderBudgetProfile.LAPTOP, switcher.active());
        assertArrayEquals(new int[] {1440, 810}, switcher.sizeOf("hdr"));
        assertEquals(2, allocator.outstanding.size());
        switcher.close();
        assertTrue(allocator.outstanding.isEmpty());
    }
}
