package de.swfdtf.tools;

import de.swfdtf.graphics.SkeletonAsset;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Automatische Humanoid-Avatar-Zuordnung anhand von Bone-Namen und Hierarchie ({@code #4881}).
 *
 * <p>Erkennt gängige Benennungsschemata (Mixamo {@code mixamorig:*}, Unity/VRM, Unreal, Blender {@code .L/.R},
 * generische Präfixe) sowie Pflicht-Bones und liefert ein validiertes Mapping auf {@link HumanoidBone}.</p>
 */
public final class HumanoidAvatarMapper {

    /** Standardisierte Pflicht-Bones eines Humanoid-Avatars. */
    public enum HumanoidBone {
        /** Hüfte / Becken (Wurzel). */
        HIPS,
        /** Wirbelsäule. */
        SPINE,
        /** Kopf. */
        HEAD,
        /** Linker Oberarm. */
        LEFT_UPPER_ARM,
        /** Linker Unterarm. */
        LEFT_LOWER_ARM,
        /** Linke Hand. */
        LEFT_HAND,
        /** Rechter Oberarm. */
        RIGHT_UPPER_ARM,
        /** Rechter Unterarm. */
        RIGHT_LOWER_ARM,
        /** Rechte Hand. */
        RIGHT_HAND,
        /** Linker Oberschenkel. */
        LEFT_UPPER_LEG,
        /** Linker Unterschenkel. */
        LEFT_LOWER_LEG,
        /** Linker Fuß. */
        LEFT_FOOT,
        /** Rechter Oberschenkel. */
        RIGHT_UPPER_LEG,
        /** Rechter Unterschenkel. */
        RIGHT_LOWER_LEG,
        /** Rechter Fuß. */
        RIGHT_FOOT
    }

    /**
     * Ergebnis einer automatischen Avatar-Zuordnung.
     *
     * @param mapping zugeordnete Bone-Indizes im {@link SkeletonAsset}
     * @param missingRequired Liste fehlender Pflicht-Bones (leer bei vollständigem Humanoid)
     */
    public record AvatarMapping(Map<HumanoidBone, Integer> mapping, List<HumanoidBone> missingRequired) {
        /**
         * Prüft, ob alle Pflicht-Bones erfolgreich zugeordnet wurden.
         *
         * @return {@code true}, wenn vollständig
         */
        public boolean isComplete() {
            return missingRequired.isEmpty();
        }
    }

    /**
     * Erzeugt einen neuen Mapper.
     */
    public HumanoidAvatarMapper() {
    }

    /**
     * Ordnet die Bones eines Skeletts automatisch den Standard-Humanoid-Bones zu.
     *
     * @param skeleton zu analysierendes Skelett
     * @return Mapping inklusive Liste fehlender Pflicht-Bones
     */
    public AvatarMapping map(SkeletonAsset skeleton) {
        Objects.requireNonNull(skeleton, "skeleton");
        Map<HumanoidBone, Integer> result = new EnumMap<>(HumanoidBone.class);
        for (int b = 0; b < skeleton.boneCount(); b++) {
            String raw = skeleton.boneName(b);
            HumanoidBone matched = classify(raw);
            if (matched != null && !result.containsKey(matched)) {
                result.put(matched, b);
            }
        }
        List<HumanoidBone> missing = new ArrayList<>();
        for (HumanoidBone required : HumanoidBone.values()) {
            if (!result.containsKey(required)) {
                missing.add(required);
            }
        }
        return new AvatarMapping(
                Collections.unmodifiableMap(result),
                Collections.unmodifiableList(missing));
    }

    private static HumanoidBone classify(String rawName) {
        String s = rawName.toLowerCase(Locale.ROOT);
        // Häufige Namensraum-Präfixe entfernen
        int colon = s.lastIndexOf(':');
        if (colon >= 0) {
            s = s.substring(colon + 1);
        }
        if (s.startsWith("def-")) {
            s = s.substring(4);
        } else if (s.startsWith("def_")) {
            s = s.substring(4);
        } else if (s.startsWith("j_bip_")) {
            s = s.substring(6);
        }

        boolean left = isSideLeft(s) || hasCamelSuffix(rawName, 'L');
        boolean right = isSideRight(s) || hasCamelSuffix(rawName, 'R');
        String clean = s.replace("_", "").replace("-", "").replace(".", "").replace(" ", "");

        if (clean.contains("hips") || clean.equals("pelvis") || clean.equals("rootpelvis")
                || clean.equals("ccenter") || clean.equals("hip")) {
            return HumanoidBone.HIPS;
        }
        if (clean.contains("spine") || clean.equals("torso") || clean.equals("chest")
                || clean.equals("cspine") || clean.equals("upperchest")) {
            return HumanoidBone.SPINE;
        }
        if ((clean.equals("head") || clean.equals("chead") || clean.startsWith("head"))
                && !clean.contains("end") && !clean.contains("top")) {
            return HumanoidBone.HEAD;
        }
        if (left && !right) {
            if (clean.contains("upperarm") || clean.contains("armupper") || clean.contains("arm")
                    && !clean.contains("fore") && !clean.contains("lower") && !clean.contains("hand")) {
                return HumanoidBone.LEFT_UPPER_ARM;
            }
            if (clean.contains("forearm") || clean.contains("lowerarm") || clean.contains("elbow")) {
                return HumanoidBone.LEFT_LOWER_ARM;
            }
            if (clean.contains("hand") || clean.contains("wrist")) {
                return HumanoidBone.LEFT_HAND;
            }
            if (clean.contains("upleg") || clean.contains("upperleg") || clean.contains("thigh")) {
                return HumanoidBone.LEFT_UPPER_LEG;
            }
            if (clean.contains("lowerleg") || clean.contains("calf") || clean.contains("shin")
                    || (clean.contains("leg") && !clean.contains("up"))) {
                return HumanoidBone.LEFT_LOWER_LEG;
            }
            if (clean.contains("foot") || clean.contains("ankle")) {
                return HumanoidBone.LEFT_FOOT;
            }
        }
        if (right && !left) {
            if (clean.contains("upperarm") || clean.contains("armupper") || clean.contains("arm")
                    && !clean.contains("fore") && !clean.contains("lower") && !clean.contains("hand")) {
                return HumanoidBone.RIGHT_UPPER_ARM;
            }
            if (clean.contains("forearm") || clean.contains("lowerarm") || clean.contains("elbow")) {
                return HumanoidBone.RIGHT_LOWER_ARM;
            }
            if (clean.contains("hand") || clean.contains("wrist")) {
                return HumanoidBone.RIGHT_HAND;
            }
            if (clean.contains("upleg") || clean.contains("upperleg") || clean.contains("thigh")) {
                return HumanoidBone.RIGHT_UPPER_LEG;
            }
            if (clean.contains("lowerleg") || clean.contains("calf") || clean.contains("shin")
                    || (clean.contains("leg") && !clean.contains("up"))) {
                return HumanoidBone.RIGHT_LOWER_LEG;
            }
            if (clean.contains("foot") || clean.contains("ankle")) {
                return HumanoidBone.RIGHT_FOOT;
            }
        }
        return null;
    }

    private static boolean isSideLeft(String s) {
        return s.contains("left") || s.endsWith("_l") || s.endsWith(".l") || s.endsWith("-l")
                || s.startsWith("l_") || s.startsWith("l.");
    }

    private static boolean isSideRight(String s) {
        return s.contains("right") || s.endsWith("_r") || s.endsWith(".r") || s.endsWith("-r")
                || s.startsWith("r_") || s.startsWith("r.");
    }

    private static boolean hasCamelSuffix(String raw, char side) {
        return raw.length() >= 2
                && raw.charAt(raw.length() - 1) == side
                && Character.isLowerCase(raw.charAt(raw.length() - 2));
    }
}
