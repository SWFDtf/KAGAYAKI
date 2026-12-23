package de.swfdtf.platform;

import de.swfdtf.core.EngineLogger;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5594}: Eine Mock-Modellkennung aktiviert die hinterlegte Umgehung mit Logeintrag.
 */
class QuirkRegistryTest {

    private static QuirkRegistry mockRegistry() {
        return new QuirkRegistry(List.of(new QuirkRegistry.Quirk("mockbook99", "skip-async-upload",
                "Mock-Gerät verwirft asynchrone Uploads")));
    }

    @Test
    void mockModelIdentifierActivatesWorkaround() {
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);

        Set<String> active = mockRegistry().activeWorkarounds("MockBook99,1", logger);

        assertEquals(Set.of("skip-async-upload"), active);
    }

    @Test
    void activationWritesLogEntryWithReason() {
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);

        mockRegistry().activeWorkarounds("MockBook99,1", logger);

        boolean logged = logger.getRecentEntries(10).stream()
                .anyMatch(entry -> QuirkRegistry.LOG_CATEGORY.equals(entry.category())
                        && entry.message().contains("skip-async-upload")
                        && entry.message().contains("verwirft asynchrone Uploads"));
        assertTrue(logged, "Logeintrag mit Umgehung und Grund fehlt");
    }

    @Test
    void unknownModelActivatesNothing() {
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);

        Set<String> active = mockRegistry().activeWorkarounds("OtherDevice", logger);

        assertTrue(active.isEmpty());
        assertTrue(logger.getRecentEntries(10).isEmpty());
    }

    @Test
    void invalidEntryIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new QuirkRegistry.Quirk(" ", "x", "y"));
    }
}
