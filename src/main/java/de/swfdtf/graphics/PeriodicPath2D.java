package de.swfdtf.graphics;

/**
 * Periodische Bahnkurven für Boss-Muster: Orbit, Lissajous und Epizyklus ({@code #1181}).
 *
 * <p>Alle Auswertungen sind leichtgewichtige Formeln ohne Speicherzuweisung, wenn ein Ausgabefeld übergeben wird.
 * Die Grundperiode einer Lissajous-Kurve mit ganzzahligen Frequenzen {@code fx, fy} ist {@code 2π / ggT(fx, fy)}.
 */
public final class PeriodicPath2D {

    private final double[] params;
    private final Kind kind;
    private final double period;

    private enum Kind { ORBIT, LISSAJOUS, EPICYCLE }

    private PeriodicPath2D(Kind kind, double[] params, double period) {
        this.kind = kind;
        this.params = params;
        this.period = period;
    }

    /**
     * Kreisbahn {@code (r cos(ωt + φ), r sin(ωt + φ))}.
     *
     * @param radius Radius, nicht negativ
     * @param omega Winkelgeschwindigkeit, positiv
     * @param phase Startphase
     * @return Pfad
     * @throws IllegalArgumentException bei ungültigem Radius oder ungültiger Winkelgeschwindigkeit
     */
    public static PeriodicPath2D orbit(double radius, double omega, double phase) {
        if (radius < 0.0 || omega <= 0.0) {
            throw new IllegalArgumentException("Radius nicht negativ, Winkelgeschwindigkeit positiv");
        }
        return new PeriodicPath2D(Kind.ORBIT, new double[] {radius, omega, phase}, 2.0 * Math.PI / omega);
    }

    /**
     * Lissajous-Kurve {@code (ax sin(fx t + φx), ay sin(fy t + φy))} mit ganzzahligen Frequenzen.
     *
     * @param ax Amplitude X
     * @param ay Amplitude Y
     * @param fx ganzzahlige Frequenz X, positiv
     * @param fy ganzzahlige Frequenz Y, positiv
     * @param phaseX Phase X
     * @param phaseY Phase Y
     * @return Pfad mit Grundperiode {@code 2π / ggT(fx, fy)}
     * @throws IllegalArgumentException bei nicht positiven Frequenzen
     */
    public static PeriodicPath2D lissajous(double ax, double ay, int fx, int fy, double phaseX, double phaseY) {
        if (fx <= 0 || fy <= 0) {
            throw new IllegalArgumentException("Frequenzen müssen positiv sein");
        }
        double gcd = gcd(fx, fy);
        return new PeriodicPath2D(Kind.LISSAJOUS,
                new double[] {ax, ay, fx, fy, phaseX, phaseY}, 2.0 * Math.PI / gcd);
    }

    /**
     * Epizyklus {@code (R cos t + r cos(k t), R sin t + r sin(k t))} mit ganzzahligem Verhältnis {@code k}.
     *
     * @param bigRadius Radius des Grundkreises {@code R}
     * @param smallRadius Radius des Epizykels {@code r}
     * @param k ganzzahliges Frequenzverhältnis, positiv
     * @return Pfad mit Periode {@code 2π}
     * @throws IllegalArgumentException bei ungültigem Verhältnis
     */
    public static PeriodicPath2D epicycle(double bigRadius, double smallRadius, int k) {
        if (k <= 0) {
            throw new IllegalArgumentException("k muss positiv sein");
        }
        return new PeriodicPath2D(Kind.EPICYCLE, new double[] {bigRadius, smallRadius, k}, 2.0 * Math.PI);
    }

    /**
     * Berechnet den Punkt zum Zeitpunkt {@code t}.
     *
     * @param t Zeit oder Parameter
     * @param out Ziel für {@code x, y}; wird neu angelegt, wenn null
     * @return Feld mit {@code x, y}
     */
    public double[] point(double t, double[] out) {
        double[] p = out == null ? new double[2] : out;
        switch (kind) {
            case ORBIT -> {
                double r = params[0];
                double w = params[1];
                double ph = params[2];
                p[0] = r * Math.cos(w * t + ph);
                p[1] = r * Math.sin(w * t + ph);
            }
            case LISSAJOUS -> {
                p[0] = params[0] * Math.sin(params[2] * t + params[4]);
                p[1] = params[1] * Math.sin(params[3] * t + params[5]);
            }
            case EPICYCLE -> {
                double big = params[0];
                double small = params[1];
                double k = params[2];
                p[0] = big * Math.cos(t) + small * Math.cos(k * t);
                p[1] = big * Math.sin(t) + small * Math.sin(k * t);
            }
            default -> throw new IllegalStateException("Unbekannte Bahnart");
        }
        return p;
    }

    /**
     * Liefert die Grundperiode der Kurve.
     *
     * @return Grundperiode
     */
    public double period() {
        return period;
    }

    private static int gcd(int a, int b) {
        int x = a;
        int y = b;
        while (y != 0) {
            int t = x % y;
            x = y;
            y = t;
        }
        return x;
    }
}
