package de.swfdtf.core;

/**
 * Auswahl durch Halbieren für Schalterbedienung ({@code #2598}): 32 Felder brauchen 5 Entscheidungen und eine
 * Bestätigung.
 */
public final class BinaryScanner {

    private final int size;
    private int low;
    private int high;
    private int activations;

    /**
     * Erzeugt die Instanz.
     *
     * @param size Anzahl der Felder, mindestens 1
     */
    public BinaryScanner(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Mindestens ein Feld");
        }
        this.size = size;
        this.high = size;
    }

    /**
     * Liefert den Anfang des markierten Bereichs.
     *
     * @return erstes Feld, ab 0
     */
    public int low() {
        return low;
    }

    /**
     * Liefert die Grenze zwischen beiden Hälften.
     *
     * @return erstes Feld der oberen Hälfte
     */
    public int middle() {
        return low + (high - low + 1) / 2;
    }

    /**
     * Wählt eine Hälfte.
     *
     * @param upper obere Hälfte
     */
    public void choose(boolean upper) {
        if (high - low > 1) {
            int middle = middle();
            low = upper ? middle : low;
            high = upper ? high : middle;
            activations++;
        }
    }

    /**
     * Bestätigt das übrig gebliebene Feld und beginnt von vorn.
     *
     * @return Feld oder {@code -1}, solange noch mehrere markiert sind
     */
    public int confirm() {
        if (high - low != 1) {
            return -1;
        }
        int selected = low;
        low = 0;
        high = size;
        activations++;
        return selected;
    }

    /**
     * Liefert die Zahl der Schalterbetätigungen.
     *
     * @return Betätigungen seit Beginn
     */
    public int activations() {
        return activations;
    }
}
