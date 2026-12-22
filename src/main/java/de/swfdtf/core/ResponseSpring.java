package de.swfdtf.core;

/**
 * Unterbrechbare Feder nach Apple-Art mit den zwei Parametern <em>Dämpfung</em> und <em>Reaktionszeit</em>
 * ({@code docs/APPLE_STIL_LEITLINIE.md}, Abschnitt Bewegung).
 *
 * <p>Die Dämpfung {@code ζ} ist das Dämpfungsverhältnis (1,0 = kritisch gedämpft, kein Überschwingen; ca. 0,8 nur,
 * wenn die Geste Schwung hatte). Die Reaktionszeit {@code T} ist die Dauer einer ungedämpften Schwingung in
 * Sekunden; daraus folgen Eigenfrequenz {@code ω = 2π / T}, Steifigkeit {@code ω²} und Dämpfung {@code 2ζω}.</p>
 *
 * <p><strong>Unterbrechbarkeit:</strong> {@link #setTarget(double)} ändert nur das Ziel; Position und
 * Geschwindigkeit bleiben erhalten. Eine neue Bewegung startet daher immer vom aktuell angezeigten Wert und mit
 * der aktuellen Geschwindigkeit (Geschwindigkeitsübergabe), nie vom alten Ziel. Die Integration erfolgt in festen
 * Teilschritten von {@link #SUBSTEP_SECONDS} und ist damit bildratenunabhängig.</p>
 */
public final class ResponseSpring {

    /** Fester Integrations-Teilschritt in Sekunden (1/1000 s). */
    public static final double SUBSTEP_SECONDS = 1.0 / 1000.0;

    /** Obergrenze für einen einzelnen {@link #step(double)}-Aufruf in Sekunden (schützt vor Zeitsprüngen). */
    public static final double MAX_STEP_SECONDS = 5.0;

    private static final double REST_EPSILON = 1.0e-4;

    private final double stiffness;
    private final double damping;
    private double position;
    private double velocity;
    private double target;

    /**
     * Erzeugt eine ruhende Feder.
     *
     * @param dampingRatio    Dämpfungsverhältnis {@code ζ} (≥ 0; 1,0 = kein Überschwingen)
     * @param responseSeconds Reaktionszeit {@code T} in Sekunden ({@code > 0})
     * @param start           Startwert (zugleich Ziel)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public ResponseSpring(double dampingRatio, double responseSeconds, double start) {
        if (!(dampingRatio >= 0.0) || !Double.isFinite(dampingRatio)) {
            throw new IllegalArgumentException("dampingRatio must be finite and >= 0, got " + dampingRatio);
        }
        if (!(responseSeconds > 0.0) || !Double.isFinite(responseSeconds)) {
            throw new IllegalArgumentException("responseSeconds must be finite and > 0, got " + responseSeconds);
        }
        double omega = 2.0 * Math.PI / responseSeconds;
        this.stiffness = omega * omega;
        this.damping = 2.0 * dampingRatio * omega;
        this.position = start;
        this.target = start;
    }

    /**
     * Setzt das Ziel, ohne Position oder Geschwindigkeit zu verändern (unterbrechbar).
     *
     * @param value neues Ziel
     */
    public void setTarget(double value) {
        this.target = value;
    }

    /**
     * Liefert das aktuelle Ziel.
     *
     * @return Ziel
     */
    public double target() {
        return target;
    }

    /**
     * Liefert den aktuell angezeigten Wert.
     *
     * @return Position
     */
    public double value() {
        return position;
    }

    /**
     * Liefert die aktuelle Geschwindigkeit in Einheiten pro Sekunde.
     *
     * @return Geschwindigkeit
     */
    public double velocity() {
        return velocity;
    }

    /**
     * Übergibt eine Anfangsgeschwindigkeit (z. B. Loslass-Geschwindigkeit einer Geste).
     *
     * @param unitsPerSecond Geschwindigkeit in Einheiten pro Sekunde
     */
    public void setVelocity(double unitsPerSecond) {
        this.velocity = unitsPerSecond;
    }

    /**
     * Setzt Wert und Ziel hart auf {@code value} und die Geschwindigkeit auf 0.
     *
     * @param value neuer Wert
     */
    public void snapTo(double value) {
        this.position = value;
        this.target = value;
        this.velocity = 0.0;
    }

    /**
     * Liefert, ob die Feder am Ziel ruht.
     *
     * @return {@code true}, wenn Abstand und Geschwindigkeit nahezu 0 sind
     */
    public boolean isAtRest() {
        return Math.abs(position - target) < REST_EPSILON && Math.abs(velocity) < REST_EPSILON;
    }

    /**
     * Integriert die Feder um {@code dtSeconds} (semi-implizites Euler-Verfahren in festen Teilschritten).
     *
     * @param dtSeconds Zeitschritt in Sekunden (negative und nicht endliche Werte werden ignoriert)
     */
    public void step(double dtSeconds) {
        if (!(dtSeconds > 0.0) || !Double.isFinite(dtSeconds)) {
            return;
        }
        double remaining = Math.min(dtSeconds, MAX_STEP_SECONDS);
        while (remaining > 0.0) {
            double h = Math.min(remaining, SUBSTEP_SECONDS);
            double acceleration = -stiffness * (position - target) - damping * velocity;
            velocity += acceleration * h;
            position += velocity * h;
            remaining -= h;
        }
        if (isAtRest()) {
            position = target;
            velocity = 0.0;
        }
    }
}
