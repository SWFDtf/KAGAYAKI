package de.swfdtf.xr;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #6052}: Kopfbewegung erzeugt sichtbare Parallaxe zwischen Figur und Hintergrund.
 */
class XrDepthLayerStageTest {

    private static final XrFov SYMMETRIC_FOV = new XrFov(-0.8f, 0.8f, 0.6f, -0.6f);

    @Test
    void headMovementCreatesVisibleParallaxBetweenFigureAndBackground() {
        XrDepthLayerStage stage = new XrDepthLayerStage(XrPose.IDENTITY);
        XrDepthLayer background = new XrDepthLayer("bg", 6.0f, 3.5f, 6.0f, 0.0f, 0.0f);
        XrDepthLayer figure = new XrDepthLayer("sakura", 0.9f, 1.8f, 2.0f, 0.0f, 0.0f);
        XrDepthLayer uiProp = new XrDepthLayer("lantern", 0.4f, 0.4f, 1.2f, 0.3f, 0.2f);
        stage.addLayer(figure);
        stage.addLayer(background);
        stage.addLayer(uiProp);

        List<String> order = stage.layersBackToFront().stream().map(XrDepthLayer::id).toList();
        assertEquals(List.of("bg", "sakura", "lantern"), order);

        XrView center = new XrView(XrPose.at(0.0f, 0.0f, 0.0f), SYMMETRIC_FOV);
        XrView shiftedRight = new XrView(XrPose.at(0.35f, 0.0f, 0.0f), SYMMETRIC_FOV);

        float[] fgCenter = stage.projectCenterNdc(figure, center, 0.1f, 50.0f);
        float[] bgCenter = stage.projectCenterNdc(background, center, 0.1f, 50.0f);
        assertEquals(0.0f, fgCenter[0], 1e-4f);
        assertEquals(0.0f, bgCenter[0], 1e-4f);

        float[] fgShifted = stage.projectCenterNdc(figure, shiftedRight, 0.1f, 50.0f);
        float[] bgShifted = stage.projectCenterNdc(background, shiftedRight, 0.1f, 50.0f);
        assertTrue(Math.abs(fgShifted[0]) > Math.abs(bgShifted[0]) * 2.5f,
                "Figur (2 m) muss sich deutlich stärker verschieben als Hintergrund (6 m)");

        float parallax = stage.lateralParallaxNdc(figure, background, center, shiftedRight, 0.1f, 50.0f);
        assertTrue(parallax > 0.1f, "Erwartete sichtbare Parallaxe, gemessen: " + parallax);
        assertEquals(0.0f, stage.lateralParallaxNdc(figure, background, center, center, 0.1f, 50.0f), 1e-6f);
    }

    @Test
    void rejectsInvalidLayersAndDuplicates() {
        assertThrows(IllegalArgumentException.class, () -> new XrDepthLayer("", 1f, 1f, 2f, 0f, 0f));
        assertThrows(IllegalArgumentException.class, () -> new XrDepthLayer("a", 0f, 1f, 2f, 0f, 0f));
        assertThrows(IllegalArgumentException.class, () -> new XrDepthLayer("a", 1f, 1f, -1f, 0f, 0f));
        XrDepthLayerStage stage = new XrDepthLayerStage(XrPose.IDENTITY);
        stage.addLayer(new XrDepthLayer("dup", 1f, 1f, 2f, 0f, 0f));
        assertThrows(IllegalArgumentException.class,
                () -> stage.addLayer(new XrDepthLayer("dup", 1f, 1f, 3f, 0f, 0f)));
    }
}
