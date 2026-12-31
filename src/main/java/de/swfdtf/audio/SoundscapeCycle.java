package de.swfdtf.audio;

/** Tierstimmen nach Tageszeit und Jahreszeit ({@code #2193}), weich ineinander geblendet. */
public final class SoundscapeCycle {

    /** Schichten mit Mittelpunkt und halber Breite in Stunden. */
    public enum Layer {
        /** Singvögel am Morgen. */
        SONGBIRDS(8, 6),
        /** Zikaden am Nachmittag. */
        CICADAS(14, 6),
        /** Grillen am Abend. */
        CRICKETS(20, 6),
        /** Eulen in der Nacht. */
        OWLS(2, 8);

        private final double centre;
        private final double half;

        Layer(double centre, double half) {
            this.centre = centre;
            this.half = half;
        }
    }

    /** Jahreszeit. */
    public enum Season {
        /** Frühling. */
        SPRING,
        /** Sommer. */
        SUMMER,
        /** Herbst. */
        AUTUMN,
        /** Winter: keine Insekten, weniger Vögel. */
        WINTER
    }

    private SoundscapeCycle() {
    }

    /**
     * Pegel einer Schicht.
     *
     * @param layer  Schicht
     * @param hour   Spielzeit in Stunden, beliebig groß
     * @param season Jahreszeit
     * @return {@code 0..1}
     */
    public static float gain(Layer layer, double hour, Season season) {
        double distance = Math.abs(Math.IEEEremainder(hour - layer.centre, 24));
        double window = distance >= layer.half ? 0 : Math.pow(Math.cos(distance / layer.half * Math.PI / 2), 2);
        boolean insect = layer == Layer.CICADAS || layer == Layer.CRICKETS;
        double factor = switch (season) {
            case SUMMER -> 1;
            case SPRING -> insect ? 0.6 : 1;
            case AUTUMN -> insect ? 0.5 : 0.7;
            case WINTER -> insect ? 0 : 0.3;
        };
        return (float) (window * factor);
    }
}
