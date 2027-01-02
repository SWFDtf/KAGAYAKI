package de.swfdtf.graphics;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Gesichts-Rig auf Basis standardisierter FACS-Action-Units ({@code #4867}).
 *
 * <p>Bildet benannte Action-Units (z. B. {@link ActionUnit#AU12} für Lächeln oder {@link ActionUnit#AU26} für
 * Kieferöffnung) deterministisch auf gewichtete Blendshapes sowie einen optionalen Kiefer-Öffnungswinkel ab.
 * Die resultierenden Blendshape-Gewichte werden auf {@code [0, 1]} geklemmt.</p>
 */
public final class FacsFaceRig {

    /** Ausgewählte standardisierte FACS-Action-Units. */
    public enum ActionUnit {
        /** Inner Brow Raiser. */
        AU1,
        /** Outer Brow Raiser. */
        AU2,
        /** Brow Lowerer. */
        AU4,
        /** Upper Lid Raiser. */
        AU5,
        /** Cheek Raiser. */
        AU6,
        /** Nose Wrinkler. */
        AU9,
        /** Lip Corner Puller (Lächeln). */
        AU12,
        /** Lip Corner Depressor. */
        AU15,
        /** Lip Stretcher. */
        AU20,
        /** Lips Part. */
        AU25,
        /** Jaw Drop (Kieferöffnung). */
        AU26
    }

    /**
     * Abbildung einer Action-Unit auf Blendshape-Gewichte und optionalen Kiefer-Öffnungswinkel in Radiant.
     *
     * @param blendshapeWeights gewichtete Blendshape-Beiträge bei Aktivierung {@code 1.0}
     * @param jawOpenRad zusätzlicher Kiefer-Öffnungswinkel in Radiant bei Aktivierung {@code 1.0}
     */
    public record UnitMapping(Map<String, Float> blendshapeWeights, float jawOpenRad) {
        /**
         * Erzeugt eine unveränderliche Kopie der Gewichts-Map.
         *
         * @param blendshapeWeights Blendshape-Beiträge
         * @param jawOpenRad Kiefer-Öffnungswinkel in Radiant
         */
        public UnitMapping {
            blendshapeWeights = Collections.unmodifiableMap(
                    new LinkedHashMap<>(Objects.requireNonNull(blendshapeWeights, "blendshapeWeights")));
        }
    }

    private final Map<ActionUnit, UnitMapping> mappings = new EnumMap<>(ActionUnit.class);
    private final Map<ActionUnit, Float> activations = new EnumMap<>(ActionUnit.class);

    /**
     * Erzeugt ein leeres Gesichts-Rig ohne vorregistrierte Action-Unit-Mappings.
     */
    public FacsFaceRig() {
    }

    /**
     * Erzeugt ein Gesichts-Rig mit den dokumentierten Standard-Mappings für alle {@link ActionUnit}-Konstanten.
     *
     * @return vorkonfiguriertes Gesichts-Rig
     */
    public static FacsFaceRig withStandardMappings() {
        FacsFaceRig rig = new FacsFaceRig();
        rig.map(ActionUnit.AU1, Map.of("browInnerUp", 1.0f), 0f);
        rig.map(ActionUnit.AU2, Map.of("browOuterUpLeft", 1.0f, "browOuterUpRight", 1.0f), 0f);
        rig.map(ActionUnit.AU4, Map.of("browDownLeft", 1.0f, "browDownRight", 1.0f), 0f);
        rig.map(ActionUnit.AU5, Map.of("eyeWideLeft", 1.0f, "eyeWideRight", 1.0f), 0f);
        rig.map(ActionUnit.AU6, Map.of("cheekSquintLeft", 0.8f, "cheekSquintRight", 0.8f), 0f);
        rig.map(ActionUnit.AU9, Map.of("noseSneerLeft", 1.0f, "noseSneerRight", 1.0f), 0f);
        rig.map(ActionUnit.AU12, Map.of(
                "mouthSmileLeft", 1.0f,
                "mouthSmileRight", 1.0f,
                "cheekSquintLeft", 0.35f,
                "cheekSquintRight", 0.35f), 0f);
        rig.map(ActionUnit.AU15, Map.of("mouthFrownLeft", 1.0f, "mouthFrownRight", 1.0f), 0f);
        rig.map(ActionUnit.AU20, Map.of("mouthStretchLeft", 1.0f, "mouthStretchRight", 1.0f), 0f);
        rig.map(ActionUnit.AU25, Map.of("mouthUpperUp", 0.4f, "mouthLowerDown", 0.4f), 0.05f);
        rig.map(ActionUnit.AU26, Map.of("jawOpen", 1.0f), 0.35f);
        return rig;
    }

    /**
     * Registriert oder ersetzt das Mapping einer Action-Unit.
     *
     * @param unit Action-Unit
     * @param blendshapeWeights Ziel-Blendshapes und deren Gewicht bei Aktivierung {@code 1.0}
     * @param jawOpenRad zusätzlicher Kiefer-Öffnungswinkel in Radiant bei Aktivierung {@code 1.0}
     */
    public void map(ActionUnit unit, Map<String, Float> blendshapeWeights, float jawOpenRad) {
        Objects.requireNonNull(unit, "unit");
        mappings.put(unit, new UnitMapping(blendshapeWeights, jawOpenRad));
    }

    /**
     * Setzt die Aktivierung einer Action-Unit in {@code [0, 1]} (wird geklemmt).
     *
     * @param unit Action-Unit
     * @param value Aktivierungsstärke
     */
    public void setActivation(ActionUnit unit, float value) {
        Objects.requireNonNull(unit, "unit");
        float clamped = Math.max(0f, Math.min(1f, value));
        if (clamped == 0f) {
            activations.remove(unit);
        } else {
            activations.put(unit, clamped);
        }
    }

    /**
     * Liefert die aktuelle Aktivierung einer Action-Unit.
     *
     * @param unit Action-Unit
     * @return Wert in {@code [0, 1]}
     */
    public float activation(ActionUnit unit) {
        return activations.getOrDefault(unit, 0f);
    }

    /**
     * Liefert das registrierte Mapping einer Action-Unit.
     *
     * @param unit Action-Unit
     * @return Mapping oder {@code null}, falls nicht definiert
     */
    public UnitMapping mapping(ActionUnit unit) {
        return mappings.get(unit);
    }

    /**
     * Setzt alle Action-Unit-Aktivierungen auf {@code 0}.
     */
    public void reset() {
        activations.clear();
    }

    /**
     * Berechnet alle resultierenden Blendshape-Gewichte (auf {@code [0, 1]} geklemmt).
     *
     * @return Map aus Blendshape-Name und Gewicht (enthält nur aktive Beiträge &gt; 0)
     */
    public Map<String, Float> evaluateBlendshapes() {
        Map<String, Float> out = new LinkedHashMap<>();
        for (Map.Entry<ActionUnit, Float> entry : activations.entrySet()) {
            UnitMapping mapping = mappings.get(entry.getKey());
            if (mapping == null) {
                continue;
            }
            float a = entry.getValue();
            for (Map.Entry<String, Float> bs : mapping.blendshapeWeights().entrySet()) {
                float add = bs.getValue() * a;
                if (add <= 0f) {
                    continue;
                }
                float next = Math.min(1f, out.getOrDefault(bs.getKey(), 0f) + add);
                out.put(bs.getKey(), next);
            }
        }
        return out;
    }

    /**
     * Berechnet den kumulierten Kiefer-Öffnungswinkel in Radiant.
     *
     * @return Winkel in Radiant (&ge; 0)
     */
    public float evaluateJawOpenRad() {
        float total = 0f;
        for (Map.Entry<ActionUnit, Float> entry : activations.entrySet()) {
            UnitMapping mapping = mappings.get(entry.getKey());
            if (mapping != null) {
                total += mapping.jawOpenRad() * entry.getValue();
            }
        }
        return Math.max(0f, total);
    }
}
