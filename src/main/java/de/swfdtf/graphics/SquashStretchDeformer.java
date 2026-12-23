package de.swfdtf.graphics;

/**
 * Prozedurales, volumenwahrendes Squash-and-Stretch aus Beschleunigung, Aufprall und Absprung ({@code #1095}).
 *
 * <p>{@code xzoom * yzoom == 1.0} gilt in {@code double}-Arithmetik exakt. Impulse klingen exponentiell ab.</p>
 */
public final class SquashStretchDeformer {

    /**
     * Zoomfaktoren.
     *
     * @param xzoom horizontal
     * @param yzoom vertikal
     */
    public record Zoom(double xzoom, double yzoom) {
    }

    private final double referenceSpeed;
    private final double maxDeform;
    private final double halfLife;
    /** Logarithmische vertikale Streckung: negativ staucht, positiv streckt. */
    private double impulse;
    private double sustained;

    /**
     * Erzeugt einen Verformer.
     *
     * @param referenceSpeed Aufprallgeschwindigkeit für die volle Verformung
     * @param maxDeform      größte Verformung in {@code (0, 1)}
     * @param halfLife       Halbwertszeit des Impulses in s
     */
    public SquashStretchDeformer(double referenceSpeed, double maxDeform, double halfLife) {
        if (!(referenceSpeed > 0.0 && maxDeform > 0.0 && maxDeform < 1.0 && halfLife > 0.0)) {
            throw new IllegalArgumentException("ungültige Parameter");
        }
        this.referenceSpeed = referenceSpeed;
        this.maxDeform = maxDeform;
        this.halfLife = halfLife;
    }

    /**
     * Landung: staucht vertikal.
     *
     * @param vy Fallgeschwindigkeit beim Aufprall
     */
    public void land(double vy) {
        impulse = Math.log(1.0 - strength(vy));
    }

    /**
     * Absprung: streckt vertikal.
     *
     * @param vy Absprunggeschwindigkeit
     */
    public void takeOff(double vy) {
        impulse = -Math.log(1.0 - strength(vy));
    }

    /**
     * Lässt den Impuls abklingen und übernimmt die aktuelle Beschleunigung als anhaltende Streckung entlang der
     * dominanten Achse.
     *
     * @param ax Beschleunigung X
     * @param ay Beschleunigung Y
     * @param dt Schrittweite in s
     */
    public void update(double ax, double ay, double dt) {
        impulse *= Math.pow(0.5, dt / halfLife);
        double reference = referenceSpeed / halfLife;
        double diff = (Math.abs(ay) - Math.abs(ax)) / reference;
        sustained = Math.max(-1.0, Math.min(1.0, diff)) * maxDeform * 0.5;
    }

    /**
     * Aktuelle Zoomfaktoren.
     *
     * @return Zoom mit Produkt exakt {@code 1.0}
     */
    public Zoom zoom() {
        double y = Math.exp(impulse + sustained);
        double x = 1.0 / y;
        while (x * y != 1.0) {
            y = Math.nextUp(y);
            x = 1.0 / y;
        }
        return new Zoom(x, y);
    }

    private double strength(double speed) {
        return Math.min(1.0, Math.abs(speed) / referenceSpeed) * maxDeform;
    }
}
