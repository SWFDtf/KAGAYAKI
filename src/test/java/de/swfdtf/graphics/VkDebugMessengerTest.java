package de.swfdtf.graphics;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.graphics.DynamicRenderingEncoder.ImageLayout;
import de.swfdtf.graphics.VkDebugMessenger.MessageType;
import de.swfdtf.graphics.VkDebugMessenger.ObjectRef;
import de.swfdtf.graphics.VkDebugMessenger.ProblemEntry;
import de.swfdtf.graphics.VkDebugMessenger.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4631}: Eine absichtlich fehlerhafte Barrier erzeugt genau einen Problems-Eintrag mit dem Objektnamen
 * des betroffenen Images. Die Validation-Meldung stammt von der headless {@link SimulatedValidationLayer}.
 */
class VkDebugMessengerTest {

    private static final long IMAGE = 0xA11CEL;

    private EngineLogger log;
    private List<ProblemEntry> panel;
    private VkDebugMessenger messenger;
    private SimulatedValidationLayer layer;

    @BeforeEach
    void setUp() {
        log = new EngineLogger();
        log.setConsoleOutputEnabled(false);
        log.setMinimumLevel(EngineLogger.Level.DEBUG);
        panel = new ArrayList<>();
        messenger = new VkDebugMessenger(log, panel::add, Severity.WARNING);
        layer = new SimulatedValidationLayer(messenger);
        messenger.setObjectName(IMAGE, "gbuffer_albedo");
    }

    @Test
    void deliberatelyBrokenBarrierYieldsExactlyOneProblemNamingTheImage() {
        layer.cmdImageBarrier(IMAGE, ImageLayout.UNDEFINED, ImageLayout.COLOR_ATTACHMENT_OPTIMAL);
        layer.cmdImageBarrier(IMAGE, ImageLayout.COLOR_ATTACHMENT_OPTIMAL, ImageLayout.SHADER_READ_ONLY_OPTIMAL);
        assertTrue(panel.isEmpty(), "korrekte Barriers erzeugen keine Probleme");

        // absichtlich falsch: das Image liegt in SHADER_READ_ONLY, die Barrier behauptet DEPTH_ATTACHMENT
        layer.cmdImageBarrier(IMAGE, ImageLayout.DEPTH_ATTACHMENT_OPTIMAL, ImageLayout.COLOR_ATTACHMENT_OPTIMAL);

        assertEquals(1, panel.size());
        ProblemEntry entry = panel.get(0);
        assertEquals(List.of("gbuffer_albedo"), entry.objectNames());
        assertEquals(Severity.ERROR, entry.severity());
        assertEquals("VUID-VkImageMemoryBarrier-oldLayout-01197", entry.messageId());
        assertEquals(1, messenger.problems().size());
        List<EngineLogger.LogEntry> errors = log.getRecentEntries(10).stream()
                .filter(e -> e.level() == EngineLogger.Level.ERROR).toList();
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).message().contains("gbuffer_albedo"));
    }

    @Test
    void repeatedIdenticalMessageFromTheSameCallSiteOnlyCounts() {
        layer.cmdImageBarrier(IMAGE, ImageLayout.UNDEFINED, ImageLayout.COLOR_ATTACHMENT_OPTIMAL);
        for (int i = 0; i < 3; i++) {
            layer.cmdImageBarrier(IMAGE, ImageLayout.SHADER_READ_ONLY_OPTIMAL, ImageLayout.COLOR_ATTACHMENT_OPTIMAL);
        }
        assertEquals(1, panel.size(), "das Panel erhält nur den ersten Eintrag");
        assertEquals(3, messenger.problems().get(0).occurrences());
    }

    @Test
    void differentCallSitesGetDifferentCallstackHashes() {
        layer.cmdImageBarrier(IMAGE, ImageLayout.UNDEFINED, ImageLayout.COLOR_ATTACHMENT_OPTIMAL);
        layer.cmdImageBarrier(IMAGE, ImageLayout.SHADER_READ_ONLY_OPTIMAL, ImageLayout.COLOR_ATTACHMENT_OPTIMAL);
        layer.cmdImageBarrier(IMAGE, ImageLayout.UNDEFINED, ImageLayout.COLOR_ATTACHMENT_OPTIMAL);
        layer.cmdImageBarrier(IMAGE, ImageLayout.SHADER_READ_ONLY_OPTIMAL, ImageLayout.COLOR_ATTACHMENT_OPTIMAL);
        assertEquals(2, panel.size());
        assertNotEquals(panel.get(0).callstackHash(), panel.get(1).callstackHash());
    }

    @Test
    void severitiesRouteToTheLogAndOnlyWarningsAndAbovePopulateTheProblemsPanel() {
        for (Severity s : Severity.values()) {
            messenger.onMessage(new VkDebugMessenger.Message(s, MessageType.GENERAL, "ID-" + s, "text " + s,
                    List.of(new ObjectRef(VulkanObjectType.BUFFER, 0xB0FFL))), 7);
        }
        List<EngineLogger.LogEntry> entries = log.getRecentEntries(10);
        assertEquals(4, entries.size());
        assertEquals(EngineLogger.Level.DEBUG, entries.get(0).level());
        assertEquals(EngineLogger.Level.INFO, entries.get(1).level());
        assertEquals(EngineLogger.Level.WARN, entries.get(2).level());
        assertEquals(EngineLogger.Level.ERROR, entries.get(3).level());
        assertEquals(List.of(Severity.WARNING, Severity.ERROR), panel.stream().map(ProblemEntry::severity).toList());
        assertEquals(List.of("BUFFER@0xb0ff"), panel.get(0).objectNames(), "unbenannte Objekte mit Typ und Handle");
        assertEquals(7, panel.get(0).callstackHash());
    }
}
