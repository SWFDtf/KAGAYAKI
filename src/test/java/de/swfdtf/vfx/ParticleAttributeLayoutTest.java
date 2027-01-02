package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4940}: Ungenutzte Attribute werden eliminiert und belegen null Bytes.
 */
class ParticleAttributeLayoutTest {

    @Test
    void unusedAttributesAreEliminatedAndOccupyZeroBytes() {
        ParticleAttributeLayout layout = new ParticleAttributeLayout.Builder()
                .declare("position", ParticleAttributeLayout.AttributeType.VEC3, true)
                .declare("color", ParticleAttributeLayout.AttributeType.VEC4, true)
                .declare("life", ParticleAttributeLayout.AttributeType.FLOAT, true)
                .declare("unusedMatrix", ParticleAttributeLayout.AttributeType.VEC4, false)
                .declare("unusedSeed", ParticleAttributeLayout.AttributeType.INT, false)
                .build();

        // Nur aktive Attribute zählen: VEC4 (16) + VEC3 (12) + FLOAT (4) = 32 Bytes
        assertEquals(32, layout.bytesPerParticle());
        assertEquals(32L * 1000, layout.totalBufferBytes(1000));
        assertEquals(List.of("unusedMatrix", "unusedSeed"), layout.eliminatedAttributes());
        assertEquals(3, layout.activeAttributes().size());

        // Absteigend nach Feldgröße gepackt
        assertEquals("color", layout.activeAttributes().get(0).name());
        assertEquals("position", layout.activeAttributes().get(1).name());
        assertEquals("life", layout.activeAttributes().get(2).name());

        // Ungenutzte Attribute belegen exakt 0 Bytes
        assertFalse(layout.slot("unusedMatrix").active());
        assertEquals(0, layout.slot("unusedMatrix").byteSize());
        assertEquals(-1, layout.slot("unusedMatrix").arrayIndex());
        assertEquals(0L, layout.allocatedBytesFor("unusedMatrix", 10_000));
        assertEquals(0L, layout.allocatedBytesFor("unusedSeed", 10_000));

        assertTrue(layout.slot("color").active());
        assertEquals(160_000L, layout.allocatedBytesFor("color", 10_000));
    }
}
