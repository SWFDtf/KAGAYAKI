package de.swfdtf.state;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Schema-Versionierung &amp; Migrations-Hooks für {@code .vjava}-Structs und -Enums ({@code #1039}).
 *
 * <p>{@link #toJson(List)} verankert für jeden vorkommenden Typ Version und deterministischen Fingerprint
 * ({@link StructSchema#fingerprint()}) samt Feldliste im Savegame. {@link #fromJson(String)} vergleicht beim Laden
 * die gespeicherten Schemata mit den aktuell registrierten: Ist die gespeicherte Version älter, wird jede Instanz
 * über die Kette der {@link Migrate @Migrate(from, to)}-Hooks in die aktuelle Version überführt. Danach muss jede
 * Instanz exakt die Felder des aktuellen Schemas besitzen (bzw. eine gültige Enum-Variante) — sonst schlägt das
 * Laden fehl, statt still Daten zu verlieren. Eine geänderte Struktur ohne Versionssprung (gleiche Version,
 * anderer Fingerprint) wird ebenfalls abgelehnt.</p>
 *
 * <p>Feldwerte werden typerhaltend über {@link SaveValueCodec} kodiert. Enum-Instanzen tragen ihre Variante im
 * Feld {@link #VARIANT_FIELD}.</p>
 */
public final class StructSchemaRegistry {

    /** Formatkennung im JSON. */
    public static final String FORMAT = "KSCHEMA1";

    /** Feldname der Variante in Enum-Instanzen. */
    public static final String VARIANT_FIELD = "$variant";

    /**
     * Instanz eines Structs/Enums.
     *
     * @param type   Typname
     * @param fields Feldwerte (Enums: nur {@link #VARIANT_FIELD})
     */
    public record Instance(String type, Map<String, Object> fields) {

        /**
         * Kopiert die Felder unter Erhalt der Reihenfolge.
         *
         * @param type   Typname
         * @param fields Feldwerte
         */
        public Instance {
            Objects.requireNonNull(type, "type");
            fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
        }
    }

    /** Fehler beim Laden/Migrieren versionierter Instanzen. */
    public static final class SchemaMigrationException extends IllegalStateException {
        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Meldung
         */
        public SchemaMigrationException(String message) {
            super(message);
        }
    }

    private final Map<String, StructSchema> current = new LinkedHashMap<>();
    private final Map<String, Map<Integer, Hook>> hooks = new HashMap<>();

    private record Hook(int to, UnaryOperator<Map<String, Object>> converter) {
    }

    /** Erzeugt eine leere Registry. */
    public StructSchemaRegistry() {
    }

    /**
     * Registriert das aktuelle Schema eines Typs (ersetzt ein früheres).
     *
     * @param schema Schema
     * @return diese Registry
     */
    public StructSchemaRegistry register(StructSchema schema) {
        current.put(schema.name(), schema);
        return this;
    }

    /**
     * Liefert das aktuelle Schema eines Typs.
     *
     * @param type Typname
     * @return Schema oder {@code null}
     */
    public StructSchema schema(String type) {
        return current.get(type);
    }

    /**
     * Registriert einen Migrations-Hook programmatisch.
     *
     * @param type      Typname
     * @param from      Quellversion
     * @param to        Zielversion ({@code > from})
     * @param converter Konverter (erhält eine veränderbare Feldkopie)
     * @return diese Registry
     * @throws IllegalArgumentException bei {@code to <= from} oder doppeltem Hook
     */
    public StructSchemaRegistry migration(String type, int from, int to, UnaryOperator<Map<String, Object>> converter) {
        if (to <= from) {
            throw new IllegalArgumentException("migration must advance the version: " + from + " -> " + to);
        }
        Map<Integer, Hook> byFrom = hooks.computeIfAbsent(type, t -> new HashMap<>());
        if (byFrom.putIfAbsent(from, new Hook(to, Objects.requireNonNull(converter, "converter"))) != null) {
            throw new IllegalArgumentException("duplicate migration " + type + " from " + from);
        }
        return this;
    }

    /**
     * Registriert alle {@link Migrate}-annotierten Methoden eines Hook-Objekts.
     *
     * @param holder Objekt mit Methoden {@code Map<String, Object> m(Map<String, Object>)}
     * @return diese Registry
     * @throws IllegalArgumentException bei falscher Signatur
     */
    @SuppressWarnings("unchecked")
    public StructSchemaRegistry registerMigrations(Object holder) {
        for (Method method : holder.getClass().getDeclaredMethods()) {
            Migrate migrate = method.getAnnotation(Migrate.class);
            if (migrate == null) {
                continue;
            }
            if (method.getParameterCount() != 1 || !Map.class.isAssignableFrom(method.getParameterTypes()[0])
                    || !Map.class.isAssignableFrom(method.getReturnType())) {
                throw new IllegalArgumentException("@Migrate method needs signature Map m(Map): " + method);
            }
            method.setAccessible(true);
            migration(migrate.type(), migrate.from(), migrate.to(), fields -> {
                try {
                    return (Map<String, Object>) method.invoke(holder, fields);
                } catch (InvocationTargetException e) {
                    throw new SchemaMigrationException("migration " + method.getName() + " failed: "
                            + e.getCause());
                } catch (IllegalAccessException e) {
                    throw new SchemaMigrationException("migration " + method.getName() + " not accessible");
                }
            });
        }
        return this;
    }

    /**
     * Kodiert Instanzen samt Schema-Tabelle (Version, Fingerprint, Felder je Typ) als JSON.
     *
     * @param instances Instanzen registrierter Typen
     * @return JSON-Text
     * @throws IllegalArgumentException bei unregistriertem Typ oder Instanz, die nicht zum Schema passt
     */
    public String toJson(List<Instance> instances) {
        JsonObject schemas = new JsonObject();
        JsonArray encoded = new JsonArray();
        for (Instance instance : instances) {
            StructSchema schema = current.get(instance.type());
            if (schema == null) {
                throw new IllegalArgumentException("unregistered type " + instance.type());
            }
            validate(schema, instance.fields(), "save");
            if (!schemas.has(schema.name())) {
                schemas.add(schema.name(), schemaJson(schema));
            }
            JsonObject item = new JsonObject();
            item.addProperty("type", instance.type());
            item.add("fields", SaveValueCodec.encodeMap(instance.fields()));
            encoded.add(item);
        }
        JsonObject root = new JsonObject();
        root.addProperty("format", FORMAT);
        root.add("schemas", schemas);
        root.add("instances", encoded);
        return root.toString();
    }

    /**
     * Lädt Instanzen und migriert sie in die aktuell registrierten Schema-Versionen.
     *
     * @param json JSON aus {@link #toJson(List)}
     * @return Instanzen im aktuellen Schema (Reihenfolge erhalten)
     * @throws SchemaMigrationException bei fehlendem Hook, Downgrade, Fingerprint-Konflikt oder verlustbehafteter
     *                                  Migration
     */
    public List<Instance> fromJson(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!FORMAT.equals(root.get("format").getAsString())) {
            throw new SchemaMigrationException("unknown schema payload format");
        }
        Map<String, StructSchema> stored = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("schemas").entrySet()) {
            JsonObject s = e.getValue().getAsJsonObject();
            List<StructSchema.Field> fields = new ArrayList<>();
            for (JsonElement f : s.getAsJsonArray("fields")) {
                JsonArray pair = f.getAsJsonArray();
                fields.add(new StructSchema.Field(pair.get(0).getAsString(), pair.get(1).getAsString()));
            }
            StructSchema schema = new StructSchema(StructSchema.Kind.valueOf(s.get("kind").getAsString()), e.getKey(),
                    s.get("version").getAsInt(), fields);
            if (!schema.fingerprint().equals(s.get("fingerprint").getAsString())) {
                throw new SchemaMigrationException("stored fingerprint of " + e.getKey() + " does not match fields");
            }
            stored.put(e.getKey(), schema);
        }
        List<Instance> result = new ArrayList<>();
        for (JsonElement element : root.getAsJsonArray("instances")) {
            JsonObject item = element.getAsJsonObject();
            String type = item.get("type").getAsString();
            Map<String, Object> fields = SaveValueCodec.decodeMap(item.getAsJsonObject("fields"), null);
            result.add(new Instance(type, migrate(stored.get(type), fields)));
        }
        return result;
    }

    private Map<String, Object> migrate(StructSchema from, Map<String, Object> fields) {
        if (from == null) {
            throw new SchemaMigrationException("instance without stored schema");
        }
        StructSchema target = current.get(from.name());
        if (target == null) {
            throw new SchemaMigrationException("type " + from.name() + " is no longer registered");
        }
        validate(from, fields, "stored v" + from.version());
        if (from.version() > target.version()) {
            throw new SchemaMigrationException(from.name() + ": save v" + from.version() + " is newer than v"
                    + target.version());
        }
        if (from.version() == target.version()) {
            if (!from.fingerprint().equals(target.fingerprint())) {
                throw new SchemaMigrationException(from.name() + " v" + from.version()
                        + " changed without a version bump (fingerprint " + from.fingerprint() + " != "
                        + target.fingerprint() + ")");
            }
            return fields;
        }
        Map<String, Object> value = fields;
        int version = from.version();
        Map<Integer, Hook> byFrom = hooks.getOrDefault(from.name(), Map.of());
        while (version < target.version()) {
            Hook hook = byFrom.get(version);
            if (hook == null) {
                throw new SchemaMigrationException("no @Migrate hook for " + from.name() + " from v" + version);
            }
            value = hook.converter().apply(new LinkedHashMap<>(value));
            version = hook.to();
        }
        if (version != target.version()) {
            throw new SchemaMigrationException(from.name() + ": migration chain overshoots to v" + version);
        }
        validate(target, value, "migrated v" + version);
        return value;
    }

    private static void validate(StructSchema schema, Map<String, Object> fields, String stage) {
        if (schema.kind() == StructSchema.Kind.ENUM) {
            Object variant = fields.get(VARIANT_FIELD);
            if (fields.size() != 1 || !(variant instanceof String v) || !schema.fieldNames().contains(v)) {
                throw new SchemaMigrationException(stage + ": invalid " + schema.name() + " variant " + fields);
            }
            return;
        }
        if (!new LinkedHashSet<>(schema.fieldNames()).equals(fields.keySet())) {
            throw new SchemaMigrationException(stage + ": " + schema.name() + " fields " + fields.keySet()
                    + " do not match schema " + schema.fieldNames());
        }
    }

    private static JsonObject schemaJson(StructSchema schema) {
        JsonObject s = new JsonObject();
        s.addProperty("kind", schema.kind().name());
        s.addProperty("version", schema.version());
        s.addProperty("fingerprint", schema.fingerprint());
        JsonArray fields = new JsonArray();
        for (StructSchema.Field field : schema.fields()) {
            JsonArray pair = new JsonArray();
            pair.add(field.name());
            pair.add(field.type());
            fields.add(pair);
        }
        s.add("fields", fields);
        return s;
    }
}
