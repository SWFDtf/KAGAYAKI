package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Iterativer Ganzkörper-IK-Solver ({@code #4834}) mit Effektoren für Hände, Füße, Kopf und Becken.
 *
 * <p>Je Iteration: (1) Jacobian-Transpose über Arm-, Wirbelsäulen- und Beckenrotationen für Hand- und
 * Kopfziele, (2) Verschieben des Beckens, sodass die horizontale Schwerpunktlage erhalten bleibt (oder zum
 * Beckenziel), (3) analytische Zwei-Gelenk-IK der Beine, damit die Füße stehen bleiben. Geändert werden nur
 * Rotationen und die Beckentranslation, Bone-Längen bleiben dadurch erhalten.</p>
 *
 * <p>Liegt ein Handziel in Armreichweite, bleibt der Rumpf in Ruhe; erst darüber hinaus beugt er sich mit,
 * begrenzt je Gelenk (Standard: Wirbelsäule 35°, Becken 45°).</p>
 */
public final class FullBodyIkSolver {

    /** Effektoren des Solvers. */
    public enum Effector {
        /** Linke Hand. */
        LEFT_HAND,
        /** Rechte Hand. */
        RIGHT_HAND,
        /** Linker Fuß. */
        LEFT_FOOT,
        /** Rechter Fuß. */
        RIGHT_FOOT,
        /** Kopf. */
        HEAD,
        /** Becken. */
        PELVIS
    }

    private static final float SPINE_LIMIT = (float) Math.toRadians(35);
    private static final float PELVIS_LIMIT = (float) Math.toRadians(45);
    private static final float PELVIS_STIFFNESS = 0.3f;
    private static final float MAX_STEP = 0.1f;
    private static final float TOLERANCE = 1e-3f;
    private static final int MAX_ITERATIONS = 300;

    private final RigPose rig;
    private final Map<Effector, Integer> bones = new EnumMap<>(Effector.class);
    private final Map<Effector, Vector3f> targets = new EnumMap<>(Effector.class);
    private final float[] limits;
    private final float[] masses;
    private final Vector3f kneeForward = new Vector3f(0f, 0f, 1f);
    private float comWeight = 1f;

    /**
     * Erstellt den Solver.
     *
     * @param skeleton Skelett; unter Händen und Füßen werden je zwei Vorfahren als Gliedmaße verwendet
     * @param effectorBones Bone-Name je Effektor (alle sechs)
     * @throws IllegalArgumentException bei fehlenden oder unbekannten Bones
     */
    public FullBodyIkSolver(SkeletonAsset skeleton, Map<Effector, String> effectorBones) {
        this.rig = new RigPose(skeleton);
        for (Effector e : Effector.values()) {
            String name = effectorBones.get(e);
            if (name == null) {
                throw new IllegalArgumentException("Kein Bone für " + e);
            }
            bones.put(e, RigPose.require(skeleton, name));
        }
        int n = skeleton.boneCount();
        this.limits = new float[n];
        this.masses = new float[n];
        for (int i = 0; i < n; i++) {
            limits[i] = (float) Math.PI;
            masses[i] = 1f;
        }
        for (Effector hand : List.of(Effector.LEFT_HAND, Effector.RIGHT_HAND)) {
            int upperArm = skeleton.parent(skeleton.parent(bones.get(hand)));
            for (int b = skeleton.parent(upperArm); b >= 0; b = skeleton.parent(b)) {
                limits[b] = b == bones.get(Effector.PELVIS) ? PELVIS_LIMIT : SPINE_LIMIT;
            }
        }
    }

    /**
     * Setzt ein Ziel im Modellraum. Füße ohne Ziel bleiben an ihrer Ausgangsposition.
     *
     * @param effector Effektor
     * @param target Zielposition
     */
    public void setTarget(Effector effector, Vector3f target) {
        targets.put(effector, new Vector3f(target));
    }

    /**
     * Entfernt ein Ziel.
     *
     * @param effector Effektor
     */
    public void clearTarget(Effector effector) {
        targets.remove(effector);
    }

    /**
     * Setzt die Grenze eines Gelenks gegenüber der Eingangspose.
     *
     * @param bone Bone-Name
     * @param maxAngle Winkel in Radiant
     */
    public void setJointLimit(String bone, float maxAngle) {
        limits[RigPose.require(rig.skeleton, bone)] = maxAngle;
    }

    /**
     * Setzt die Masse eines Bones für die Schwerpunktberechnung (Standard 1).
     *
     * @param bone Bone-Name
     * @param mass Masse
     */
    public void setMass(String bone, float mass) {
        masses[RigPose.require(rig.skeleton, bone)] = mass;
    }

    /**
     * Setzt die Stärke der Schwerpunkt-Erhaltung.
     *
     * @param weight 0 = aus, 1 = voll
     */
    public void setCenterOfMassWeight(float weight) {
        this.comWeight = weight;
    }

    /**
     * Berechnet den Massenschwerpunkt einer Pose.
     *
     * @param pose Pose
     * @param poseIndex Posenindex
     * @return Schwerpunkt im Modellraum
     */
    public Vector3f centerOfMass(PoseBuffer pose, int poseIndex) {
        rig.load(pose, poseIndex);
        return centerOfMass();
    }

    /**
     * Löst die IK ausgehend von der übergebenen Pose.
     *
     * @param pose Pose (Rotationen und Beckentranslation werden geändert)
     * @param poseIndex Posenindex
     * @return größter Restabstand der Hand-, Kopf- und Fußziele
     */
    public float solve(PoseBuffer pose, int poseIndex) {
        rig.load(pose, poseIndex);
        int pelvis = bones.get(Effector.PELVIS);
        Quaternionf[] start = new Quaternionf[rig.skeleton.boneCount()];
        for (int b = 0; b < start.length; b++) {
            start[b] = rig.localRotation(b, new Quaternionf());
        }
        Vector3f startCom = centerOfMass();
        List<Integer> effectors = new ArrayList<>();
        List<Vector3f> goals = new ArrayList<>();
        float[] weights = jointWeights(effectors, goals);

        Vector3f[] feet = new Vector3f[2];
        Quaternionf[] footRotations = new Quaternionf[2];
        Effector[] footEffectors = {Effector.LEFT_FOOT, Effector.RIGHT_FOOT};
        for (int i = 0; i < 2; i++) {
            int foot = bones.get(footEffectors[i]);
            Vector3f t = targets.get(footEffectors[i]);
            feet[i] = new Vector3f(t != null ? t : rig.position[foot]);
            footRotations[i] = new Quaternionf(rig.rotation[foot]);
        }

        Vector3f pelvisTarget = targets.get(Effector.PELVIS);
        for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
            jacobianStep(effectors, goals, weights, start);
            Vector3f move = new Vector3f();
            if (pelvisTarget != null) {
                move.set(pelvisTarget).sub(rig.position[pelvis]);
            } else {
                move.set(startCom).sub(centerOfMass()).mul(0.5f * comWeight);
                move.y = 0f;
            }
            rig.setWorldPosition(pelvis, new Vector3f(rig.position[pelvis]).add(move));
            float drop = 0f;
            for (int i = 0; i < 2; i++) {
                int foot = bones.get(footEffectors[i]);
                drop = Math.max(drop, rig.dropNeeded(thigh(foot), rig.skeleton.parent(foot), foot, feet[i]));
            }
            if (drop > 0f) {
                rig.setWorldPosition(pelvis, new Vector3f(rig.position[pelvis]).sub(0f, drop, 0f));
            }
            for (int i = 0; i < 2; i++) {
                int foot = bones.get(footEffectors[i]);
                int knee = rig.skeleton.parent(foot);
                Vector3f pole = new Vector3f(kneeForward).mul(rig.chainLength(thigh(foot), knee, foot))
                        .add(rig.position[knee]);
                rig.solveTwoBone(thigh(foot), knee, foot, feet[i], pole);
                rig.setWorldRotation(foot, footRotations[i]);
            }
            if (move.lengthSquared() < TOLERANCE * TOLERANCE * 0.01f && error(effectors, goals) < TOLERANCE) {
                break;
            }
        }
        float error = error(effectors, goals);
        for (int i = 0; i < 2; i++) {
            error = Math.max(error, rig.position[bones.get(footEffectors[i])].distance(feet[i]));
        }
        rig.storeRotations(pose, poseIndex);
        for (int ch = PoseBuffer.TX; ch <= PoseBuffer.TZ; ch++) {
            pose.set(ch, poseIndex, pelvis, rig.local[pelvis * PoseBuffer.FLOATS_PER_BONE + ch]);
        }
        return error;
    }

    private int thigh(int foot) {
        return rig.skeleton.parent(rig.skeleton.parent(foot));
    }

    /** Gelenkgewichte aus den gesetzten Hand-/Kopfzielen; füllt Effektor- und Ziellisten. */
    private float[] jointWeights(List<Integer> effectors, List<Vector3f> goals) {
        SkeletonAsset sk = rig.skeleton;
        float[] weights = new float[sk.boneCount()];
        for (Effector e : List.of(Effector.LEFT_HAND, Effector.RIGHT_HAND, Effector.HEAD)) {
            Vector3f target = targets.get(e);
            if (target == null) {
                continue;
            }
            int end = bones.get(e);
            effectors.add(end);
            goals.add(target);
            int firstTorso = sk.parent(end);
            float torso = 1f;
            if (e != Effector.HEAD) {
                int elbow = sk.parent(end);
                int upperArm = sk.parent(elbow);
                weights[elbow] = 1f;
                weights[upperArm] = 1f;
                firstTorso = sk.parent(upperArm);
                float arm = rig.chainLength(upperArm, elbow, end);
                float excess = rig.position[upperArm].distance(target) - 0.9f * arm;
                torso = Math.max(0f, Math.min(1f, excess / (0.1f * arm)));
            }
            // Der Rumpf endet am Becken; ein Root-Bone darüber wird nie gedreht.
            for (int b = firstTorso; b >= 0; b = sk.parent(b)) {
                boolean pelvis = b == bones.get(Effector.PELVIS);
                weights[b] = Math.max(weights[b], pelvis ? torso * PELVIS_STIFFNESS : torso);
                if (pelvis) {
                    break;
                }
            }
        }
        return weights;
    }

    private void jacobianStep(List<Integer> effectors, List<Vector3f> goals, float[] weights, Quaternionf[] start) {
        if (effectors.isEmpty()) {
            return;
        }
        int n = weights.length;
        Vector3f[] gradient = new Vector3f[n];
        for (int j = 0; j < n; j++) {
            gradient[j] = new Vector3f();
        }
        for (int e = 0; e < effectors.size(); e++) {
            int end = effectors.get(e);
            Vector3f error = new Vector3f(goals.get(e)).sub(rig.position[end]);
            for (int j = rig.skeleton.parent(end); j >= 0; j = rig.skeleton.parent(j)) {
                gradient[j].add(new Vector3f(rig.position[end]).sub(rig.position[j]).cross(error).mul(weights[j]));
            }
        }
        float numerator = 0f;
        float denominator = 0f;
        for (int e = 0; e < effectors.size(); e++) {
            int end = effectors.get(e);
            Vector3f error = new Vector3f(goals.get(e)).sub(rig.position[end]);
            Vector3f predicted = new Vector3f();
            for (int j = rig.skeleton.parent(end); j >= 0; j = rig.skeleton.parent(j)) {
                predicted.add(new Vector3f(gradient[j]).cross(new Vector3f(rig.position[end]).sub(rig.position[j])));
            }
            numerator += error.dot(predicted);
            denominator += predicted.lengthSquared();
        }
        if (denominator < 1e-12f) {
            return;
        }
        float alpha = numerator / denominator;
        for (int j = 0; j < n; j++) {
            float length = gradient[j].length();
            if (length > 1e-9f) {
                float angle = Math.min(MAX_STEP, alpha * length);
                rig.rotateWorld(j, new Quaternionf().rotationAxis(angle, new Vector3f(gradient[j]).div(length)));
                rig.clampRotation(j, start[j], limits[j]);
            }
        }
    }

    private float error(List<Integer> effectors, List<Vector3f> goals) {
        float max = 0f;
        for (int e = 0; e < effectors.size(); e++) {
            max = Math.max(max, rig.position[effectors.get(e)].distance(goals.get(e)));
        }
        return max;
    }

    private Vector3f centerOfMass() {
        Vector3f sum = new Vector3f();
        float total = 0f;
        for (int b = 0; b < masses.length; b++) {
            sum.add(new Vector3f(rig.position[b]).mul(masses[b]));
            total += masses[b];
        }
        return sum.div(total);
    }
}
