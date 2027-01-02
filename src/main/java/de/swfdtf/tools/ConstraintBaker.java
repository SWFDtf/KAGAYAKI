package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;

import java.util.Objects;

/**
 * Backt prozedurale IK- und Constraint-Ergebnisse in einen statischen {@link ClipAsset} ({@code #4973}).
 *
 * <p>Tastet eine Live-Auswertung ({@link PoseEvaluator}) gleichmäßig mit der gewünschten Bildrate ab und misst
 * auf Wunsch den maximalen Rotationsfehler in Grad zwischen Live-Auswertung und gebacktem Clip.</p>
 */
public final class ConstraintBaker {

    /**
     * Lieferant einer prozedural ausgewerteten Pose zum Zeitpunkt {@code timeSeconds}.
     */
    @FunctionalInterface
    public interface PoseEvaluator {
        /**
         * Berechnet die vollständige lokale Pose zum angegebenen Zeitpunkt.
         *
         * @param timeSeconds Zeit in Sekunden
         * @param out Ziel-Pose-Puffer
         * @param poseIndex Ziel-Pose-Index
         */
        void evaluate(float timeSeconds, PoseBuffer out, int poseIndex);
    }

    /**
     * Erzeugt einen neuen Constraint-Baker.
     */
    public ConstraintBaker() {
    }

    /**
     * Backt eine prozedurale Animationsquelle in einen {@link ClipAsset}.
     *
     * @param name Name des Ziel-Clips
     * @param skeleton Ziel-Skelett
     * @param evaluator Live-Auswertung
     * @param durationSeconds Dauer in Sekunden (&ge; 0)
     * @param frameRate Abtastrate in Hz (&gt; 0)
     * @return gebackener Clip
     */
    public ClipAsset bake(String name, SkeletonAsset skeleton, PoseEvaluator evaluator,
                          float durationSeconds, float frameRate) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(skeleton, "skeleton");
        Objects.requireNonNull(evaluator, "evaluator");
        if (!(durationSeconds >= 0f) || !(frameRate > 0f)) {
            throw new IllegalArgumentException("durationSeconds >= 0 und frameRate > 0 erforderlich");
        }
        int frameCount = Math.max(1, Math.round(durationSeconds * frameRate) + 1);
        int bones = skeleton.boneCount();
        PoseBuffer scratch = new PoseBuffer(skeleton, 1);
        float[] samples = new float[frameCount * bones * PoseBuffer.FLOATS_PER_BONE];

        for (int f = 0; f < frameCount; f++) {
            float t = f / frameRate;
            evaluator.evaluate(t, scratch, 0);
            scratch.readPose(0, samples, f * bones * PoseBuffer.FLOATS_PER_BONE);
        }
        return new ClipAsset(name, bones, frameCount, frameRate, samples);
    }

    /**
     * Misst die maximale Quaternion-Winkelabweichung in Grad zwischen Live-Auswertung und gebacktem Clip über
     * alle Frames und Bones.
     *
     * @param evaluator Live-Auswertung
     * @param baked gebackener Clip
     * @param skeleton Skelett
     * @return maximaler Fehler in Grad
     */
    public static float maxRotationErrorDegrees(PoseEvaluator evaluator, ClipAsset baked, SkeletonAsset skeleton) {
        PoseBuffer livePose = new PoseBuffer(skeleton, 1);
        PoseBuffer bakedPose = new PoseBuffer(skeleton, 1);
        int bones = skeleton.boneCount();
        float maxDeg = 0f;

        for (int f = 0; f < baked.frameCount(); f++) {
            float t = f / baked.frameRate();
            evaluator.evaluate(t, livePose, 0);
            baked.sample(t, bakedPose, 0);
            for (int b = 0; b < bones; b++) {
                float dot = Math.abs(
                        livePose.get(PoseBuffer.QX, 0, b) * bakedPose.get(PoseBuffer.QX, 0, b)
                                + livePose.get(PoseBuffer.QY, 0, b) * bakedPose.get(PoseBuffer.QY, 0, b)
                                + livePose.get(PoseBuffer.QZ, 0, b) * bakedPose.get(PoseBuffer.QZ, 0, b)
                                + livePose.get(PoseBuffer.QW, 0, b) * bakedPose.get(PoseBuffer.QW, 0, b));
                float deg = (float) Math.toDegrees(2.0 * Math.acos(Math.min(1.0, dot)));
                if (deg > maxDeg) {
                    maxDeg = deg;
                }
            }
        }
        return maxDeg;
    }
}
