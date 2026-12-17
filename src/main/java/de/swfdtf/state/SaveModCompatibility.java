package de.swfdtf.state;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Vergleicht die im Spielstand gespeicherte Mod-Liste mit den aktuell aktiven Mods ({@code #5850}). Liefert
 * verständliche Warnungen mit Anzeigenamen; der Spielstand selbst wird nicht verändert. Ohne gespeicherte Mod-Liste
 * (ältere Spielstände) wird nichts geprüft.
 */
public final class SaveModCompatibility {

    private SaveModCompatibility() {
    }

    /**
     * Prüft fehlende, abweichende und zusätzlich aktive Mods.
     *
     * @param saved Mod-Liste aus dem Spielstand
     * @param active aktuell aktive Mods mit Version und Anzeigename
     * @return Warnungen in stabiler Reihenfolge (leer = kompatibel oder keine Liste gespeichert)
     */
    public static List<String> warnings(List<SaveSlotData.SavedMod> saved, List<SaveSlotData.SavedMod> active) {
        Objects.requireNonNull(saved, "saved");
        Objects.requireNonNull(active, "active");
        List<String> warnings = new ArrayList<>();
        if (saved.isEmpty()) {
            return List.of();
        }
        Map<String, SaveSlotData.SavedMod> activeById = new LinkedHashMap<>();
        for (SaveSlotData.SavedMod mod : active) {
            activeById.put(mod.id(), mod);
        }
        for (SaveSlotData.SavedMod mod : saved) {
            SaveSlotData.SavedMod current = activeById.get(mod.id());
            if (current == null) {
                warnings.add("Der Spielstand benötigt den Mod „" + mod.name() + "“ (" + mod.version()
                        + "), der nicht aktiv ist.");
            } else if (!current.version().equals(mod.version())) {
                warnings.add("Der Mod „" + mod.name() + "“ war im Spielstand Version " + mod.version()
                        + ", aktiv ist Version " + current.version() + ".");
            }
        }
        Set<String> savedIds = new HashSet<>();
        for (SaveSlotData.SavedMod mod : saved) {
            savedIds.add(mod.id());
        }
        for (SaveSlotData.SavedMod mod : active) {
            if (!savedIds.contains(mod.id())) {
                warnings.add("Der Mod „" + mod.name() + "“ ist aktiv, war beim Speichern aber nicht aktiv.");
            }
        }
        return List.copyOf(warnings);
    }
}
