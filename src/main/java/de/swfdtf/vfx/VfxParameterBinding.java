package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Bindet exponierte VFX-Effektparameter (Rate, Größe, Farbe) an Gameplay-Zustände bzw. State-Keys ({@code #4904}).
 *
 * <p>Änderungen an einem gebundenen State-Key werden über {@link #apply} sofort und ohne Verzögerung im selben Frame
 * auf die laufende CPU-Instanz in {@link VfxWorld} übertragen.</p>
 */
public final class VfxParameterBinding {

    /**
     * Zielparameter einer laufenden CPU-Effekt-Instanz.
     */
    public enum Target {
        /** Spawn-Rate in Partikeln pro Sekunde. */
        SPAWN_RATE,
        /** Multiplikative Größenskalierung. */
        SIZE_SCALE,
        /** Multiplikative RGBA-Tönung. */
        COLOR
    }

    /**
     * Lineare RGBA-Farbe für Bindungs-Werte.
     *
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @param a Deckkraft
     */
    public record ColorRgba(float r, float g, float b, float a) {
        /**
         * Validiert, dass alle Kanäle endlich sind.
         *
         * @param r Rot
         * @param g Grün
         * @param b Blau
         * @param a Deckkraft
         */
        public ColorRgba {
            VfxParam.requireFinite(r);
            VfxParam.requireFinite(g);
            VfxParam.requireFinite(b);
            VfxParam.requireFinite(a);
        }
    }

    /**
     * Einzelne Bindungsregel zwischen State-Key und Effektparameter.
     *
     * @param paramName exponierter Name im Effekt
     * @param stateKey Schlüssel im Gameplay-Zustand
     * @param target Zielparameter in {@link VfxWorld}
     */
    public record Binding(String paramName, String stateKey, Target target) {
        /**
         * Validiert Parametername, State-Key und Ziel.
         *
         * @param paramName Parametername
         * @param stateKey State-Key
         * @param target Zielparameter
         */
        public Binding {
            Objects.requireNonNull(paramName, "paramName");
            Objects.requireNonNull(stateKey, "stateKey");
            Objects.requireNonNull(target, "target");
            if (paramName.isBlank() || stateKey.isBlank()) {
                throw new IllegalArgumentException("paramName und stateKey dürfen nicht leer sein");
            }
        }
    }

    private final List<Binding> bindings = new ArrayList<>();

    /**
     * Erzeugt eine leere Parameter-Bindungstabelle.
     */
    public VfxParameterBinding() {
    }

    /**
     * Bindet einen skalaren Effektparameter ({@link Target#SPAWN_RATE} oder {@link Target#SIZE_SCALE}) an einen
     * State-Key.
     *
     * @param paramName exponierter Parametername
     * @param stateKey State-Key
     * @param target skalares Ziel
     * @return {@code this}
     * @throws IllegalArgumentException wenn {@code target == Target.COLOR}
     */
    public VfxParameterBinding bindFloat(String paramName, String stateKey, Target target) {
        if (target == Target.COLOR) {
            throw new IllegalArgumentException("Für Farbparameter bindColor verwenden");
        }
        bindings.add(new Binding(paramName, stateKey, target));
        return this;
    }

    /**
     * Bindet die Effektfarbe ({@link Target#COLOR}) an einen State-Key.
     *
     * @param paramName exponierter Parametername
     * @param stateKey State-Key
     * @return {@code this}
     */
    public VfxParameterBinding bindColor(String paramName, String stateKey) {
        bindings.add(new Binding(paramName, stateKey, Target.COLOR));
        return this;
    }

    /**
     * Liefert alle konfigurierten Bindungen unveränderlich.
     *
     * @return Bindungsliste
     */
    public List<Binding> bindings() {
        return Collections.unmodifiableList(bindings);
    }

    /**
     * Überträgt alle vorhandenen State-Werte unmittelbar auf die angegebene CPU-Effekt-Instanz.
     *
     * <p>Unterstützte Farbwerte sind {@link ColorRgba}, {@link VfxParam.ColorValue}, {@code float[3..4]},
     * Listen aus Zahlen (Länge 3–4) sowie Hex-Strings ({@code #RRGGBB} oder {@code #RRGGBBAA}). Fehlende State-Keys
     * ({@code null}) werden übersprungen.</p>
     *
     * @param world VFX-Welt
     * @param handle Handle der aktiven CPU-Instanz
     * @param stateLookup Lookup-Funktion vom State-Key zum aktuellen Wert
     * @return Anzahl der aktualisierten Parameter
     */
    public int apply(VfxWorld world, int handle, Function<String, Object> stateLookup) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(stateLookup, "stateLookup");
        if (!world.isAlive(handle)) {
            return 0;
        }
        int applied = 0;
        for (Binding binding : bindings) {
            Object raw = stateLookup.apply(binding.stateKey());
            if (raw == null) {
                continue;
            }
            switch (binding.target()) {
                case SPAWN_RATE -> {
                    float rate = toFloat(raw, binding.stateKey());
                    world.setSpawnRate(handle, rate);
                    applied++;
                }
                case SIZE_SCALE -> {
                    float scale = toFloat(raw, binding.stateKey());
                    world.setSizeScale(handle, scale);
                    applied++;
                }
                case COLOR -> {
                    ColorRgba color = toColor(raw, binding.stateKey());
                    world.setTint(handle, color.r(), color.g(), color.b(), color.a());
                    applied++;
                }
            }
        }
        return applied;
    }

    private static float toFloat(Object raw, String key) {
        if (raw instanceof Number n) {
            float value = n.floatValue();
            VfxParam.requireFinite(value);
            return value;
        }
        if (raw instanceof VfxParam.FloatValue fv) {
            return fv.value();
        }
        throw new IllegalArgumentException("State-Key '" + key + "' ist keine Zahl: " + raw.getClass().getName());
    }

    private static ColorRgba toColor(Object raw, String key) {
        if (raw instanceof ColorRgba c) {
            return c;
        }
        if (raw instanceof VfxParam.ColorValue c) {
            return new ColorRgba(c.r(), c.g(), c.b(), c.a());
        }
        if (raw instanceof float[] arr && arr.length >= 3) {
            float a = arr.length >= 4 ? arr[3] : 1f;
            return new ColorRgba(arr[0], arr[1], arr[2], a);
        }
        if (raw instanceof List<?> list && list.size() >= 3) {
            float r = ((Number) list.get(0)).floatValue();
            float g = ((Number) list.get(1)).floatValue();
            float b = ((Number) list.get(2)).floatValue();
            float a = list.size() >= 4 ? ((Number) list.get(3)).floatValue() : 1f;
            return new ColorRgba(r, g, b, a);
        }
        if (raw instanceof String hex) {
            return parseHex(hex, key);
        }
        throw new IllegalArgumentException("State-Key '" + key + "' ist keine Farbe: " + raw.getClass().getName());
    }

    private static ColorRgba parseHex(String hex, String key) {
        String s = hex.startsWith("#") ? hex.substring(1) : hex;
        if (s.length() != 6 && s.length() != 8) {
            throw new IllegalArgumentException("Ungültige Hex-Farbe für State-Key '" + key + "': " + hex);
        }
        int r = Integer.parseInt(s.substring(0, 2), 16);
        int g = Integer.parseInt(s.substring(2, 4), 16);
        int b = Integer.parseInt(s.substring(4, 6), 16);
        int a = s.length() == 8 ? Integer.parseInt(s.substring(6, 8), 16) : 255;
        return new ColorRgba(r / 255f, g / 255f, b / 255f, a / 255f);
    }
}
