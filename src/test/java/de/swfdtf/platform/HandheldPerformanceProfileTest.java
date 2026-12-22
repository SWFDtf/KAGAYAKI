package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Teilprüfung für {@code #5492}: Die Profile liefern gestaffelte Sollwerte. Die gemessene Leistungsaufnahme ist
 * nicht Teil dieses Tests, da kein Energiemessgerät angebunden ist.
 */
class HandheldPerformanceProfileTest {

    @Test
    void profilesAreOrderedByFrameRateResolutionAndEffects() {
        assertTrue(HandheldPerformanceProfile.BATTERY.targetFps()
                < HandheldPerformanceProfile.PERFORMANCE.targetFps());
        assertTrue(HandheldPerformanceProfile.BATTERY.resolutionScale()
                < HandheldPerformanceProfile.BALANCED.resolutionScale());
        assertTrue(HandheldPerformanceProfile.BALANCED.resolutionScale()
                < HandheldPerformanceProfile.PERFORMANCE.resolutionScale());
        assertTrue(HandheldPerformanceProfile.BATTERY.effectLevel()
                < HandheldPerformanceProfile.PERFORMANCE.effectLevel());
    }

    @Test
    void batteryProfileExportsConfigurationKeys() {
        assertEquals(Map.of(
                "display.target_fps", "30",
                "render.resolution_scale", "0.67",
                "render.effect_level", "1"), HandheldPerformanceProfile.BATTERY.toConfig());
    }

    @Test
    void batteryProfileReducesPixelThroughputByMoreThanAQuarter() {
        double batteryPixelsPerSecond = HandheldPerformanceProfile.BATTERY.targetFps()
                * Math.pow(HandheldPerformanceProfile.BATTERY.resolutionScale(), 2);
        double performancePixelsPerSecond = HandheldPerformanceProfile.PERFORMANCE.targetFps()
                * Math.pow(HandheldPerformanceProfile.PERFORMANCE.resolutionScale(), 2);
        assertTrue(batteryPixelsPerSecond <= 0.75 * performancePixelsPerSecond);
    }
}
