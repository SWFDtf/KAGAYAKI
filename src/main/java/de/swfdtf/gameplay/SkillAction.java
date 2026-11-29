package de.swfdtf.gameplay;

/** Handler eines Skills ({@code #4025}); muss sich ausschließlich über den {@link CombatContext} auswirken. */
@FunctionalInterface
public interface SkillAction {

    /**
     * Löst die Aktion auf.
     *
     * @param context Kampfkontext
     * @param action  Aktion
     */
    void resolve(CombatContext context, CombatAction action);
}
