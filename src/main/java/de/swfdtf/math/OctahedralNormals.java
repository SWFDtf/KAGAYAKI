package de.swfdtf.math;

/**
 * Oktaeder-Kodierung von Einheitsnormalen für G-Buffer ({@code #1642}).
 *
 * <p>Die Normale wird auf das Oktaeder {@code |x| + |y| + |z| = 1} projiziert, die untere Hemisphäre über die
 * Diagonalen nach außen geklappt und die beiden Oktaeder-Koordinaten als je 16-Bit-UNORM in ein {@code int}
 * gepackt (Format {@code RG16}: Bits 0–15 = x, Bits 16–31 = y). Die Dekodierung entspricht dem üblichen
 * GLSL-Snippet; der maximale Winkelfehler liegt bei 16 Bit pro Kanal im Bereich von {@code 1e-4} rad.</p>
 *
 * <p>Alle Methoden sind statisch, allokationsfrei und threadsicher.</p>
 */
public final class OctahedralNormals {

    /** Bits je Oktaeder-Koordinate. */
    public static final int BITS_PER_COMPONENT = 16;

    private static final double MAX_VALUE = (1 << BITS_PER_COMPONENT) - 1;

    private OctahedralNormals() {
    }

    /**
     * Kodiert eine Normale (muss nicht normiert sein, darf aber nicht null sein).
     *
     * @param x Normale x
     * @param y Normale y
     * @param z Normale z
     * @return gepackte 2×16-Bit-Oktaeder-Koordinaten
     * @throws IllegalArgumentException für den Nullvektor oder nicht endliche Werte
     */
    public static int encode(double x, double y, double z) {
        double l1 = Math.abs(x) + Math.abs(y) + Math.abs(z);
        if (!(l1 > 0.0) || !Double.isFinite(l1)) {
            throw new IllegalArgumentException("Normale muss endlich und ungleich null sein");
        }
        double ox = x / l1;
        double oy = y / l1;
        if (z < 0.0) {
            double fx = (1.0 - Math.abs(oy)) * signNotZero(ox);
            double fy = (1.0 - Math.abs(ox)) * signNotZero(oy);
            ox = fx;
            oy = fy;
        }
        int qx = quantize(ox);
        int qy = quantize(oy);
        return qx | (qy << BITS_PER_COMPONENT);
    }

    /**
     * Dekodiert eine gepackte Normale zu einem Einheitsvektor.
     *
     * @param packed gepackte Oktaeder-Koordinaten aus {@link #encode(double, double, double)}
     * @param out    Zielarray (mindestens 3 Einträge ab {@code offset})
     * @param offset Startindex in {@code out}
     * @return {@code out}
     */
    public static double[] decode(int packed, double[] out, int offset) {
        double ox = (packed & 0xFFFF) / MAX_VALUE * 2.0 - 1.0;
        double oy = ((packed >>> BITS_PER_COMPONENT) & 0xFFFF) / MAX_VALUE * 2.0 - 1.0;
        double z = 1.0 - Math.abs(ox) - Math.abs(oy);
        double x = ox;
        double y = oy;
        if (z < 0.0) {
            x = (1.0 - Math.abs(oy)) * signNotZero(ox);
            y = (1.0 - Math.abs(ox)) * signNotZero(oy);
        }
        double inv = 1.0 / Math.sqrt(x * x + y * y + z * z);
        out[offset] = x * inv;
        out[offset + 1] = y * inv;
        out[offset + 2] = z * inv;
        return out;
    }

    private static int quantize(double v) {
        long q = Math.round((v * 0.5 + 0.5) * MAX_VALUE);
        return (int) Math.max(0, Math.min((long) MAX_VALUE, q));
    }

    private static double signNotZero(double v) {
        return v >= 0.0 ? 1.0 : -1.0;
    }
}
