package de.swfdtf.state;

import java.util.Objects;

/**
 * Geschlossener Wegpunktpfad eines NPC mit Bogenlängen-Parametrisierung ({@code #1108}). Die Position wird über die
 * zurückgelegte Bogenlänge bestimmt, nicht über den Wegpunktindex, sodass der Fortschritt über Szenenwechsel hinweg
 * eindeutig bleibt.
 */
public final class NavPath {

    private final float[] xs;
    private final float[] ys;
    private final double[] cumulative;
    private final double length;

    /**
     * Erstellt einen geschlossenen Pfad aus mindestens zwei Wegpunkten.
     *
     * @param xs X-Koordinaten der Wegpunkte
     * @param ys Y-Koordinaten der Wegpunkte (gleiche Länge wie {@code xs})
     * @throws IllegalArgumentException bei weniger als zwei Punkten oder ungleichen Arrays
     */
    public NavPath(float[] xs, float[] ys) {
        Objects.requireNonNull(xs, "xs");
        Objects.requireNonNull(ys, "ys");
        if (xs.length < 2 || xs.length != ys.length) {
            throw new IllegalArgumentException("Pfad braucht mindestens zwei Wegpunkte gleicher Anzahl");
        }
        this.xs = xs.clone();
        this.ys = ys.clone();
        this.cumulative = new double[xs.length + 1];
        for (int i = 0; i < xs.length; i++) {
            int next = (i + 1) % xs.length;
            cumulative[i + 1] = cumulative[i] + Math.hypot(xs[next] - xs[i], ys[next] - ys[i]);
        }
        this.length = cumulative[xs.length];
    }

    /**
     * Liefert die Gesamtlänge des geschlossenen Pfads.
     *
     * @return Länge in Pixeln
     */
    public double length() {
        return length;
    }

    /**
     * Liefert die Position bei einer Bogenlänge; Werte außerhalb werden modulo der Pfadlänge abgebildet.
     *
     * @param arcLength zurückgelegte Bogenlänge
     * @return Position als {@code {x, y}}
     */
    public float[] pointAt(double arcLength) {
        double s = arcLength % length;
        if (s < 0) {
            s += length;
        }
        int seg = 0;
        while (seg < xs.length - 1 && cumulative[seg + 1] <= s) {
            seg++;
        }
        int next = (seg + 1) % xs.length;
        double segLength = cumulative[seg + 1] - cumulative[seg];
        double t = segLength == 0 ? 0 : (s - cumulative[seg]) / segLength;
        return new float[] {
            (float) (xs[seg] + (xs[next] - xs[seg]) * t),
            (float) (ys[seg] + (ys[next] - ys[seg]) * t),
        };
    }
}
