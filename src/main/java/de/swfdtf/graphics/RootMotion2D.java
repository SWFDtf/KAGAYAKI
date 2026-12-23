package de.swfdtf.graphics;

/**
 * Root-Motion aus den Kurven eines dedizierten 2D-Root-Knochens ({@code #1145}) und Anwendung über einen
 * Kollisions-Slider gegen {@link SolidWorld2D}. Ergänzt den 3D-{@link RootMotionExtractor}. Kurven sind
 * stückweise linear; Zeiten dürfen die Clipdauer überschreiten (Schleife).
 */
public final class RootMotion2D {

    /**
     * Bewegungsanteil.
     *
     * @param dx Verschiebung X (relativ zur Blickrichtung 0 des Clips)
     * @param dy Verschiebung Y
     * @param rotation Drehung in rad
     */
    public record Delta(double dx, double dy, double rotation) {
    }

    /**
     * Körper als achsenparalleles Rechteck.
     *
     * @param x linke Kante
     * @param y obere Kante
     * @param width Breite
     * @param height Höhe
     */
    public record Body(double x, double y, double width, double height) {
    }

    private final double[] time;
    private final double[] px;
    private final double[] py;
    private final double[] rot;

    /**
     * Erstellt die Kurve.
     *
     * @param keys je Schlüssel {@code {t, x, y, rotation}}, t streng steigend ab 0
     * @throws IllegalArgumentException bei ungültigen Schlüsseln
     */
    public RootMotion2D(double[]... keys) {
        if (keys.length < 2 || keys[0][0] != 0) {
            throw new IllegalArgumentException("Mindestens zwei Schlüssel, der erste bei t=0");
        }
        int n = keys.length;
        time = new double[n];
        px = new double[n];
        py = new double[n];
        rot = new double[n];
        for (int i = 0; i < n; i++) {
            if (i > 0 && !(keys[i][0] > time[i - 1])) {
                throw new IllegalArgumentException("Zeiten müssen steigen");
            }
            time[i] = keys[i][0];
            px[i] = keys[i][1];
            py[i] = keys[i][2];
            rot[i] = keys[i][3];
        }
    }

    /**
     * Clipdauer.
     *
     * @return Sekunden
     */
    public double duration() {
        return time[time.length - 1];
    }

    /**
     * Bewegung zwischen zwei Zeiten.
     *
     * @param from Startzeit
     * @param to Endzeit (≥ {@code from})
     * @return Delta
     */
    public Delta extract(double from, double to) {
        return new Delta(value(px, to) - value(px, from), value(py, to) - value(py, from),
                value(rot, to) - value(rot, from));
    }

    private double value(double[] curve, double t) {
        double d = duration();
        double cycle = Math.floor(t / d);
        double local = t - cycle * d;
        int i = 1;
        while (i < time.length - 1 && time[i] < local) {
            i++;
        }
        double f = (local - time[i - 1]) / (time[i] - time[i - 1]);
        return cycle * (curve[curve.length - 1] - curve[0]) + curve[i - 1] + (curve[i] - curve[i - 1]) * f;
    }

    /**
     * Verschiebt einen Körper und gleitet an Wänden: beide Achsen getrennt, in Teilschritten unter einem Pixel,
     * der Restweg bis zum Kontakt per Bisektion.
     *
     * @param world Hindernisse
     * @param body Körper
     * @param dx Wunschweg X
     * @param dy Wunschweg Y
     * @return neuer Körper
     */
    public static Body slide(SolidWorld2D world, Body body, double dx, double dy) {
        Body b = body;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
        for (int i = 0; i < steps; i++) {
            b = axis(world, b, dx / steps, 0);
            b = axis(world, b, 0, dy / steps);
        }
        return b;
    }

    private static Body axis(SolidWorld2D world, Body b, double dx, double dy) {
        if (dx == 0 && dy == 0 || free(world, b, dx, dy)) {
            return new Body(b.x() + dx, b.y() + dy, b.width(), b.height());
        }
        double lo = 0;
        double hi = 1;
        for (int i = 0; i < 40; i++) {
            double mid = (lo + hi) / 2;
            if (free(world, b, dx * mid, dy * mid)) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return new Body(b.x() + dx * lo, b.y() + dy * lo, b.width(), b.height());
    }

    private static boolean free(SolidWorld2D world, Body b, double dx, double dy) {
        return !world.overlaps(b.x() + dx, b.y() + dy, b.x() + dx + b.width(), b.y() + dy + b.height());
    }
}
