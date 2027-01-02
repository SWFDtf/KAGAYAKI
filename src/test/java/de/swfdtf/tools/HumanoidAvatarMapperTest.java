package de.swfdtf.tools;

import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4881}: 10 Rigs aus unterschiedlichen Quellen/Benennungsschemata werden ohne
 * manuelle Korrektur vollständig auf das Standard-Humanoid-Schema gemappt.
 */
class HumanoidAvatarMapperTest {

    private static SkeletonAsset buildRig(String name, String[] boneNames) {
        int n = boneNames.length;
        int[] parents = new int[n];
        parents[0] = -1;
        for (int i = 1; i < n; i++) {
            parents[i] = 0;
        }
        float[] bind = new float[n * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < n; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset(name, boneNames, parents, bind, null);
    }

    @Test
    void mapsTenDifferentRigNamingConventionsWithoutManualAdjustment() {
        String[][] sources = {
            // 1. Mixamo
            {"mixamorig:Hips", "mixamorig:Spine", "mixamorig:Head",
                "mixamorig:LeftArm", "mixamorig:LeftForeArm", "mixamorig:LeftHand",
                "mixamorig:RightArm", "mixamorig:RightForeArm", "mixamorig:RightHand",
                "mixamorig:LeftUpLeg", "mixamorig:LeftLeg", "mixamorig:LeftFoot",
                "mixamorig:RightUpLeg", "mixamorig:RightLeg", "mixamorig:RightFoot"},
            // 2. Unity / VRM
            {"Hips", "Spine", "Head",
                "LeftUpperArm", "LeftLowerArm", "LeftHand",
                "RightUpperArm", "RightLowerArm", "RightHand",
                "LeftUpperLeg", "LeftLowerLeg", "LeftFoot",
                "RightUpperLeg", "RightLowerLeg", "RightFoot"},
            // 3. Unreal Mannequin
            {"pelvis", "spine_01", "head",
                "upperarm_l", "lowerarm_l", "hand_l",
                "upperarm_r", "lowerarm_r", "hand_r",
                "thigh_l", "calf_l", "foot_l",
                "thigh_r", "calf_r", "foot_r"},
            // 4. Blender Rigify DEF
            {"DEF-hips", "DEF-spine", "DEF-head",
                "DEF-upper_arm.L", "DEF-forearm.L", "DEF-hand.L",
                "DEF-upper_arm.R", "DEF-forearm.R", "DEF-hand.R",
                "DEF-thigh.L", "DEF-shin.L", "DEF-foot.L",
                "DEF-thigh.R", "DEF-shin.R", "DEF-foot.R"},
            // 5. VRM J_Bip
            {"J_Bip_C_Hips", "J_Bip_C_Spine", "J_Bip_C_Head",
                "J_Bip_L_UpperArm", "J_Bip_L_LowerArm", "J_Bip_L_Hand",
                "J_Bip_R_UpperArm", "J_Bip_R_LowerArm", "J_Bip_R_Hand",
                "J_Bip_L_UpperLeg", "J_Bip_L_LowerLeg", "J_Bip_L_Foot",
                "J_Bip_R_UpperLeg", "J_Bip_R_LowerLeg", "J_Bip_R_Foot"},
            // 6. KAGAYAKI humanoid
            {"hips", "spine0", "head",
                "upperArmL", "lowerArmL", "handL",
                "upperArmR", "lowerArmR", "handR",
                "upLegL", "legL", "footL",
                "upLegR", "legR", "footR"},
            // 7. Dash suffix
            {"pelvis", "chest", "head",
                "upper-arm-l", "forearm-l", "wrist-l",
                "upper-arm-r", "forearm-r", "wrist-r",
                "thigh-l", "shin-l", "ankle-l",
                "thigh-r", "shin-r", "ankle-r"},
            // 8. Left/Right prefix snake_case
            {"hip", "torso", "head_bone",
                "left_upper_arm", "left_forearm", "left_hand",
                "right_upper_arm", "right_forearm", "right_hand",
                "left_thigh", "left_calf", "left_foot",
                "right_thigh", "right_calf", "right_foot"},
            // 9. Prefix L_/R_
            {"pelvis", "spine", "head",
                "l_upperarm", "l_elbow", "l_hand",
                "r_upperarm", "r_elbow", "r_hand",
                "l_upleg", "l_lowerleg", "l_foot",
                "r_upleg", "r_lowerleg", "r_foot"},
            // 10. Custom namespace
            {"char01:DEF_pelvis", "char01:DEF_upper_chest", "char01:DEF_head",
                "char01:DEF_arm_upper.L", "char01:DEF_lower_arm.L", "char01:DEF_hand.L",
                "char01:DEF_arm_upper.R", "char01:DEF_lower_arm.R", "char01:DEF_hand.R",
                "char01:DEF_upper_leg.L", "char01:DEF_shin.L", "char01:DEF_ankle.L",
                "char01:DEF_upper_leg.R", "char01:DEF_shin.R", "char01:DEF_ankle.R"}
        };

        HumanoidAvatarMapper mapper = new HumanoidAvatarMapper();
        for (int i = 0; i < sources.length; i++) {
            SkeletonAsset rig = buildRig("rig" + i, sources[i]);
            HumanoidAvatarMapper.AvatarMapping mapping = mapper.map(rig);
            assertTrue(mapping.isComplete(),
                    "Rig " + i + " unvollständig; fehlend: " + mapping.missingRequired());
        }
    }
}
