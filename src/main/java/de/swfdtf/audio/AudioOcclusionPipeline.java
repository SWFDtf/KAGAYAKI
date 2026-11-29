package de.swfdtf.audio;

import org.joml.Intersectionf;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.SplittableRandom;

/**
 * Geometrie-basierte Audio-Okklusions- und Transmissions-Pipeline ({@code #2026}).
 *
 * <p>Pro Oktavband werden stochastisch (deterministischer Seed) Strahlen vom Hörer zu Punkten auf einer
 * Scheibe um die Quelle geschossen, deren Radius der ersten Fresnel-Zone entspricht
 * ({@code r = ½·√(λ·d)}). Tiefe Frequenzen erhalten damit breitere Strahlenbündel und „beugen“ um Kanten
 * herum, hohe Frequenzen bleiben auf den Direktpfad beschränkt. Jeder Strahl wird gegen JOML-AABBs
 * (Durchstrahlungsdicke aus Ein-/Austrittsparameter) und Dreiecks-Meshes (Panel-Dicke pro Treffer)
 * geschnitten; die Transmissionsenergie {@code τ = 10^(-ΣTL/10)} wird über alle Strahlen gemittelt.
 * Ergebnis ist die Dämpfung pro Band {@code -10·log10(mean τ)}.</p>
 */
public final class AudioOcclusionPipeline {

    /** Schallgeschwindigkeit in m/s. */
    public static final double SPEED_OF_SOUND = 343.0;
    /** Maximal gemeldete Dämpfung in dB. */
    public static final double MAX_ATTENUATION_DB = 120.0;

    /**
     * Ergebnis einer Okklusionsabfrage.
     *
     * @param attenuationDb   Dämpfung pro Oktavband in dB ({@link AcousticMaterial#BAND_CENTERS_HZ})
     * @param directOccluded  ob der direkte Strahl blockiert ist
     */
    public record OcclusionResult(double[] attenuationDb, boolean directOccluded) {
        /** Kopiert das Array defensiv. */
        public OcclusionResult {
            attenuationDb = attenuationDb.clone();
        }

        /**
         * Liefert eine Kopie der Banddämpfungen.
         *
         * @return Dämpfung pro Band in dB
         */
        @Override
        public double[] attenuationDb() {
            return attenuationDb.clone();
        }

        /**
         * Dämpfung bei einer Frequenz (logarithmisch zwischen Bändern interpoliert).
         *
         * @param hz Frequenz in Hz
         * @return Dämpfung in dB
         */
        public double attenuationDbAt(double hz) {
            int last = attenuationDb.length - 1;
            if (hz <= AcousticMaterial.bandCenterHz(0)) {
                return attenuationDb[0];
            }
            if (hz >= AcousticMaterial.bandCenterHz(last)) {
                return attenuationDb[last];
            }
            for (int b = 0; b < last; b++) {
                double lo = AcousticMaterial.bandCenterHz(b);
                double hi = AcousticMaterial.bandCenterHz(b + 1);
                if (hz <= hi) {
                    double t = Math.log(hz / lo) / Math.log(hi / lo);
                    return attenuationDb[b] + (attenuationDb[b + 1] - attenuationDb[b]) * t;
                }
            }
            return attenuationDb[last];
        }

        /**
         * Lineare Breitband-Verstärkung bei 1 kHz (für einfache Gain-Okklusion).
         *
         * @return linearer Faktor
         */
        public double gainAt1kHz() {
            return Math.pow(10.0, -attenuationDbAt(1000.0) / 20.0);
        }
    }

    private record BoxOccluder(Vector3f min, Vector3f max, AcousticMaterial material) {
    }

    private record MeshOccluder(float[] vertices, int[] indices, AcousticMaterial material, double thickness) {
    }

    private final int raysPerBand;
    private final long seed;
    private final List<BoxOccluder> boxes = new ArrayList<>();
    private final List<MeshOccluder> meshes = new ArrayList<>();
    private final Vector3f dir = new Vector3f();
    private final Vector3f v0 = new Vector3f();
    private final Vector3f v1 = new Vector3f();
    private final Vector3f v2 = new Vector3f();
    private final Vector2f nearFar = new Vector2f();

    /**
     * Erzeugt eine Pipeline.
     *
     * @param raysPerBand Strahlen pro Oktavband (inklusive Direktstrahl, &ge; 1)
     * @param seed        Seed der stochastischen Abtastung
     */
    public AudioOcclusionPipeline(int raysPerBand, long seed) {
        if (raysPerBand < 1) {
            throw new IllegalArgumentException("raysPerBand must be >= 1");
        }
        this.raysPerBand = raysPerBand;
        this.seed = seed;
    }

    /**
     * Fügt einen achsenparallelen, quaderförmigen Okkluder (JOML-AABB über Min-/Max-Ecke) hinzu;
     * die Dicke entspricht der durchstrahlten Strecke.
     *
     * @param min      minimale Ecke
     * @param max      maximale Ecke
     * @param material Material
     */
    public void addBox(Vector3fc min, Vector3fc max, AcousticMaterial material) {
        Objects.requireNonNull(min, "min must not be null");
        Objects.requireNonNull(max, "max must not be null");
        if (min.x() > max.x() || min.y() > max.y() || min.z() > max.z()) {
            throw new IllegalArgumentException("min must be <= max on every axis");
        }
        boxes.add(new BoxOccluder(new Vector3f(min), new Vector3f(max),
                Objects.requireNonNull(material, "material must not be null")));
    }

    /**
     * Fügt ein Dreiecks-Mesh als dünnes Panel hinzu (jeder Dreieckstreffer zählt mit {@code thicknessM}).
     *
     * @param vertices   Vertex-Koordinaten {@code x, y, z, …}
     * @param indices    Dreiecksindizes (Vielfaches von 3)
     * @param material   Material
     * @param thicknessM Panel-Dicke in Metern
     */
    public void addMesh(float[] vertices, int[] indices, AcousticMaterial material, double thicknessM) {
        if (vertices.length % 3 != 0 || indices.length % 3 != 0) {
            throw new IllegalArgumentException("vertices and indices must be multiples of 3");
        }
        meshes.add(new MeshOccluder(vertices.clone(), indices.clone(),
                Objects.requireNonNull(material, "material must not be null"), thicknessM));
    }

    /**
     * Berechnet die Okklusion zwischen Hörer und Quelle.
     *
     * @param listener Hörerposition
     * @param source   Quellposition
     * @return Banddämpfungen
     */
    public OcclusionResult evaluate(Vector3fc listener, Vector3fc source) {
        Vector3f axis = new Vector3f(source).sub(listener);
        double distance = axis.length();
        if (distance < 1.0e-6) {
            return new OcclusionResult(new double[AcousticMaterial.bandCount()], false);
        }
        axis.div((float) distance);
        Vector3f u = new Vector3f();
        Vector3f w = new Vector3f();
        axis.cross(Math.abs(axis.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0), u).normalize();
        axis.cross(u, w).normalize();
        SplittableRandom rnd = new SplittableRandom(seed);
        int bands = AcousticMaterial.bandCount();
        double[] attenuation = new double[bands];
        Vector3f target = new Vector3f();
        double[] scratch = new double[bands];
        traceRay(listener, source, scratch);
        boolean directOccluded = false;
        for (double s : scratch) {
            directOccluded |= s > 0.0;
        }
        double[] tl = new double[bands];
        for (int b = 0; b < bands; b++) {
            double lambda = SPEED_OF_SOUND / AcousticMaterial.bandCenterHz(b);
            double radius = 0.5 * Math.sqrt(lambda * distance);
            double energy = Math.pow(10.0, -scratch[b] / 10.0);
            for (int r = 1; r < raysPerBand; r++) {
                double rad = radius * Math.sqrt(rnd.nextDouble());
                double ang = rnd.nextDouble() * 2.0 * Math.PI;
                float du = (float) (rad * Math.cos(ang));
                float dw = (float) (rad * Math.sin(ang));
                target.set(source).fma(du, u).fma(dw, w);
                traceRay(listener, target, tl);
                energy += Math.pow(10.0, -tl[b] / 10.0);
            }
            double mean = energy / raysPerBand;
            attenuation[b] = Math.min(MAX_ATTENUATION_DB, -10.0 * Math.log10(Math.max(mean, 1.0e-30)));
        }
        return new OcclusionResult(attenuation, directOccluded);
    }

    /**
     * Summiert das Dämmmaß aller Okkluder entlang des Segments {@code from → to} pro Band.
     */
    private void traceRay(Vector3fc from, Vector3fc to, double[] tlOut) {
        Arrays.fill(tlOut, 0.0);
        dir.set(to).sub(from);
        double len = dir.length();
        for (BoxOccluder o : boxes) {
            if (Intersectionf.intersectRayAab(from, dir, o.min(), o.max(), nearFar)) {
                double tn = Math.max(0.0, nearFar.x);
                double tf = Math.min(1.0, nearFar.y);
                if (tf > tn) {
                    addLoss(o.material(), (tf - tn) * len, tlOut);
                }
            }
        }
        for (MeshOccluder m : meshes) {
            float[] v = m.vertices();
            int[] idx = m.indices();
            for (int t = 0; t < idx.length; t += 3) {
                v0.set(v[idx[t] * 3], v[idx[t] * 3 + 1], v[idx[t] * 3 + 2]);
                v1.set(v[idx[t + 1] * 3], v[idx[t + 1] * 3 + 1], v[idx[t + 1] * 3 + 2]);
                v2.set(v[idx[t + 2] * 3], v[idx[t + 2] * 3 + 1], v[idx[t + 2] * 3 + 2]);
                float hit = Intersectionf.intersectRayTriangle(from, dir, v0, v1, v2, 1.0e-7f);
                if (hit > 0f && hit < 1f) {
                    addLoss(m.material(), m.thickness(), tlOut);
                }
            }
        }
    }

    private static void addLoss(AcousticMaterial material, double thickness, double[] tlOut) {
        for (int b = 0; b < tlOut.length; b++) {
            tlOut[b] += material.transmissionLossDb(b, thickness);
        }
    }
}
