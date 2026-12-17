package de.swfdtf.gameplay;

/**
 * Dispel-Kategorie eines temporären Effekts ({@code #4033}). Ein {@link BuffManager#dispel(DispelCategory)}-Aufruf
 * entfernt ausschließlich Effekte, die diese Kategorie als Tag tragen.
 */
public enum DispelCategory {
    /** Magische Effekte. */
    MAGIC,
    /** Giftige Effekte. */
    POISON,
    /** Flüche. */
    CURSE
}
