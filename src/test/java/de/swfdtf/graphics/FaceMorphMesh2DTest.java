package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/** Ziel {@code #1485}. */
class FaceMorphMesh2DTest {

    @Test
    void smileAndWinkOnlyMoveTheirVertexGroups() {
        float[] base = {0.1f, 0.2f, 1.3f, 2.4f, 3.5f, 4.6f, 5.7f, 6.8f};
        FaceMorphMesh2D mesh = new FaceMorphMesh2D(base);
        mesh.addTarget("smile", new int[] {1, 2}, new float[] {0f, 1f, 0f, 2f});
        mesh.addTarget("wink", new int[] {2}, new float[] {0.5f, 0f});
        assertArrayEquals(base, mesh.evaluate());
        mesh.setWeight("smile", 0.5f);
        mesh.setWeight("wink", 1f);
        assertArrayEquals(new float[] {0.1f, 0.2f, 1.3f, 2.9f, 4.0f, 5.6f, 5.7f, 6.8f}, mesh.evaluate(), 1e-6f);
        float[] out = mesh.evaluate();
        assertArrayEquals(new float[] {0.1f, 0.2f}, new float[] {out[0], out[1]}, 0f);
        assertArrayEquals(new float[] {5.7f, 6.8f}, new float[] {out[6], out[7]}, 0f);
    }
}
