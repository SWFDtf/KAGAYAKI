package de.swfdtf.vfx;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Modul eines Emitter-Stacks: Modultyp plus vollständige, typgeprüfte Parameter ({@code #4825}).
 *
 * @param type Modultyp
 * @param params Parameter in Schema-Reihenfolge (unveränderlich)
 */
public record VfxModule(VfxModuleType type, Map<String, VfxParam> params) {

    /**
     * Prüft, dass genau die Schema-Parameter mit passendem Typ vorhanden sind, und ordnet sie kanonisch.
     *
     * @param type Modultyp
     * @param params Parameter
     * @throws VfxFormatException bei fehlenden, unbekannten oder falsch typisierten Parametern
     */
    public VfxModule {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(params, "params");
        LinkedHashMap<String, VfxParam> ordered = new LinkedHashMap<>();
        for (VfxModuleType.ParamSpec spec : type.params()) {
            VfxParam value = params.get(spec.name());
            if (value == null) {
                throw new VfxFormatException(type + ": Parameter fehlt: " + spec.name());
            }
            if (value.type() != spec.type()) {
                throw new VfxFormatException(type + "." + spec.name() + " erwartet " + spec.type() + ", nicht "
                        + value.type());
            }
            ordered.put(spec.name(), value);
        }
        for (String name : params.keySet()) {
            if (type.param(name) == null) {
                throw new VfxFormatException(type + ": unbekannter Parameter " + name);
            }
        }
        params = Collections.unmodifiableMap(ordered);
    }

    /**
     * Erstellt ein Modul; nicht angegebene Parameter erhalten ihre Standardwerte.
     *
     * @param type Modultyp
     * @param overrides abweichende Parameter
     * @return Modul
     */
    public static VfxModule of(VfxModuleType type, Map<String, VfxParam> overrides) {
        LinkedHashMap<String, VfxParam> all = new LinkedHashMap<>();
        for (VfxModuleType.ParamSpec spec : type.params()) {
            all.put(spec.name(), spec.defaultValue());
        }
        all.putAll(overrides);
        return new VfxModule(type, all);
    }

    /**
     * Erstellt ein Modul mit Standardwerten.
     *
     * @param type Modultyp
     * @return Modul
     */
    public static VfxModule of(VfxModuleType type) {
        return of(type, Map.of());
    }

    /**
     * Liefert die Stufe des Moduls.
     *
     * @return Stufe
     */
    public VfxStage stage() {
        return type.stage();
    }

    /**
     * Liest einen Gleitkomma-Parameter.
     *
     * @param name Name
     * @return Wert
     */
    public float floatParam(String name) {
        return ((VfxParam.FloatValue) params.get(name)).value();
    }

    /**
     * Liest einen Ganzzahl-Parameter.
     *
     * @param name Name
     * @return Wert
     */
    public int intParam(String name) {
        return ((VfxParam.IntValue) params.get(name)).value();
    }

    /**
     * Liest einen Parameter beliebigen Typs.
     *
     * @param name Name
     * @return Wert oder {@code null}
     */
    public VfxParam param(String name) {
        return params.get(name);
    }
}
