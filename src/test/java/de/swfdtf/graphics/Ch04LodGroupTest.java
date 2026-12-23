package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #1655}: LOD-Wechsel beim selben Bildschirmanteil bei jeder Auflösung. */
class Ch04LodGroupTest {

    private static double switchDistance(LodGroupSelector group, int viewportHeight) {
        Camera3D camera = new Camera3D();
        camera.setPosition(0, 0, 0);
        camera.setLookAt(0, 0, -1);
        camera.setFovDegrees(60);
        for (int i = 100; i < 100_000; i++) {
            double d = i * 0.01;
            int width = viewportHeight * 16 / 9;
            float top = camera.projectWorldPoint(new org.joml.Vector3f(0, 1, (float) -d), width, viewportHeight)[1];
            float bottom = camera.projectWorldPoint(new org.joml.Vector3f(0, -1, (float) -d), width, viewportHeight)[1];
            if (group.select(Math.abs(top - bottom) / viewportHeight) == 1) {
                return d;
            }
        }
        return -1;
    }

    @Test
    void sameScreenHeightRatioSwitchesAt720pAnd4k() {
        LodGroupSelector group = new LodGroupSelector(0.25, 0.1, 0.02);
        double hd = switchDistance(group, 720);
        double uhd = switchDistance(group, 2160);
        assertEquals(hd, uhd, 0.011);
        assertEquals(0.25, LodGroupSelector.screenHeightRatio(2, hd, 60), 1e-3);
        group.setQualityBias(2.0);
        assertEquals(2.0 * hd, switchDistance(group, 720), 0.03);
        assertEquals(-1, group.select(0.001));
        assertEquals(0, group.select(0.125));
    }
}
