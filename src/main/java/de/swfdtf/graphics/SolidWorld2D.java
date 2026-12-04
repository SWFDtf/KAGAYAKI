package de.swfdtf.graphics;

/**
 * Kollisionsabfrage der 2D-Plattformer-Bausteine ({@link PlatformerMotor2D}, {@link LedgeMantleMachine2D}).
 *
 * <p>Koordinaten sind Pixel, die Y-Achse zeigt nach unten. Berührung ohne Flächenüberlappung zählt nicht als
 * Überlappung.</p>
 */
@FunctionalInterface
public interface SolidWorld2D {

    /**
     * Prüft, ob ein achsenparalleles Rechteck feste Geometrie überlappt.
     *
     * @param minX linke Kante
     * @param minY obere Kante
     * @param maxX rechte Kante
     * @param maxY untere Kante
     * @return {@code true} bei positiver Überlappung
     */
    boolean overlaps(double minX, double minY, double maxX, double maxY);
}
