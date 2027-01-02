package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Sucht beim Übergang in einen Ziel-Clip den Frame mit der geringsten Pose-Distanz als Einstiegspunkt
 * ({@code #4931}).
 *
 * <p>Bewertet jeden Frame des Ziel-Clips über die gewichtete Summe aus Positionsdifferenz und geodätischer
 * Quaternion-Winkeldifferenz je Bone (optional ohne horizontale Wurzel-Translation).</p>
 */
public final class PoseSearchTransition {

    /**
     * Suchergebnis für einen Ziel-Clip.
     *
     * @param bestFrame bester Start-Frame
     * @param bestTimeSeconds zugehörige Startzeit in Sekunden
     * @param bestError gemessene Pose-Distanz am besten Frame
     * @param frameZeroError gemessene Pose-Distanz bei naivem Start an Frame 0
     */
    public record SearchResult(int bestFrame, float bestTimeSeconds, float bestError, float frameZeroError) {
        /**
         * Relative Fehlerreduktion gegenüber Frame 0 in {@code [0, 1]}.
         *
         * @return Reduktionsanteil (z. B. {@code 0.75} für 75 % weniger Fehler)
         */
        public float errorReduction() {
            if (frameZeroError <= 1e-8f) {
                return 0f;
            }
            return Math.max(0f, (frameZeroError - bestError) / frameZeroError);
        }
    }

    private final float positionWeight;
    private final float rotationWeight;
    private final boolean ignoreRootXz;

    /**
     * Erzeugt einen Pose-Matcher mit Standardgewichten (Position 1.0, Rotation 2.0, Root-XZ ignoriert).
     */
    public PoseSearchTransition() {
        this(1.0f, 2.0f, true);
    }

    /**
     * Erzeugt einen Pose-Matcher mit konfigurierbaren Gewichtungen.
     *
     * @param positionWeight Gewicht der Bone-Positionsdistanz (&ge; 0)
     * @param rotationWeight Gewicht der Quaternion-Winkeldifferenz (&ge; 0)
     * @param ignoreRootXz {@code true}, um die horizontale Wurzelverschiebung (Bone 0, X/Z) auszublenden
     */
    public PoseSearchTransition(float positionWeight, float rotationWeight, boolean ignoreRootXz) {
        if (!(positionWeight >= 0f) || !(rotationWeight >= 0f)) {
            throw new IllegalArgumentException("Gewichte müssen >= 0 sein");
        }
        this.positionWeight = positionWeight;
        this.rotationWeight = rotationWeight;
        this.ignoreRootXz = ignoreRootXz;
    }

    /**
     * Sucht im Ziel-Clip den Frame mit der geringsten Pose-Distanz zur aktuellen Pose.
     *
     * @param current aktuelle Quell-Pose
     * @param currentIndex Index der Quell-Pose
     * @param target Ziel-Clip
     * @return Suchergebnis inklusive Vergleich zu Frame 0
     * @throws IllegalArgumentException bei abweichender Bone-Anzahl
     */
    public SearchResult findBestEntryFrame(PoseBuffer current, int currentIndex, ClipAsset target) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(target, "target");
        int bones = current.boneCount();
        if (target.boneCount() != bones) {
            throw new IllegalArgumentException("Bone-Anzahl stimmt nicht überein");
        }

        float[] cur = new float[bones * PoseBuffer.FLOATS_PER_BONE];
        float[] frame = new float[bones * PoseBuffer.FLOATS_PER_BONE];
        current.readPose(currentIndex, cur, 0);

        int bestFrame = 0;
        float bestError = Float.POSITIVE_INFINITY;
        float frameZeroError = 0f;
        int frames = target.frameCount();
        for (int f = 0; f < frames; f++) {
            target.readFrame(f, frame, 0);
            float err = poseDistance(cur, frame, bones);
            if (f == 0) {
                frameZeroError = err;
            }
            if (err < bestError) {
                bestError = err;
                bestFrame = f;
            }
        }
        return new SearchResult(bestFrame, bestFrame / target.frameRate(), bestError, frameZeroError);
    }

    /**
     * Berechnet die gewichtete Distanz zwischen zwei AoS-Posen ({@code 10} Floats je Bone).
     *
     * @param a Pose A
     * @param b Pose B
     * @param bones Bone-Anzahl
     * @return Distanz (&ge; 0)
     */
    public float poseDistance(float[] a, float[] b, int bones) {
        float sum = 0f;
        for (int bone = 0; bone < bones; bone++) {
            int o = bone * PoseBuffer.FLOATS_PER_BONE;
            float dx = (ignoreRootXz && bone == 0) ? 0f : a[o] - b[o];
            float dy = a[o + 1] - b[o + 1];
            float dz = (ignoreRootXz && bone == 0) ? 0f : a[o + 2] - b[o + 2];
            float posDist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

            float dot = Math.abs(a[o + 3] * b[o + 3] + a[o + 4] * b[o + 4]
                    + a[o + 5] * b[o + 5] + a[o + 6] * b[o + 6]);
            float angleDist = 2f * (float) Math.acos(Math.min(1f, dot));
            sum += positionWeight * posDist + rotationWeight * angleDist;
        }
        return sum / bones;
    }
}
