package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link BuildAssetOptimizer} (#1579, Speicherbilanz). */
class BuildAssetOptimizerTest {

    /** 4K-RGBA-Kette auf 720p: Mip-Stufen 4096 und 2048 entfallen, Reduktion über 60 %. */
    @Test
    void fourKChainShrinksByMoreThanSixtyPercentForSevenTwentyP() {
        BuildAssetOptimizer.Report report = BuildAssetOptimizer.optimize(4096, 4096, 4,
                BuildAssetOptimizer.TARGET_720P_EDGE);
        assertEquals(2, report.firstKeptLevel());
        assertEquals(89_478_484L, report.originalBytes());
        assertEquals(5_592_404L, report.optimizedBytes());
        assertTrue(report.reductionPercent() >= 60.0, "Reduktion: " + report.reductionPercent());
    }

    /** Eine Textur, die schon im Zielprofil liegt, bleibt unverändert. */
    @Test
    void textureAlreadyWithinTargetIsUnchanged() {
        BuildAssetOptimizer.Report report = BuildAssetOptimizer.optimize(640, 360, 4,
                BuildAssetOptimizer.TARGET_720P_EDGE);
        assertEquals(0, report.firstKeptLevel());
        assertEquals(report.originalBytes(), report.optimizedBytes());
        assertEquals(0.0, report.reductionPercent(), 1e-9);
    }
}
