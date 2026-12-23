package de.swfdtf.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Registry der {@link PrefabTemplate}s mit Auflösung der Variant-Inheritance ({@code #1705}).
 *
 * <p>{@link #put(PrefabTemplate)} prüft, dass die Basis existiert, dass die Vererbungskette nicht in einen Zyklus
 * läuft und dass jedes Delta einen vorhandenen Knoten der aufgelösten Basis überschreibt. Eine Änderung eines
 * Basiswerts wirkt beim nächsten {@link #resolve(String)} auf alle Varianten und Instanzen, die diesen Wert nicht
 * selbst überschrieben haben.</p>
 *
 * <p>Nicht thread-sicher.</p>
 */
public final class PrefabLibrary {

    private final Map<String, PrefabTemplate> templates = new LinkedHashMap<>();

    /** Erzeugt eine leere Bibliothek. */
    public PrefabLibrary() {
        // Keine weitere Initialisierung nötig.
    }

    /**
     * Legt ein Template an oder ersetzt es.
     *
     * @param template Template
     * @throws NullPointerException     wenn {@code template} {@code null} ist
     * @throws IllegalArgumentException wenn die Basis fehlt, ein Zyklus entsteht oder ein Delta einen unbekannten
     *                                  Knoten betrifft
     */
    public void put(PrefabTemplate template) {
        Objects.requireNonNull(template, "template");
        if (template.baseId() != null) {
            if (!templates.containsKey(template.baseId())) {
                throw new IllegalArgumentException("unknown base prefab '" + template.baseId() + "'");
            }
            checkNoCycle(template);
            Map<String, Map<String, String>> resolvedBase = resolve(template.baseId());
            for (String node : template.overrides().keySet()) {
                if (!resolvedBase.containsKey(node)) {
                    throw new IllegalArgumentException("override for unknown node '" + node + "'");
                }
            }
        }
        templates.put(template.id(), template);
    }

    /**
     * Liefert ein registriertes Template.
     *
     * @param id Template-ID
     * @return Template
     * @throws IllegalArgumentException wenn das Template unbekannt ist
     */
    public PrefabTemplate get(String id) {
        PrefabTemplate template = templates.get(id);
        if (template == null) {
            throw new IllegalArgumentException("unknown prefab '" + id + "'");
        }
        return template;
    }

    /**
     * Löst ein Template über seine gesamte Vererbungskette auf.
     *
     * @param id Template-ID
     * @return Knotenname zu Eigenschaften (unveränderlich)
     * @throws IllegalArgumentException wenn das Template unbekannt ist
     */
    public Map<String, Map<String, String>> resolve(String id) {
        PrefabTemplate template = get(id);
        Map<String, Map<String, String>> out = new LinkedHashMap<>();
        if (template.baseId() == null) {
            for (PrefabTemplate.Node node : template.nodes()) {
                out.put(node.name(), node.properties());
            }
            return Collections.unmodifiableMap(out);
        }
        for (Map.Entry<String, Map<String, String>> entry : resolve(template.baseId()).entrySet()) {
            out.put(entry.getKey(), new LinkedHashMap<>(entry.getValue()));
        }
        applyDeltas(out, template.overrides());
        return freeze(out);
    }

    /**
     * Löst eine Instanz auf: zuerst das Template, danach die Instanz-Overrides (sie gewinnen).
     *
     * <p>Ein Instanz-Override bleibt auch dann erhalten, wenn sein Wert dem späteren Basiswert entspricht, weil er
     * als eigener Eintrag gespeichert wird.</p>
     *
     * @param templateId        Template-ID
     * @param instanceOverrides Instanz-Deltas je Knotenname
     * @return Knotenname zu Eigenschaften (unveränderlich)
     * @throws IllegalArgumentException wenn das Template unbekannt ist oder ein Delta einen unbekannten Knoten
     *                                  betrifft
     */
    public Map<String, Map<String, String>> resolveInstance(String templateId,
                                                            Map<String, Map<String, String>> instanceOverrides) {
        Map<String, Map<String, String>> out = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, String>> entry : resolve(templateId).entrySet()) {
            out.put(entry.getKey(), new LinkedHashMap<>(entry.getValue()));
        }
        applyDeltas(out, instanceOverrides);
        return freeze(out);
    }

    private void checkNoCycle(PrefabTemplate template) {
        String current = template.baseId();
        while (current != null) {
            if (current.equals(template.id())) {
                throw new IllegalArgumentException("inheritance cycle through '" + template.id() + "'");
            }
            current = templates.get(current).baseId();
        }
    }

    private static void applyDeltas(Map<String, Map<String, String>> target,
                                    Map<String, Map<String, String>> deltas) {
        for (Map.Entry<String, Map<String, String>> delta : deltas.entrySet()) {
            Map<String, String> props = target.get(delta.getKey());
            if (props == null) {
                throw new IllegalArgumentException("delta for unknown node '" + delta.getKey() + "'");
            }
            props.putAll(delta.getValue());
        }
    }

    private static Map<String, Map<String, String>> freeze(Map<String, Map<String, String>> out) {
        Map<String, Map<String, String>> frozen = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, String>> entry : out.entrySet()) {
            frozen.put(entry.getKey(), Collections.unmodifiableMap(entry.getValue()));
        }
        return Collections.unmodifiableMap(frozen);
    }
}
