package de.swfdtf.gameplay;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Zentraler Action-Dispatcher der {@link CombatEngine} für beide Modi ({@code #4025}). */
public final class ActionDispatcher {

    private final Map<String, SkillAction> handlers = new TreeMap<>();

    /** Erzeugt einen leeren Dispatcher. */
    public ActionDispatcher() {
    }

    /**
     * Registriert einen Handler.
     *
     * @param skillId Skill-ID
     * @param handler Handler
     * @return dieser Dispatcher
     */
    public ActionDispatcher register(String skillId, SkillAction handler) {
        handlers.put(Objects.requireNonNull(skillId, "skillId"), Objects.requireNonNull(handler, "handler"));
        return this;
    }

    /**
     * Liefert, ob ein Handler registriert ist.
     *
     * @param skillId Skill-ID
     * @return {@code true}, wenn vorhanden
     */
    public boolean has(String skillId) {
        return handlers.containsKey(skillId);
    }

    /**
     * Leitet eine Aktion an ihren Handler weiter.
     *
     * @param context Kontext
     * @param action  Aktion
     * @throws IllegalArgumentException bei unbekanntem Skill
     */
    public void dispatch(CombatContext context, CombatAction action) {
        SkillAction handler = handlers.get(action.skillId());
        if (handler == null) {
            throw new IllegalArgumentException("Unbekannter Skill: " + action.skillId());
        }
        handler.resolve(context, action);
    }
}
