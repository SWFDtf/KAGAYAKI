package de.swfdtf.game;

/**
 * Ergebnis, auf das das Skript mit {@code $ x = await Klasse.methode()} wartet. Die Methode gibt es zurueck, die
 * Klasse erfuellt es spaeter, etwa aus {@link EveryFrame} oder {@link Draw}. Kein Thread noetig.
 *
 * @param <T> Ergebnistyp
 */
public final class Await<T> {

    private boolean done;
    private T value;

    /** Erzeugt ein offenes Ergebnis. */
    public Await() {
    }

    /**
     * Nimmt an: Ergebnis; nur der erste Aufruf zaehlt.
     *
     * @param result Ergebnis; nur der erste Aufruf zaehlt
     */
    public synchronized void complete(T result) {
        if (!done) {
            done = true;
            value = result;
        }
    }

    /**
     * Liefert: ob erfuellt.
     *
     * @return ob erfuellt
     */
    public synchronized boolean isDone() {
        return done;
    }

    /**
     * Liefert: Ergebnis oder {@code null}.
     *
     * @return Ergebnis oder {@code null}
     */
    public synchronized T value() {
        return value;
    }
}
