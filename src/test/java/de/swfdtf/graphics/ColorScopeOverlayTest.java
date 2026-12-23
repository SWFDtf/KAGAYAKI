package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ColorScopeOverlayTest {

    @Test
    void pureRedFieldPeaksInRedParadeAndVectorscopeChromaPoint() {
        int[] red = new int[16];
        java.util.Arrays.fill(red, 0xFFFF0000);
        ColorScopeOverlay.Scopes scopes = ColorScopeOverlay.analyze(red);
        assertEquals(16, scopes.parade()[0][255]);
        assertEquals(16, scopes.parade()[1][0]);
        assertEquals(16, scopes.parade()[2][0]);
        assertEquals(16, scopes.vectorscope()[85][255]);
    }

    @Test
    void whiteFieldSitsAtVectorscopeCenter() {
        int[] white = new int[9];
        java.util.Arrays.fill(white, 0xFFFFFFFF);
        ColorScopeOverlay.Scopes scopes = ColorScopeOverlay.analyze(white);
        assertEquals(9, scopes.vectorscope()[128][128]);
        assertEquals(9, scopes.parade()[0][255]);
    }
}
