package de.swfdtf.gameplay;

import java.util.List;

/**
 * Sicht der Skill-Handler auf den laufenden Kampf ({@code #4025}). Identisch in beiden {@link CombatMode}s, damit
 * derselbe {@link SkillAction}-Handler modusunabhängig dieselben Ergebnisse liefert.
 */
public interface CombatContext {

    /**
     * Liefert einen Teilnehmer.
     *
     * @param id ID
     * @return Teilnehmer
     */
    Combatant combatant(String id);

    /**
     * Liefert alle Teilnehmer in ID-Reihenfolge.
     *
     * @return Teilnehmer
     */
    List<Combatant> combatants();

    /**
     * Liefert den deterministischen Zufallsstrom einer Aktion; er hängt nur vom Kampf-Seed, dem Akteur und dessen
     * Aktionsindex ab, nicht vom Modus oder der globalen Reihenfolge.
     *
     * @param action Aktion
     * @return eigener Generator
     */
    SeededRandom random(CombatAction action);

    /**
     * Fügt Schaden zu und protokolliert ihn.
     *
     * @param action   auslösende Aktion
     * @param target   Ziel
     * @param amount   Schaden ({@code >= 0})
     * @param critical kritischer Treffer
     */
    void dealDamage(CombatAction action, Combatant target, long amount, boolean critical);

    /**
     * Setzt einen Statuseffekt und protokolliert ihn.
     *
     * @param action auslösende Aktion
     * @param target Ziel
     * @param status Statuseffekt
     */
    void applyStatus(CombatAction action, Combatant target, String status);
}
