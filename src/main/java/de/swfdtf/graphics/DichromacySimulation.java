package de.swfdtf.graphics;

/**
 * Simulation von Protanopie, Deuteranopie und Tritanopie als Viewport-Referenz (Kapitel 4, {@code #1796}).
 *
 * <p>Die Rechnung läuft im linearen RGB-Raum. Sie verwendet die 3x3-Matrizen von Machado, Oliveira und Fernandes
 * (2009) mit Schweregrad 1.0. Jede Zeile summiert sich zu 1, daher bleiben Weiß und Grau erhalten.
 * Die Matrizen sind eine Abweichung von der Vorgabe Brettel/Viénot: Die Brettel-Halbebenen für Tritanopie und
 * die Viénot-LMS-Koeffizienten sind nicht offline gegen eine Referenz geprüft worden.</p>
 *
 * <p>Die Simulation dient nur der Anzeige im Viewport. Export-Pfade rufen sie nicht auf.</p>
 */
public final class DichromacySimulation {

    /** Simulationsmodus. {@link #NONE} lässt Farben unverändert. */
    public enum Type {
        /** Keine Simulation. */
        NONE,
        /** Rotblindheit (L-Zapfen fehlen). */
        PROTANOPIA,
        /** Grünblindheit (M-Zapfen fehlen). */
        DEUTERANOPIA,
        /** Blaublindheit (S-Zapfen fehlen). */
        TRITANOPIA
    }

    private static final double[][] PROTANOPIA = {
        {0.152286, 1.052583, -0.204868},
        {0.114503, 0.786281, 0.099216},
        {-0.003882, -0.048116, 1.051998}
    };

    private static final double[][] DEUTERANOPIA = {
        {0.367322, 0.860646, -0.227968},
        {0.280085, 0.672501, 0.047413},
        {-0.011820, 0.042940, 0.968881}
    };

    private static final double[][] TRITANOPIA = {
        {1.255528, -0.076749, -0.178779},
        {-0.078411, 0.930809, 0.147602},
        {0.004733, 0.691367, 0.303900}
    };

    private DichromacySimulation() {
    }

    /**
     * Simuliert eine ARGB-Farbe; Alpha bleibt erhalten.
     *
     * @param argb ARGB-Farbe mit geradem (nicht vormultipliziertem) Alpha
     * @param type Simulationsmodus
     * @return simulierte ARGB-Farbe
     */
    public static int simulate(int argb, Type type) {
        if (type == Type.NONE) {
            return argb;
        }
        double[] out = simulateLinear(decode((argb >> 16) & 0xFF), decode((argb >> 8) & 0xFF),
                decode(argb & 0xFF), type);
        return (argb & 0xFF000000) | (encode(out[0]) << 16) | (encode(out[1]) << 8) | encode(out[2]);
    }

    /**
     * Simuliert eine lineare RGB-Farbe mit Werten im Bereich 0 bis 1.
     *
     * @param r    Rot, linear
     * @param g    Grün, linear
     * @param b    Blau, linear
     * @param type Simulationsmodus
     * @return simulierte Farbe als {@code {r, g, b}}, auf 0 bis 1 begrenzt
     */
    public static double[] simulateLinear(double r, double g, double b, Type type) {
        double[][] m = switch (type) {
            case PROTANOPIA -> PROTANOPIA;
            case DEUTERANOPIA -> DEUTERANOPIA;
            case TRITANOPIA -> TRITANOPIA;
            default -> null;
        };
        if (m == null) {
            return new double[]{r, g, b};
        }
        double[] out = new double[3];
        for (int row = 0; row < 3; row++) {
            out[row] = Math.max(0.0, Math.min(1.0, m[row][0] * r + m[row][1] * g + m[row][2] * b));
        }
        return out;
    }

    private static double decode(int channel) {
        double c = channel / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int encode(double linear) {
        double c = linear <= 0.0031308 ? 12.92 * linear : 1.055 * Math.pow(linear, 1.0 / 2.4) - 0.055;
        return (int) Math.round(Math.max(0.0, Math.min(1.0, c)) * 255.0);
    }
}
