package de.swfdtf.state;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Decides which saves to clean up ({@code #2389}). Pinned slots and the newest save of each active branch are
 * never chosen.
 *
 * @param maxAutoSaves auto saves kept in total
 * @param trashLife    how long trashed saves are kept
 */
public record ConfigurableRetentionPolicy(int maxAutoSaves, Duration trashLife) {

    /**
     * What the policy needs to know about a slot.
     *
     * @param id           slot id
     * @param auto         automatic save
     * @param pinned       pinned by the player, for example an ending anchor
     * @param activeBranch branch the player can still continue, or {@code null}
     * @param savedAt      time of saving
     * @param trashedAt    time it was moved to the bin, or {@code null}
     */
    public record Slot(String id, boolean auto, boolean pinned, String activeBranch, Instant savedAt,
                       Instant trashedAt) {
    }

    /**
     * Selects the slots to delete.
     *
     * @param slots all slots
     * @param now   current time
     * @return ids to delete
     */
    public List<String> expired(List<Slot> slots, Instant now) {
        Map<String, Slot> newest = new HashMap<>();
        for (Slot slot : slots) {
            if (slot.activeBranch() != null && slot.trashedAt() == null) {
                newest.merge(slot.activeBranch(), slot, (a, b) -> b.savedAt().isAfter(a.savedAt()) ? b : a);
            }
        }
        List<String> expired = new ArrayList<>();
        int autos = 0;
        for (Slot slot : slots.stream().sorted(Comparator.comparing(Slot::savedAt).reversed()).toList()) {
            boolean protectedSlot = slot.pinned() || newest.containsValue(slot);
            boolean surplus = slot.auto() && slot.trashedAt() == null && ++autos > maxAutoSaves;
            boolean oldTrash = slot.trashedAt() != null && slot.trashedAt().plus(trashLife).isBefore(now);
            if (!protectedSlot && (surplus || oldTrash)) {
                expired.add(slot.id());
            }
        }
        return expired;
    }
}
