package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.List;

/**
 * Berechnet die Grenzfrequenz eines Lowpass-Filters aus der Wanddicke und dem Material zwischen Hörer und
 * Schallquelle ({@code #1741}).
 *
 * <p>Der Strahl von der Kamera zur Quelle wird gegen achsenparallele Boxen (Wände, Türen) geprüft. Für jede
 * getroffene Box wird die durchquerte Dicke bestimmt und daraus eine Grenzfrequenz berechnet. Maßgeblich ist
 * die stärkste Dämpfung. Die Dämpfungskonstanten je Material sind Modellannahmen und keine Messwerte. Die Werte
 * werden über {@link LowpassSink} gemeldet; die Anbindung an den Audio-Filter erfolgt nicht in diesem Paket.
 */
public final class AudioOcclusionRaycaster {

    /** Grenzfrequenz ohne Verdeckung in Hz. */
    public static final double OPEN_CUTOFF_HZ = 20_000.0;

    /** Untere Grenze der Grenzfrequenz in Hz. */
    public static final double MIN_CUTOFF_HZ = 200.0;

    /** Materialien mit ihrer Dämpfungskonstante in 1/m (Modellannahme). */
    public enum Material {
        /** Holz, mittlere Dämpfung. */
        WOOD(25.0),
        /** Stein, starke Dämpfung. */
        STONE(60.0),
        /** Glas, schwache Dämpfung. */
        GLASS(4.0);

        private final double attenuationPerMetre;

        Material(double attenuationPerMetre) {
            this.attenuationPerMetre = attenuationPerMetre;
        }

        /**
         * Dämpfungskonstante des Materials.
         *
         * @return Dämpfung in 1/m
         */
        public double attenuationPerMetre() {
            return attenuationPerMetre;
        }
    }

    /**
     * Achsenparallele Box mit Material, etwa eine Wand oder eine geschlossene Tür.
     *
     * @param min      Eckpunkt mit den kleinsten Koordinaten in Metern
     * @param max      Eckpunkt mit den größten Koordinaten in Metern
     * @param material Material der Box
     */
    public record Occluder(Vec3 min, Vec3 max, Material material) {
    }

    /** Empfänger der berechneten Grenzfrequenz, etwa ein Lowpass-Filter der Audio-Engine. */
    @FunctionalInterface
    public interface LowpassSink {
        /**
         * Setzt die Grenzfrequenz.
         *
         * @param cutoffHz Grenzfrequenz in Hz
         */
        void setCutoffHz(double cutoffHz);
    }

    private AudioOcclusionRaycaster() {
    }

    /**
     * Grenzfrequenz für eine Hörer-Quelle-Verbindung.
     *
     * @param listener  Position des Hörers (aktive Kamera)
     * @param source    Position der Schallquelle
     * @param occluders Verdeckende Boxen
     * @return Grenzfrequenz in Hz zwischen {@link #MIN_CUTOFF_HZ} und {@link #OPEN_CUTOFF_HZ}
     */
    public static double cutoffHz(Vec3 listener, Vec3 source, List<Occluder> occluders) {
        double cutoff = OPEN_CUTOFF_HZ;
        for (Occluder occluder : occluders) {
            double thickness = thicknessAlong(listener, source, occluder);
            if (thickness > 0.0) {
                cutoff = Math.min(cutoff, materialCutoffHz(occluder.material(), thickness));
            }
        }
        return cutoff;
    }

    /**
     * Berechnet die Grenzfrequenz und meldet sie an die Senke.
     *
     * @param listener  Position des Hörers
     * @param source    Position der Schallquelle
     * @param occluders Verdeckende Boxen
     * @param sink      Empfänger der Grenzfrequenz
     */
    public static void update(Vec3 listener, Vec3 source, List<Occluder> occluders, LowpassSink sink) {
        sink.setCutoffHz(cutoffHz(listener, source, occluders));
    }

    /**
     * Grenzfrequenz für eine durchquerte Materialdicke.
     *
     * @param material  Material
     * @param thickness durchquerte Dicke in Metern, größer 0
     * @return Grenzfrequenz in Hz
     */
    public static double materialCutoffHz(Material material, double thickness) {
        double cutoff = OPEN_CUTOFF_HZ * Math.exp(-material.attenuationPerMetre() * thickness);
        return Math.max(MIN_CUTOFF_HZ, Math.min(OPEN_CUTOFF_HZ, cutoff));
    }

    /**
     * Länge des Segments von {@code a} nach {@code b}, die innerhalb der Box liegt (Slab-Verfahren).
     *
     * @param a        Startpunkt
     * @param b        Endpunkt
     * @param occluder Box
     * @return Dicke in Metern, 0 wenn das Segment die Box nicht schneidet
     */
    static double thicknessAlong(Vec3 a, Vec3 b, Occluder occluder) {
        double[] origin = {a.x(), a.y(), a.z()};
        double[] dir = {b.x() - a.x(), b.y() - a.y(), b.z() - a.z()};
        double[] lo = {occluder.min().x(), occluder.min().y(), occluder.min().z()};
        double[] hi = {occluder.max().x(), occluder.max().y(), occluder.max().z()};
        double length = Math.sqrt(dir[0] * dir[0] + dir[1] * dir[1] + dir[2] * dir[2]);
        if (length == 0.0) {
            return 0.0;
        }
        double tEnter = 0.0;
        double tExit = 1.0;
        for (int axis = 0; axis < 3; axis++) {
            if (dir[axis] == 0.0) {
                if (origin[axis] < lo[axis] || origin[axis] > hi[axis]) {
                    return 0.0;
                }
                continue;
            }
            double t1 = (lo[axis] - origin[axis]) / dir[axis];
            double t2 = (hi[axis] - origin[axis]) / dir[axis];
            tEnter = Math.max(tEnter, Math.min(t1, t2));
            tExit = Math.min(tExit, Math.max(t1, t2));
            if (tEnter >= tExit) {
                return 0.0;
            }
        }
        return (tExit - tEnter) * length;
    }
}
