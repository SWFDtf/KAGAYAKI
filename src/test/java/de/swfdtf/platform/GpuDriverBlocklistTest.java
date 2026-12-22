package de.swfdtf.platform;

import de.swfdtf.core.EngineLogger;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5527}: Eine gemeldete Mock-Treiberkennung erzwingt GLES statt Vulkan mit Logeintrag.
 */
class GpuDriverBlocklistTest {

    private static final GpuDriverBlocklist.DriverInfo MOCK_DRIVER =
            new GpuDriverBlocklist.DriverInfo("MockVendor", "Mock Renderer 9000", "1.2.3");

    private static GpuDriverBlocklist mockBlocklist() {
        return new GpuDriverBlocklist(List.of(new GpuDriverBlocklist.Entry("mockvendor", "mock renderer",
                "Mock-Treiber liefert fehlerhafte Vulkan-Synchronisation")));
    }

    @Test
    void reportedMockDriverForcesGlesInsteadOfVulkan() {
        GpuDriverBlocklist.Decision decision = mockBlocklist().resolve(MOCK_DRIVER,
                GpuDriverBlocklist.Api.VULKAN, null);

        assertEquals(GpuDriverBlocklist.Api.GLES, decision.api());
        assertTrue(decision.fellBack());
        assertTrue(decision.reason().contains("Mock-Treiber"));
    }

    @Test
    void fallbackWritesWarningToLogWithCategory() {
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);

        mockBlocklist().resolve(MOCK_DRIVER, GpuDriverBlocklist.Api.VULKAN, logger);

        boolean logged = logger.getRecentEntries(10).stream()
                .anyMatch(entry -> GpuDriverBlocklist.LOG_CATEGORY.equals(entry.category())
                        && entry.message().contains("Vulkan gesperrt")
                        && entry.message().contains("Rückfall auf GLES"));
        assertTrue(logged, "Logeintrag mit Rückfall fehlt");
    }

    @Test
    void unmatchedDriverKeepsVulkanAndWritesNoLog() {
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);
        GpuDriverBlocklist.DriverInfo other = new GpuDriverBlocklist.DriverInfo("Other", "Other GPU", "2");

        GpuDriverBlocklist.Decision decision = mockBlocklist().resolve(other, GpuDriverBlocklist.Api.VULKAN, logger);

        assertEquals(GpuDriverBlocklist.Api.VULKAN, decision.api());
        assertFalse(decision.fellBack());
        assertTrue(logger.getRecentEntries(10).isEmpty());
    }

    @Test
    void openGlRequestIsNeverRewritten() {
        GpuDriverBlocklist.Decision decision = mockBlocklist().resolve(MOCK_DRIVER,
                GpuDriverBlocklist.Api.GL, null);

        assertEquals(GpuDriverBlocklist.Api.GL, decision.api());
        assertFalse(decision.fellBack());
    }

    @Test
    void emptyBlocklistNeverFallsBack() {
        GpuDriverBlocklist.Decision decision = GpuDriverBlocklist.empty().resolve(MOCK_DRIVER,
                GpuDriverBlocklist.Api.VULKAN, null);

        assertEquals(GpuDriverBlocklist.Api.VULKAN, decision.api());
    }
}
