package de.swfdtf.gameplay;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Registry benannter {@link StatCurve}s für Charakter- und Gegner-Basiswerte ({@code #4032}). Jede Kurve ist unter
 * einer ID erreichbar, etwa {@code "hp.player"} oder {@code "attack.goblin"}. Nicht thread-sicher.
 */
public final class StatCurveRegistry {

    private final Map<String, StatCurve> curves = new LinkedHashMap<>();

    /** Erzeugt eine leere Registry. */
    public StatCurveRegistry() {
    }

    /**
     * Registriert eine Kurve unter einer neuen ID.
     *
     * @param id    eindeutige ID
     * @param curve Kurve
     * @throws IllegalArgumentException wenn die ID bereits vergeben ist
     */
    public void register(String id, StatCurve curve) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(curve, "curve");
        if (curves.putIfAbsent(id, curve) != null) {
            throw new IllegalArgumentException("Kurven-ID bereits vergeben: " + id);
        }
    }

    /**
     * Liefert, ob eine Kurve registriert ist.
     *
     * @param id Kurven-ID
     * @return {@code true}, wenn vorhanden
     */
    public boolean contains(String id) {
        return curves.containsKey(id);
    }

    /**
     * Wertet eine registrierte Kurve für ein Level aus.
     *
     * @param id    Kurven-ID
     * @param level Level ({@value StatCurve#MIN_LEVEL}..{@value StatCurve#MAX_LEVEL})
     * @return Wert
     * @throws IllegalArgumentException bei unbekannter ID oder ungültigem Level
     */
    public double value(String id, int level) {
        StatCurve curve = curves.get(id);
        if (curve == null) {
            throw new IllegalArgumentException("Unbekannte Stat-Kurve: " + id);
        }
        return curve.valueAt(level);
    }
}
