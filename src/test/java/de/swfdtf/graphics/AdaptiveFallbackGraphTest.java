package de.swfdtf.graphics;

import de.swfdtf.graphics.AdaptiveFallbackGraph.FailureKind;
import de.swfdtf.graphics.AdaptiveFallbackGraph.Tier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdaptiveFallbackGraphTest {

    @Test
    void shaderCompileErrorDegradesToBasicPassInTheNextFrameWithoutThrowing() {
        AdaptiveFallbackGraph graph = new AdaptiveFallbackGraph();
        assertEquals(Tier.FULL, graph.beginFrame());
        graph.reportFailure(FailureKind.SHADER_COMPILE_ERROR);
        assertEquals(Tier.FULL, graph.activeTier());
        assertEquals(Tier.BASIC_2D, graph.beginFrame());
        assertEquals(1, graph.failureCount());
    }

    @Test
    void timeoutAndMissingExtensionDegradeToReducedTier() {
        AdaptiveFallbackGraph graph = new AdaptiveFallbackGraph();
        graph.beginFrame();
        graph.reportFailure(FailureKind.GPU_TIMEOUT);
        assertEquals(Tier.REDUCED, graph.beginFrame());
        graph.reportFailure(FailureKind.MISSING_EXTENSION);
        assertEquals(Tier.REDUCED, graph.beginFrame());
    }

    @Test
    void degradationNeverUpgradesAgain() {
        AdaptiveFallbackGraph graph = new AdaptiveFallbackGraph();
        graph.beginFrame();
        graph.reportFailure(FailureKind.OUT_OF_MEMORY);
        assertEquals(Tier.BASIC_2D, graph.beginFrame());
        graph.reportFailure(FailureKind.GPU_TIMEOUT);
        assertEquals(Tier.BASIC_2D, graph.beginFrame());
        assertEquals(3, graph.frameIndex());
    }

    @Test
    void nullFailureKindIsRejected() {
        AdaptiveFallbackGraph graph = new AdaptiveFallbackGraph();
        assertThrows(NullPointerException.class, () -> graph.reportFailure(null));
    }
}
