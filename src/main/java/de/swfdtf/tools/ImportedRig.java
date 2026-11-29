package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;

/**
 * Formatneutrales Zwischenmodell eines importierten Rigs für {@link SkeletonImporter} ({@code #4827}).
 *
 * <p>Bones liegen bereits topologisch sortiert vor (Eltern vor Kindern). Lokale Transformationen als
 * {@code tx ty tz qx qy qz qw sx sy sz}, inverse Bind-Matrizen spaltenweise (oder {@code null}, wenn der Bone kein
 * Skin-Gelenk ist), Skin-Gewichte je Vertex mit vier Einflüssen in Bone-Indizes.</p>
 */
final class ImportedRig {

    /** Wertet die lokale Transformation eines Bones zu einer Zeit aus. */
    @FunctionalInterface
    interface TrackSampler {
        /**
         * Schreibt die lokale Transformation (10 Floats) eines Bones zur Zeit {@code time}.
         *
         * @param bone Bone-Index
         * @param time Zeit in Sekunden
         * @param rest Ruhetransformation des Bones (für nicht animierte Kanäle)
         * @param out Ziel
         */
        void sample(int bone, double time, float[] rest, float[] out);
    }

    /**
     * Animation des Rigs.
     *
     * @param name Name
     * @param duration Dauer in Sekunden
     * @param sampler Auswertung je Bone
     */
    record Animation(String name, double duration, TrackSampler sampler) {
    }

    final List<String> names = new ArrayList<>();
    final List<Integer> parents = new ArrayList<>();
    final List<float[]> local = new ArrayList<>();
    final List<float[]> inverseBind = new ArrayList<>();
    final List<Animation> animations = new ArrayList<>();
    int vertexCount;
    int[] skinBones = new int[0];
    float[] skinWeights = new float[0];
    /** Einheitenfaktor in Meter je Quelleinheit. */
    double unitScale = 1.0;
    /** Hochachse der Quelle: 0 = X, 1 = Y, 2 = Z. */
    int upAxis = 1;
    /** Vorzeichen der Hochachse. */
    int upSign = 1;

    int add(String name, int parent, float[] localTrs, float[] ibm) {
        names.add(name);
        parents.add(parent);
        local.add(localTrs);
        inverseBind.add(ibm);
        return names.size() - 1;
    }

    int boneCount() {
        return names.size();
    }
}
