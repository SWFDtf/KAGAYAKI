package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2671}: Der innere Schein deckt nur den Rand der Glyphe. */
class Chapter9InnerEdgeTest {

    @Test
    void onlyTheRimOfASolidShapeSurvives() {
        int size = 7;
        byte[] rgba = new byte[size * size * 4];
        for (int y = 1; y < 6; y++) {
            for (int x = 1; x < 6; x++) {
                rgba[(y * size + x) * 4 + 3] = (byte) 255;
            }
        }

        byte[] edge = FontAtlas.innerEdge(rgba, size, size, 1);

        assertEquals((byte) 255, edge[(1 * size + 3) * 4 + 3]);
        assertEquals(0, edge[(3 * size + 3) * 4 + 3]);
        assertEquals(0, edge[3]);
    }
}
