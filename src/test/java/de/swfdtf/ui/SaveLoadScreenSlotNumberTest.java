package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Jede Slot-Karte zeigt den Stand ihres eigenen Slots, auch wenn davor Slots leer sind. */
class SaveLoadScreenSlotNumberTest {

    @Test
    void cardsAreMatchedBySlotNumberNotByPosition(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), """
                label start:
                    "hallo"
                """);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api);
        session.start();
        session.saveToSlot("slot_3", "drei", 0, 0, null);
        session.saveToSlot("slot_5", "fuenf", 0, 0, null);

        SaveLoadScreen screen = new SaveLoadScreen(session, null);

        assertEquals(List.of("slot_3", "slot_5"), screen.getVisibleCards().stream()
                .filter(SaveLoadScreen.SlotCardView::isOccupied)
                .map(SaveLoadScreen.SlotCardView::getSlotId)
                .toList());
        assertEquals("drei", screen.getVisibleCards().get(2).getTitleLabel().getText());
    }
}
