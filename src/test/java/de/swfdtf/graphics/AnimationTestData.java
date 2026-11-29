package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Prozedurale Testdaten für die 3D-Animation (Welle 19): humanoides Skelett und Mocap-artige Clips.
 */
final class AnimationTestData {

    private AnimationTestData() {
    }

    /**
     * Humanoides Skelett (Meter, Y-up) mit Wirbelsäule, Kopf, Armen inkl. fünf Fingern zu je drei Gliedern und
     * Beinen mit Zehen; 54 Bones.
     */
    static SkeletonAsset humanoid() {
        return humanoid(true);
    }

    /**
     * Humanoides Skelett; ohne Finger (typisches Spiel-/Crowd-Skelett) 24 Bones, mit Fingern 54 Bones.
     */
    static SkeletonAsset humanoid(boolean fingers) {
        List<String> names = new ArrayList<>();
        List<Integer> parents = new ArrayList<>();
        List<float[]> offsets = new ArrayList<>();
        int hips = add(names, parents, offsets, "hips", -1, 0f, 1.0f, 0f);
        int spine = hips;
        for (int i = 0; i < 4; i++) {
            spine = add(names, parents, offsets, "spine" + i, spine, 0f, 0.12f, 0f);
        }
        int neck = add(names, parents, offsets, "neck", spine, 0f, 0.1f, 0f);
        int head = add(names, parents, offsets, "head", neck, 0f, 0.1f, 0.02f);
        add(names, parents, offsets, "headEnd", head, 0f, 0.18f, 0f);
        for (int side = -1; side <= 1; side += 2) {
            String s = side < 0 ? "L" : "R";
            int shoulder = add(names, parents, offsets, "shoulder" + s, spine, side * 0.08f, 0.05f, 0f);
            int upper = add(names, parents, offsets, "upperArm" + s, shoulder, side * 0.12f, 0f, 0f);
            int lower = add(names, parents, offsets, "lowerArm" + s, upper, side * 0.28f, 0f, 0f);
            int hand = add(names, parents, offsets, "hand" + s, lower, side * 0.25f, 0f, 0f);
            for (int f = 0; f < (fingers ? 5 : 0); f++) {
                int bone = add(names, parents, offsets, "finger" + s + f + "a", hand, side * 0.08f, 0f,
                        (f - 2) * 0.02f);
                bone = add(names, parents, offsets, "finger" + s + f + "b", bone, side * 0.035f, 0f, 0f);
                add(names, parents, offsets, "finger" + s + f + "c", bone, side * 0.025f, 0f, 0f);
            }
            int upLeg = add(names, parents, offsets, "upLeg" + s, hips, side * 0.1f, -0.05f, 0f);
            int leg = add(names, parents, offsets, "leg" + s, upLeg, 0f, -0.45f, 0f);
            int foot = add(names, parents, offsets, "foot" + s, leg, 0f, -0.42f, 0f);
            add(names, parents, offsets, "toe" + s, foot, 0f, -0.05f, 0.14f);
        }
        int n = names.size();
        float[] bind = new float[n * PoseBuffer.FLOATS_PER_BONE];
        int[] par = new int[n];
        for (int i = 0; i < n; i++) {
            float[] o = offsets.get(i);
            int b = i * PoseBuffer.FLOATS_PER_BONE;
            bind[b] = o[0];
            bind[b + 1] = o[1];
            bind[b + 2] = o[2];
            bind[b + PoseBuffer.QW] = 1f;
            bind[b + PoseBuffer.SX] = 1f;
            bind[b + PoseBuffer.SY] = 1f;
            bind[b + PoseBuffer.SZ] = 1f;
            par[i] = parents.get(i);
        }
        return new SkeletonAsset(fingers ? "humanoid" : "humanoid-game", names.toArray(new String[0]), par, bind, null);
    }

    private static int add(List<String> names, List<Integer> parents, List<float[]> offsets, String name, int parent,
                           float x, float y, float z) {
        names.add(name);
        parents.add(parent);
        offsets.add(new float[] {x, y, z});
        return names.size() - 1;
    }

    /**
     * Mocap-artiger Clip: glatte Mehrfrequenz-Rotationen je Gelenk plus geglättetes Messrauschen, wandernde und
     * wippende Hüfte, konstante Bone-Offsets und Skalierungen.
     */
    static ClipAsset mocap(SkeletonAsset skeleton, int frames, float rate, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        int bones = skeleton.boneCount();
        int f10 = PoseBuffer.FLOATS_PER_BONE;
        float[] samples = new float[frames * bones * f10];
        double[][] amp = new double[bones][3];
        double[][] freq = new double[bones][3];
        double[][] phase = new double[bones][3];
        double[][] noise = new double[bones][3];
        for (int b = 0; b < bones; b++) {
            boolean finger = skeleton.boneName(b).startsWith("finger");
            for (int a = 0; a < 3; a++) {
                amp[b][a] = (finger ? 0.25 : 0.45) * random.nextDouble();
                freq[b][a] = 0.3 + 1.7 * random.nextDouble();
                phase[b][a] = random.nextDouble() * Math.PI * 2;
            }
        }
        float[] bind = skeleton.bindLocalPose();
        for (int f = 0; f < frames; f++) {
            double t = f / (double) rate;
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * f10;
                double[] e = new double[3];
                for (int a = 0; a < 3; a++) {
                    noise[b][a] = noise[b][a] * 0.8 + 0.2 * (random.nextDouble() - 0.5) * 0.004;
                    e[a] = amp[b][a] * Math.sin(2 * Math.PI * freq[b][a] * t + phase[b][a])
                            + 0.3 * amp[b][a] * Math.sin(2 * Math.PI * 2.7 * freq[b][a] * t)
                            + noise[b][a];
                }
                double[] q = euler(e[0], e[1], e[2]);
                samples[o] = bind[b * f10];
                samples[o + 1] = bind[b * f10 + 1];
                samples[o + 2] = bind[b * f10 + 2];
                if (b == 0) {
                    samples[o] = (float) (0.8 * t);
                    samples[o + 1] = (float) (1.0 + 0.04 * Math.sin(2 * Math.PI * 1.8 * t));
                    samples[o + 2] = (float) (0.1 * Math.sin(2 * Math.PI * 0.4 * t));
                }
                samples[o + 3] = (float) q[0];
                samples[o + 4] = (float) q[1];
                samples[o + 5] = (float) q[2];
                samples[o + 6] = (float) q[3];
                samples[o + 7] = 1f;
                samples[o + 8] = 1f;
                samples[o + 9] = 1f;
            }
        }
        return new ClipAsset("mocap" + seed, bones, frames, rate, samples);
    }

    /** Euler XYZ → Quaternion {@code x y z w}. */
    static double[] euler(double x, double y, double z) {
        double cx = Math.cos(x / 2);
        double sx = Math.sin(x / 2);
        double cy = Math.cos(y / 2);
        double sy = Math.sin(y / 2);
        double cz = Math.cos(z / 2);
        double sz = Math.sin(z / 2);
        return new double[] {
            sx * cy * cz + cx * sy * sz,
            cx * sy * cz - sx * cy * sz,
            cx * cy * sz + sx * sy * cz,
            cx * cy * cz - sx * sy * sz
        };
    }
}
