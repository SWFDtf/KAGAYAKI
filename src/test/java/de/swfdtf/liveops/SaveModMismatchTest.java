package de.swfdtf.liveops;

import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveModCompatibility;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.ui.SaveModMismatchPanel;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mod-Liste im Spielstand ({@code #5850}): Speichern, Laden, Warnung mit Mod-Namen. */
class SaveModMismatchTest {

    @TempDir
    Path tmp;

    private static SaveSlotData slot(List<SaveSlotData.SavedMod> mods) {
        SaveSlotData.SaveMetadata meta = new SaveSlotData.SaveMetadata("slot_1", "Test", Instant.parse(
                "2026-12-01T10:00:00Z"), "start", "Hallo", 12.0, "1.0.0", 0, 0, null);
        return new SaveSlotData(meta, Map.of("gold", 3), null, List.of(), null, mods);
    }

    @Test
    void activeModsSurviveASaveManagerRoundTripWithNameAndVersion() throws IOException {
        List<SaveSlotData.SavedMod> mods = List.of(new SaveSlotData.SavedMod("alpha", "1.2.0", "Alpha Mod"));
        SaveManager saves = new SaveManager(tmp.resolve("saves"));
        saves.saveSlot("slot_1", slot(mods));

        assertEquals(mods, saves.loadSlot("slot_1").activeMods());
    }

    @Test
    void oldSavesWithoutAModListLoadWithoutWarnings() throws IOException {
        SaveManager saves = new SaveManager(tmp.resolve("saves"));
        SaveSlotData withoutMods = new SaveSlotData(slot(List.of()).metadata(), Map.of(), null, List.of());
        saves.saveSlot("slot_1", withoutMods);

        assertTrue(saves.loadSlot("slot_1").activeMods().isEmpty());
        assertEquals(List.of(), SaveModCompatibility.warnings(saves.loadSlot("slot_1").activeMods(),
                List.of(new SaveSlotData.SavedMod("alpha", "1.2.0", "Alpha Mod"))));
    }

    @Test
    void loadingASaveWithAMissingModShowsAWarningNamingTheMod() throws IOException {
        Path mods = tmp.resolve("mods");
        ModTestSupport.mod(mods, "alpha", "name = \"Alpha Mod\"\n", Map.of("assets/a.png", "a"));
        List<SaveSlotData.SavedMod> saved = SaveModMismatchPanel.activeMods(new ModLibrary(mods).loadOrder());
        assertEquals(List.of(new SaveSlotData.SavedMod("alpha", "1.0.0", "Alpha Mod")), saved);
        SaveManager saves = new SaveManager(tmp.resolve("saves"));
        saves.saveSlot("slot_1", slot(saved));

        deleteRecursively(mods.resolve("alpha"));
        List<SaveSlotData.SavedMod> active = SaveModMismatchPanel.activeMods(new ModLibrary(mods).loadOrder());
        List<String> warnings = SaveModCompatibility.warnings(saves.loadSlot("slot_1").activeMods(), active);
        assertEquals(1, warnings.size(), warnings.toString());

        Screen screen = new Screen("load_warning");
        screen.setRoot(SaveModMismatchPanel.panel(warnings));
        screen.layout(1920, 1080);
        List<UiNode> shown = screen.getRoot().getChildren().stream()
                .filter(n -> SaveModMismatchPanel.WARNING_ID.equals(n.getId())).toList();
        assertEquals(1, shown.size());
        assertTrue(shown.get(0).getBounds().width() > 0 && shown.get(0).getBounds().height() > 0);
        String text = ((TextWidget) shown.get(0)).getSourceText();
        assertTrue(text.contains("Alpha Mod") && text.contains("nicht aktiv"), text);
    }

    @Test
    void matchingModsAndVersionDifferencesAreReportedOnlyWhenTheyDiffer() {
        List<SaveSlotData.SavedMod> saved = List.of(new SaveSlotData.SavedMod("alpha", "1.0.0", "Alpha"));
        assertEquals(List.of(), SaveModCompatibility.warnings(saved, saved));

        List<String> changed = SaveModCompatibility.warnings(saved,
                List.of(new SaveSlotData.SavedMod("alpha", "2.0.0", "Alpha")));
        assertEquals(1, changed.size());
        assertTrue(changed.get(0).contains("Alpha") && changed.get(0).contains("1.0.0"), changed.get(0));

        List<String> extra = SaveModCompatibility.warnings(List.of(),
                List.of(new SaveSlotData.SavedMod("beta", "1.0.0", "Beta")));
        assertEquals(List.of(), extra);
        List<String> added = SaveModCompatibility.warnings(saved,
                List.of(new SaveSlotData.SavedMod("alpha", "1.0.0", "Alpha"),
                        new SaveSlotData.SavedMod("beta", "1.0.0", "Beta Mod")));
        assertEquals(1, added.size());
        assertTrue(added.get(0).contains("Beta Mod"), added.get(0));
    }

    private static void deleteRecursively(Path dir) throws IOException {
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }
}
