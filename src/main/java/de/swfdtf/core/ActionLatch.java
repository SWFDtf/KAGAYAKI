package de.swfdtf.core;

import java.util.HashSet;
import java.util.Set;

/**
 * Unterscheidet nach einer Pause neu gedrückte von durchgehend gehaltenen Aktionen ({@code #2537}).
 * Nicht thread-sicher.
 */
public final class ActionLatch {

    private final Set<String> blocked = new HashSet<>();

    /** Erstellt eine leere Sperre. */
    public ActionLatch() {
    }

    /**
     * Beim Fortsetzen aufrufen.
     *
     * @param heldActions Aktionen, deren Taste gerade gehalten wird
     */
    public void onResume(Set<String> heldActions) {
        blocked.addAll(heldActions);
    }

    /**
     * Filtert den Zustand einer Aktion.
     *
     * @param action Aktion
     * @param held   Taste ist gedrückt
     * @return {@code true} nur, wenn die Aktion gilt
     */
    public boolean filter(String action, boolean held) {
        if (!held) {
            blocked.remove(action);
            return false;
        }
        return !blocked.contains(action);
    }
}
