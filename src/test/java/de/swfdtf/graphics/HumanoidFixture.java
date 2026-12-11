package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Gemeinsames Test-Humanoid (Meter, +Y oben, +Z vorne, Bind-Rotationen = Identität). */
final class HumanoidFixture {

    private static final Object[][] BONES = {
        {"pelvis", null, 0f, 1f, 0f},
        {"spine1", "pelvis", 0f, 0.15f, 0f},
        {"spine2", "spine1", 0f, 0.15f, 0f},
        {"spine3", "spine2", 0f, 0.15f, 0f},
        {"neck", "spine3", 0f, 0.15f, 0f},
        {"head", "neck", 0f, 0.12f, 0f},
        {"clavicleL", "spine3", 0.05f, 0.1f, 0f},
        {"upperArmL", "clavicleL", 0.13f, 0f, 0f},
        {"forearmL", "upperArmL", 0.02f, -0.28f, -0.03f},
        {"handL", "forearmL", 0f, -0.26f, 0.06f},
        {"clavicleR", "spine3", -0.05f, 0.1f, 0f},
        {"upperArmR", "clavicleR", -0.13f, 0f, 0f},
        {"forearmR", "upperArmR", -0.02f, -0.28f, -0.03f},
        {"handR", "forearmR", 0f, -0.26f, 0.06f},
        {"thighL", "pelvis", 0.1f, -0.05f, 0f},
        {"shinL", "thighL", 0f, -0.45f, 0.01f},
        {"footL", "shinL", 0f, -0.43f, -0.01f},
        {"thighR", "pelvis", -0.1f, -0.05f, 0f},
        {"shinR", "thighR", 0f, -0.45f, 0.01f},
        {"footR", "shinR", 0f, -0.43f, -0.01f},
    };

    private HumanoidFixture() {
    }

    static SkeletonAsset skeleton() {
        return skeleton(s -> s, 1f, 1f, 1f, 1f);
    }

    /** Variante mit umbenannten Bones, Einheitenfaktor und Proportionen für Oberschenkel, Unterschenkel, Arme. */
    static SkeletonAsset skeleton(java.util.function.UnaryOperator<String> rename, float unit, float thigh,
                                  float shin, float arm) {
        int n = BONES.length;
        String[] names = new String[n];
        int[] parents = new int[n];
        float[] bind = new float[n * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < n; i++) {
            String name = (String) BONES[i][0];
            names[i] = rename.apply(name);
            parents[i] = -1;
            for (int j = 0; j < i; j++) {
                if (BONES[j][0].equals(BONES[i][1])) {
                    parents[i] = j;
                }
            }
            float k = unit;
            if (name.startsWith("shin")) {
                k *= thigh;
            } else if (name.startsWith("foot")) {
                k *= shin;
            } else if (name.startsWith("forearm") || name.startsWith("hand")) {
                k *= arm;
            }
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            for (int c = 0; c < 3; c++) {
                bind[o + c] = (float) BONES[i][2 + c] * k;
            }
            if (name.equals("pelvis")) {
                // Beckenhöhe so wählen, dass die Knöchel 7 cm (mal Einheit) über dem Boden stehen.
                bind[o + 1] = (0.07f + 0.05f + 0.45f * thigh + 0.43f * shin) * unit;
            }
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("humanoid", names, parents, bind, null);
    }

    static Vector3f position(SkeletonAsset skeleton, PoseBuffer pose, String bone) {
        float[] model = new float[skeleton.boneCount() * 16];
        skeleton.computeModelMatrices(pose, 0, model);
        int i = skeleton.indexOf(bone) * 16;
        return new Vector3f(model[i + 12], model[i + 13], model[i + 14]);
    }

    static void rotate(SkeletonAsset skeleton, PoseBuffer pose, String bone, Quaternionf q) {
        int b = skeleton.indexOf(bone);
        pose.set(PoseBuffer.QX, 0, b, q.x);
        pose.set(PoseBuffer.QY, 0, b, q.y);
        pose.set(PoseBuffer.QZ, 0, b, q.z);
        pose.set(PoseBuffer.QW, 0, b, q.w);
    }

    /** Winkel der lokalen Rotation gegenüber der (identischen) Bind-Rotation. */
    static float localAngle(SkeletonAsset skeleton, PoseBuffer pose, String bone) {
        int b = skeleton.indexOf(bone);
        return RigPose.angle(new Quaternionf(pose.get(PoseBuffer.QX, 0, b), pose.get(PoseBuffer.QY, 0, b),
                pose.get(PoseBuffer.QZ, 0, b), pose.get(PoseBuffer.QW, 0, b)));
    }

    static void assertBoneLengthsUnchanged(SkeletonAsset skeleton, PoseBuffer pose) {
        PoseBuffer bind = new PoseBuffer(skeleton, 1);
        for (int b = 0; b < skeleton.boneCount(); b++) {
            int p = skeleton.parent(b);
            if (p >= 0) {
                String child = skeleton.boneName(b);
                String parent = skeleton.boneName(p);
                float expected = position(skeleton, bind, child).distance(position(skeleton, bind, parent));
                float actual = position(skeleton, pose, child).distance(position(skeleton, pose, parent));
                assertEquals(expected, actual, 1e-5f, "Bone-Länge " + child);
            }
        }
    }

    /** Baut einen Clip, indem je Frame eine Pose ausgehend von der Bind-Pose verändert wird. */
    static ClipAsset clip(SkeletonAsset skeleton, int frames, float rate,
                          java.util.function.BiConsumer<Float, PoseBuffer> animate) {
        int stride = skeleton.boneCount() * PoseBuffer.FLOATS_PER_BONE;
        float[] samples = new float[frames * stride];
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        for (int f = 0; f < frames; f++) {
            pose.setBindPose(0);
            animate.accept(f / rate, pose);
            pose.readPose(0, samples, f * stride);
        }
        return new ClipAsset("test", skeleton.boneCount(), frames, rate, samples);
    }
}
