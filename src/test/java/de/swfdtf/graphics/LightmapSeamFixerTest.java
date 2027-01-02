package de.swfdtf.graphics;

import de.swfdtf.graphics.LightmapSeamFixer.Result;
import de.swfdtf.graphics.LightmapSeamFixer.SeamEdge;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4685}: {@link LightmapSeamFixer} erkennt UV-Nahtkanten eines Testmeshes und senkt die
 * maximale relative Luminanzdifferenz über die Nahtkanten per Least-Squares-Optimierung unter 2 %.
 */
class LightmapSeamFixerTest {

    @Test
    void reducesMaxLuminanceDifferenceAcrossMeshSeamBelowTwoPercent() {
        // Testmesh: zwei aneinandergrenzende Quads (geteilt entlang Kante x = 0), die im Lightmap-Atlas
        // auf zwei getrennten UV-Charts liegen (linker Chart u in [0.0625..0.4375], rechter u in [0.5625..0.9375]).
        float[] positions = {
            // Linkes Quad (v0..v3), Nahtkante ist v1(0,0,0) - v2(0,1,0)
            -1f, 0f, 0f,
            0f, 0f, 0f,
            0f, 1f, 0f,
            -1f, 1f, 0f,
            // Rechtes Quad (v4..v7), Nahtkante ist v4(0,0,0) - v7(0,1,0)
            0f, 0f, 0f,
            1f, 0f, 0f,
            1f, 1f, 0f,
            0f, 1f, 0f
        };
        float[] uvs = {
            // Chart A: X-Texel 2..14, Y-Texel 4..28 in 32x32-Lightmap
            2.5f / 32f, 4.5f / 32f,
            13.5f / 32f, 4.5f / 32f,
            13.5f / 32f, 27.5f / 32f,
            2.5f / 32f, 27.5f / 32f,
            // Chart B: X-Texel 18..30, Y-Texel 4..28 in 32x32-Lightmap
            18.5f / 32f, 4.5f / 32f,
            29.5f / 32f, 4.5f / 32f,
            29.5f / 32f, 27.5f / 32f,
            18.5f / 32f, 27.5f / 32f
        };
        int[] indices = {
            0, 1, 2, 0, 2, 3,
            4, 5, 6, 4, 6, 7
        };

        List<SeamEdge> seams = LightmapSeamFixer.findSeamEdges(positions, uvs, indices);
        assertEquals(1, seams.size(), "genau eine geteilte 3D-Nahtkante zwischen den beiden Charts");

        int width = 32;
        int height = 32;
        float[] lightmap = new float[width * height * 3];
        for (int y = 0; y < height; y++) {
            float verticalGrad = 0.6f + 0.3f * ((float) y / (height - 1));
            for (int x = 0; x < width; x++) {
                int base = (y * width + x) * 3;
                // Chart A (links) ist deutlich heller gebacken (+30 % Sprung) als Chart B (rechts).
                float scale = x < 16 ? 1.0f : 0.70f;
                lightmap[base] = verticalGrad * scale * 1.05f;
                lightmap[base + 1] = verticalGrad * scale * 0.98f;
                lightmap[base + 2] = verticalGrad * scale * 0.85f;
            }
        }

        LightmapSeamFixer fixer = new LightmapSeamFixer();
        Result result = fixer.stitch(lightmap, width, height, seams);

        assertTrue(result.seamSampleCount() > 10);
        assertTrue(result.maxRelativeDiffBefore() > 0.25f,
                "Ausgangssprung sollte > 25 % sein, war " + result.maxRelativeDiffBefore());
        assertTrue(result.maxRelativeDiffAfter() < 0.02f,
                "Maximale Luminanzdifferenz über Nahtkante muss < 2 % sein, war " + result.maxRelativeDiffAfter());

        // Gegenprobe direkt über die statische Messmethode.
        float verified = LightmapSeamFixer.measureMaxSeamLuminanceDiff(result.stitchedRgb(), width, height, seams);
        assertEquals(result.maxRelativeDiffAfter(), verified, 1e-6f);

        // Weit von der Naht entfernte Texel bleiben nahe am Ausgangswert.
        int farIndex = (16 * width + 2) * 3;
        assertEquals(lightmap[farIndex], result.stitchedRgb()[farIndex], 0.05f);
    }
}
