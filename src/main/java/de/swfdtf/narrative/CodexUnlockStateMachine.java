package de.swfdtf.narrative;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Progressive Wissensverwaltung je Enzyklopädie-Eintrag und Save-Slot ({@code #4233}).
 *
 * <p>Die Stufen sind geordnet ({@code LOCKED < STUB < FULL < TWIST_REVEALED}); ein Unlock-Event hebt einen Eintrag
 * höchstens an. Wiederholtes oder verspätetes Auslösen eines niedrigeren Events ist damit wirkungslos. Ein Slot wird
 * über {@link #snapshot(int)} gespeichert und über {@link #restore(int, Map)} geladen. Nicht threadsicher.</p>
 */
public final class CodexUnlockStateMachine {

    /** Wissensstufe eines Eintrags in aufsteigender Reihenfolge. */
    public enum Stage {
        /** Unbekannt. */
        LOCKED,
        /** Nur angerissen. */
        STUB,
        /** Vollständiger Artikel. */
        FULL,
        /** Inklusive Wendung der Geschichte. */
        TWIST_REVEALED
    }

    private final Map<Integer, Map<String, Stage>> slots = new HashMap<>();

    /** Erzeugt eine Zustandsmaschine ohne freigeschaltete Einträge. */
    public CodexUnlockStateMachine() {
    }

    /**
     * Verarbeitet ein Unlock-Event: hebt den Eintrag auf {@code target}, falls er darunter liegt.
     *
     * @param slot    Save-Slot ({@code ≥ 0})
     * @param entryId Eintrags-ID (nicht leer)
     * @param target  Stufe des Events
     * @return {@code true}, falls sich der Zustand geändert hat
     * @throws IllegalArgumentException bei negativem Slot oder leerer ID
     */
    public boolean unlock(int slot, String entryId, Stage target) {
        requireEntry(entryId);
        Objects.requireNonNull(target, "target");
        if (target.ordinal() <= stage(slot, entryId).ordinal()) {
            return false;
        }
        slots.computeIfAbsent(slot, s -> new HashMap<>()).put(entryId, target);
        return true;
    }

    /**
     * Liefert die Stufe eines Eintrags.
     *
     * @param slot    Save-Slot ({@code ≥ 0})
     * @param entryId Eintrags-ID
     * @return Stufe, {@link Stage#LOCKED} für unbekannte Einträge
     */
    public Stage stage(int slot, String entryId) {
        requireSlot(slot);
        requireEntry(entryId);
        return slots.getOrDefault(slot, Map.of()).getOrDefault(entryId, Stage.LOCKED);
    }

    /**
     * Liefert den speicherbaren Zustand eines Slots.
     *
     * @param slot Save-Slot ({@code ≥ 0})
     * @return unveränderliche, nach ID sortierte Abbildung Eintrags-ID → Stufenname
     */
    public Map<String, String> snapshot(int slot) {
        requireSlot(slot);
        Map<String, String> out = new TreeMap<>();
        slots.getOrDefault(slot, Map.of()).forEach((id, s) -> out.put(id, s.name()));
        return Collections.unmodifiableMap(out);
    }

    /**
     * Ersetzt den Zustand eines Slots durch einen gespeicherten Stand (Laden).
     *
     * @param slot  Save-Slot ({@code ≥ 0})
     * @param saved Ergebnis von {@link #snapshot(int)}
     * @throws IllegalArgumentException bei unbekanntem Stufennamen oder leerer ID (Slot bleibt unverändert)
     */
    public void restore(int slot, Map<String, String> saved) {
        requireSlot(slot);
        Map<String, Stage> loaded = new HashMap<>();
        saved.forEach((id, name) -> {
            requireEntry(id);
            loaded.put(id, Stage.valueOf(name));
        });
        slots.put(slot, loaded);
    }

    private static void requireSlot(int slot) {
        if (slot < 0) {
            throw new IllegalArgumentException("Slot muss ≥ 0 sein: " + slot);
        }
    }

    private static void requireEntry(String entryId) {
        Objects.requireNonNull(entryId, "entryId");
        if (entryId.isBlank()) {
            throw new IllegalArgumentException("Eintrags-ID darf nicht leer sein");
        }
    }
}
