package de.swfdtf.graphics;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parameter-Bridge für Live2D-Cubism-kompatible Modelle (#1562).
 *
 * <p>Hält die Parameter eines Modells (z. B. {@code ParamAngleX}, {@code ParamEyeLOpen}) mit Wertebereich und
 * Standardwert. Schreibzugriffe werden auf den Bereich geklemmt, sodass Slider und Skript-Ausdrücke dieselbe
 * Gültigkeitsprüfung durchlaufen. Die Werte werden pro Frame über {@link #snapshot()} an den Mesh-Deformer
 * weitergereicht. Die {@code .vjava}-Anweisung {@code set param} ist in dieser Klasse noch nicht
 * angebunden.</p>
 */
public final class Live2dModelBridge {

    /**
     * Definition eines Modellparameters.
     *
     * @param id           Parametername, z. B. {@code ParamAngleX}
     * @param min          kleinster zulässiger Wert
     * @param max          größter zulässiger Wert
     * @param defaultValue Wert nach dem Registrieren
     */
    public record Parameter(String id, double min, double max, double defaultValue) {

        /**
         * Prüft die Konsistenz der Definition.
         *
         * @throws IllegalArgumentException bei leerem Namen, nicht-endlichen Werten oder {@code min > max}
         */
        public Parameter {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Parametername fehlt");
            }
            if (!Double.isFinite(min) || !Double.isFinite(max) || min > max) {
                throw new IllegalArgumentException("Ungültiger Wertebereich für " + id);
            }
            if (!Double.isFinite(defaultValue)) {
                throw new IllegalArgumentException("Standardwert nicht endlich für " + id);
            }
        }
    }

    private final Map<String, Parameter> definitions = new LinkedHashMap<>();
    private final Map<String, Double> values = new LinkedHashMap<>();

    /**
     * Erzeugt eine leere Parameter-Registry.
     */
    public Live2dModelBridge() {
    }

    /**
     * Registriert einen Parameter mit seinem Standardwert. Ein bereits registrierter Name wird ersetzt.
     *
     * @param parameter Parameterdefinition
     */
    public void register(Parameter parameter) {
        definitions.put(parameter.id(), parameter);
        values.put(parameter.id(), clamp(parameter, parameter.defaultValue()));
    }

    /**
     * Setzt den Wert eines Parameters und klemmt ihn auf den Wertebereich.
     *
     * @param id    Parametername
     * @param value gewünschter Wert
     * @return der tatsächlich gesetzte, geklemmte Wert
     * @throws IllegalArgumentException wenn der Parameter unbekannt oder {@code value} nicht endlich ist
     */
    public double set(String id, double value) {
        Parameter parameter = definitions.get(id);
        if (parameter == null) {
            throw new IllegalArgumentException("Unbekannter Parameter: " + id);
        }
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Wert nicht endlich für " + id);
        }
        double clamped = clamp(parameter, value);
        values.put(id, clamped);
        return clamped;
    }

    /**
     * Liefert den aktuellen Wert eines Parameters.
     *
     * @param id Parametername
     * @return aktueller Wert
     * @throws IllegalArgumentException wenn der Parameter unbekannt ist
     */
    public double get(String id) {
        Double value = values.get(id);
        if (value == null) {
            throw new IllegalArgumentException("Unbekannter Parameter: " + id);
        }
        return value;
    }

    /**
     * Unveränderliche Momentaufnahme aller Parameterwerte in Registrierungsreihenfolge.
     *
     * @return Parameternamen mit aktuellen Werten
     */
    public Map<String, Double> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    /**
     * Klemmt einen Wert auf den Wertebereich eines Parameters.
     *
     * @param parameter Parameterdefinition
     * @param value     Rohwert
     * @return geklemmter Wert
     */
    private static double clamp(Parameter parameter, double value) {
        return Math.max(parameter.min(), Math.min(parameter.max(), value));
    }
}
