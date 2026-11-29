package de.swfdtf.gameplay;

import java.util.Objects;

/**
 * Konkrete Kampfaktion ({@code #4025}).
 *
 * @param actorId          Akteur
 * @param skillId          Skill (Schlüssel im {@link ActionDispatcher})
 * @param targetId         Ziel
 * @param actorActionIndex wievielte Aktion des Akteurs (0-basiert); bestimmt den Zufallsstrom der Aktion
 */
public record CombatAction(String actorId, String skillId, String targetId, int actorActionIndex) {

    /** Prüft die Komponenten. */
    public CombatAction {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(skillId, "skillId");
        Objects.requireNonNull(targetId, "targetId");
    }
}
