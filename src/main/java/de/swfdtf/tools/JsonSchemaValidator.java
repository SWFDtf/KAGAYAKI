package de.swfdtf.tools;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Prüft JSON gegen eine Teilmenge von JSON Schema ({@code #5486}): {@code type}, {@code required},
 * {@code properties}, {@code additionalProperties: false}, {@code items}, {@code minItems}, {@code minLength},
 * {@code enum}, {@code pattern}, {@code minimum} und {@code maximum}. Andere Schlüsselwörter werden abgelehnt,
 * damit keine Regel unbemerkt wirkungslos bleibt.
 */
public final class JsonSchemaValidator {

    private static final int MAX_DEPTH = 64;
    private static final Set<String> KNOWN = Set.of("$schema", "type", "required", "properties",
            "additionalProperties", "items", "minItems", "minLength", "enum", "pattern", "minimum", "maximum");

    private JsonSchemaValidator() {
    }

    /**
     * Prüft ein Dokument.
     *
     * @param value  Dokument
     * @param schema Schema
     * @return Fehlermeldungen mit JSON-Pfad; leer, wenn das Dokument gültig ist
     * @throws IllegalArgumentException bei nicht unterstützten Schlüsselwörtern
     */
    public static List<String> validate(JsonElement value, JsonObject schema) {
        List<String> errors = new ArrayList<>();
        check(value, schema, "$", errors, 0);
        return errors;
    }

    private static void check(JsonElement value, JsonObject schema, String path, List<String> errors, int depth) {
        if (depth > MAX_DEPTH) {
            throw new IllegalArgumentException("JSON-Dokument oder Schema zu tief verschachtelt: " + path);
        }
        for (String key : schema.keySet()) {
            if (!KNOWN.contains(key)) {
                throw new IllegalArgumentException("Nicht unterstütztes Schema-Schlüsselwort: " + key);
            }
        }
        if (schema.has("type") && !hasType(value, schema.get("type").getAsString())) {
            errors.add(path + ": erwartet " + schema.get("type").getAsString());
            return;
        }
        if (schema.has("enum") && !schema.getAsJsonArray("enum").contains(value)) {
            errors.add(path + ": nicht erlaubter Wert " + value);
        }
        if (value.isJsonObject()) {
            checkObject(value.getAsJsonObject(), schema, path, errors, depth);
        } else if (value.isJsonArray()) {
            if (schema.has("minItems") && value.getAsJsonArray().size() < schema.get("minItems").getAsInt()) {
                errors.add(path + ": zu wenige Einträge");
            }
            if (schema.has("items")) {
                for (int i = 0; i < value.getAsJsonArray().size(); i++) {
                    check(value.getAsJsonArray().get(i), schema.getAsJsonObject("items"), path + "[" + i + "]",
                            errors, depth + 1);
                }
            }
        } else if (value.isJsonPrimitive()) {
            checkPrimitive(value.getAsJsonPrimitive(), schema, path, errors);
        }
    }

    private static void checkObject(JsonObject object, JsonObject schema, String path,
                                    List<String> errors, int depth) {
        if (schema.has("required")) {
            for (JsonElement name : schema.getAsJsonArray("required")) {
                if (!object.has(name.getAsString())) {
                    errors.add(path + ": Pflichtfeld fehlt: " + name.getAsString());
                }
            }
        }
        JsonObject properties = schema.has("properties") ? schema.getAsJsonObject("properties") : new JsonObject();
        boolean closed = schema.has("additionalProperties") && !schema.get("additionalProperties").getAsBoolean();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            if (properties.has(entry.getKey())) {
                check(entry.getValue(), properties.getAsJsonObject(entry.getKey()), path + "." + entry.getKey(),
                        errors, depth + 1);
            } else if (closed) {
                errors.add(path + ": unbekanntes Feld " + entry.getKey());
            }
        }
    }

    private static void checkPrimitive(JsonPrimitive value, JsonObject schema, String path, List<String> errors) {
        if (value.isString()) {
            String text = value.getAsString();
            if (schema.has("minLength") && text.length() < schema.get("minLength").getAsInt()) {
                errors.add(path + ": zu kurz");
            }
            if (schema.has("pattern") && !Pattern.compile(schema.get("pattern").getAsString()).matcher(text).find()) {
                errors.add(path + ": passt nicht zum Muster");
            }
        } else if (value.isNumber()) {
            double number = value.getAsDouble();
            if (schema.has("minimum") && number < schema.get("minimum").getAsDouble()) {
                errors.add(path + ": kleiner als Minimum");
            }
            if (schema.has("maximum") && number > schema.get("maximum").getAsDouble()) {
                errors.add(path + ": größer als Maximum");
            }
        }
    }

    private static boolean hasType(JsonElement value, String type) {
        return switch (type) {
            case "object" -> value.isJsonObject();
            case "array" -> value.isJsonArray();
            case "string" -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isString();
            case "boolean" -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean();
            case "integer" -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()
                    && value.getAsDouble() == Math.rint(value.getAsDouble());
            case "number" -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber();
            default -> throw new IllegalArgumentException("Nicht unterstützter Typ: " + type);
        };
    }
}
