package de.swfdtf.audio;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Übersetzt kontinuierliche Visem-Gewichte in Rig-Parameter ({@code #2077}): Mundöffnung und
 * Mundform für Live2D bzw. Spine und Morph-Target-Gewichte für 3D.
 */
public final class VisemeRigAdapter {

    /** Live2D-Parameter für die Mundöffnung (0 bis 1). */
    public static final String OPEN_Y = "ParamMouthOpenY";
    /** Live2D-Parameter für die Mundform (-1 rund bis 1 breit). */
    public static final String FORM = "ParamMouthForm";

    private VisemeRigAdapter() {
    }

    /**
     * Öffnung und Form aus gemischten Visemen.
     *
     * @param weights Gewicht je Visem
     * @return die beiden Live2D-Parameter
     */
    public static Map<String, Float> live2d(Map<Viseme, Float> weights) {
        double open = 0;
        double form = 0;
        double total = 0;
        for (Map.Entry<Viseme, Float> e : weights.entrySet()) {
            double w = Math.max(0, e.getValue());
            open += w * openness(e.getKey());
            form += w * spread(e.getKey());
            total += w;
        }
        double norm = Math.max(1, total);
        Map<String, Float> result = new LinkedHashMap<>();
        result.put(OPEN_Y, (float) (open / norm));
        result.put(FORM, (float) (form / norm));
        return result;
    }

    /**
     * Morph-Target-Gewichte aus einer geglätteten Pose.
     *
     * @param pose Pose aus {@link VisemeCoarticulator}
     * @return Gewichte für {@code jawOpen}, {@code mouthPucker}, {@code mouthClose} und
     *         {@code mouthLipTeeth}
     */
    public static Map<String, Float> blendShapes(VisemeCoarticulator.Pose pose) {
        Map<String, Float> result = new LinkedHashMap<>();
        result.put("jawOpen", (float) pose.jaw());
        result.put("mouthPucker", (float) pose.lipRound());
        result.put("mouthClose", (float) pose.lipClosure());
        result.put("mouthLipTeeth", (float) pose.lipTeeth());
        return result;
    }

    private static double openness(Viseme viseme) {
        return switch (viseme) {
            case AI -> 1.0;
            case E -> 0.5;
            case O -> 0.7;
            case U -> 0.3;
            case L -> 0.4;
            case WQ -> 0.25;
            case ETC -> 0.25;
            case FV -> 0.1;
            case MBP, REST -> 0.0;
        };
    }

    private static double spread(Viseme viseme) {
        return switch (viseme) {
            case E -> 1.0;
            case AI -> 0.2;
            case O -> -0.7;
            case U, WQ -> -1.0;
            default -> 0.0;
        };
    }
}
