package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1577}. */
class FrostCreepPassTest {

    private static final int W = 64;
    private static final int H = 48;

    private static double covered(FrostCreepPass pass) {
        double sum = 0;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                sum += pass.coverage(x, y);
            }
        }
        return sum;
    }

    @Test
    void frostCreepsFromEdgesInwardAndIsMonotonicInProgress() {
        FrostCreepPass pass = new FrostCreepPass(W, H, 11);
        pass.setProgress(0f);
        assertEquals(0f, pass.coverage(W / 2, H / 2), 0f, "bei Fortschritt 0 ist die Mitte frei");
        pass.setProgress(0.2f);
        assertTrue(pass.coverage(0, 0) > pass.coverage(W / 2, H / 2), "Ränder vereisen zuerst");
        double previous = -1;
        for (float p = 0f; p <= 1.0001f; p += 0.1f) {
            pass.setProgress(Math.min(1f, p));
            double now = covered(pass);
            assertTrue(now >= previous, "Deckung darf mit dem Fortschritt nicht sinken");
            previous = now;
        }
        pass.setProgress(1f);
        assertEquals(W * H, covered(pass), 1e-3, "bei Fortschritt 1 ist alles bedeckt");
    }

    @Test
    void rejectsInvalidProgressAndCoordinates() {
        FrostCreepPass pass = new FrostCreepPass(W, H, 11);
        assertThrows(IllegalArgumentException.class, () -> pass.setProgress(1.5f));
        assertThrows(IndexOutOfBoundsException.class, () -> pass.coverage(W, 0));
    }
}
