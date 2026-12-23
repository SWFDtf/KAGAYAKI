package de.swfdtf.platform;

import de.swfdtf.platform.HandheldReferenceSpecification.Display;
import de.swfdtf.platform.HandheldReferenceSpecification.GraphicsApi;
import de.swfdtf.platform.HandheldReferenceSpecification.Memory;
import de.swfdtf.platform.HandheldReferenceSpecification.Soc;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #5611}: die Referenz beschreibt SoC, Display und Speicher vollständig. Unvollständige
 * oder widersprüchliche Angaben werden beim Erzeugen abgelehnt.
 */
class HandheldReferenceSpecificationTest {

    @Test
    void draftDescribesSocDisplayAndMemoryCompletely() {
        HandheldReferenceSpecification spec = HandheldReferenceSpecification.draft();

        assertNotNull(spec.soc());
        assertNotNull(spec.display());
        assertNotNull(spec.memory());
        assertEquals("aarch64", spec.soc().architecture());
        assertEquals(4, spec.soc().cpuCores());
        assertEquals(GraphicsApi.GLES_3_0, spec.soc().graphicsApi());
        assertEquals(1280, spec.display().minWidth());
        assertEquals(720, spec.display().minHeight());
        assertEquals(1920, spec.display().referenceWidth());
        assertEquals(1080, spec.display().referenceHeight());
        assertEquals(60, spec.display().minRefreshHz());
        assertEquals(2048, spec.memory().minRamMegabytes());
        assertEquals(4096, spec.memory().minStorageMegabytes());
        assertEquals(256, spec.memory().saveCacheMegabytes());
    }

    @Test
    void socWithoutKnownArchitectureOrEnoughCoresIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Soc("ppc64", 4, GraphicsApi.GLES_3_0));
        assertThrows(IllegalArgumentException.class, () -> new Soc("aarch64", 1, GraphicsApi.GLES_3_0));
        assertThrows(NullPointerException.class, () -> new Soc("aarch64", 4, null));
    }

    @Test
    void displayWithReferenceSmallerThanMinimumIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Display(1920, 1080, 1280, 720, 60));
        assertThrows(IllegalArgumentException.class, () -> new Display(1280, 720, 1920, 1080, 0));
    }

    @Test
    void saveCacheLargerThanStorageIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Memory(2048, 100, 256));
        assertThrows(IllegalArgumentException.class, () -> new Memory(0, 4096, 256));
    }
}
