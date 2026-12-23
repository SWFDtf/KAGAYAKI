package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1680}: Beim Wechsel der LOD-Auswahl springt die gezeichnete Höhe nicht. */
class CdlodTerrainSwitchTest {

    @Test
    void heightIsContinuousAcrossEverySelectionChangeWhileApproaching() {
        TerrainHeightmap hm = new TerrainHeightmap(129, 129, 1.0);
        for (int z = 0; z < 129; z++) {
            for (int x = 0; x < 129; x++) {
                hm.setHeight(x, z, (float) (6.0 * Math.sin(x * 0.31) * Math.cos(z * 0.27)));
            }
        }
        CdlodTerrain terrain = new CdlodTerrain(hm, 16, 4, 48.0, 0.6);
        int switches = 0;
        double previous = -40.0;
        for (double cam = -40.0; cam <= 60.0; cam += 0.5) {
            List<CdlodTerrain.SelectedNode> before = terrain.select(previous, 12.0, previous);
            if (!before.equals(terrain.select(cam, 12.0, cam))) {
                double lo = previous;
                double hi = cam;
                for (int i = 0; i < 50; i++) {
                    double mid = 0.5 * (lo + hi);
                    if (terrain.select(mid, 12.0, mid).equals(before)) {
                        lo = mid;
                    } else {
                        hi = mid;
                    }
                }
                List<CdlodTerrain.SelectedNode> after = terrain.select(hi, 12.0, hi);
                switches++;
                for (double x = 0.37; x < 128.0; x += 3.1) {
                    for (double z = 0.53; z < 128.0; z += 3.1) {
                        double a = terrain.surfaceHeight(before, hi, 12.0, hi, x, z);
                        double b = terrain.surfaceHeight(after, hi, 12.0, hi, x, z);
                        assertEquals(a, b, 1e-6, "Sprung bei x=" + x + " z=" + z + " cam=" + hi);
                    }
                }
            }
            previous = cam;
        }
        assertTrue(switches > 3, "Auswahlwechsel geprüft: " + switches);
    }
}
