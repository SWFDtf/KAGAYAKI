package de.swfdtf.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Vererbbares 3D-Raumgruppen-Template mit Property-Deltas ({@code #1705}).
 *
 * <p>Ein Template ist entweder eine Basis (mit {@link Node}-Liste, z. B. Laterne, Punktlicht, Partikel und
 * Collider) oder eine Variante ({@link #baseId()} gesetzt). Eine Variante enthält keine eigenen Knoten, sondern
 * nur {@link #overrides()}: Eigenschaftswerte je Knotenname, die den geerbten Wert der Basis überschreiben.
 * Die Auflösung läuft über {@link PrefabLibrary#resolve(String)}. Ein explizit gesetzter Wert bleibt auch dann
 * erhalten, wenn er zufällig dem Basiswert entspricht, weil er als Eintrag im Delta-Map steht.</p>
 *
 * @param id        eindeutige Template-ID
 * @param baseId    ID des Basis-Templates oder {@code null} für eine Basis
 * @param nodes     Knoten einer Basis (leer bei Varianten)
 * @param overrides Eigenschafts-Deltas je Knotenname (nur bei Varianten sinnvoll)
 */
public record PrefabTemplate(String id, String baseId, List<Node> nodes, Map<String, Map<String, String>> overrides) {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Ein Knoten des Templates mit seinen Eigenschaften (z. B. {@code color}, {@code intensity}).
     *
     * @param name       eindeutiger Knotenname innerhalb des Templates
     * @param properties Eigenschaften als Text
     */
    public record Node(String name, Map<String, String> properties) {

        /**
         * Kopiert die Eigenschaften unveränderlich.
         *
         * @param name       Knotenname
         * @param properties Eigenschaften
         * @throws NullPointerException wenn ein Argument {@code null} ist
         */
        public Node {
            Objects.requireNonNull(name, "name");
            properties = Map.copyOf(properties);
        }
    }

    /**
     * Kopiert alle Listen und Maps unveränderlich.
     *
     * @param id        Template-ID
     * @param baseId    Basis-ID oder {@code null}
     * @param nodes     Knoten
     * @param overrides Deltas je Knotenname
     * @throws NullPointerException wenn {@code id}, {@code nodes} oder {@code overrides} {@code null} sind
     */
    public PrefabTemplate {
        Objects.requireNonNull(id, "id");
        nodes = List.copyOf(nodes);
        overrides = deepCopy(overrides);
    }

    /**
     * Erzeugt eine Basis-Vorlage ohne Vererbung.
     *
     * @param id    Template-ID
     * @param nodes Knoten
     * @return neue Basis
     */
    public static PrefabTemplate base(String id, List<Node> nodes) {
        return new PrefabTemplate(id, null, nodes, Map.of());
    }

    /**
     * Erzeugt eine Variante mit Property-Deltas.
     *
     * @param id        Template-ID
     * @param baseId    ID der Basis oder der Eltern-Variante
     * @param overrides Deltas je Knotenname
     * @return neue Variante
     */
    public static PrefabTemplate variant(String id, String baseId, Map<String, Map<String, String>> overrides) {
        return new PrefabTemplate(id, Objects.requireNonNull(baseId, "baseId"), List.of(), overrides);
    }

    /**
     * Serialisiert das Template als JSON.
     *
     * @return JSON-Text
     */
    public String toJson() {
        return GSON.toJson(this);
    }

    /**
     * Liest ein Template aus JSON.
     *
     * @param json JSON-Text
     * @return Template
     * @throws IllegalArgumentException wenn der Text kein gültiges Template beschreibt
     */
    public static PrefabTemplate fromJson(String json) {
        try {
            PrefabTemplate parsed = GSON.fromJson(json, PrefabTemplate.class);
            if (parsed == null) {
                throw new IllegalArgumentException("empty prefab json");
            }
            return parsed;
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("invalid prefab json", ex);
        }
    }

    private static Map<String, Map<String, String>> deepCopy(Map<String, Map<String, String>> source) {
        Map<String, Map<String, String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, String>> entry : source.entrySet()) {
            copy.put(Objects.requireNonNull(entry.getKey(), "node name"), Map.copyOf(entry.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }
}
