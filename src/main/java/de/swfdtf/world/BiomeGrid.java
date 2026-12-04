package de.swfdtf.world;

import java.util.Arrays;
import java.util.Objects;

/**
 * Biom-Lookup-Grid über den Klimaachsen Temperatur, Feuchtigkeit und Höhe mit trilinearer Parameter-Interpolation
 * ({@code #3843}).
 *
 * <p>Jede Achse ist durch aufsteigende Schwellwerte in Klassen geteilt; die Klassen bilden ein 3D-Gitter von
 * {@link Biome}s (2D-Verteilung: Höhenachse ohne Schwellwerte). Um jede Schwelle liegt ein Übergangsband der Breite
 * {@code width}: dort wird zwischen den beiden angrenzenden Klassen weich (Smoothstep) überblendet, außerhalb gilt die
 * Klasse unverändert. Die 6 Parameter ({@link #FOG_DENSITY}, {@link #LIGHT_R}, {@link #LIGHT_G}, {@link #LIGHT_B},
 * {@link #GROUND_FRICTION}, {@link #SOUNDSCAPE_GAIN}) werden über die bis zu acht beteiligten Biome trilinear
 * gewichtet; die Funktion ist daher überall stetig und höchstens {@code 1,5 · Δ / width}-Lipschitz je Achse.</p>
 */
public final class BiomeGrid {

    /** Anzahl der interpolierten Biomparameter. */
    public static final int PARAMETER_COUNT = 6;
    /** Index: Nebeldichte. */
    public static final int FOG_DENSITY = 0;
    /** Index: Lichtfarbe Rot. */
    public static final int LIGHT_R = 1;
    /** Index: Lichtfarbe Grün. */
    public static final int LIGHT_G = 2;
    /** Index: Lichtfarbe Blau. */
    public static final int LIGHT_B = 3;
    /** Index: Bodenreibung. */
    public static final int GROUND_FRICTION = 4;
    /** Index: Lautstärke der Soundscape des Bioms. */
    public static final int SOUNDSCAPE_GAIN = 5;

    /**
     * Biom mit den sechs Parametern.
     *
     * @param name         Name
     * @param parameters   Werte in der Reihenfolge der Index-Konstanten
     * @param soundscapeId Kennung der Soundscape (für Crossfades; die Lautstärke wird über
     *                     {@link #SOUNDSCAPE_GAIN} interpoliert)
     */
    public record Biome(String name, double[] parameters, int soundscapeId) {

        /** Prüft die Parameterzahl und kopiert das Array. */
        public Biome {
            Objects.requireNonNull(name, "name");
            if (parameters.length != PARAMETER_COUNT) {
                throw new IllegalArgumentException("a biome needs exactly " + PARAMETER_COUNT + " parameters");
            }
            parameters = parameters.clone();
        }
    }

    /**
     * Klimakarte: Temperatur und Feuchtigkeit als Raster, bilinear abgetastet; die Höhe ist die Welt-Y-Koordinate.
     */
    public static final class ClimateMap {

        private final int width;
        private final int depth;
        private final double cellSize;
        private final float[] temperature;
        private final float[] humidity;

        /**
         * Erzeugt die Karte.
         *
         * @param width       Samples in X (mindestens 2)
         * @param depth       Samples in Z (mindestens 2)
         * @param cellSize    Rasterabstand in Metern
         * @param temperature Temperatur je Sample (zeilenweise)
         * @param humidity    Feuchtigkeit je Sample (zeilenweise)
         */
        public ClimateMap(int width, int depth, double cellSize, float[] temperature, float[] humidity) {
            if (width < 2 || depth < 2 || !(cellSize > 0.0) || temperature.length != width * depth
                    || humidity.length != width * depth) {
                throw new IllegalArgumentException("invalid climate map");
            }
            this.width = width;
            this.depth = depth;
            this.cellSize = cellSize;
            this.temperature = temperature.clone();
            this.humidity = humidity.clone();
        }

        double temperatureAt(double x, double z) {
            return bilinear(temperature, x, z);
        }

        double humidityAt(double x, double z) {
            return bilinear(humidity, x, z);
        }

        private double bilinear(float[] data, double x, double z) {
            double gx = Math.max(0.0, Math.min(width - 1.0, x / cellSize));
            double gz = Math.max(0.0, Math.min(depth - 1.0, z / cellSize));
            int x0 = Math.min((int) gx, width - 2);
            int z0 = Math.min((int) gz, depth - 2);
            double fx = gx - x0;
            double fz = gz - z0;
            int o = z0 * width + x0;
            double a = data[o] + (data[o + 1] - data[o]) * fx;
            double b = data[o + width] + (data[o + width + 1] - data[o + width]) * fx;
            return a + (b - a) * fz;
        }
    }

    private final double[][] thresholds;
    private final double[] widths;
    private final int[] bins;
    private final Biome[] table;

    /**
     * Erzeugt das Grid.
     *
     * @param temperatureThresholds aufsteigende Temperaturschwellen
     * @param humidityThresholds    aufsteigende Feuchtigkeitsschwellen
     * @param altitudeThresholds    aufsteigende Höhenschwellen (leer = 2D-Verteilung)
     * @param widths                Übergangsbreite je Achse {@code {Temperatur, Feuchtigkeit, Höhe}} in
     *                              Achseneinheiten ({@code > 0}; benachbarte Schwellen mindestens so weit auseinander)
     * @param table                 Biome indiziert {@code (t · nH + h) · nA + a}
     */
    public BiomeGrid(double[] temperatureThresholds, double[] humidityThresholds, double[] altitudeThresholds,
                     double[] widths, Biome[] table) {
        this.thresholds = new double[][] {temperatureThresholds.clone(), humidityThresholds.clone(),
            altitudeThresholds.clone()};
        if (widths.length != 3) {
            throw new IllegalArgumentException("widths needs three entries");
        }
        this.widths = widths.clone();
        this.bins = new int[3];
        for (int axis = 0; axis < 3; axis++) {
            if (!(this.widths[axis] > 0.0)) {
                throw new IllegalArgumentException("transition width must be positive");
            }
            double[] th = thresholds[axis];
            for (int i = 1; i < th.length; i++) {
                if (th[i] - th[i - 1] < this.widths[axis]) {
                    throw new IllegalArgumentException("thresholds closer than the transition width");
                }
            }
            bins[axis] = th.length + 1;
        }
        if (table.length != bins[0] * bins[1] * bins[2]) {
            throw new IllegalArgumentException("table must contain " + bins[0] * bins[1] * bins[2] + " biomes");
        }
        this.table = table.clone();
    }

    /**
     * Anzahl der Klassen je Achse.
     *
     * @param axis {@code 0} Temperatur, {@code 1} Feuchtigkeit, {@code 2} Höhe
     * @return Klassenzahl
     */
    public int binCount(int axis) {
        return bins[axis];
    }

    /**
     * Interpolierte Parameter für ein Klima.
     *
     * @param temperature Temperatur
     * @param humidity    Feuchtigkeit
     * @param altitude    Höhe
     * @param out         Ausgabe der {@value #PARAMETER_COUNT} Parameter
     */
    public void sample(double temperature, double humidity, double altitude, double[] out) {
        Arrays.fill(out, 0, PARAMETER_COUNT, 0.0);
        int[] lo = new int[3];
        int[] hi = new int[3];
        double[] f = new double[3];
        resolve(0, temperature, lo, hi, f);
        resolve(1, humidity, lo, hi, f);
        resolve(2, altitude, lo, hi, f);
        for (int ct = 0; ct < 2; ct++) {
            double wt = ct == 0 ? 1.0 - f[0] : f[0];
            if (wt == 0.0) {
                continue;
            }
            for (int ch = 0; ch < 2; ch++) {
                double wh = ch == 0 ? 1.0 - f[1] : f[1];
                if (wh == 0.0) {
                    continue;
                }
                for (int ca = 0; ca < 2; ca++) {
                    double wa = ca == 0 ? 1.0 - f[2] : f[2];
                    if (wa == 0.0) {
                        continue;
                    }
                    double w = wt * wh * wa;
                    Biome b = table[((ct == 0 ? lo[0] : hi[0]) * bins[1] + (ch == 0 ? lo[1] : hi[1])) * bins[2]
                            + (ca == 0 ? lo[2] : hi[2])];
                    for (int p = 0; p < PARAMETER_COUNT; p++) {
                        out[p] += w * b.parameters()[p];
                    }
                }
            }
        }
    }

    /**
     * Interpolierte Parameter an einer Weltposition.
     *
     * @param climate Klimakarte (Temperatur, Feuchtigkeit)
     * @param x       Welt X
     * @param y       Welt Y (Höhenachse)
     * @param z       Welt Z
     * @param out     Ausgabe der {@value #PARAMETER_COUNT} Parameter
     */
    public void sampleWorld(ClimateMap climate, double x, double y, double z, double[] out) {
        sample(climate.temperatureAt(x, z), climate.humidityAt(x, z), y, out);
    }

    /**
     * Biom mit dem größten Gewicht (für kategoriale Daten wie die Soundscape-Kennung).
     *
     * @param temperature Temperatur
     * @param humidity    Feuchtigkeit
     * @param altitude    Höhe
     * @return dominantes Biom
     */
    public Biome dominant(double temperature, double humidity, double altitude) {
        int[] lo = new int[3];
        int[] hi = new int[3];
        double[] f = new double[3];
        resolve(0, temperature, lo, hi, f);
        resolve(1, humidity, lo, hi, f);
        resolve(2, altitude, lo, hi, f);
        return table[((f[0] < 0.5 ? lo[0] : hi[0]) * bins[1] + (f[1] < 0.5 ? lo[1] : hi[1])) * bins[2]
                + (f[2] < 0.5 ? lo[2] : hi[2])];
    }

    private void resolve(int axis, double x, int[] lo, int[] hi, double[] f) {
        double[] th = thresholds[axis];
        double half = widths[axis] / 2.0;
        int cls = 0;
        for (int k = 0; k < th.length; k++) {
            if (x < th[k] - half) {
                break;
            }
            if (x <= th[k] + half) {
                double t = (x - (th[k] - half)) / widths[axis];
                lo[axis] = k;
                hi[axis] = k + 1;
                f[axis] = t * t * (3.0 - 2.0 * t);
                return;
            }
            cls = k + 1;
        }
        lo[axis] = cls;
        hi[axis] = cls;
        f[axis] = 0.0;
    }
}
