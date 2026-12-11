package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #4837} mit synthetischem Gehzyklus in Mixamo-Konventionen (Bone-Namen, Zentimeter); ein
 * echter Mixamo-Clip liegt nicht im Repository.
 */
class SkeletonRetargeterTest {

    private static final float RATE = 30f;
    private static final float PERIOD = 1f;
    private static final float STRIDE = 100f;
    private static final float STANCE = 0.6f;
    private static final Map<String, String> MIXAMO = Map.ofEntries(
            Map.entry("pelvis", "mixamorig:Hips"), Map.entry("spine1", "mixamorig:Spine"),
            Map.entry("spine2", "mixamorig:Spine1"), Map.entry("spine3", "mixamorig:Spine2"),
            Map.entry("neck", "mixamorig:Neck"), Map.entry("head", "mixamorig:Head"),
            Map.entry("clavicleL", "mixamorig:LeftShoulder"), Map.entry("upperArmL", "mixamorig:LeftArm"),
            Map.entry("forearmL", "mixamorig:LeftForeArm"), Map.entry("handL", "mixamorig:LeftHand"),
            Map.entry("clavicleR", "mixamorig:RightShoulder"), Map.entry("upperArmR", "mixamorig:RightArm"),
            Map.entry("forearmR", "mixamorig:RightForeArm"), Map.entry("handR", "mixamorig:RightHand"),
            Map.entry("thighL", "mixamorig:LeftUpLeg"), Map.entry("shinL", "mixamorig:LeftLeg"),
            Map.entry("footL", "mixamorig:LeftFoot"), Map.entry("thighR", "mixamorig:RightUpLeg"),
            Map.entry("shinR", "mixamorig:RightLeg"), Map.entry("footR", "mixamorig:RightFoot"));

    private final SkeletonAsset source = HumanoidFixture.skeleton(MIXAMO::get, 100f, 1f, 1f, 1f);
    /** Eigenes Rig: längere und anders geteilte Beine, kürzere Arme, Meter. */
    private final SkeletonAsset target = HumanoidFixture.skeleton(s -> s, 1f, 1.35f, 1.05f, 0.85f);

    private static float phase(float time, int leg) {
        return time / PERIOD + leg * 0.5f;
    }

    private static boolean inStance(float time, int leg) {
        float p = phase(time, leg);
        return p - (float) Math.floor(p) <= STANCE;
    }

    /** Fußposition der Quelle: steht in der Standphase, schwingt sonst zum nächsten Aufsetzpunkt. */
    private static Vector3f footPath(float time, int leg) {
        float p = phase(time, leg);
        int cycle = (int) Math.floor(p);
        float local = p - cycle;
        float plant = STRIDE * (cycle - leg * 0.5f + STANCE / 2f);
        float x = leg == 0 ? 10f : -10f;
        if (local <= STANCE) {
            return new Vector3f(x, 7f, plant);
        }
        float s = (local - STANCE) / (1f - STANCE);
        return new Vector3f(x, 7f + 12f * (float) Math.sin(Math.PI * s), plant + STRIDE * s * s * (3f - 2f * s));
    }

    private ClipAsset walk() {
        RigPose rig = new RigPose(source);
        return HumanoidFixture.clip(source, 91, RATE, (time, pose) -> {
            rig.load(pose, 0);
            int hips = source.indexOf("mixamorig:Hips");
            Vector3f h = new Vector3f(0f, 91f + 2f * (float) Math.sin(4 * Math.PI * time), STRIDE * time / PERIOD);
            rig.setWorldPosition(hips, h);
            int arm = source.indexOf("mixamorig:LeftArm");
            rig.setLocalRotation(arm, new Quaternionf().rotationX(0.5f * (float) Math.sin(2 * Math.PI * time)));
            rig.update();
            for (int leg = 0; leg < 2; leg++) {
                String side = leg == 0 ? "Left" : "Right";
                int up = source.indexOf("mixamorig:" + side + "UpLeg");
                int low = source.indexOf("mixamorig:" + side + "Leg");
                int foot = source.indexOf("mixamorig:" + side + "Foot");
                rig.solveTwoBone(up, low, foot, footPath(time, leg), new Vector3f(rig.position[low]).add(0f, 0f, 50f));
                rig.setWorldRotation(foot, new Quaternionf());
            }
            pose.writePose(0, rig.local, 0);
        });
    }

    private SkeletonRetargeter retargeter() {
        Map<String, String> mapping = new HashMap<>();
        MIXAMO.forEach((own, mixamo) -> mapping.put(mixamo, own));
        List<SkeletonRetargeter.Limb> legs = List.of(
                new SkeletonRetargeter.Limb("mixamorig:LeftUpLeg", "mixamorig:LeftLeg", "mixamorig:LeftFoot"),
                new SkeletonRetargeter.Limb("mixamorig:RightUpLeg", "mixamorig:RightLeg", "mixamorig:RightFoot"));
        List<SkeletonRetargeter.Limb> arms = List.of(
                new SkeletonRetargeter.Limb("mixamorig:LeftArm", "mixamorig:LeftForeArm", "mixamorig:LeftHand"),
                new SkeletonRetargeter.Limb("mixamorig:RightArm", "mixamorig:RightForeArm", "mixamorig:RightHand"));
        return new SkeletonRetargeter(source, target, mapping, "mixamorig:Hips", legs, arms);
    }

    /** Größtes horizontales Wandern eines Fußes innerhalb einer Standphase, auch zwischen den Keyframes. */
    private float worstSlide(ClipAsset clip, SkeletonAsset skeleton, String[] feet) {
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        float worst = 0f;
        int steps = 0;
        for (int leg = 0; leg < 2; leg++) {
            Vector3f first = null;
            int step = Integer.MIN_VALUE;
            for (int i = 0; i <= (clip.frameCount() - 1) * 4; i++) {
                int f0 = i / 4;
                int f1 = (i + 3) / 4;
                float t0 = f0 / RATE;
                float t1 = f1 / RATE;
                if (!inStance(t0, leg) || !inStance(t1, leg)
                        || Math.floor(phase(t0, leg)) != Math.floor(phase(t1, leg))) {
                    continue;
                }
                clip.sample(i / (4f * RATE), pose, 0);
                Vector3f foot = HumanoidFixture.position(skeleton, pose, feet[leg]);
                int current = (int) Math.floor(phase(t0, leg));
                if (current != step) {
                    step = current;
                    first = foot;
                    steps++;
                }
                worst = Math.max(worst, (float) Math.hypot(foot.x - first.x, foot.z - first.z));
            }
        }
        assertTrue(steps >= 6, "Schritte " + steps);
        return worst;
    }

    @Test
    void retargetedWalkDoesNotSlideMoreThanOneCentimetrePerStep() {
        ClipAsset walk = walk();
        assertTrue(worstSlide(walk, source, new String[] {"mixamorig:LeftFoot", "mixamorig:RightFoot"}) < 0.5f,
                "Quell-Füße stehen (cm)");
        SkeletonRetargeter retargeter = retargeter();
        ClipAsset result = retargeter.retarget(walk);
        String[] feet = {"footL", "footR"};
        float slide = worstSlide(result, target, feet);
        retargeter.setLimbCorrection(false);
        float uncorrected = worstSlide(retargeter.retarget(walk), target, feet);
        System.out.printf("#4837 Fußrutschen %.2f mm (ohne Korrektur %.1f mm)%n", slide * 1000f,
                uncorrected * 1000f);
        assertTrue(slide < 0.01f, "Rutschen " + slide);
        assertTrue(uncorrected > 0.01f, "Gegenprobe " + uncorrected);
    }

    @Test
    void scalesStrideWithLegLengthAndHandsWithArmSpan() {
        ClipAsset walk = walk();
        SkeletonRetargeter retargeter = retargeter();
        ClipAsset result = retargeter.retarget(walk);
        assertEquals((1.35f * 0.45f + 1.05f * 0.43f) / 0.88f / 100f, retargeter.legRatio(), 1e-5f);
        PoseBuffer from = new PoseBuffer(source, 1);
        PoseBuffer to = new PoseBuffer(target, 1);
        walk.sample(0f, from, 0);
        result.sample(0f, to, 0);
        float startFrom = HumanoidFixture.position(source, from, "mixamorig:Hips").z;
        float startTo = HumanoidFixture.position(target, to, "pelvis").z;
        walk.sample(walk.duration(), from, 0);
        result.sample(result.duration(), to, 0);
        float travelled = HumanoidFixture.position(source, from, "mixamorig:Hips").z - startFrom;
        assertEquals(travelled * retargeter.legRatio(),
                HumanoidFixture.position(target, to, "pelvis").z - startTo, 0.01f);
        Vector3f sourceArm = HumanoidFixture.position(source, from, "mixamorig:LeftHand")
                .sub(HumanoidFixture.position(source, from, "mixamorig:LeftArm"));
        Vector3f targetArm = HumanoidFixture.position(target, to, "handL")
                .sub(HumanoidFixture.position(target, to, "upperArmL"));
        assertTrue(sourceArm.mul(0.85f / 100f).distance(targetArm) < 0.005f);
    }
}
