package de.swfdtf.assets;

import de.swfdtf.assets.TiledMap.GroupLayer;
import de.swfdtf.assets.TiledMap.Layer;
import de.swfdtf.assets.TiledMap.MapObject;
import de.swfdtf.assets.TiledMap.ObjectLayer;
import de.swfdtf.assets.TiledMap.Property;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Bildet Tiled-Objektklassen ({@code type}/{@code class}) und benutzerdefinierte Eigenschaften über eine
 * Zuordnungstabelle auf typisierte Entity-Komponentendaten ab ({@code #5658}).
 *
 * <p>Jede {@link MappingRule} verknüpft eine Tiled-Klasse (z. B. {@code Door}) mit einem Komponentennamen
 * (z. B. {@code DoorComponent}), optionalen Feld-Umbenennungen, Standardwerten und Pflichtfeldern. Alle
 * Ebenen einer {@link TiledMap} inklusive verschachtelter {@link GroupLayer} werden rekursiv durchlaufen.
 * Reines Java, ohne Abhängigkeit von einem ECS-Paket.</p>
 */
public final class TiledObjectComponentMapper {

    /**
     * Zuordnungsregel von einer Tiled-Objektklasse auf eine Entity-Komponente.
     *
     * @param tiledClass Tiled-Klasse ({@code type}/{@code class}, nicht leer)
     * @param componentName Ziel-Komponentenname (z. B. {@code DoorComponent})
     * @param fieldRenames Umbenennung von Tiled-Eigenschaftsnamen auf Komponentenfeldnamen
     * @param defaults Standardwerte nach Ziel-Feldname, falls die Eigenschaft fehlt
     * @param requiredFields Pflicht-Ziel-Feldnamen (müssen durch Eigenschaft oder Standardwert belegt sein)
     */
    public record MappingRule(
            String tiledClass,
            String componentName,
            Map<String, String> fieldRenames,
            Map<String, Object> defaults,
            List<String> requiredFields
    ) {

        /**
         * Prüft Pflichtangaben und kopiert die Kollektionen unveränderlich.
         *
         * @param tiledClass Tiled-Klasse
         * @param componentName Komponentenname
         * @param fieldRenames Feld-Umbenennungen
         * @param defaults Standardwerte
         * @param requiredFields Pflichtfelder
         */
        public MappingRule {
            Objects.requireNonNull(tiledClass, "tiledClass");
            Objects.requireNonNull(componentName, "componentName");
            if (tiledClass.isBlank()) {
                throw new IllegalArgumentException("tiledClass darf nicht leer sein");
            }
            if (componentName.isBlank()) {
                throw new IllegalArgumentException("componentName darf nicht leer sein");
            }
            fieldRenames = Collections.unmodifiableMap(new LinkedHashMap<>(
                    Objects.requireNonNull(fieldRenames, "fieldRenames")));
            defaults = Collections.unmodifiableMap(new LinkedHashMap<>(
                    Objects.requireNonNull(defaults, "defaults")));
            requiredFields = List.copyOf(Objects.requireNonNull(requiredFields, "requiredFields"));
        }

        /**
         * Erstellt einen Builder für eine Zuordnungsregel.
         *
         * @param tiledClass Tiled-Klasse
         * @param componentName Ziel-Komponentenname
         * @return neuer Builder
         */
        public static Builder builder(String tiledClass, String componentName) {
            return new Builder(tiledClass, componentName);
        }

        /** Builder für {@link MappingRule}. */
        public static final class Builder {

            private final String tiledClass;
            private final String componentName;
            private final Map<String, String> fieldRenames = new LinkedHashMap<>();
            private final Map<String, Object> defaults = new LinkedHashMap<>();
            private final List<String> requiredFields = new ArrayList<>();

            private Builder(String tiledClass, String componentName) {
                this.tiledClass = tiledClass;
                this.componentName = componentName;
            }

            /**
             * Bildet eine Tiled-Eigenschaft auf einen anderen Ziel-Feldnamen ab.
             *
             * @param propertyName Name in Tiled
             * @param fieldName Ziel-Feldname in der Komponente
             * @return dieser Builder
             */
            public Builder rename(String propertyName, String fieldName) {
                fieldRenames.put(Objects.requireNonNull(propertyName, "propertyName"),
                        Objects.requireNonNull(fieldName, "fieldName"));
                return this;
            }

            /**
             * Hinterlegt einen Standardwert für ein Ziel-Feld.
             *
             * @param fieldName Ziel-Feldname
             * @param value Standardwert
             * @return dieser Builder
             */
            public Builder defaultValue(String fieldName, Object value) {
                defaults.put(Objects.requireNonNull(fieldName, "fieldName"),
                        Objects.requireNonNull(value, "value"));
                return this;
            }

            /**
             * Markiert ein Ziel-Feld als Pflichtfeld.
             *
             * @param fieldName Ziel-Feldname
             * @return dieser Builder
             */
            public Builder require(String fieldName) {
                requiredFields.add(Objects.requireNonNull(fieldName, "fieldName"));
                return this;
            }

            /**
             * Erstellt die unveränderliche Regel.
             *
             * @return Regel
             */
            public MappingRule build() {
                return new MappingRule(tiledClass, componentName, fieldRenames, defaults, requiredFields);
            }
        }
    }

    /**
     * Abgebildete Komponente mit typisierten Feldwerten.
     *
     * @param componentName Komponentenname
     * @param fields unveränderliche Feldwerte (Feldname → {@code String}/{@code Integer}/{@code Double}/
     *         {@code Boolean})
     */
    public record MappedComponent(String componentName, Map<String, Object> fields) {

        /**
         * Prüft Pflichtfelder und kopiert die Map unveränderlich.
         *
         * @param componentName Komponentenname
         * @param fields Feldwerte
         */
        public MappedComponent {
            Objects.requireNonNull(componentName, "componentName");
            fields = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(fields, "fields")));
        }

        /**
         * Liefert ein Feld als Text oder {@code null}.
         *
         * @param name Feldname
         * @return Textwert oder {@code null}
         */
        public String stringField(String name) {
            Object value = fields.get(name);
            return value == null ? null : value.toString();
        }
    }

    /**
     * Ergebnis der Abbildung eines einzelnen Tiled-Objekts.
     *
     * @param objectId ID des Tiled-Objekts
     * @param objectName Name des Tiled-Objekts
     * @param layerName Name der Objektebene
     * @param x X-Koordinate in Pixeln
     * @param y Y-Koordinate in Pixeln
     * @param component erzeugte Komponente
     */
    public record MappedEntity(
            int objectId,
            String objectName,
            String layerName,
            double x,
            double y,
            MappedComponent component
    ) {
    }

    private final Map<String, MappingRule> rules = new LinkedHashMap<>();

    /** Erzeugt einen leeren Mapper ohne Zuordnungsregeln. */
    public TiledObjectComponentMapper() {
    }

    /**
     * Registriert eine Zuordnungsregel (überschreibt ggf. eine bestehende Regel für dieselbe Klasse).
     *
     * @param rule Regel
     * @return dieser Mapper
     */
    public TiledObjectComponentMapper register(MappingRule rule) {
        Objects.requireNonNull(rule, "rule");
        rules.put(rule.tiledClass(), rule);
        return this;
    }

    /**
     * Prüft, ob für eine Tiled-Klasse eine Regel registriert ist.
     *
     * @param tiledClass Tiled-Klasse
     * @return {@code true}, falls eine Regel existiert
     */
    public boolean hasRule(String tiledClass) {
        return rules.containsKey(tiledClass);
    }

    /**
     * Bildet ein einzelnes Tiled-Objekt ab, sofern für seine Klasse eine Regel registriert ist.
     *
     * @param object Tiled-Objekt
     * @return abgebildete Komponente oder {@code null}, wenn keine Regel passt
     * @throws IllegalArgumentException wenn ein Pflichtfeld fehlt oder ein Eigenschaftswert nicht konvertierbar ist
     */
    public MappedComponent mapObject(MapObject object) {
        Objects.requireNonNull(object, "object");
        MappingRule rule = rules.get(object.type());
        if (rule == null) {
            return null;
        }
        Map<String, Object> fields = new LinkedHashMap<>(rule.defaults());
        for (Property property : object.properties()) {
            String fieldName = rule.fieldRenames().getOrDefault(property.name(), property.name());
            fields.put(fieldName, convertValue(property));
        }
        for (String required : rule.requiredFields()) {
            if (!fields.containsKey(required)) {
                throw new IllegalArgumentException("Objekt #" + object.id() + " ('" + object.name()
                        + "', Klasse '" + object.type() + "'): Pflichtfeld '" + required + "' fehlt");
            }
        }
        return new MappedComponent(rule.componentName(), fields);
    }

    /**
     * Durchläuft alle Objekt- und Gruppenebenen einer Karte und bildet alle passenden Objekte ab.
     *
     * @param map importierte Tiled-Karte
     * @return unveränderliche Liste der erzeugten Entity-Zuordnungen in Ebenen- und Objektreihenfolge
     */
    public List<MappedEntity> mapAll(TiledMap map) {
        Objects.requireNonNull(map, "map");
        List<MappedEntity> result = new ArrayList<>();
        collectLayers(map.layers(), result);
        return List.copyOf(result);
    }

    private void collectLayers(List<Layer> layers, List<MappedEntity> out) {
        for (Layer layer : layers) {
            if (layer instanceof ObjectLayer objectLayer) {
                for (MapObject object : objectLayer.objects()) {
                    MappedComponent component = mapObject(object);
                    if (component != null) {
                        out.add(new MappedEntity(object.id(), object.name(), objectLayer.name(),
                                object.x(), object.y(), component));
                    }
                }
            } else if (layer instanceof GroupLayer groupLayer) {
                collectLayers(groupLayer.layers(), out);
            }
        }
    }

    private static Object convertValue(Property property) {
        String type = property.type() == null ? "string" : property.type().toLowerCase(Locale.ROOT);
        String value = property.value() == null ? "" : property.value();
        try {
            return switch (type) {
                case "int", "object" -> Integer.parseInt(value.trim());
                case "float" -> Double.parseDouble(value.trim());
                case "bool" -> parseBooleanStrict(value.trim());
                default -> value;
            };
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Ungültiger " + type + "-Wert für Eigenschaft '"
                    + property.name() + "': '" + value + "'", e);
        }
    }

    private static boolean parseBooleanStrict(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalArgumentException("Ungültiger bool-Wert: '" + value + "'");
    }
}
