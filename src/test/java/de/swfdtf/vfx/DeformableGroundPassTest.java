package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1478}. */
class DeformableGroundPassTest {

    @Test
    void tracksSavedAndRestoredAcrossSaveLoad() {
        DeformableGroundPass ground = new DeformableGroundPass(40, 30);
        ground.stamp(10f, 12f, 2f, 0.8f);
        ground.drag(5f, 20f, 30f, 6f, 1.5f, 0.4f);
        byte[] saved = ground.save();
        DeformableGroundPass restored = DeformableGroundPass.load(saved);
        for (int y = 0; y < 30; y++) {
            for (int x = 0; x < 40; x++) {
                assertEquals(ground.at(x, y), restored.at(x, y), 0f, "Zelle " + x + "," + y);
            }
        }
        assertArrayEquals(saved, restored.save(), "erneutes Speichern ist byte-identisch");
        assertTrue(restored.at(10, 12) > 0.5f, "Fußabdruck bleibt erhalten");
    }

    @Test
    void depthIsClampedToUnitRange() {
        DeformableGroundPass ground = new DeformableGroundPass(8, 8);
        for (int i = 0; i < 10; i++) {
            ground.stamp(4f, 4f, 1f, 0.5f);
        }
        assertEquals(1f, ground.at(4, 4), 0f);
    }

    @Test
    void corruptDataIsRejected() {
        byte[] good = new DeformableGroundPass(4, 4).save();
        byte[] truncated = java.util.Arrays.copyOf(good, good.length - 1);
        assertThrows(IllegalArgumentException.class, () -> DeformableGroundPass.load(truncated));
    }
}
