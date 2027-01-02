package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4952}: Bei 1 Schlag pro 100 ms zeigt der Trail keine eckigen Segmente.
 */
class BoneTrailRendererTest {

    @Test
    void fastSwordSwingProducesSmoothRibbonWithoutSharpCorners() {
        BoneTrailRenderer renderer = new BoneTrailRenderer(8);
        // 180°-Schlag in 100 ms über 5 Key-Samples (Radius 1.0 m)
        int keys = 5;
        for (int i = 0; i < keys; i++) {
            float t = i * (0.1f / (keys - 1));
            double angle = Math.PI * i / (keys - 1);
            float bx = 0.2f * (float) Math.cos(angle);
            float bz = 0.2f * (float) Math.sin(angle);
            float tx = 1.2f * (float) Math.cos(angle);
            float tz = 1.2f * (float) Math.sin(angle);
            renderer.addSample(t, bx, 1.0f, bz, tx, 1.0f, tz);
        }

        List<BoneTrailRenderer.RibbonSlice> ribbon = renderer.buildRibbon();
        assertTrue(ribbon.size() == (keys - 1) * 8 + 1);
        float maxTurnDeg = BoneTrailRenderer.maxTipTurnAngleDegrees(ribbon);
        // Ohne Unterteilung wäre der Winkel 45°, mit Catmull-Rom < 8°
        assertTrue(maxTurnDeg < 10.0f, "Zu scharfer Knick im Trail: " + maxTurnDeg + "°");
    }
}
