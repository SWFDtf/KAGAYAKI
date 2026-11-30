package de.swfdtf.core;

/**
 * Flick-Stick-Kamerasteuerung für den rechten Stick ({@code #2430}).
 *
 * <p>Überschreitet die Auslenkung die Schwelle (Standard {@code 0,85}), dreht die Kamera sofort in Stickrichtung
 * ({@code atan2(x, y)}: oben = 0°, rechts = +90°, links = −90°, unten = 180°). Der Sprung wird über eine
 * Glättungsrampe (Standard 100 ms) mit monotoner Ease-out-Kurve verteilt, deren Summe exakt den Flick-Winkel
 * ergibt — ohne Überschwinger. Bleibt der Stick jenseits der Schwelle, wird jede Richtungsänderung stufenlos als
 * Kreisrotation übernommen. Unter der Schwelle endet die Rotationsphase; eine laufende Rampe läuft zu Ende.</p>
 */
@Deterministic
public final class FlickStickSolver {

    /** Standard-Aktivierungsschwelle der Stick-Auslenkung. */
    public static final double DEFAULT_THRESHOLD = 0.85;
    /** Standard-Dauer der Flick-Glättungsrampe in Sekunden. */
    public static final double DEFAULT_FLICK_SECONDS = 0.100;

    private static final double TIME_EPSILON = 1e-9;

    private final double threshold;
    private final double flickSeconds;
    private boolean engaged;
    private double lastStickDegrees;
    private double flickDegrees;
    private double flickApplied;
    private double flickElapsed;
    private boolean flickRunning;

    /**
     * Solver mit Standardwerten (0,85 Schwelle, 100 ms Rampe).
     */
    public FlickStickSolver() {
        this(DEFAULT_THRESHOLD, DEFAULT_FLICK_SECONDS);
    }

    /**
     * Solver mit eigenen Parametern.
     *
     * @param threshold    Auslenkungsschwelle {@code (0, 1]}
     * @param flickSeconds Rampendauer in Sekunden ({@code >= 0}; {@code 0} = Sprung in einem Frame)
     */
    public FlickStickSolver(double threshold, double flickSeconds) {
        if (!(threshold > 0.0 && threshold <= 1.0) || !(flickSeconds >= 0.0)) {
            throw new IllegalArgumentException("Ungültige Parameter: threshold=" + threshold
                    + ", flickSeconds=" + flickSeconds);
        }
        this.threshold = threshold;
        this.flickSeconds = flickSeconds;
    }

    /**
     * Verarbeitet einen Frame.
     *
     * @param stickX       rechter Stick X ({@code +1} = rechts)
     * @param stickY       rechter Stick Y ({@code +1} = oben/vorne)
     * @param deltaSeconds Frame-Dauer in Sekunden
     * @return Gier-Änderung der Kamera in Grad für diesen Frame (positiv = nach rechts)
     */
    public double update(double stickX, double stickY, double deltaSeconds) {
        double yawDelta = 0.0;
        if (DeterministicMath.hypot(stickX, stickY) >= threshold) {
            double stickDegrees = DeterministicMath.toDegrees(DeterministicMath.atan2(stickX, stickY));
            if (!engaged) {
                engaged = true;
                flickDegrees = stickDegrees;
                flickApplied = 0.0;
                flickElapsed = 0.0;
                flickRunning = true;
            } else {
                yawDelta += DeterministicMath.wrapDegrees(stickDegrees - lastStickDegrees);
            }
            lastStickDegrees = stickDegrees;
        } else {
            engaged = false;
        }
        if (flickRunning) {
            flickElapsed += Math.max(0.0, deltaSeconds);
            double target;
            if (flickElapsed >= flickSeconds - TIME_EPSILON) {
                target = flickDegrees;
                flickRunning = false;
            } else {
                double t = flickElapsed / flickSeconds;
                target = flickDegrees * (1.0 - (1.0 - t) * (1.0 - t));
            }
            yawDelta += target - flickApplied;
            flickApplied = target;
        }
        return yawDelta;
    }

    /**
     * Ob gerade eine Flick-Rampe läuft.
     *
     * @return {@code true} während der Glättungsrampe
     */
    public boolean flicking() {
        return flickRunning;
    }

    /**
     * Ob der Stick jenseits der Schwelle gehalten wird (Rotationsphase).
     *
     * @return {@code true}, wenn eingerastet
     */
    public boolean engaged() {
        return engaged;
    }

    /**
     * Setzt den Solver zurück (z. B. bei Kamerawechsel).
     */
    public void reset() {
        engaged = false;
        flickRunning = false;
        flickApplied = 0.0;
        flickElapsed = 0.0;
    }
}
