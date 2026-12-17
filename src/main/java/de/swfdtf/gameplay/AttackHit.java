package de.swfdtf.gameplay;

/**
 * Ein registrierter Treffer ({@code #4038}).
 *
 * @param hitId    Kennung des Angriffs
 * @param targetId getroffenes Ziel
 * @param frame    Frame des Treffers
 */
public record AttackHit(String hitId, String targetId, int frame) {
}
