package de.swfdtf.graphics;

import java.util.List;

/**
 * Erkennt Fußtritt-Ereignisse genau dann, wenn ein Fußknochen die Bodenschwelle von oben nach unten unterschreitet
 * ({@code #1184}).
 *
 * <p>Pro Fuß wird der Zeitpunkt des Unterschreitens zwischen zwei Abtastwerten linear interpoliert;
 * auch die Weltkoordinate
 * des Fußes wird an diesem Zeitpunkt interpoliert. Jeder Gehzyklus mit genau einem Abwärtsdurchgang eines Fußes erzeugt
 * damit genau ein Ereignis je Fuß.
 */
public final class FootstepEventDetector {

    /** Fuß, der das Ereignis erzeugt hat. */
    public enum Foot {
        /** Linker Fuß. */
        LEFT,
        /** Rechter Fuß. */
        RIGHT
    }

    /**
     * Ein Fußtritt-Ereignis.
     *
     * @param foot Fuß
     * @param time interpolierte Zeit des Bodenkontakts
     * @param worldX interpolierte Weltkoordinate X des Fußes
     */
    public record FootstepEvent(Foot foot, double time, double worldX) {
    }

    private final double threshold;
    private boolean hasPrevious;
    private double prevTime;
    private double prevLeftHeight;
    private double prevLeftX;
    private double prevRightHeight;
    private double prevRightX;

    /**
     * Erzeugt einen Detektor mit fester Bodenschwelle.
     *
     * @param threshold Bodenschwelle der Fußhöhe
     */
    public FootstepEventDetector(double threshold) {
        this.threshold = threshold;
    }

    /**
     * Verarbeitet einen Abtastwert beider Füße und hängt entstandene Ereignisse an {@code out} an.
     *
     * @param time Zeitpunkt des Abtastwerts, streng monoton steigend
     * @param leftHeight Höhe des linken Fußknochens
     * @param leftX Weltkoordinate X des linken Fußes
     * @param rightHeight Höhe des rechten Fußknochens
     * @param rightX Weltkoordinate X des rechten Fußes
     * @param out Ziel für entstandene Ereignisse
     */
    public void sample(double time, double leftHeight, double leftX, double rightHeight, double rightX,
                       List<FootstepEvent> out) {
        if (hasPrevious) {
            detect(Foot.LEFT, prevTime, prevLeftHeight, prevLeftX, time, leftHeight, leftX, out);
            detect(Foot.RIGHT, prevTime, prevRightHeight, prevRightX, time, rightHeight, rightX, out);
        }
        hasPrevious = true;
        prevTime = time;
        prevLeftHeight = leftHeight;
        prevLeftX = leftX;
        prevRightHeight = rightHeight;
        prevRightX = rightX;
    }

    private void detect(Foot foot, double t0, double h0, double x0, double t1, double h1, double x1,
                        List<FootstepEvent> out) {
        if (h0 > threshold && h1 <= threshold) {
            double f = (threshold - h0) / (h1 - h0);
            out.add(new FootstepEvent(foot, t0 + f * (t1 - t0), x0 + f * (x1 - x0)));
        }
    }
}
