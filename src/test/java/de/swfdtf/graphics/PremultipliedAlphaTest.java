package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests der Kantenausblutung und Premultiplication ({@code #5650}). */
class PremultipliedAlphaTest {

    @Test
    void bleedFillsAllTransparentTexelsWithEdgeColourAndKeepsAlpha() {
        byte[] rgba = new byte[9 * 9 * 4];
        int center = (4 * 9 + 4) * 4;
        rgba[center] = (byte) 200;
        rgba[center + 1] = 100;
        rgba[center + 2] = 50;
        rgba[center + 3] = (byte) 255;
        byte[] bled = PremultipliedAlpha.bleedEdges(9, 9, rgba);
        for (int i = 0; i < 81; i++) {
            assertEquals(200, bled[i * 4] & 0xFF);
            assertEquals(100, bled[i * 4 + 1] & 0xFF);
            assertEquals(50, bled[i * 4 + 2] & 0xFF);
            assertEquals(i * 4 == center ? 255 : 0, bled[i * 4 + 3] & 0xFF);
        }
    }

    @Test
    void convertYieldsValidPremultipliedBuffer() {
        byte[] rgba = {(byte) 200, 100, 50, 127, 9, 9, 9, 0};
        byte[] converted = PremultipliedAlpha.convert(2, 1, rgba);
        assertTrue(Texture.verifyPremultipliedBuffer(converted));
        assertEquals(100, converted[0] & 0xFF);
        assertEquals(0, converted[4] & 0xFF);
    }
}
