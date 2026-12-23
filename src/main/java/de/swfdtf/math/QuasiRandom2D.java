package de.swfdtf.math;

/**
 * Gleichmäßige 2D-Stichproben aus Halton- und Sobol-Folgen mit Diskrepanz-Metrik ({@code #1585}).
 *
 * <p>Die Folgen selbst liegen in {@link LowDiscrepancy2D}. Diese Klasse bietet die Stichprobenerzeugung für ganze
 * Serien (Raymarching, TAA-Jitter, Soft-Shadow-Kernel) und eine Schätzung der Stern-Diskrepanz über ein
 * Ankerraster, um die Gleichmäßigkeit gegen Pseudozufall zu messen.</p>
 */
public final class QuasiRandom2D {

    /** Verfügbare Folgen. */
    public enum Kind {
        /** Halton-Folge zu den Basen 2 und 3. */
        HALTON,
        /** Sobol-Folge mit den Dimensionen 1 und 2. */
        SOBOL
    }

    private static final int ANCHOR_GRID = 64;

    private QuasiRandom2D() {
    }

    /**
     * Erzeugt die ersten Punkte einer Folge.
     *
     * @param kind  Folgenart
     * @param count Anzahl der Punkte (nicht negativ)
     * @param out   Zielarray der Länge {@code 2·count} oder {@code null} für ein neues Array
     * @return Punkte als {@code [x0, y0, x1, y1, …]} in {@code [0, 1)²}
     * @throws IllegalArgumentException bei negativer Anzahl oder zu kurzem Zielarray
     */
    public static double[] sample(Kind kind, int count, double[] out) {
        if (count < 0) {
            throw new IllegalArgumentException("Anzahl darf nicht negativ sein");
        }
        double[] res = out == null ? new double[2 * count] : out;
        if (res.length < 2 * count) {
            throw new IllegalArgumentException("Zielarray zu kurz");
        }
        for (int i = 0; i < count; i++) {
            double[] p = kind == Kind.HALTON
                    ? LowDiscrepancy2D.halton2d(i)
                    : LowDiscrepancy2D.sobol2d(i);
            res[2 * i] = p[0];
            res[2 * i + 1] = p[1];
        }
        return res;
    }

    /**
     * Schätzt die Stern-Diskrepanz {@code max |#{p ∈ [0,a)×[0,b)}/N − a·b|} über ein 64×64-Ankerraster.
     *
     * @param xy Punkte als {@code [x0, y0, …]} in {@code [0, 1)²}
     * @return Schätzung in {@code [0, 1]}; kleinere Werte bedeuten gleichmäßigere Verteilung
     * @throws IllegalArgumentException bei leerer Punktmenge
     */
    public static double starDiscrepancy(double[] xy) {
        int n = xy.length / 2;
        if (n == 0) {
            throw new IllegalArgumentException("Punktmenge ist leer");
        }
        double worst = 0;
        for (int ia = 1; ia <= ANCHOR_GRID; ia++) {
            double a = ia / (double) ANCHOR_GRID;
            for (int ib = 1; ib <= ANCHOR_GRID; ib++) {
                double b = ib / (double) ANCHOR_GRID;
                int inside = 0;
                for (int i = 0; i < n; i++) {
                    if (xy[2 * i] < a && xy[2 * i + 1] < b) {
                        inside++;
                    }
                }
                worst = Math.max(worst, Math.abs(inside / (double) n - a * b));
            }
        }
        return worst;
    }
}
