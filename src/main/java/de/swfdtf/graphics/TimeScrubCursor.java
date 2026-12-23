package de.swfdtf.graphics;

/**
 * Zeit-Cursor für Spline-Scrubbing (Ziel {@code #1189}).
 *
 * <p>Die Zeit wird als ganzzahliger Tick-Zähler gehalten. Objektkoordinaten sind eine reine Funktion der Zeit
 * ({@link Trajectory}) und werden nie integriert; Vorwärts- und Rückwärtsspulen verändern daher nur den Zähler.
 * Gleiche Ticks liefern bitgleiche Koordinaten, unabhängig vom Spulweg.
 */
public final class TimeScrubCursor {

    /** Zeitfunktion eines Objekts (Plattform, Projektil, Aufzug). */
    @FunctionalInterface
    public interface Trajectory {

        /**
         * Schreibt die Weltkoordinaten zur Zeit {@code t} in {@code out}.
         *
         * @param t Zeit in Sekunden
         * @param out Ziel mit mindestens zwei Elementen: {@code out[0]} = x, {@code out[1]} = y
         */
        void at(double t, double[] out);
    }

    private final int ticksPerSecond;
    private long tick;

    /**
     * Erzeugt einen Cursor bei Zeit 0.
     *
     * @param ticksPerSecond Auflösung der Zeit in Ticks pro Sekunde, muss größer als 0 sein
     * @throws IllegalArgumentException wenn {@code ticksPerSecond} nicht positiv ist
     */
    public TimeScrubCursor(int ticksPerSecond) {
        if (ticksPerSecond <= 0) {
            throw new IllegalArgumentException("ticksPerSecond muss größer als 0 sein");
        }
        this.ticksPerSecond = ticksPerSecond;
    }

    /**
     * Liefert den aktuellen Tick-Zähler.
     *
     * @return Tick-Zähler, nie negativ
     */
    public long tick() {
        return tick;
    }

    /**
     * Liefert die aktuelle Zeit in Sekunden.
     *
     * @return Zeit als {@code tick / ticksPerSecond}
     */
    public double time() {
        return tick / (double) ticksPerSecond;
    }

    /**
     * Springt auf die Zeit {@code t}, auf den nächsten Tick gerundet; negative Zeiten werden auf 0 geklemmt.
     *
     * @param t Zeit in Sekunden
     */
    public void seek(double t) {
        tick = Math.max(0L, Math.round(t * ticksPerSecond));
    }

    /**
     * Verschiebt den Cursor um ganze Ticks; negative Werte spulen zurück, das Ergebnis wird auf 0 geklemmt.
     *
     * @param deltaTicks Tick-Anzahl, Vorzeichen bestimmt die Richtung
     */
    public void step(long deltaTicks) {
        tick = Math.max(0L, tick + deltaTicks);
    }

    /**
     * Wertet die Zeitfunktion an der aktuellen Cursor-Zeit aus.
     *
     * @param trajectory Zeitfunktion des Objekts
     * @param out Ziel mit mindestens zwei Elementen
     */
    public void evaluate(Trajectory trajectory, double[] out) {
        trajectory.at(time(), out);
    }
}
