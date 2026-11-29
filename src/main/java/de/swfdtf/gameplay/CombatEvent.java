package de.swfdtf.gameplay;

/**
 * Protokolleintrag einer aufgelösten Wirkung ({@code #4025}).
 *
 * @param time          Runde (rundenbasiert) bzw. Tick (ATB) — modusabhängig
 * @param actorId       Akteur
 * @param skillId       Skill
 * @param targetId      Ziel
 * @param damage        verursachter Schaden ({@code 0} für reine Statuswirkungen)
 * @param critical      kritischer Treffer
 * @param targetHpAfter Lebenspunkte des Ziels danach
 * @param status        gesetzter Statuseffekt oder {@code null}
 */
public record CombatEvent(long time, String actorId, String skillId, String targetId, long damage, boolean critical,
                          long targetHpAfter, String status) {

    /**
     * Liefert eine modusunabhängige Darstellung (ohne Zeitstempel) zum Vergleich zwischen Modi.
     *
     * @return Kopie mit {@code time = 0}
     */
    public CombatEvent withoutTime() {
        return new CombatEvent(0, actorId, skillId, targetId, damage, critical, targetHpAfter, status);
    }
}
