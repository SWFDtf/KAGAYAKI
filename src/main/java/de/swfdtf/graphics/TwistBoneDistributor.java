package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Verteilung der Längsachsen-Rotation (Twist) auf Hilfsknochen gegen Candy-Wrapper-Artefakte ({@code #4863}).
 *
 * <p>Zerlegt die Rotation eines Quell-Bones per Swing-Twist-Zerlegung entlang einer lokalen Knochenachse und
 * schreibt abgestufte Anteile des Twist-Winkels auf die registrierten Hilfs-Bones (z. B. Unterarm oder
 * Oberschenkel). Dadurch verteilt sich eine 180°-Drehung gleichmäßig über mehrere Gelenkabschnitte und bewahrt
 * die Querschnittsfläche beim Linear-Blend-Skinning.</p>
 */
public final class TwistBoneDistributor {

    private final int sourceBone;
    private final int[] twistBones;
    private final float[] weights;
    private final Vector3f twistAxis;

    /**
     * Erzeugt einen Verteiler mit gleichmäßig gestaffelten Gewichten ({@code 1/(N+1), 2/(N+1), ..., N/(N+1)}).
     *
     * @param skeleton Skelett
     * @param sourceBone Name des End-Bones (z. B. Handgelenk)
     * @param twistBoneNames Namen der Hilfs-Bones vom proximalen zum distalen Ende
     * @param axisX lokale Twist-Achse X
     * @param axisY lokale Twist-Achse Y
     * @param axisZ lokale Twist-Achse Z
     * @throws IllegalArgumentException bei unbekannten Bones, leerer Liste oder Nullachse
     */
    public TwistBoneDistributor(SkeletonAsset skeleton, String sourceBone, String[] twistBoneNames,
                                float axisX, float axisY, float axisZ) {
        this(skeleton, sourceBone, twistBoneNames, uniformWeights(twistBoneNames.length), axisX, axisY, axisZ);
    }

    /**
     * Erzeugt einen Verteiler mit expliziten Gewichten je Hilfs-Bone.
     *
     * @param skeleton Skelett
     * @param sourceBone Name des End-Bones
     * @param twistBoneNames Namen der Hilfs-Bones
     * @param weights Anteil des Gesamt-Twists je Hilfs-Bone (in {@code [0, 1]})
     * @param axisX lokale Twist-Achse X
     * @param axisY lokale Twist-Achse Y
     * @param axisZ lokale Twist-Achse Z
     * @throws IllegalArgumentException bei inkonsistenten Arrays oder ungültigen Parametern
     */
    public TwistBoneDistributor(SkeletonAsset skeleton, String sourceBone, String[] twistBoneNames,
                                float[] weights, float axisX, float axisY, float axisZ) {
        Objects.requireNonNull(skeleton, "skeleton");
        Objects.requireNonNull(twistBoneNames, "twistBoneNames");
        Objects.requireNonNull(weights, "weights");
        if (twistBoneNames.length == 0 || twistBoneNames.length != weights.length) {
            throw new IllegalArgumentException("Mindestens ein Twist-Bone mit passender Gewichtsliste nötig");
        }
        this.twistAxis = new Vector3f(axisX, axisY, axisZ);
        if (this.twistAxis.lengthSquared() < 1e-8f) {
            throw new IllegalArgumentException("Twist-Achse darf nicht null sein");
        }
        this.twistAxis.normalize();
        this.sourceBone = RigPose.require(skeleton, sourceBone);
        this.twistBones = new int[twistBoneNames.length];
        this.weights = weights.clone();
        for (int i = 0; i < twistBoneNames.length; i++) {
            this.twistBones[i] = RigPose.require(skeleton, twistBoneNames[i]);
        }
    }

    private static float[] uniformWeights(int count) {
        float[] w = new float[count];
        for (int i = 0; i < count; i++) {
            w[i] = (i + 1f) / (count + 1f);
        }
        return w;
    }

    /**
     * Berechnet den vorzeichenbehafteten Twist-Winkel eines Quaternions um eine normierte Achse.
     *
     * @param q Rotation
     * @param axis normierte Twist-Achse
     * @return Twist-Winkel in Radiant in {@code [-π, π]}
     */
    public static float extractTwistAngle(Quaternionf q, Vector3f axis) {
        float dot = q.x * axis.x + q.y * axis.y + q.z * axis.z;
        float tx = axis.x * dot;
        float ty = axis.y * dot;
        float tz = axis.z * dot;
        float tw = q.w;
        float len = (float) Math.sqrt(tx * tx + ty * ty + tz * tz + tw * tw);
        if (len < 1e-8f) {
            return 0f;
        }
        tx /= len;
        ty /= len;
        tz /= len;
        tw /= len;
        if (tw < 0f) {
            tx = -tx;
            ty = -ty;
            tz = -tz;
            tw = -tw;
        }
        float proj = tx * axis.x + ty * axis.y + tz * axis.z;
        return 2f * (float) Math.atan2(proj, tw);
    }

    /**
     * Überträgt den Twist-Anteil des Quell-Bones auf alle Hilfs-Bones im {@link PoseBuffer}.
     *
     * @param pose Pose-Puffer (Twist-Bones werden in-place aktualisiert)
     * @param poseIndex Pose-Index
     * @return extrahierter Gesamt-Twistwinkel in Radiant
     */
    public float distribute(PoseBuffer pose, int poseIndex) {
        Objects.requireNonNull(pose, "pose");
        Quaternionf src = new Quaternionf(
                pose.get(PoseBuffer.QX, poseIndex, sourceBone),
                pose.get(PoseBuffer.QY, poseIndex, sourceBone),
                pose.get(PoseBuffer.QZ, poseIndex, sourceBone),
                pose.get(PoseBuffer.QW, poseIndex, sourceBone)).normalize();
        float twistAngle = extractTwistAngle(src, twistAxis);
        Quaternionf qTwist = new Quaternionf();
        for (int i = 0; i < twistBones.length; i++) {
            qTwist.fromAxisAngleRad(twistAxis, twistAngle * weights[i]).normalize();
            int b = twistBones[i];
            pose.set(PoseBuffer.QX, poseIndex, b, qTwist.x);
            pose.set(PoseBuffer.QY, poseIndex, b, qTwist.y);
            pose.set(PoseBuffer.QZ, poseIndex, b, qTwist.z);
            pose.set(PoseBuffer.QW, poseIndex, b, qTwist.w);
        }
        return twistAngle;
    }

    /**
     * Liefert das Gewicht eines Hilfs-Bones.
     *
     * @param index Index in der Twist-Bone-Liste
     * @return Gewicht
     */
    public float weight(int index) {
        return weights[index];
    }

    /**
     * Liefert die Anzahl der Hilfs-Bones.
     *
     * @return Anzahl Twist-Bones
     */
    public int twistBoneCount() {
        return twistBones.length;
    }
}
