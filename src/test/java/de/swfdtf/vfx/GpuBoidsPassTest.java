package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1548} (CPU-Referenz; der 20.000-Individuen-Zeitwert ist auf GL 4.1 offen). */
class GpuBoidsPassTest {

    @Test
    void flockAlignsAndStaysWithinBounds() {
        GpuBoidsPass flock = new GpuBoidsPass(300, 100f, 10f, 2f, 42L);
        float before = flock.polarization();
        for (int step = 0; step < 200; step++) {
            flock.step(0.05f);
        }
        float after = flock.polarization();
        assertTrue(after > 2f * before && after > 0.2f,
                "Alignment muss die Polarisation deutlich erhöhen: " + before + " -> " + after);
        assertEquals(300, flock.count());
        float[] p = new float[2];
        for (int i = 0; i < flock.count(); i++) {
            flock.position(i, p);
            assertTrue(Float.isFinite(p[0]) && Float.isFinite(p[1]), "Position muss endlich sein");
            assertTrue(p[0] >= 0f && p[0] <= 100f && p[1] >= 0f && p[1] <= 100f, "Individuum außerhalb des Bereichs");
        }
    }

    @Test
    void sameSeedGivesIdenticalFlocks() {
        GpuBoidsPass a = new GpuBoidsPass(50, 40f, 6f, 1.5f, 7L);
        GpuBoidsPass b = new GpuBoidsPass(50, 40f, 6f, 1.5f, 7L);
        for (int step = 0; step < 30; step++) {
            a.step(0.1f);
            b.step(0.1f);
        }
        float[] pa = new float[2];
        float[] pb = new float[2];
        for (int i = 0; i < 50; i++) {
            a.position(i, pa);
            b.position(i, pb);
            assertEquals(pa[0], pb[0], 0f);
            assertEquals(pa[1], pb[1], 0f);
        }
    }

    @Test
    void rejectsInvalidParameters() {
        assertThrows(IllegalArgumentException.class, () -> new GpuBoidsPass(0, 10f, 1f, 1f, 1L));
        assertThrows(IllegalArgumentException.class, () -> new GpuBoidsPass(5, 10f, 1f, 1f, 1L).step(0f));
        assertFalse(new GpuBoidsPass(5, 10f, 1f, 1f, 1L).polarization() > 1f);
    }
}
