package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Richtet zwei Charaktere für Interaktions-Animationen (Umarmungen, Takedowns, Tänze) an gemeinsamen
 * Kontakt-Referenzpunkten aus ({@code #4917}).
 *
 * <p>Bestimmt die Weltposition des Referenz-Bones beider Charaktere am Kontaktframe und berechnet eine
 * Root-Transformation für Charakter B, sodass beide Kontaktpunkte exakt (oder mit gewünschtem Zielabstand)
 * aufeinandertreffen.</p>
 */
public final class PairedAnimationAligner {

    /**
     * Root-Transformation eines Charakters (Position und Yaw-Drehung um die Y-Achse).
     *
     * @param x Weltposition X
     * @param y Weltposition Y
     * @param z Weltposition Z
     * @param yawRad Gierwinkel um die Y-Achse in Radiant
     */
    public record Transform(float x, float y, float z, float yawRad) {
        /**
         * Erzeugt die zugehörige {@link Matrix4f}.
         *
         * @return Transformationsmatrix
         */
        public Matrix4f toMatrix() {
            return new Matrix4f().translation(x, y, z).rotateY(yawRad);
        }
    }

    /**
     * Ergebnis der Ausrichtung beider Charaktere.
     *
     * @param actorA unveränderte Anker-Transformation von Charakter A
     * @param actorB berechnete Transformation von Charakter B
     * @param contactDistance verbleibender euklidischer Abstand der Kontaktpunkte in Metern
     */
    public record AlignmentResult(Transform actorA, Transform actorB, float contactDistance) {
    }

    /**
     * Erzeugt einen neuen Ausrichtungs-Helfer.
     */
    public PairedAnimationAligner() {
    }

    /**
     * Richtet Charakter B relativ zum fest verankerten Charakter A so aus, dass die angegebenen Bones am
     * Kontaktframe zusammenfallen.
     *
     * @param skeletonA Skelett von A
     * @param poseA Pose von A am Kontaktframe
     * @param poseIndexA Pose-Index von A
     * @param boneA Kontakt-Bone von A
     * @param anchorA feste Root-Transformation von A
     * @param skeletonB Skelett von B
     * @param poseB Pose von B am Kontaktframe
     * @param poseIndexB Pose-Index von B
     * @param boneB Kontakt-Bone von B
     * @param targetYawB gewünschte Root-Drehung von B in Radiant
     * @return Ausrichtungsergebnis mit gemessener Restabweichung
     */
    public AlignmentResult align(SkeletonAsset skeletonA, PoseBuffer poseA, int poseIndexA, int boneA,
                                 Transform anchorA,
                                 SkeletonAsset skeletonB, PoseBuffer poseB, int poseIndexB, int boneB,
                                 float targetYawB) {
        return alignWithOffset(skeletonA, poseA, poseIndexA, boneA, anchorA,
                skeletonB, poseB, poseIndexB, boneB, targetYawB, new Vector3f());
    }

    /**
     * Richtet Charakter B mit optionalem Kontakt-Versatz (in Weltkoordinaten relativ zu A's Kontaktpunkt) aus.
     *
     * @param skeletonA Skelett von A
     * @param poseA Pose von A am Kontaktframe
     * @param poseIndexA Pose-Index von A
     * @param boneA Kontakt-Bone von A
     * @param anchorA feste Root-Transformation von A
     * @param skeletonB Skelett von B
     * @param poseB Pose von B am Kontaktframe
     * @param poseIndexB Pose-Index von B
     * @param boneB Kontakt-Bone von B
     * @param targetYawB gewünschte Root-Drehung von B in Radiant
     * @param worldOffset gewünschter Versatz von B's Kontaktpunkt relativ zu A's Kontaktpunkt
     * @return Ausrichtungsergebnis mit gemessener Restabweichung
     */
    public AlignmentResult alignWithOffset(SkeletonAsset skeletonA, PoseBuffer poseA, int poseIndexA, int boneA,
                                           Transform anchorA,
                                           SkeletonAsset skeletonB, PoseBuffer poseB, int poseIndexB, int boneB,
                                           float targetYawB, Vector3f worldOffset) {
        Objects.requireNonNull(skeletonA, "skeletonA");
        Objects.requireNonNull(poseA, "poseA");
        Objects.requireNonNull(anchorA, "anchorA");
        Objects.requireNonNull(skeletonB, "skeletonB");
        Objects.requireNonNull(poseB, "poseB");
        Objects.requireNonNull(worldOffset, "worldOffset");

        Vector3f targetWorld = worldBonePosition(skeletonA, poseA, poseIndexA, boneA, anchorA, new Vector3f())
                .add(worldOffset);
        Vector3f localB = modelBonePosition(skeletonB, poseB, poseIndexB, boneB, new Vector3f());
        Vector3f rotatedB = new Matrix4f().rotateY(targetYawB).transformPosition(localB, new Vector3f());

        Transform actorB = new Transform(
                targetWorld.x - rotatedB.x,
                targetWorld.y - rotatedB.y,
                targetWorld.z - rotatedB.z,
                targetYawB);

        Vector3f actualWorldB = worldBonePosition(skeletonB, poseB, poseIndexB, boneB, actorB, new Vector3f());
        float distance = actualWorldB.distance(targetWorld);
        return new AlignmentResult(anchorA, actorB, distance);
    }

    /**
     * Berechnet die Modellraum-Position eines Bones.
     *
     * @param skeleton Skelett
     * @param pose Pose-Puffer
     * @param poseIndex Pose-Index
     * @param bone Bone-Index
     * @param out Zielvektor
     * @return {@code out}
     */
    public static Vector3f modelBonePosition(SkeletonAsset skeleton, PoseBuffer pose, int poseIndex,
                                             int bone, Vector3f out) {
        float[] models = new float[skeleton.boneCount() * 16];
        skeleton.computeModelMatrices(pose, poseIndex, models);
        int o = bone * 16 + 12;
        return out.set(models[o], models[o + 1], models[o + 2]);
    }

    /**
     * Berechnet die Weltposition eines Bones unter einer gegebenen Root-Transformation.
     *
     * @param skeleton Skelett
     * @param pose Pose-Puffer
     * @param poseIndex Pose-Index
     * @param bone Bone-Index
     * @param actor Root-Transformation
     * @param out Zielvektor
     * @return {@code out}
     */
    public static Vector3f worldBonePosition(SkeletonAsset skeleton, PoseBuffer pose, int poseIndex,
                                             int bone, Transform actor, Vector3f out) {
        Vector3f local = modelBonePosition(skeleton, pose, poseIndex, bone, new Vector3f());
        return actor.toMatrix().transformPosition(local, out);
    }
}
