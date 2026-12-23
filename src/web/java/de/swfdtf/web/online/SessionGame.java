package de.swfdtf.web.online;

import de.swfdtf.net.RollbackSession;

import java.nio.ByteBuffer;

/** Kleines deterministisches Zweispieler-Spiel für die gemeinsame Session von Desktop und Browser. */
public final class SessionGame implements RollbackSession.Game {

    private long state = 17;

    /** Erzeugt den Startzustand. */
    public SessionGame() {
    }

    /**
     * Eingabe eines Spielers in einem Tick.
     *
     * @param player Spieler
     * @param tick   Tick
     * @return Eingabe
     */
    public static int input(int player, long tick) {
        return (int) ((tick / 7 + player * 3L) % 5);
    }

    @Override
    public void advance(long tick, int[] inputs) {
        state = state * 1_000_003 + inputs[0] * 31L + inputs[1] + tick;
    }

    @Override
    public void saveState(ByteBuffer out) {
        out.putLong(state);
    }

    @Override
    public void loadState(ByteBuffer in) {
        state = in.getLong();
    }
}
