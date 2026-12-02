package de.swfdtf.audio;

/**
 * Mundformen nach Preston Blair ({@code #2043}).
 */
public enum Viseme {
    /** Weit offener Mund (a, ai). */
    AI,
    /** Breiter, halb offener Mund (e, i). */
    E,
    /** Gerundeter offener Mund (o). */
    O,
    /** Kleine, gespitzte Lippen (u). */
    U,
    /** Obere Zähne auf der Unterlippe (f, v). */
    FV,
    /** Zungenspitze am Gaumen (l, th). */
    L,
    /** Geschlossene Lippen (m, b, p). */
    MBP,
    /** Gespitzte Lippen, enger Spalt (w, q). */
    WQ,
    /** Sonstige Konsonanten (s, t, d, k, g, n, r, sch). */
    ETC,
    /** Ruhestellung. */
    REST
}
