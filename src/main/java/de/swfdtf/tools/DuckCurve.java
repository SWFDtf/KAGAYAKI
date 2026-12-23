package de.swfdtf.tools;

/**
 * Ducking-Hüllkurve in dB ({@code #1343}): nach einem Voice-Trigger zum Zeitpunkt 0 senkt die Kurve die Lautstärke
 * von Musik und Ambient linear in dB auf {@code -duckDb} (Attack), hält den Wert (Hold) und hebt ihn linear wieder
 * auf 0 dB an (Release). Die Live-Hörprobe in OpenAL liegt außerhalb dieser Klasse.
 *
 * @param duckDb    Absenkung in dB als positive Zahl
 * @param attackMs  Dauer der Absenkung in Millisekunden
 * @param holdMs    Haltezeit auf der Absenkung in Millisekunden
 * @param releaseMs Dauer der Rückkehr auf 0 dB in Millisekunden
 */
public record DuckCurve(double duckDb, double attackMs, double holdMs, double releaseMs) {

    /** Prüft die Parameter. */
    public DuckCurve {
        if (duckDb < 0 || attackMs < 0 || holdMs < 0 || releaseMs < 0) {
            throw new IllegalArgumentException("Ducking-Parameter müssen ≥ 0 sein");
        }
    }

    /**
     * Pegeländerung zu einem Zeitpunkt nach dem Trigger.
     *
     * @param tMs Millisekunden seit dem Trigger
     * @return Pegeländerung in dB, zwischen {@code -duckDb} und 0; vor dem Trigger 0
     */
    public double gainDbAt(double tMs) {
        if (tMs < 0) {
            return 0.0;
        }
        if (tMs < attackMs) {
            return -duckDb * tMs / attackMs;
        }
        double afterAttack = tMs - attackMs;
        if (afterAttack < holdMs) {
            return -duckDb;
        }
        double sinceRelease = afterAttack - holdMs;
        if (sinceRelease < releaseMs) {
            return -duckDb * (1.0 - sinceRelease / releaseMs);
        }
        return 0.0;
    }
}
