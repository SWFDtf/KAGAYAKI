package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TiltShiftDofPassTest {

    @Test
    void bandStaysSharpAndRadiusGrowsAwayFromIt() {
        TiltShiftDofPass pass = new TiltShiftDofPass(64, 64, 4);
        pass.setFocus(32, 32, 0.0, 4);
        assertEquals(0.0, pass.blurRadiusAt(10, 32), 0.0);
        assertEquals(0.0, pass.blurRadiusAt(10, 30), 0.0, "innerhalb des Bandes");
        double far = pass.blurRadiusAt(32, 0);
        assertTrue(far > 0 && far <= 4, "Radius außerhalb des Bandes: " + far);
    }

    @Test
    void focusBandMovesLiveWhenRepositioned() {
        TiltShiftDofPass pass = new TiltShiftDofPass(64, 64, 4);
        pass.setFocus(32, 32, 0.0, 2);
        assertTrue(pass.blurRadiusAt(32, 60) > 0);
        pass.setFocus(10, 10, Math.PI / 2, 2);
        assertEquals(0.0, pass.blurRadiusAt(10, 0), 0.0, "neue Fokuslinie ist senkrecht durch x=10");
        assertTrue(pass.blurRadiusAt(60, 60) > 0);
    }

    @Test
    void uniformImageIsUnchangedAndZeroSaturationGivesGray() {
        TiltShiftDofPass pass = new TiltShiftDofPass(8, 8, 2);
        int[] gray = new int[64];
        java.util.Arrays.fill(gray, 0xFF808080);
        assertArrayEquals(gray, pass.apply(gray));

        int[] red = new int[64];
        java.util.Arrays.fill(red, 0xFFFF0000);
        pass.setSaturation(0.0);
        for (int p : pass.apply(red)) {
            assertEquals(0xFF4C4C4C, p);
        }
    }

    @Test
    void invalidFocusIsRejected() {
        TiltShiftDofPass pass = new TiltShiftDofPass(8, 8, 2);
        assertThrows(IllegalArgumentException.class, () -> pass.setFocus(0, 0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> pass.setSaturation(3));
    }
}
