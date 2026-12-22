package de.swfdtf.web.keep;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Bindet Gsons Baummodell per Reflexion an die Projekt-JSON-Typen ({@code #5469}). Gsons eigenes Databinding lässt
 * sich mit TeaVM 0.17.0 nicht übersetzen (es fehlen u. a. {@code getGenericSuperclass} und Record-Reflexion), darum
 * stammen die generischen Typen aus dem zur Build-Zeit erzeugten Schema.
 *
 * <p>Typangabe: Name als Zeichenkette ({@code int}, {@code java.lang.String}, {@code de.…$Typ}),
 * {@code {"array": Typ}} oder {@code {"c": Rohtyp, "a": [Argumente]}}.</p>
 */
public final class JsonBinder {

    private final JsonObject schema;

    /**
     * Erzeugt den Binder.
     *
     * @param schema je Klassenname {@code {"ctor": [Feldnamen], "fields": {Name: Typ}}}
     */
    public JsonBinder(JsonObject schema) {
        this.schema = schema;
    }

    /**
     * Liest einen Wert.
     *
     * @param json Baum
     * @param type Typangabe
     * @return Objekt oder {@code null}
     * @throws ReflectiveOperationException wenn eine Klasse, ein Feld oder ein Konstruktor fehlt
     */
    public Object read(JsonElement json, JsonElement type) throws ReflectiveOperationException {
        if (json == null || json.isJsonNull()) {
            return null;
        }
        if (type.isJsonObject()) {
            JsonObject generic = type.getAsJsonObject();
            if (generic.has("array")) {
                JsonElement element = generic.get("array");
                JsonArray source = json.getAsJsonArray();
                Object array = Array.newInstance(rawClass(element), source.size());
                for (int i = 0; i < source.size(); i++) {
                    Array.set(array, i, read(source.get(i), element));
                }
                return array;
            }
            JsonArray arguments = generic.getAsJsonArray("a");
            if (generic.get("c").getAsString().equals("java.util.Map")) {
                Map<Object, Object> map = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
                    map.put(read(new JsonPrimitive(entry.getKey()), arguments.get(0)),
                            read(entry.getValue(), arguments.get(1)));
                }
                return map;
            }
            List<Object> list = new ArrayList<>();
            for (JsonElement item : json.getAsJsonArray()) {
                list.add(read(item, arguments.get(0)));
            }
            return generic.get("c").getAsString().equals("java.util.Set") ? new LinkedHashSet<>(list) : list;
        }
        String name = type.getAsString();
        return switch (name) {
            case "java.lang.String" -> json.getAsString();
            case "boolean", "java.lang.Boolean" -> json.getAsBoolean();
            case "byte", "java.lang.Byte" -> json.getAsByte();
            case "short", "java.lang.Short" -> json.getAsShort();
            case "int", "java.lang.Integer" -> json.getAsInt();
            case "long", "java.lang.Long" -> json.getAsLong();
            case "float", "java.lang.Float" -> json.getAsFloat();
            case "double", "java.lang.Double" -> json.getAsDouble();
            case "char", "java.lang.Character" -> json.getAsString().charAt(0);
            case "java.time.Instant" -> Instant.parse(json.getAsString());
            case "byte[]" -> Base64.getDecoder().decode(json.getAsString());
            case "java.lang.Object" -> untyped(json);
            default -> object(json, name);
        };
    }

    private Object object(JsonElement json, String name) throws ReflectiveOperationException {
        Class<?> type = Class.forName(name);
        JsonObject layout = schema.getAsJsonObject(name);
        if (layout == null) {
            throw new ClassNotFoundException("Kein Schema für " + name);
        }
        if (layout.has("enum")) {
            // Class#getEnumConstants liefert in TeaVM null; die Konstanten sind statische Felder.
            for (Field field : type.getDeclaredFields()) {
                if (field.getName().equals(json.getAsString())) {
                    field.setAccessible(true);
                    return field.get(null);
                }
            }
            return null;
        }
        JsonObject fields = layout.getAsJsonObject("fields");
        JsonArray parameters = layout.getAsJsonArray("ctor");
        // ColorMatrix4f steht in Spielständen als Zahlenfeld (siehe SaveValueCodec).
        JsonObject values = json.isJsonArray() && parameters.size() == 1 ? new JsonObject() : json.getAsJsonObject();
        if (json.isJsonArray()) {
            values.add(parameters.get(0).getAsString(), json);
        }
        Object[] arguments = new Object[parameters.size()];
        Class<?>[] parameterTypes = new Class<?>[parameters.size()];
        for (int i = 0; i < arguments.length; i++) {
            String field = parameters.get(i).getAsString();
            parameterTypes[i] = type.getDeclaredField(field).getType();
            Object value = read(values.get(field), fields.get(field));
            arguments[i] = value == null ? zero(parameterTypes[i]) : value;
        }
        Constructor<?> constructor = type.getDeclaredConstructor(parameterTypes);
        constructor.setAccessible(true);
        Object instance = constructor.newInstance(arguments);
        for (Map.Entry<String, JsonElement> entry : fields.entrySet()) {
            Object value = parameters.contains(new JsonPrimitive(entry.getKey())) ? null
                    : read(values.get(entry.getKey()), entry.getValue());
            if (value != null) {
                Field field = type.getDeclaredField(entry.getKey());
                field.setAccessible(true);
                field.set(instance, value);
            }
        }
        return instance;
    }

    /**
     * Schreibt ein gelesenes Objekt zurück in den Baum (Kontrolle, dass alle Werte angekommen sind).
     *
     * @param value Objekt
     * @return Baum
     * @throws ReflectiveOperationException bei Zugriffsfehlern
     */
    public JsonElement write(Object value) throws ReflectiveOperationException {
        if (value == null) {
            return JsonNull.INSTANCE;
        }
        if (value instanceof Number number) {
            double d = number.doubleValue();
            return Double.isFinite(d) ? new JsonPrimitive(d) : JsonNull.INSTANCE;
        }
        if (value instanceof Boolean flag) {
            return new JsonPrimitive(flag);
        }
        if (value instanceof CharSequence || value instanceof Character || value instanceof Instant) {
            return new JsonPrimitive(value.toString());
        }
        if (value instanceof Enum<?> constant) {
            return new JsonPrimitive(constant.name());
        }
        if (value instanceof byte[] bytes) {
            return new JsonPrimitive(Base64.getEncoder().encodeToString(bytes));
        }
        if (value instanceof Map<?, ?> map) {
            JsonObject result = new JsonObject();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                result.add(String.valueOf(entry.getKey()), write(entry.getValue()));
            }
            return result;
        }
        JsonArray items = new JsonArray();
        if (value instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                items.add(write(item));
            }
            return items;
        }
        if (value.getClass().isArray()) {
            for (int i = 0; i < Array.getLength(value); i++) {
                items.add(write(Array.get(value, i)));
            }
            return items;
        }
        String name = value.getClass().getName();
        JsonObject result = new JsonObject();
        for (String key : schema.getAsJsonObject(name).getAsJsonObject("fields").keySet()) {
            Field field = value.getClass().getDeclaredField(key);
            field.setAccessible(true);
            result.add(key, write(field.get(value)));
        }
        return result;
    }

    private static Object untyped(JsonElement json) {
        if (json.isJsonArray()) {
            List<Object> list = new ArrayList<>();
            json.getAsJsonArray().forEach(item -> list.add(untyped(item)));
            return list;
        }
        if (json.isJsonObject()) {
            Map<String, Object> map = new LinkedHashMap<>();
            json.getAsJsonObject().entrySet().forEach(e -> map.put(e.getKey(), untyped(e.getValue())));
            return map;
        }
        if (json.isJsonNull()) {
            return null;
        }
        JsonPrimitive primitive = json.getAsJsonPrimitive();
        if (primitive.isBoolean()) {
            return primitive.getAsBoolean();
        }
        return primitive.isNumber() ? (Object) primitive.getAsDouble() : primitive.getAsString();
    }

    private static Class<?> rawClass(JsonElement type) throws ClassNotFoundException {
        if (type.isJsonObject()) {
            return Object.class;
        }
        return switch (type.getAsString()) {
            case "boolean" -> boolean.class;
            case "byte" -> byte.class;
            case "int" -> int.class;
            case "long" -> long.class;
            case "float" -> float.class;
            case "double" -> double.class;
            case "java.lang.String" -> String.class;
            default -> Class.forName(type.getAsString());
        };
    }

    private static Object zero(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == float.class) {
            return 0f;
        }
        return type == double.class ? (Object) 0d : (Object) (byte) 0;
    }
}
