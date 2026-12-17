package de.swfdtf.ui;

import de.swfdtf.liveops.InstalledMod;
import de.swfdtf.liveops.ModManifest;
import de.swfdtf.state.SaveSlotData;

import java.util.List;
import java.util.Objects;

/**
 * Hilfen für die Mod-Liste im Spielstand ({@code #5850}): aktive Mods in die Spielstand-Form bringen und beim Laden
 * eine Warnung mit Mod-Namen anzeigen.
 */
public final class SaveModMismatchPanel {

    /** ID des Warnungs-Widgets, damit Tests und Oberflächen es finden. */
    public static final String WARNING_ID = "save-mod-warning";

    private SaveModMismatchPanel() {
    }

    /**
     * Aktive Mods in Ladereihenfolge als Spielstand-Einträge. Fehlt ein Anzeigename, wird die ID verwendet.
     *
     * @param loadOrder aktive Mods
     * @return Einträge für {@link SaveSlotData#activeMods()}
     */
    public static List<SaveSlotData.SavedMod> activeMods(List<InstalledMod> loadOrder) {
        Objects.requireNonNull(loadOrder, "loadOrder");
        return loadOrder.stream().filter(InstalledMod::enabled).map(mod -> {
            ModManifest manifest = mod.manifest();
            ModManifest.Version v = manifest.version();
            String version = v.major() + "." + v.minor() + "." + v.patch();
            String name = manifest.name() != null ? manifest.name() : manifest.id();
            return new SaveSlotData.SavedMod(manifest.id(), version, name);
        }).toList();
    }

    /**
     * Warnungen als sichtbare Textelemente. Ohne Warnungen ist das Ergebnis leer.
     *
     * @param warnings Warnungen aus {@code SaveModCompatibility.warnings}
     * @return Container mit einem Textelement je Warnung
     */
    public static VBox panel(List<String> warnings) {
        VBox box = new VBox().setSpacing(6.0f);
        for (String warning : warnings) {
            box.addChild(new TextWidget(warning).setId(WARNING_ID));
        }
        return box;
    }
}
