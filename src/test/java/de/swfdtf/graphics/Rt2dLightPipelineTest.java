package de.swfdtf.graphics;

import de.swfdtf.graphics.Rt2dLightPipeline.Capabilities;
import de.swfdtf.graphics.Rt2dLightPipeline.LightPath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Rt2dLightPipelineTest {

    @Test
    void rayQueryPathOnlyWithVulkanAndExtension() {
        assertEquals(LightPath.RAY_QUERY, Rt2dLightPipeline.select(new Capabilities(true, true)));
        assertEquals(LightPath.RADIANCE_CASCADES, Rt2dLightPipeline.select(new Capabilities(true, false)));
        assertEquals(LightPath.RADIANCE_CASCADES, Rt2dLightPipeline.select(new Capabilities(false, true)));
    }

    @Test
    void nonRayTracingSystemFallsBackToRadianceCascadesWithoutError() {
        Rt2dLightPipeline pipeline = new Rt2dLightPipeline(new Capabilities(false, false));
        assertEquals(LightPath.RADIANCE_CASCADES, pipeline.activePath());
    }

    @Test
    void nullCapabilitiesAreRejected() {
        assertThrows(NullPointerException.class, () -> new Rt2dLightPipeline(null));
    }
}
