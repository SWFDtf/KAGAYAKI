package de.swfdtf.gameplay;

import java.util.SortedMap;

/**
 * Unveränderlicher Eintrag im {@link TransactionLedger} ({@code #4027}).
 *
 * @param sequence    laufende Nummer (0-basiert)
 * @param kind        Art
 * @param reference   Referenz (Angebot, Loot-Tabelle, Rezept, Grund)
 * @param accepted    {@code true}, wenn gebucht; abgelehnte Versuche werden zur Prüfung ebenfalls protokolliert
 * @param detail      Ablehnungsgrund oder Zusatzinformation
 * @param walletDelta Kontostandsänderungen je Währung
 * @param itemDelta   Bestandsänderungen je Item-ID
 * @param chainHash   verketteter Hash über alle Einträge bis einschließlich diesem
 */
public record LedgerEntry(long sequence, Kind kind, String reference, boolean accepted, String detail,
                          SortedMap<String, Long> walletDelta, SortedMap<String, Long> itemDelta, long chainHash) {

    /** Art eines Eintrags. */
    public enum Kind {
        /** Gutschrift (z. B. Startkapital, Quest-Belohnung). */
        GRANT,
        /** Händlerkauf. */
        PURCHASE,
        /** Loot-Wurf. */
        LOOT,
        /** Crafting-Versuch. */
        CRAFT
    }

    /**
     * Liefert die kanonische Textform (Grundlage des Hashes).
     *
     * @return Textform
     */
    public String canonical() {
        return sequence + "|" + kind + "|" + reference + "|" + accepted + "|" + detail + "|" + walletDelta + "|"
                + itemDelta;
    }
}
