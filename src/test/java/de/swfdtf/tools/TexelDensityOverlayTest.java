package de.swfdtf.tools;

import de.swfdtf.tools.TexelDensityOverlay.DensityStatus;
import de.swfdtf.tools.TexelDensityOverlay.MeshEntry;
import de.swfdtf.tools.TexelDensityOverlay.MeshReport;
import de.swfdtf.tools.TexelDensityOverlay.OverlayReport;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4691}: {@link TexelDensityOverlay} erkennt alle Meshes, deren Lightmap-Texeldichte
 * mehr als 2x vom Zielwert abweicht, und erzeugt farbkodierte Schachbrett-Overlays.
 */
class TexelDensityOverlayTest {

    @Test
    void detectsAllMeshesDeviatingMoreThanTwoFoldFromTargetDensity() {
        double target = 32.0; // 32 Texel pro Meter -> zulässiger Bereich [16, 64] px/m.

        // 1x1 m Quad -> UV-Spanne uSpan auf 1024x1024 Lightmap ergibt exakt uSpan * 1024 Texel/Meter.
        List<MeshEntry> meshes = List.of(
                quadMesh("under_8px", 1.0f, 8.0f / 1024f, 1024),
                quadMesh("under_12px", 1.0f, 12.0f / 1024f, 1024),
                quadMesh("ok_16px", 1.0f, 16.0f / 1024f, 1024),
                quadMesh("ok_24px", 1.0f, 24.0f / 1024f, 1024),
                quadMesh("ok_32px", 1.0f, 32.0f / 1024f, 1024),
                quadMesh("ok_48px", 1.0f, 48.0f / 1024f, 1024),
                quadMesh("ok_64px", 1.0f, 64.0f / 1024f, 1024),
                quadMesh("over_70px", 1.0f, 70.0f / 1024f, 1024),
                quadMesh("over_96px", 1.0f, 96.0f / 1024f, 1024),
                quadMesh("over_160px", 1.0f, 160.0f / 1024f, 1024)
        );

        TexelDensityOverlay overlay = new TexelDensityOverlay();
        OverlayReport report = overlay.analyze(meshes, target);

        assertEquals(10, report.reports().size());
        Set<String> outlierNames = report.outliers().stream()
                .map(MeshReport::meshName)
                .collect(Collectors.toSet());
        assertEquals(
                Set.of("under_8px", "under_12px", "over_70px", "over_96px", "over_160px"),
                outlierNames,
                "Alle fünf Meshes mit > 2x Abweichung müssen als Ausreißer gemeldet werden");

        for (MeshReport r : report.reports()) {
            if (r.meshName().startsWith("under_")) {
                assertEquals(DensityStatus.UNDER_DENSE, r.status());
                assertTrue(r.isOutlier());
            } else if (r.meshName().startsWith("over_")) {
                assertEquals(DensityStatus.OVER_DENSE, r.status());
                assertTrue(r.isOutlier());
            } else {
                assertEquals(DensityStatus.OPTIMAL, r.status());
            }
        }

        // Schachbrettmuster prüfen: helle und dunkle Felder unterscheiden sich klar.
        MeshReport overReport = report.reports().get(9);
        byte[] checker = TexelDensityOverlay.renderCheckerboardRgba(overReport, 16, 16, 4);
        assertEquals(16 * 16 * 4, checker.length);
        int brightCellR = checker[0] & 0xFF;
        int darkCellR = checker[4 * 4] & 0xFF;
        assertNotEquals(brightCellR, darkCellR);
        assertTrue(brightCellR > darkCellR);
    }

    private static MeshEntry quadMesh(String name, float worldSide, float uvSpan, int atlasSize) {
        float[] pos = {
            0f, 0f, 0f,
            worldSide, 0f, 0f,
            worldSide, worldSide, 0f,
            0f, worldSide, 0f
        };
        float[] uvs = {
            0f, 0f,
            uvSpan, 0f,
            uvSpan, uvSpan,
            0f, uvSpan
        };
        int[] idx = {0, 1, 2, 0, 2, 3};
        return new MeshEntry(name, pos, uvs, idx, atlasSize, atlasSize);
    }
}
