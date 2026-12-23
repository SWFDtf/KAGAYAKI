package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link CascadeRefreshScheduler} (#1760). */
class CascadeRefreshSchedulerTest {

    /** Nahe Cascades (C1, C2) rendern in jedem Frame, damit die Reaktionszeit bei 60 Hz bleibt. */
    @Test
    void nearCascadesRenderEveryFrame() {
        CascadeRefreshScheduler plan = CascadeRefreshScheduler.standard();
        for (long f = 0; f < 1000; f++) {
            assertTrue(plan.renders(0, f) && plan.renders(1, f), "Frame " + f);
        }
    }

    /** Über 4 Frames sind es 11 statt 16 Renders, also 31,25 % weniger. Das liegt über dem Ziel von 30 %. */
    @Test
    void distantCascadesCutDrawCallsByAtLeastThirtyPercent() {
        CascadeRefreshScheduler plan = CascadeRefreshScheduler.standard();
        assertEquals(11L, plan.renderCount(4));
        assertTrue(plan.savingsRatio(4000) >= 0.30, "Einsparung: " + plan.savingsRatio(4000));
    }

    /** Im ersten Frame werden alle Cascades gerendert, damit keine leere Shadow-Map entsteht. */
    @Test
    void firstFrameRendersAllCascades() {
        CascadeRefreshScheduler plan = CascadeRefreshScheduler.standard();
        for (int c = 0; c < 4; c++) {
            assertTrue(plan.renders(c, 0), "Cascade " + c);
        }
    }

    /** Ungültige Perioden werden abgelehnt. */
    @Test
    void invalidPeriodIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CascadeRefreshScheduler(1, 0));
        assertThrows(IllegalArgumentException.class, () -> new CascadeRefreshScheduler());
    }
}
