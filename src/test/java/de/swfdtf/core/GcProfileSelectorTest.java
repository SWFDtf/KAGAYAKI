package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** #5525: Regeln des {@link GcProfileSelector}; die Pausenmessung liegt im Source-Set {@code gpuTest}. */
class GcProfileSelectorTest {

    private static final long GIB = 1L << 30;

    @Test
    void selectsCollectorAndHeapByDevice() {
        GcProfileSelector.Profile four = GcProfileSelector.select(4 * GIB, 4, GcProfileSelector.Target.DESKTOP, 21);
        assertEquals(GcProfileSelector.Collector.GENERATIONAL_ZGC, four.collector());
        assertEquals(1024, four.maxHeapMb());
        assertTrue(four.jvmFlags().contains("-XX:+ZGenerational"));
        assertTrue(!GcProfileSelector.select(4 * GIB, 4, GcProfileSelector.Target.DESKTOP, 25)
                .jvmFlags().contains("-XX:+ZGenerational"));
        assertEquals(GcProfileSelector.Collector.G1,
                GcProfileSelector.select(2 * GIB, 4, GcProfileSelector.Target.MOBILE, 21).collector());
        assertEquals(GcProfileSelector.Collector.SERIAL,
                GcProfileSelector.select(GIB, 4, GcProfileSelector.Target.DESKTOP, 21).collector());
        assertEquals(512,
                GcProfileSelector.select(8 * GIB, 8, GcProfileSelector.Target.MOBILE, 21).maxHeapMb());
    }
}
