package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1591}. */
class PersistentDecalBufferTest {

    @Test
    void unloadingSectorRemovesOnlyItsDecalsAndFreesMemory() {
        PersistentDecalBuffer buffer = new PersistentDecalBuffer(64f, 8);
        assertTrue(buffer.stamp(10f, 10f, 2f, 0xFF000000));
        assertTrue(buffer.stamp(70f, 10f, 2f, 0xFF00FF00));
        assertEquals(2, buffer.decalCount());
        long keyA = PersistentDecalBuffer.sectorKey(0, 0);
        assertEquals(1, buffer.unloadSector(keyA));
        assertEquals(1, buffer.decalCount(), "nur der Decal-Bestand von Sektor A entfällt");
        assertTrue(buffer.decals(keyA).isEmpty());
        assertEquals(PersistentDecalBuffer.BYTES_PER_DECAL, buffer.memoryBytes());
    }

    @Test
    void walkingThroughManySectorsWithUnloadingKeepsMemoryBounded() {
        PersistentDecalBuffer buffer = new PersistentDecalBuffer(64f, 8);
        long peak = 0;
        for (int sx = 0; sx < 1000; sx++) {
            float x = sx * 64f + 10f;
            buffer.stamp(x, 10f, 2f, 0xFFFFFFFF);
            buffer.stamp(x, 12f, 2f, 0xFFFFFFFF);
            peak = Math.max(peak, buffer.memoryBytes());
            if (sx > 0) {
                buffer.unloadSector(PersistentDecalBuffer.sectorKey(sx - 1, 0));
            }
        }
        assertTrue(peak <= 4L * PersistentDecalBuffer.BYTES_PER_DECAL,
                "Speicher darf nicht mit besuchten Sektoren wachsen");
        assertEquals(1, buffer.loadedSectors());
        buffer.unloadSector(PersistentDecalBuffer.sectorKey(999, 0));
        assertEquals(0, buffer.memoryBytes(), "nach dem Entladen ist der Bedarf wieder null");
    }

    @Test
    void sectorCapacityDropsExtraDecalsAndRejectsInvalidRadius() {
        PersistentDecalBuffer buffer = new PersistentDecalBuffer(64f, 2);
        assertTrue(buffer.stamp(1f, 1f, 1f, 1));
        assertTrue(buffer.stamp(2f, 2f, 1f, 2));
        assertFalse(buffer.stamp(3f, 3f, 1f, 3), "Obergrenze je Sektor");
        assertThrows(IllegalArgumentException.class, () -> buffer.stamp(0f, 0f, 0f, 0));
        assertThrows(IllegalArgumentException.class, () -> new PersistentDecalBuffer(0f, 1));
    }
}
