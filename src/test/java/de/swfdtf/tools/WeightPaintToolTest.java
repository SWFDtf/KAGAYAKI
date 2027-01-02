package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4879}: nach jedem Pinselstrich, Glätten und Spiegeln summieren alle
 * Vertex-Gewichte exakt auf {@code 1.0} und überschreiten {@code maxInfluences} nicht.
 */
class WeightPaintToolTest {

    @Test
    void everyVertexSumsToOneAfterPaintSmoothAndMirror() {
        float[] pos = {
            -1.0f, 0f, 0f,
            -0.5f, 0f, 0f,
            0.5f, 0f, 0f,
            1.0f, 0f, 0f
        };
        int bones = 6;
        float[] init = new float[4 * bones];
        for (int v = 0; v < 4; v++) {
            for (int b = 0; b < bones; b++) {
                init[v * bones + b] = 1f / bones;
            }
        }

        WeightPaintTool tool = new WeightPaintTool(4, bones, 4, pos, init);
        for (int v = 0; v < 4; v++) {
            assertEquals(1f, tool.weightSum(v), 1e-5f);
            assertTrue(tool.activeInfluenceCount(v) <= 4);
        }

        tool.paintBrush(-1.0f, 0f, 0f, 0.8f, 0, 0.6f);
        for (int v = 0; v < 4; v++) {
            assertEquals(1f, tool.weightSum(v), 1e-5f);
            assertTrue(tool.activeInfluenceCount(v) <= 4);
        }

        tool.smooth(1, new int[] {0, 2}, 0.5f);
        assertEquals(1f, tool.weightSum(1), 1e-5f);
        assertTrue(tool.activeInfluenceCount(1) <= 4);

        // Bone-Spiegelzuordnung: 0 <-> 1, 2 <-> 3, 4 <-> 4, 5 <-> 5
        int[] mirror = {1, 0, 3, 2, 4, 5};
        tool.mirrorX(mirror, 0.05f);
        for (int v = 0; v < 4; v++) {
            assertEquals(1f, tool.weightSum(v), 1e-5f);
            assertTrue(tool.activeInfluenceCount(v) <= 4);
        }
        assertEquals(tool.weight(0, 0), tool.weight(3, 1), 1e-5f);
    }
}
