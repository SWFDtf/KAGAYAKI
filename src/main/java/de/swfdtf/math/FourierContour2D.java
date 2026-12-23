package de.swfdtf.math;

/**
 * Fourier-Epizyklen für geschlossene 2D-Konturen ({@code #1195}).
 *
 * <p>Die diskrete Fourier-Transformation der komplexen Punktfolge {@code z_k = x_k + i·y_k} liefert Koeffizienten
 * {@code c_m}; die Rekonstruktion {@code z(t) = Σ c_m · e^{i·2π·m·t}} läuft über die {@code N} Frequenzen mit dem
 * kleinsten {@code |m|} (Reihenfolge 0, 1, −1, 2, −2, …), also {@code N} rotierende Kreise.</p>
 */
public final class FourierContour2D {

    /**
     * Epizyklen: Frequenzen und komplexe Koeffizienten.
     *
     * @param freq Frequenzen {@code m}
     * @param re   Realteile der Koeffizienten
     * @param im   Imaginärteile der Koeffizienten
     */
    public record Epicycles(int[] freq, double[] re, double[] im) {
    }

    private FourierContour2D() {
    }

    /**
     * Berechnet die {@code count} Epizyklen mit kleinstem {@code |m|}.
     *
     * @param xy    Konturpunkte {@code x0, y0, …} (geschlossen, gleichmäßig in der Parametrisierung)
     * @param count Anzahl Epizyklen (positiv, höchstens Punktzahl)
     * @return Epizyklen
     * @throws IllegalArgumentException bei ungültigen Eingaben
     */
    public static Epicycles compute(double[] xy, int count) {
        int n = xy.length / 2;
        if (xy.length % 2 != 0 || n == 0 || count < 1 || count > n) {
            throw new IllegalArgumentException("invalid contour or epicycle count");
        }
        int[] freq = new int[count];
        double[] re = new double[count];
        double[] im = new double[count];
        for (int j = 0; j < count; j++) {
            int m = (j % 2 == 1) ? (j + 1) / 2 : -(j / 2);
            freq[j] = m;
            double sr = 0.0;
            double si = 0.0;
            for (int k = 0; k < n; k++) {
                double ang = -2.0 * Math.PI * m * k / n;
                double c = Math.cos(ang);
                double s = Math.sin(ang);
                double x = xy[2 * k];
                double y = xy[2 * k + 1];
                sr += x * c - y * s;
                si += x * s + y * c;
            }
            re[j] = sr / n;
            im[j] = si / n;
        }
        return new Epicycles(freq, re, im);
    }

    /**
     * Auswertung der Epizyklen bei Parameter {@code t ∈ [0, 1)}.
     *
     * @param e  Epizyklen
     * @param t  Parameter
     * @param out Ziel {@code {x, y}}
     * @return {@code out}
     */
    public static double[] evaluate(Epicycles e, double t, double[] out) {
        double xr = 0.0;
        double yi = 0.0;
        for (int j = 0; j < e.freq().length; j++) {
            double ang = 2.0 * Math.PI * e.freq()[j] * t;
            double c = Math.cos(ang);
            double s = Math.sin(ang);
            xr += e.re()[j] * c - e.im()[j] * s;
            yi += e.re()[j] * s + e.im()[j] * c;
        }
        out[0] = xr;
        out[1] = yi;
        return out;
    }
}
