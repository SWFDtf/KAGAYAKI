package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Hand-IK für zweihändig geführte Waffen und Requisiten ({@code #4836}): setzt die Nebenhand per analytischer
 * Zwei-Gelenk-IK auf den Griff-Socket der Requisite und richtet sie wie den Socket aus. Der Ellbogen-Pole wird
 * zwischen der animierten Ellbogenposition und einem Pole-Target überblendet.
 *
 * <p>Der Griff-Socket muss an einem Bone außerhalb des Nebenarms hängen (üblicherweise an der Haupthand).
 * Liegt er weiter weg als der Arm lang ist, bleibt ein Restabstand, den {@link #solve} zurückgibt.</p>
 */
public final class TwoHandedGripIk {

    private final BoneSocket grip;
    private final RigPose rig;
    private final int upperArm;
    private final int forearm;
    private final int hand;
    private final float[] model;

    /**
     * Erstellt den Constraint.
     *
     * @param skeleton Skelett
     * @param upperArm Oberarm-Bone der Nebenhand
     * @param forearm Unterarm-Bone der Nebenhand
     * @param hand Nebenhand-Bone
     * @param grip Griff-Socket der Requisite
     * @throws IllegalArgumentException bei unbekannten Bones
     */
    public TwoHandedGripIk(SkeletonAsset skeleton, String upperArm, String forearm, String hand, BoneSocket grip) {
        this.rig = new RigPose(skeleton);
        this.upperArm = RigPose.require(skeleton, upperArm);
        this.forearm = RigPose.require(skeleton, forearm);
        this.hand = RigPose.require(skeleton, hand);
        RigPose.require(skeleton, grip.bone());
        this.grip = grip;
        this.model = new float[skeleton.boneCount() * 16];
    }

    /**
     * Löst die IK auf einer animierten Pose.
     *
     * @param pose Pose (nur Rotationen werden geändert)
     * @param poseIndex Posenindex
     * @param poleTarget Ellbogen-Pole im Modellraum
     * @param poleWeight 0 = Ellbogenrichtung der Animation, 1 = Pole-Target
     * @return Abstand Nebenhand–Griff-Socket im Modellraum nach dem Lösen
     */
    public float solve(PoseBuffer pose, int poseIndex, Vector3f poleTarget, float poleWeight) {
        rig.load(pose, poseIndex);
        rig.skeleton.computeModelMatrices(rig.local, 0, model);
        Matrix4f socket = grip.modelMatrix(rig.skeleton, model);
        Vector3f target = socket.getTranslation(new Vector3f());
        Vector3f pole = new Vector3f(rig.position[forearm]).lerp(poleTarget, poleWeight);
        rig.solveTwoBone(upperArm, forearm, hand, target, pole);
        rig.setWorldRotation(hand, socket.getNormalizedRotation(new Quaternionf()));
        rig.storeRotations(pose, poseIndex);
        return rig.position[hand].distance(target);
    }
}
