package de.swfdtf.tools;

import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Builder für Animator-freundliche Control-Rigs (IK-Handles, Fußroll, Finger-Kurls) ({@code #4883}).
 *
 * <p>Übersetzt kompakte Steuerparameter auf zugrundeliegende Skelett-Bones. Der Fußroll-Controller aktiviert
 * Ferse ({@code roll < 0}), Ballen ({@code 0 < roll <= ballBreak}) und Zehen ({@code ballBreak < roll <= 1})
 * in exakt geordneter Reihenfolge.</p>
 */
public final class ControlRigBuilder {

    /**
     * Berechnete Gelenkwinkel des Fußroll-Controllers in Grad.
     *
     * @param heelDeg Fersen-Kippwinkel (&ge; 0 bei negativem Roll)
     * @param ballDeg Ballen-Abrollwinkel (&ge; 0 ab {@code roll > 0})
     * @param toeDeg Zehen-Abrollwinkel (&ge; 0 ab {@code roll > ballBreak})
     */
    public record FootRollAngles(float heelDeg, float ballDeg, float toeDeg) {
    }

    /**
     * Fußroll-Steuerung über drei geordnete Gelenke (Ferse, Ballen, Zehe).
     *
     * @param name Controller-Name
     * @param heelBone Index des Fersen-/Sprunggelenks
     * @param ballBone Index des Ballen-Bones
     * @param toeBone Index des Zehen-Bones
     * @param ballBreak Übergangswert in {@code (0, 1)} vom Ballen auf die Zehe
     * @param maxHeelDeg maximaler Fersenwinkel in Grad (&gt; 0)
     * @param maxBallDeg maximaler Ballenwinkel in Grad (&gt; 0)
     * @param maxToeDeg maximaler Zehenwinkel in Grad (&gt; 0)
     */
    public record FootRollControl(String name, int heelBone, int ballBone, int toeBone,
                                  float ballBreak, float maxHeelDeg, float maxBallDeg, float maxToeDeg) {
        /**
         * Validiert Name und Winkelparameter.
         *
         * @param name Controller-Name
         * @param heelBone Fersen-Bone
         * @param ballBone Ballen-Bone
         * @param toeBone Zehen-Bone
         * @param ballBreak Übergangswert in {@code (0, 1)}
         * @param maxHeelDeg maximaler Fersenwinkel
         * @param maxBallDeg maximaler Ballenwinkel
         * @param maxToeDeg maximaler Zehenwinkel
         */
        public FootRollControl {
            Objects.requireNonNull(name, "name");
            if (name.isBlank() || !(ballBreak > 0f && ballBreak < 1f)
                    || !(maxHeelDeg > 0f) || !(maxBallDeg > 0f) || !(maxToeDeg > 0f)) {
                throw new IllegalArgumentException("Ungültige FootRollControl-Parameter");
            }
        }

        /**
         * Berechnet die geordneten Abrollwinkel für {@code roll ∈ [-1, 1]}.
         *
         * @param roll Steuerwert (geklemmt auf {@code [-1, 1]})
         * @return Winkel für Ferse, Ballen und Zehe in Grad
         */
        public FootRollAngles evaluate(float roll) {
            float r = Math.max(-1f, Math.min(1f, roll));
            if (r < 0f) {
                return new FootRollAngles(-r * maxHeelDeg, 0f, 0f);
            }
            if (r <= ballBreak) {
                float u = r / ballBreak;
                return new FootRollAngles(0f, u * maxBallDeg, 0f);
            }
            float u = (r - ballBreak) / (1f - ballBreak);
            return new FootRollAngles(0f, maxBallDeg, u * maxToeDeg);
        }

        /**
         * Wendet die Fußroll-Winkel als lokale X-Rotationen auf einen {@link PoseBuffer} an.
         *
         * @param pose Zielpuffer
         * @param poseIndex Pose-Index
         * @param roll Steuerwert in {@code [-1, 1]}
         * @return angewendete Winkel
         */
        public FootRollAngles apply(PoseBuffer pose, int poseIndex, float roll) {
            FootRollAngles angles = evaluate(roll);
            applyLocalPitch(pose, poseIndex, heelBone, -angles.heelDeg());
            applyLocalPitch(pose, poseIndex, ballBone, angles.ballDeg());
            applyLocalPitch(pose, poseIndex, toeBone, angles.toeDeg());
            return angles;
        }
    }

    /**
     * Finger-Kurl-Steuerung über beliebig viele Fingerglieder.
     *
     * @param name Controller-Name
     * @param boneIndices Bone-Indizes der Glieder
     * @param maxCurlDeg maximaler Beugewinkel je Glied in Grad (&gt; 0)
     */
    public record FingerCurlControl(String name, int[] boneIndices, float maxCurlDeg) {
        /**
         * Validiert Name, Glieder und Winkel.
         *
         * @param name Controller-Name
         * @param boneIndices Bone-Indizes (defensiv kopiert)
         * @param maxCurlDeg maximaler Beugewinkel je Glied
         */
        public FingerCurlControl {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(boneIndices, "boneIndices");
            if (name.isBlank() || boneIndices.length == 0 || !(maxCurlDeg > 0f)) {
                throw new IllegalArgumentException("Ungültige FingerCurlControl-Parameter");
            }
            boneIndices = boneIndices.clone();
        }

        /**
         * Wendet den Kurl-Wert {@code [0, 1]} auf alle Fingerglieder an.
         *
         * @param pose Zielpuffer
         * @param poseIndex Pose-Index
         * @param curl Beugung in {@code [0, 1]}
         */
        public void apply(PoseBuffer pose, int poseIndex, float curl) {
            float c = Math.max(0f, Math.min(1f, curl));
            float deg = c * maxCurlDeg;
            for (int bone : boneIndices) {
                applyLocalPitch(pose, poseIndex, bone, deg);
            }
        }
    }

    /**
     * Gebautes Control-Rig mit unveränderlichen Controller-Listen.
     *
     * @param skeleton Ziel-Skelett
     * @param footRolls Fußroll-Controller
     * @param fingerCurls Finger-Kurl-Controller
     */
    public record ControlRig(SkeletonAsset skeleton, List<FootRollControl> footRolls,
                             List<FingerCurlControl> fingerCurls) {
    }

    private final SkeletonAsset skeleton;
    private final List<FootRollControl> footRolls = new ArrayList<>();
    private final List<FingerCurlControl> fingerCurls = new ArrayList<>();

    /**
     * Erzeugt einen Builder für das angegebene Skelett.
     *
     * @param skeleton Ziel-Skelett
     */
    public ControlRigBuilder(SkeletonAsset skeleton) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
    }

    /**
     * Fügt einen Fußroll-Controller mit Standard-Abrollwinkelgrenzen hinzu.
     *
     * @param name Controller-Name
     * @param heelBoneName Fersen-/Sprunggelenks-Bone
     * @param ballBoneName Ballen-Bone
     * @param toeBoneName Zehen-Bone
     * @return {@code this}
     */
    public ControlRigBuilder addFootRoll(String name, String heelBoneName, String ballBoneName, String toeBoneName) {
        return addFootRoll(name, heelBoneName, ballBoneName, toeBoneName, 0.5f, 35f, 45f, 60f);
    }

    /**
     * Fügt einen konfigurierbaren Fußroll-Controller hinzu.
     *
     * @param name Controller-Name
     * @param heelBoneName Fersen-/Sprunggelenks-Bone
     * @param ballBoneName Ballen-Bone
     * @param toeBoneName Zehen-Bone
     * @param ballBreak Übergangswert in {@code (0, 1)}
     * @param maxHeelDeg maximaler Fersenwinkel in Grad
     * @param maxBallDeg maximaler Ballenwinkel in Grad
     * @param maxToeDeg maximaler Zehenwinkel in Grad
     * @return {@code this}
     */
    public ControlRigBuilder addFootRoll(String name, String heelBoneName, String ballBoneName, String toeBoneName,
                                         float ballBreak, float maxHeelDeg, float maxBallDeg, float maxToeDeg) {
        int heel = requireBone(heelBoneName);
        int ball = requireBone(ballBoneName);
        int toe = requireBone(toeBoneName);
        footRolls.add(new FootRollControl(name, heel, ball, toe, ballBreak, maxHeelDeg, maxBallDeg, maxToeDeg));
        return this;
    }

    /**
     * Fügt einen Finger-Kurl-Controller hinzu.
     *
     * @param name Controller-Name
     * @param boneNames Namen der Fingerglieder
     * @param maxCurlDeg maximaler Beugewinkel je Glied in Grad
     * @return {@code this}
     */
    public ControlRigBuilder addFingerCurl(String name, List<String> boneNames, float maxCurlDeg) {
        Objects.requireNonNull(boneNames, "boneNames");
        int[] indices = new int[boneNames.size()];
        for (int i = 0; i < boneNames.size(); i++) {
            indices[i] = requireBone(boneNames.get(i));
        }
        fingerCurls.add(new FingerCurlControl(name, indices, maxCurlDeg));
        return this;
    }

    /**
     * Erstellt das fertige Control-Rig.
     *
     * @return Control-Rig
     */
    public ControlRig build() {
        return new ControlRig(
                skeleton,
                Collections.unmodifiableList(new ArrayList<>(footRolls)),
                Collections.unmodifiableList(new ArrayList<>(fingerCurls)));
    }

    private int requireBone(String name) {
        int idx = skeleton.indexOf(name);
        if (idx < 0) {
            throw new IllegalArgumentException("Unbekannter Bone: " + name);
        }
        return idx;
    }

    private static void applyLocalPitch(PoseBuffer pose, int poseIndex, int bone, float angleDeg) {
        Quaternionf q = new Quaternionf().rotateX((float) Math.toRadians(angleDeg)).normalize();
        pose.set(PoseBuffer.QX, poseIndex, bone, q.x);
        pose.set(PoseBuffer.QY, poseIndex, bone, q.y);
        pose.set(PoseBuffer.QZ, poseIndex, bone, q.z);
        pose.set(PoseBuffer.QW, poseIndex, bone, q.w);
    }
}
