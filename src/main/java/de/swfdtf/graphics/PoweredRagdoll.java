package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Objects;

/**
 * Ragdoll-Animations-Blending über PD-Motoren pro Gelenk ({@code #4858}).
 *
 * <p>Simuliert je Bone eine lokale Orientierung und Winkelgeschwindigkeit mit einem Proportional-Differential-Regler
 * (PD-Motor), der die simulierte Pose sanft zur Ziel-Animationspose zieht. Ein Trefferimpuls über
 * {@link #applyHitImpulse} versetzt den getroffenen Bone in Bewegung und reduziert kurzzeitig das Motorgewicht;
 * anschließend blendet eine Smoothstep-Rampe den Motor zurück auf volle Stärke, sodass der Charakter ohne
 * Pose-Sprung innerhalb von &le; 1 s zur Animation zurückkehrt.</p>
 *
 * <p>Verwendet Substepping ({@value #MAX_SUBSTEP} s), um auch bei größeren Frame-Zeitschritten stabil zu bleiben.
 * Nicht thread-sicher.</p>
 */
public final class PoweredRagdoll {

    private static final float MAX_SUBSTEP = 1f / 240f;
    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    private final SkeletonAsset skeleton;
    private final int boneCount;
    private final Quaternionf[] simRot;
    private final Vector3f[] omega;
    private final float[] kp;
    private final float[] kd;
    private final float[] motorBaseWeight;
    private final float[] recoveryElapsed;
    private final float[] recoveryDuration;

    private final Quaternionf targetRot = new Quaternionf();
    private final Quaternionf errRot = new Quaternionf();
    private final Quaternionf stepRot = new Quaternionf();

    /**
     * Erzeugt einen Powered-Ragdoll mit kritisch gedämpften Standard-PD-Werten ({@code kp = 220},
     * {@code kd = 2·sqrt(kp)}).
     *
     * @param skeleton Skelett
     */
    public PoweredRagdoll(SkeletonAsset skeleton) {
        this(skeleton, 220f, (float) (2.0 * Math.sqrt(220.0)));
    }

    /**
     * Erzeugt einen Powered-Ragdoll mit wählbaren globalen PD-Konstanten.
     *
     * @param skeleton Skelett
     * @param stiffness Federsteifigkeit {@code kp} (&gt; 0)
     * @param damping Dämpfung {@code kd} (&ge; 0)
     * @throws IllegalArgumentException bei ungültigen Reglerwerten
     */
    public PoweredRagdoll(SkeletonAsset skeleton, float stiffness, float damping) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        if (!(stiffness > 0f) || !(damping >= 0f)) {
            throw new IllegalArgumentException("stiffness > 0 und damping >= 0 erforderlich");
        }
        this.boneCount = skeleton.boneCount();
        this.simRot = new Quaternionf[boneCount];
        this.omega = new Vector3f[boneCount];
        this.kp = new float[boneCount];
        this.kd = new float[boneCount];
        this.motorBaseWeight = new float[boneCount];
        this.recoveryElapsed = new float[boneCount];
        this.recoveryDuration = new float[boneCount];
        float[] bind = skeleton.bindLocalPose();
        for (int b = 0; b < boneCount; b++) {
            int o = b * F;
            simRot[b] = new Quaternionf(bind[o + 3], bind[o + 4], bind[o + 5], bind[o + 6]).normalize();
            omega[b] = new Vector3f();
            kp[b] = stiffness;
            kd[b] = damping;
            motorBaseWeight[b] = 1f;
            recoveryElapsed[b] = 1f;
            recoveryDuration[b] = 0.35f;
        }
    }

    /**
     * Übernimmt eine Animationspose sofort als Zustand (Winkelgeschwindigkeiten werden genullt).
     *
     * @param pose Pose-Puffer
     * @param poseIndex Pose-Index
     */
    public void resetToPose(PoseBuffer pose, int poseIndex) {
        Objects.requireNonNull(pose, "pose");
        for (int b = 0; b < boneCount; b++) {
            simRot[b].set(
                    pose.get(PoseBuffer.QX, poseIndex, b),
                    pose.get(PoseBuffer.QY, poseIndex, b),
                    pose.get(PoseBuffer.QZ, poseIndex, b),
                    pose.get(PoseBuffer.QW, poseIndex, b)).normalize();
            omega[b].zero();
            motorBaseWeight[b] = 1f;
            recoveryElapsed[b] = recoveryDuration[b];
        }
    }

    /**
     * Setzt die PD-Parameter für einen einzelnen Bone.
     *
     * @param bone Bone-Index
     * @param stiffness Steifigkeit (&gt; 0)
     * @param damping Dämpfung (&ge; 0)
     */
    public void setBoneGains(int bone, float stiffness, float damping) {
        if (!(stiffness > 0f) || !(damping >= 0f)) {
            throw new IllegalArgumentException("stiffness > 0 und damping >= 0 erforderlich");
        }
        kp[bone] = stiffness;
        kd[bone] = damping;
    }

    /**
     * Löst einen lokalen Drehimpuls (Treffer) an einem Bone aus und startet die sanfte Rückkehr zur Animation.
     *
     * @param bone Bone-Index
     * @param ix Winkelgeschwindigkeits-Impuls X in rad/s
     * @param iy Winkelgeschwindigkeits-Impuls Y in rad/s
     * @param iz Winkelgeschwindigkeits-Impuls Z in rad/s
     * @param hitMotorWeight anfängliches Motorgewicht direkt nach dem Treffer ({@code [0, 1]})
     * @param rampSeconds Dauer der Smoothstep-Rampe zurück auf volles Motorgewicht (&gt; 0)
     */
    public void applyHitImpulse(int bone, float ix, float iy, float iz, float hitMotorWeight, float rampSeconds) {
        if (!(rampSeconds > 0f)) {
            throw new IllegalArgumentException("rampSeconds muss > 0 sein");
        }
        omega[bone].add(ix, iy, iz);
        motorBaseWeight[bone] = Math.max(0f, Math.min(1f, hitMotorWeight));
        recoveryElapsed[bone] = 0f;
        recoveryDuration[bone] = rampSeconds;
    }

    /**
     * Schreitet die PD-Simulation um {@code dt} Sekunden fort und nähert sich {@code targetPose}.
     *
     * @param targetPose Ziel-Animationspose
     * @param poseIndex Pose-Index in {@code targetPose}
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void step(PoseBuffer targetPose, int poseIndex, float dt) {
        Objects.requireNonNull(targetPose, "targetPose");
        if (!(dt > 0f)) {
            return;
        }
        int substeps = Math.max(1, (int) Math.ceil(dt / MAX_SUBSTEP));
        float h = dt / substeps;
        for (int s = 0; s < substeps; s++) {
            for (int b = 0; b < boneCount; b++) {
                targetRot.set(
                        targetPose.get(PoseBuffer.QX, poseIndex, b),
                        targetPose.get(PoseBuffer.QY, poseIndex, b),
                        targetPose.get(PoseBuffer.QZ, poseIndex, b),
                        targetPose.get(PoseBuffer.QW, poseIndex, b)).normalize();

                if (recoveryElapsed[b] < recoveryDuration[b]) {
                    recoveryElapsed[b] = Math.min(recoveryDuration[b], recoveryElapsed[b] + h);
                }
                float u = recoveryDuration[b] > 0f ? recoveryElapsed[b] / recoveryDuration[b] : 1f;
                float smooth = u * u * (3f - 2f * u);
                float weight = motorBaseWeight[b] + (1f - motorBaseWeight[b]) * smooth;

                // Kürzester Fehler-Quaternion: qErr = qTarget * conj(qSim)
                errRot.set(simRot[b]).conjugate().premul(targetRot).normalize();
                if (errRot.w < 0f) {
                    errRot.x = -errRot.x;
                    errRot.y = -errRot.y;
                    errRot.z = -errRot.z;
                    errRot.w = -errRot.w;
                }
                float sinHalf = (float) Math.sqrt(
                        errRot.x * errRot.x + errRot.y * errRot.y + errRot.z * errRot.z);
                float ex = 0f;
                float ey = 0f;
                float ez = 0f;
                if (sinHalf > 1e-6f) {
                    float angle = 2f * (float) Math.atan2(sinHalf, errRot.w);
                    float scale = angle / sinHalf;
                    ex = errRot.x * scale;
                    ey = errRot.y * scale;
                    ez = errRot.z * scale;
                }

                float k = kp[b] * weight;
                float d = kd[b];
                Vector3f w = omega[b];
                w.x += (k * ex - d * w.x) * h;
                w.y += (k * ey - d * w.y) * h;
                w.z += (k * ez - d * w.z) * h;

                float speed = w.length();
                if (speed > 1e-6f) {
                    float halfAngle = 0.5f * speed * h;
                    float sHalf = (float) Math.sin(halfAngle) / speed;
                    stepRot.set(w.x * sHalf, w.y * sHalf, w.z * sHalf, (float) Math.cos(halfAngle));
                    simRot[b].premul(stepRot).normalize();
                }
            }
        }
    }

    /**
     * Schreibt die simulierte Pose in {@code out} (Translation und Skalierung werden aus {@code targetPose}
     * übernommen).
     *
     * @param targetPose Basis-Animationspose für Translation/Skalierung
     * @param targetIndex Pose-Index in {@code targetPose}
     * @param out Zielpuffer
     * @param outIndex Pose-Index in {@code out}
     */
    public void writePose(PoseBuffer targetPose, int targetIndex, PoseBuffer out, int outIndex) {
        for (int b = 0; b < boneCount; b++) {
            Quaternionf q = simRot[b];
            out.setBone(outIndex, b,
                    targetPose.get(PoseBuffer.TX, targetIndex, b),
                    targetPose.get(PoseBuffer.TY, targetIndex, b),
                    targetPose.get(PoseBuffer.TZ, targetIndex, b),
                    q.x, q.y, q.z, q.w,
                    targetPose.get(PoseBuffer.SX, targetIndex, b),
                    targetPose.get(PoseBuffer.SY, targetIndex, b),
                    targetPose.get(PoseBuffer.SZ, targetIndex, b));
        }
    }

    /**
     * Liefert das aktuelle effektive Motorgewicht eines Bones in {@code [0, 1]}.
     *
     * @param bone Bone-Index
     * @return Motorgewicht
     */
    public float motorWeight(int bone) {
        float u = recoveryDuration[bone] > 0f ? recoveryElapsed[bone] / recoveryDuration[bone] : 1f;
        float smooth = u * u * (3f - 2f * u);
        return motorBaseWeight[bone] + (1f - motorBaseWeight[bone]) * smooth;
    }

    /**
     * Liefert den größten Winkelfehler (in Radiant) zwischen simulierter Pose und {@code targetPose}.
     *
     * @param targetPose Ziel-Animationspose
     * @param poseIndex Pose-Index
     * @return maximaler Winkelfehler über alle Bones in Radiant
     */
    public float maxAngleError(PoseBuffer targetPose, int poseIndex) {
        float max = 0f;
        for (int b = 0; b < boneCount; b++) {
            targetRot.set(
                    targetPose.get(PoseBuffer.QX, poseIndex, b),
                    targetPose.get(PoseBuffer.QY, poseIndex, b),
                    targetPose.get(PoseBuffer.QZ, poseIndex, b),
                    targetPose.get(PoseBuffer.QW, poseIndex, b)).normalize();
            errRot.set(simRot[b]).conjugate().premul(targetRot).normalize();
            float a = RigPose.angle(errRot);
            if (a > max) {
                max = a;
            }
        }
        return max;
    }

    /**
     * Liefert das Skelett.
     *
     * @return Skelett
     */
    public SkeletonAsset skeleton() {
        return skeleton;
    }
}
