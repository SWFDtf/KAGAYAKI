package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * Look-At-/Aim-Constraint mit Gewichtskette ({@code #4835}): verteilt die nötige Drehung gemäß Gewichten auf
 * mehrere Bones (z. B. Wirbelsäule, Hals, Kopf) mit einer Grenze je Gelenk.
 *
 * <p>Die Grenze ist der größte erlaubte Winkel zwischen der resultierenden lokalen Rotation und der Bind-Pose.
 * Wird sie erreicht, verfällt der Überschuss; er wird nicht auf andere Gelenke umverteilt.</p>
 */
public final class AimConstraintChain {

    private static final int REFINEMENTS = 4;

    /**
     * Ein Glied der Kette.
     *
     * @param bone Bone-Name
     * @param weight Anteil an der Gesamtdrehung
     * @param maxAngle Grenze in Radiant gegenüber der Bind-Pose
     */
    public record Link(String bone, float weight, float maxAngle) {
    }

    private final RigPose rig;
    private final List<Link> links;
    private final int[] bones;
    private final Vector3f forward;

    /**
     * Erstellt die Kette.
     *
     * @param skeleton Skelett
     * @param links Glieder von der Wurzel zum Ende; jedes muss Vorfahre des nächsten sein
     * @param forwardLocal Blick-/Zielachse im Raum des letzten Bones
     * @throws IllegalArgumentException bei leerer oder unverbundener Kette
     */
    public AimConstraintChain(SkeletonAsset skeleton, List<Link> links, Vector3f forwardLocal) {
        if (links.isEmpty()) {
            throw new IllegalArgumentException("Kette ist leer");
        }
        this.rig = new RigPose(skeleton);
        this.links = List.copyOf(links);
        this.bones = new int[links.size()];
        for (int i = 0; i < bones.length; i++) {
            bones[i] = RigPose.require(skeleton, links.get(i).bone());
            if (i > 0) {
                int p = skeleton.parent(bones[i]);
                while (p >= 0 && p != bones[i - 1]) {
                    p = skeleton.parent(p);
                }
                if (p < 0) {
                    throw new IllegalArgumentException("Kette nicht verbunden bei " + links.get(i).bone());
                }
            }
        }
        this.forward = new Vector3f(forwardLocal).normalize();
    }

    /**
     * Richtet das Kettenende auf einen Punkt aus.
     *
     * @param pose animierte Pose (nur Rotationen werden geändert)
     * @param poseIndex Posenindex
     * @param target Ziel im Modellraum
     * @return verbleibender Winkel zwischen Zielachse und Ziel in Radiant
     */
    public float solve(PoseBuffer pose, int poseIndex, Vector3f target) {
        rig.load(pose, poseIndex);
        int end = bones[bones.length - 1];
        float[] original = rig.local.clone();
        Vector3f startForward = new Vector3f(forward).rotate(rig.rotation[end]);
        Vector3f eye = new Vector3f(rig.position[end]);
        // Die Drehung verschiebt das Kettenende (Parallaxe), daher mehrfach von der Ausgangspose aus nachführen.
        for (int pass = 0; pass < REFINEMENTS; pass++) {
            Vector3f wanted = new Vector3f(target).sub(eye).normalize();
            Vector3f axis = new Vector3f(startForward).cross(wanted);
            float sin = axis.length();
            float total = (float) Math.atan2(sin, startForward.dot(wanted));
            System.arraycopy(original, 0, rig.local, 0, original.length);
            rig.update();
            if (sin < 1e-6f) {
                break;
            }
            axis.div(sin);
            for (int i = 0; i < bones.length; i++) {
                Link link = links.get(i);
                rig.rotateWorld(bones[i], new Quaternionf().rotationAxis(total * link.weight(), axis));
                rig.clampRotation(bones[i], bindRotation(bones[i]), link.maxAngle());
            }
            eye.set(rig.position[end]);
        }
        rig.storeRotations(pose, poseIndex);
        return new Vector3f(forward).rotate(rig.rotation[end]).angle(new Vector3f(target).sub(rig.position[end]));
    }

    private Quaternionf bindRotation(int bone) {
        return new Quaternionf(rig.skeleton.bindValue(bone, PoseBuffer.QX), rig.skeleton.bindValue(bone, PoseBuffer.QY),
                rig.skeleton.bindValue(bone, PoseBuffer.QZ), rig.skeleton.bindValue(bone, PoseBuffer.QW));
    }
}
