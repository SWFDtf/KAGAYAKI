package de.swfdtf.ai;

/**
 * Ortsanker eines NPC-Tagesplans ({@code #4441}). Die Weltpositionen legt der Aufrufer fest.
 */
public enum Anchor {

    /** Wohnort, Ruhephase und Zufluchtsort bei Alarm. */
    HOME,
    /** Arbeitsplatz. */
    WORK,
    /** Wirtshaus, Zufluchtsort bei Sturm. */
    TAVERN
}
