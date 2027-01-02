package de.swfdtf.core;

/**
 * Kreditzähler für Automaten ({@code #2569}): Ein Münzimpuls erhöht den Kredit, Start ist nur mit Kredit möglich.
 */
public final class CoinCredit {

    private static final int MAX_CREDITS = 99;

    private boolean coinHeld;
    private int credits;

    /** Erzeugt den Zähler ohne Kredit. */
    public CoinCredit() {
    }

    /**
     * Wertet die Münzleitung aus; gezählt wird nur die steigende Flanke.
     *
     * @param coinDown Zustand von {@code Coin1}
     */
    public void coin(boolean coinDown) {
        if (coinDown && !coinHeld && credits < MAX_CREDITS) {
            credits++;
        }
        coinHeld = coinDown;
    }

    /**
     * Verbraucht einen Kredit für {@code Player1Start}.
     *
     * @return ob gestartet werden darf
     */
    public boolean start() {
        if (credits == 0) {
            return false;
        }
        credits--;
        return true;
    }

    /**
     * Liefert den Stand.
     *
     * @return Kredite
     */
    public int credits() {
        return credits;
    }
}
