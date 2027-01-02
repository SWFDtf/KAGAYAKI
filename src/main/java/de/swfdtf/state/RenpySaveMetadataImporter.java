package de.swfdtf.state;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Takes story flags that a Ren'Py port exported as a flat JSON table into a {@code KStateV2} image
 * ({@code #2381}). The mapping is flat YAML, one line per flag: {@code old_name: new.name, int}.
 */
public final class RenpySaveMetadataImporter {

    private record Target(String name, String type) {
    }

    private RenpySaveMetadataImporter() {
    }

    /**
     * Converts the mapped flags; unmapped entries are left out.
     *
     * @param json    exported table
     * @param mapping mapping YAML; types are boolean, int, long, double and string
     * @return {@code KStateV2} bytes
     * @throws IllegalArgumentException if a line or a value cannot be converted
     */
    public static byte[] importTable(String json, String mapping) {
        JsonObject table = JsonParser.parseString(json).getAsJsonObject();
        Map<String, Object> state = new LinkedHashMap<>();
        parse(mapping).forEach((source, target) -> {
            if (table.has(source) && !table.get(source).isJsonNull()) {
                state.put(target.name(), convert(source, table.get(source).getAsJsonPrimitive(), target.type()));
            }
        });
        return new KStateV2Codec().encode(state);
    }

    private static Map<String, Target> parse(String mapping) {
        Map<String, Target> targets = new LinkedHashMap<>();
        mapping.lines().map(String::strip).filter(line -> !line.isEmpty() && !line.startsWith("#")).forEach(line -> {
            String[] parts = line.split("\\s*[:,]\\s*");
            if (parts.length != 3) {
                throw new IllegalArgumentException("mapping line needs 'old: new, type': " + line);
            }
            targets.put(parts[0], new Target(parts[1], parts[2]));
        });
        return targets;
    }

    private static boolean flag(String text) {
        return switch (text) {
            case "true", "True", "1" -> true;
            case "false", "False", "0" -> false;
            default -> throw new NumberFormatException();
        };
    }

    private static Object convert(String flag, JsonPrimitive value, String type) {
        // Python exports booleans also as 0/1 or "True"/"False".
        String text = value.getAsString();
        try {
            return switch (type) {
                case "boolean" -> flag(text);
                case "int" -> new BigDecimal(text).intValueExact();
                case "long" -> new BigDecimal(text).longValueExact();
                case "double" -> Double.parseDouble(text);
                case "string" -> text;
                default -> throw new IllegalArgumentException("unknown type: " + type);
            };
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException(flag + " is not a " + type + ": " + text, e);
        }
    }
}
