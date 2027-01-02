package de.swfdtf.tools;

import de.swfdtf.vfx.BezierCurve;
import de.swfdtf.vfx.ColorGradient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Akzeptanztest für {@code #4908}: Gespeichertes Preset bleibt nach Neustart identisch erhalten.
 */
class CurvePresetShelfTest {

    @TempDir
    Path tempDir;

    @Test
    void savedCurveAndGradientPresetsSurviveReload() throws IOException {
        CurvePresetShelf shelf = new CurvePresetShelf();
        BezierCurve fireSize = new BezierCurve(List.of(
                new BezierCurve.Segment(0.2f, 1.0f, 0.8f, 0.5f),
                new BezierCurve.Segment(0.5f, 0.3f, 0.1f, 0.0f)));
        ColorGradient fireColor = new ColorGradient(List.of(
                new ColorGradient.Stop(0f, 1f, 0.9f, 0.3f, 1f),
                new ColorGradient.Stop(0.5f, 1f, 0.3f, 0f, 0.8f),
                new ColorGradient.Stop(1f, 0.2f, 0.1f, 0.1f, 0f)));
        shelf.saveCurvePreset("fire_size", fireSize);
        shelf.saveGradientPreset("fire_color", fireColor);

        Path file = tempDir.resolve("presets/vfx_presets.json");
        shelf.save(file);

        // Neue Instanz simuliert Studio-Neustart
        CurvePresetShelf reloaded = CurvePresetShelf.load(file);
        assertEquals(Set.of("fire_size"), reloaded.curveNames());
        assertEquals(Set.of("fire_color"), reloaded.gradientNames());

        BezierCurve loadedCurve = reloaded.curvePreset("fire_size");
        ColorGradient loadedGrad = reloaded.gradientPreset("fire_color");
        assertNotNull(loadedCurve);
        assertNotNull(loadedGrad);

        for (float t : new float[] {0f, 0.25f, 0.5f, 0.75f, 1f}) {
            assertEquals(fireSize.evaluate(t), loadedCurve.evaluate(t), 1e-6f);
            float[] expected = new float[4];
            float[] actual = new float[4];
            fireColor.evaluate(t, expected, 0);
            loadedGrad.evaluate(t, actual, 0);
            for (int c = 0; c < 4; c++) {
                assertEquals(expected[c], actual[c], 1e-6f);
            }
        }
    }
}
