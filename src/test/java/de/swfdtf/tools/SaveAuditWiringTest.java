package de.swfdtf.tools;

import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveAuditWiringTest {

    @Test
    void renamedLabelIsFlaggedInTheReleaseAudit(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("script.vjava"), "label start:\n    \"Hallo\"\n");
        SaveManager manager = new SaveManager(dir.resolve("saves"));
        manager.saveSlot("old", new SaveSlotData(null, Map.of(),
                new SaveSlotData.SavedScriptPosition("chapter_one", 0, List.of(), null, null, null, null, false,
                        List.of(), null, null, null),
                List.of(), null, List.of(), null));
        var report = new StudioReportAndQaService().evaluateReleaseReadiness(dir);
        assertFalse(report.ready());
        assertTrue(report.summary().contains("orphanedSaves=[old -> chapter_one]"), report.summary());
        assertEquals(List.of(), TimelineDeadEndDetector.orphaned(Map.of("old", "chapter_one"), Set.of("start"),
                Map.of("chapter_one", "start")));
    }
}
