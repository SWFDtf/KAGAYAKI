package de.swfdtf.world;

import de.swfdtf.math.SplitMix64;

/**
 * Whittaker-Biom- und Voronoi-Klimakarte ({@code #4451}).
 *
 * <p>Die Welt ist in verzerrte Voronoi-Regionen (Zellgröße {@link #regionSize}, Domain-Warping mit glattem
 * Value-Noise) unterteilt. Jede Region trägt eigene Temperatur-, Niederschlags- und Höhenabweichungen; diese
 * werden mit einer Softmax-Gewichtung der Punktabstände (statt harter Zellgrenzen) interpoliert, sodass die
 * Klimawerte überall stetig sind. Temperatur folgt einer Breitengrad-Lookup-Kurve (stückweise linear) abzüglich der
 * Höhenabkühlung, Niederschlag einer Lookup-Kurve über Noise, die Höhe aus fraktalem Noise. Das Klima
 * {@code (T, P, H)} wird über Gauß-Kerne um die Whittaker-Prototypen der {@link Biome}s in Mischgewichte
 * übersetzt, die auf Summe 1 normiert sind. Alle Gewichte sind reine, stetige Funktionen der Weltkoordinate –
 * es gibt keine Kachel- oder Chunk-Kanten.</p>
 *
 * <p>Unveränderlich und thread-sicher.</p>
 */
public final class BiomeClimateMap {

    /** Biome mit Whittaker-Prototyp (Temperatur, Niederschlag, Höhe; jeweils 0–1). */
    public enum Biome {
        /** Meer. */
        OCEAN(0.50, 0.50, 0.05),
        /** Tundra. */
        TUNDRA(0.10, 0.25, 0.40),
        /** Taiga. */
        TAIGA(0.25, 0.55, 0.40),
        /** Gemäßigter Wald. */
        TEMPERATE_FOREST(0.50, 0.65, 0.40),
        /** Grasland. */
        GRASSLAND(0.55, 0.35, 0.40),
        /** Wüste. */
        DESERT(0.85, 0.08, 0.40),
        /** Savanne. */
        SAVANNA(0.80, 0.40, 0.40),
        /** Tropischer Regenwald. */
        RAINFOREST(0.85, 0.90, 0.40),
        /** Gebirge. */
        MOUNTAIN(0.30, 0.50, 0.95);

        private final double temperature;
        private final double precipitation;
        private final double elevation;

        Biome(double temperature, double precipitation, double elevation) {
            this.temperature = temperature;
            this.precipitation = precipitation;
            this.elevation = elevation;
        }
    }

    /** Anzahl der Biome. */
    public static final int BIOME_COUNT = Biome.values().length;

    private static final double[] LATITUDE_X = {0.0, 0.25, 0.5, 0.75, 1.0};
    private static final double[] LATITUDE_T = {0.10, 0.55, 0.90, 0.55, 0.10};
    private static final double[] RAIN_X = {0.0, 0.3, 0.7, 1.0};
    private static final double[] RAIN_P = {0.05, 0.35, 0.75, 0.95};

    private final long seed;
    private final double regionSize;
    private final double blendWidth;
    private final double latitudePeriod;

    /**
     * Erzeugt die Karte.
     *
     * @param seed           Seed
     * @param regionSize     mittlere Größe der Voronoi-Regionen in Weltmetern (größer als 0)
     * @param blendWidth     Breite der Übergangsmasken im Klimaraum (0,02–0,5; größer = weichere Übergänge)
     * @param latitudePeriod Weltmeter für einen Breitengrad-Zyklus der Temperaturkurve
     */
    public BiomeClimateMap(long seed, double regionSize, double blendWidth, double latitudePeriod) {
        if (!(regionSize > 0.0) || !(blendWidth >= 0.02 && blendWidth <= 0.5) || !(latitudePeriod > 0.0)) {
            throw new IllegalArgumentException("invalid climate parameters");
        }
        this.seed = seed;
        this.regionSize = regionSize;
        this.blendWidth = blendWidth;
        this.latitudePeriod = latitudePeriod;
    }

    /**
     * Berechnet die Mischgewichte am Weltpunkt.
     *
     * @param x   Weltkoordinate X
     * @param z   Weltkoordinate Z
     * @param out Ausgabe mit {@link #BIOME_COUNT} Einträgen (Index = {@link Biome#ordinal()}), Summe 1,0
     */
    public void weights(double x, double z, double[] out) {
        double[] climate = climate(x, z);
        double sum = 0.0;
        double inv = 1.0 / (2.0 * blendWidth * blendWidth);
        double max = Double.NEGATIVE_INFINITY;
        for (Biome b : Biome.values()) {
            double dt = climate[0] - b.temperature;
            double dp = climate[1] - b.precipitation;
            double dh = climate[2] - b.elevation;
            double e = -(dt * dt + dp * dp + dh * dh) * inv;
            out[b.ordinal()] = e;
            max = Math.max(max, e);
        }
        for (int i = 0; i < BIOME_COUNT; i++) {
            out[i] = Math.exp(out[i] - max);
            sum += out[i];
        }
        for (int i = 0; i < BIOME_COUNT; i++) {
            out[i] /= sum;
        }
    }

    /**
     * Biom mit dem größten Gewicht.
     *
     * @param x Weltkoordinate X
     * @param z Weltkoordinate Z
     * @return dominantes Biom
     */
    public Biome dominant(double x, double z) {
        double[] w = new double[BIOME_COUNT];
        weights(x, z, w);
        int best = 0;
        for (int i = 1; i < BIOME_COUNT; i++) {
            if (w[i] > w[best]) {
                best = i;
            }
        }
        return Biome.values()[best];
    }

    /**
     * Klima am Weltpunkt.
     *
     * @param x Weltkoordinate X
     * @param z Weltkoordinate Z
     * @return {@code {Temperatur, Niederschlag, Höhe}} jeweils in 0–1
     */
    public double[] climate(double x, double z) {
        double wx = x + 0.25 * regionSize * (noise(x / (1.5 * regionSize), z / (1.5 * regionSize), 11) - 0.5) * 2.0;
        double wz = z + 0.25 * regionSize * (noise(x / (1.5 * regionSize), z / (1.5 * regionSize), 29) - 0.5) * 2.0;
        double px = wx / regionSize;
        double pz = wz / regionSize;
        int ix = (int) Math.floor(px);
        int iz = (int) Math.floor(pz);
        double[] d2 = new double[9];
        double[][] attr = new double[9][];
        double min = Double.MAX_VALUE;
        int k = 0;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                long h = SplitMix64.mix64(seed ^ (ix + dx) * 0x9E3779B97F4A7C15L ^ (iz + dz) * 0xC2B2AE3D27D4EB4FL);
                double fx = ix + dx + 0.15 + 0.7 * unit(h);
                double fz = iz + dz + 0.15 + 0.7 * unit(SplitMix64.mix64(h));
                d2[k] = (px - fx) * (px - fx) + (pz - fz) * (pz - fz);
                attr[k] = new double[] {
                    (unit(SplitMix64.mix64(h + 1)) - 0.5) * 0.5,
                    (unit(SplitMix64.mix64(h + 2)) - 0.5) * 0.6,
                    (unit(SplitMix64.mix64(h + 3)) - 0.5) * 0.5
                };
                min = Math.min(min, d2[k]);
                k++;
            }
        }
        double wsum = 0.0;
        double dT = 0.0;
        double dP = 0.0;
        double dH = 0.0;
        for (int i = 0; i < 9; i++) {
            double w = Math.exp(-(d2[i] - min) / 0.06);
            wsum += w;
            dT += w * attr[i][0];
            dP += w * attr[i][1];
            dH += w * attr[i][2];
        }
        dT /= wsum;
        dP /= wsum;
        dH /= wsum;
        double cycle = z / latitudePeriod;
        double lat = cycle - Math.floor(cycle);
        double fbm = 0.65 * noise(x / (2.0 * regionSize), z / (2.0 * regionSize), 53)
                + 0.35 * noise(x / (0.7 * regionSize), z / (0.7 * regionSize), 71);
        double height = clamp(0.1 + 0.9 * fbm + dH);
        double temp = clamp(lookup(LATITUDE_X, LATITUDE_T, lat) + dT - 0.4 * Math.max(0.0, height - 0.5));
        double rain = clamp(lookup(RAIN_X, RAIN_P, noise(x / (1.5 * regionSize), z / (1.5 * regionSize), 97)) + dP);
        return new double[] {temp, rain, height};
    }

    private static double lookup(double[] xs, double[] ys, double v) {
        double t = clamp(v);
        for (int i = 1; i < xs.length; i++) {
            if (t <= xs[i]) {
                double f = (t - xs[i - 1]) / (xs[i] - xs[i - 1]);
                return ys[i - 1] + f * (ys[i] - ys[i - 1]);
            }
        }
        return ys[ys.length - 1];
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static double unit(long bits) {
        return (bits >>> 11) * 0x1.0p-53;
    }

    /** Glatter Value-Noise (quintische Interpolation) im Bereich 0–1. */
    private double noise(double x, double z, int channel) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double u = fx * fx * fx * (fx * (fx * 6 - 15) + 10);
        double v = fz * fz * fz * (fz * (fz * 6 - 15) + 10);
        double a = lattice(ix, iz, channel);
        double b = lattice(ix + 1, iz, channel);
        double c = lattice(ix, iz + 1, channel);
        double d = lattice(ix + 1, iz + 1, channel);
        return (a + u * (b - a)) + v * ((c + u * (d - c)) - (a + u * (b - a)));
    }

    private double lattice(int ix, int iz, int channel) {
        return unit(SplitMix64.mix64(seed + channel * 0x632BE59BD9B4E019L ^ ix * 0x9E3779B97F4A7C15L
                ^ iz * 0xC2B2AE3D27D4EB4FL));
    }
}
