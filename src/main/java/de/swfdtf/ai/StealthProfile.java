package de.swfdtf.ai;

/**
 * Tarnung eines Ziels ({@code #4471}): Haltung, Bewuchs und Kleidung verkürzen die Entdeckungsdistanz.
 *
 * @param crouching   geduckt
 * @param inVegetation von hohem Bewuchs verdeckt
 * @param clothing    Faktor der Tarnkleidung {@code (0, 1]}, {@code 1} = keine
 */
public record StealthProfile(boolean crouching, boolean inVegetation, double clothing) {

    /** Faktor beim Ducken. */
    public static final double CROUCH = 0.8;
    /** Faktor im hohen Gras. */
    public static final double VEGETATION = 0.5;

    /**
     * Prüft den Kleidungsfaktor.
     */
    public StealthProfile {
        if (!(clothing > 0 && clothing <= 1)) {
            throw new IllegalArgumentException("clothing factor must be in (0, 1]");
        }
    }

    /**
     * Anteil der normalen Entdeckungsdistanz.
     *
     * @return Faktor
     */
    public double visibility() {
        return (crouching ? CROUCH : 1) * (inVegetation ? VEGETATION : 1) * clothing;
    }

    /**
     * Füllt den Verdachtsbalken, wenn das Ziel nah genug ist.
     *
     * @param suspicion   bisheriger Stand {@code 0..1}
     * @param distance    Abstand zum Ziel
     * @param sightRange  normale Sichtweite
     * @param lux         Licht am Ziel
     * @param perSecond   Zuwachs je Sekunde bei vollem Licht und Abstand null
     * @param dt          Schrittweite
     * @return neuer Stand
     */
    public double accumulate(double suspicion, double distance, double sightRange, double lux, double perSecond,
                             double dt) {
        double light = LightLevel.factor(lux);
        double reach = sightRange * light * visibility();
        if (distance >= reach) {
            return suspicion;
        }
        return Math.min(1.0, suspicion + perSecond * light * (1.0 - distance / reach) * dt);
    }
}
