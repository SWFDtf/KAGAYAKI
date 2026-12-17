package de.swfdtf.ai;

/**
 * Wandsegment in der Ebene für die Navigationssteuerung ({@code #4449}).
 *
 * @param ax Startpunkt x
 * @param ay Startpunkt y
 * @param bx Endpunkt x
 * @param by Endpunkt y
 */
public record WallSegment(double ax, double ay, double bx, double by) {
}
