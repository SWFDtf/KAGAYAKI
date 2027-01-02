package de.swfdtf.tools;

import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.joml.Quaternionf;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Bibliothek für benannte Teilposen (z. B. Hände, Gesicht) mit Gewichtung und Links-Rechts-Spiegelung
 * ({@code #4935}).
 *
 * <p>Spiegelt Knochennamen automatisch über gängige L/R-Konventionen ({@code _L/_R}, {@code .L/.R},
 * {@code Left/Right} sowie camelCase-Suffixe {@code L/R}) und reflektiert lokale Translationen/Quaternionen an der
 * YZ-Spiegelebene ({@code tx → -tx}, {@code qy → -qy}, {@code qz → -qz}).</p>
 */
public final class RigPoseLibrary {

    /**
     * Gespeicherte lokale Transformation eines einzelnen Bones.
     *
     * @param boneName Bone-Name
     * @param tx Translation X
     * @param ty Translation Y
     * @param tz Translation Z
     * @param qx Quaternion X
     * @param qy Quaternion Y
     * @param qz Quaternion Z
     * @param qw Quaternion W
     * @param sx Skalierung X
     * @param sy Skalierung Y
     * @param sz Skalierung Z
     */
    public record BonePose(String boneName, float tx, float ty, float tz,
                           float qx, float qy, float qz, float qw,
                           float sx, float sy, float sz) {
    }

    /**
     * Benannte Teilpose als Menge von Bone-Einträgen.
     *
     * @param name eindeutiger Posenname
     * @param bones Einträge je Bone-Name
     */
    public record PartialPose(String name, Map<String, BonePose> bones) {
        /**
         * Kopiert die Bone-Einträge unveränderlich.
         *
         * @param name Posenname
         * @param bones Bone-Transformationen
         */
        public PartialPose {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(bones, "bones");
            bones = Collections.unmodifiableMap(new LinkedHashMap<>(bones));
        }
    }

    private final Map<String, PartialPose> poses = new LinkedHashMap<>();

    /**
     * Erzeugt eine leere Posen-Bibliothek.
     */
    public RigPoseLibrary() {
    }

    /**
     * Zeichnet eine Teilpose für die angegebenen Bones aus einem {@link PoseBuffer} auf.
     *
     * @param name Name der Teilpose
     * @param skeleton zugehöriges Skelett
     * @param pose Quell-Pose-Puffer
     * @param poseIndex Quell-Pose-Index
     * @param boneNames zu speichernde Bone-Namen
     * @return gespeicherte Teilpose
     */
    public PartialPose capture(String name, SkeletonAsset skeleton, PoseBuffer pose, int poseIndex,
                               Iterable<String> boneNames) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(skeleton, "skeleton");
        Objects.requireNonNull(pose, "pose");
        Objects.requireNonNull(boneNames, "boneNames");
        Map<String, BonePose> map = new LinkedHashMap<>();
        for (String boneName : boneNames) {
            int idx = skeleton.indexOf(boneName);
            if (idx < 0) {
                throw new IllegalArgumentException("Unbekannter Bone: " + boneName);
            }
            map.put(boneName, new BonePose(
                    boneName,
                    pose.get(PoseBuffer.TX, poseIndex, idx),
                    pose.get(PoseBuffer.TY, poseIndex, idx),
                    pose.get(PoseBuffer.TZ, poseIndex, idx),
                    pose.get(PoseBuffer.QX, poseIndex, idx),
                    pose.get(PoseBuffer.QY, poseIndex, idx),
                    pose.get(PoseBuffer.QZ, poseIndex, idx),
                    pose.get(PoseBuffer.QW, poseIndex, idx),
                    pose.get(PoseBuffer.SX, poseIndex, idx),
                    pose.get(PoseBuffer.SY, poseIndex, idx),
                    pose.get(PoseBuffer.SZ, poseIndex, idx)));
        }
        PartialPose partial = new PartialPose(name, map);
        poses.put(name, partial);
        return partial;
    }

    /**
     * Wendet eine gespeicherte Teilpose mit Gewicht und optionaler Links-Rechts-Spiegelung auf eine Pose an.
     *
     * @param name Posenname
     * @param skeleton Ziel-Skelett
     * @param pose Ziel-Pose-Puffer (wird in-place verändert)
     * @param poseIndex Ziel-Pose-Index
     * @param weight Mischgewicht in {@code [0, 1]}
     * @param mirror {@code true} für Spiegelung an der YZ-Ebene auf die Gegenseite
     * @return Anzahl angewendeter Bones
     */
    public int apply(String name, SkeletonAsset skeleton, PoseBuffer pose, int poseIndex,
                     float weight, boolean mirror) {
        PartialPose partial = poses.get(name);
        if (partial == null) {
            throw new IllegalArgumentException("Unbekannte Teilpose: " + name);
        }
        float w = Math.max(0f, Math.min(1f, weight));
        float iw = 1f - w;
        int applied = 0;
        for (BonePose bp : partial.bones().values()) {
            String targetName = mirror ? mirrorBoneName(bp.boneName()) : bp.boneName();
            int idx = skeleton.indexOf(targetName);
            if (idx < 0) {
                continue;
            }
            float ttx = mirror ? -bp.tx() : bp.tx();
            float tty = bp.ty();
            float ttz = bp.tz();
            float tqx = bp.qx();
            float tqy = mirror ? -bp.qy() : bp.qy();
            float tqz = mirror ? -bp.qz() : bp.qz();
            float tqw = bp.qw();

            pose.set(PoseBuffer.TX, poseIndex, idx, pose.get(PoseBuffer.TX, poseIndex, idx) * iw + ttx * w);
            pose.set(PoseBuffer.TY, poseIndex, idx, pose.get(PoseBuffer.TY, poseIndex, idx) * iw + tty * w);
            pose.set(PoseBuffer.TZ, poseIndex, idx, pose.get(PoseBuffer.TZ, poseIndex, idx) * iw + ttz * w);

            Quaternionf cur = new Quaternionf(
                    pose.get(PoseBuffer.QX, poseIndex, idx),
                    pose.get(PoseBuffer.QY, poseIndex, idx),
                    pose.get(PoseBuffer.QZ, poseIndex, idx),
                    pose.get(PoseBuffer.QW, poseIndex, idx));
            Quaternionf tgt = new Quaternionf(tqx, tqy, tqz, tqw);
            cur.nlerp(tgt, w).normalize();
            pose.set(PoseBuffer.QX, poseIndex, idx, cur.x);
            pose.set(PoseBuffer.QY, poseIndex, idx, cur.y);
            pose.set(PoseBuffer.QZ, poseIndex, idx, cur.z);
            pose.set(PoseBuffer.QW, poseIndex, idx, cur.w);

            pose.set(PoseBuffer.SX, poseIndex, idx, pose.get(PoseBuffer.SX, poseIndex, idx) * iw + bp.sx() * w);
            pose.set(PoseBuffer.SY, poseIndex, idx, pose.get(PoseBuffer.SY, poseIndex, idx) * iw + bp.sy() * w);
            pose.set(PoseBuffer.SZ, poseIndex, idx, pose.get(PoseBuffer.SZ, poseIndex, idx) * iw + bp.sz() * w);
            applied++;
        }
        return applied;
    }

    /**
     * Liefert die Namen aller gespeicherten Teilposen.
     *
     * @return unveränderliche Namensmenge
     */
    public Set<String> poseNames() {
        return Collections.unmodifiableSet(poses.keySet());
    }

    /**
     * Überführt einen Bone-Namen auf das gegenüberliegende Links-Rechts-Gegenstück.
     *
     * @param name ursprünglicher Bone-Name
     * @return gespiegelter Bone-Name (oder unverändert bei Mittelachsen-Bones)
     */
    public static String mirrorBoneName(String name) {
        if (name.contains("Left")) {
            return name.replace("Left", "Right");
        }
        if (name.contains("Right")) {
            return name.replace("Right", "Left");
        }
        if (name.contains("left")) {
            return name.replace("left", "right");
        }
        if (name.contains("right")) {
            return name.replace("right", "left");
        }
        if (name.endsWith("_L")) {
            return name.substring(0, name.length() - 2) + "_R";
        }
        if (name.endsWith("_R")) {
            return name.substring(0, name.length() - 2) + "_L";
        }
        if (name.endsWith(".L")) {
            return name.substring(0, name.length() - 2) + ".R";
        }
        if (name.endsWith(".R")) {
            return name.substring(0, name.length() - 2) + ".L";
        }
        if (name.length() >= 2 && Character.isLowerCase(name.charAt(name.length() - 2))) {
            char last = name.charAt(name.length() - 1);
            if (last == 'L') {
                return name.substring(0, name.length() - 1) + "R";
            }
            if (last == 'R') {
                return name.substring(0, name.length() - 1) + "L";
            }
        }
        return name;
    }
}
