package de.swfdtf.state;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Upgrades JSON saves of KAGAYAKI 1.x into {@code KStateV2} files ({@code #2311}). The original stays as
 * {@code <name>.json.v1.bak}. Scalar variables become one typed key each, everything structured is kept as JSON text.
 */
public final class LegacyV1SaveUpgrader {

    private static final String VARIABLE = "var.";
    private static final String STRUCTURE = "varJson.";

    private LegacyV1SaveUpgrader() {
    }

    /**
     * Upgrades every legacy save in a directory. Other JSON files are left alone.
     *
     * @param savesDir save directory
     * @return written {@code .kstate} files
     * @throws IOException if a legacy save cannot be read or written
     */
    public static List<Path> upgrade(Path savesDir) throws IOException {
        List<Path> sources;
        try (Stream<Path> files = Files.list(savesDir)) {
            sources = files.filter(file -> file.getFileName().toString().endsWith(".json")).sorted().toList();
        }
        List<Path> written = new ArrayList<>();
        for (Path source : sources) {
            JsonObject root;
            try {
                JsonElement parsed = JsonParser.parseString(Files.readString(source, StandardCharsets.UTF_8));
                if (!parsed.isJsonObject() || !parsed.getAsJsonObject().has("metadata")
                        || !parsed.getAsJsonObject().has("variables")) {
                    continue;
                }
                root = parsed.getAsJsonObject();
            } catch (RuntimeException e) {
                throw new IOException("damaged legacy save " + source.getFileName() + ": " + e.getMessage(), e);
            }
            String name = source.getFileName().toString();
            Path target = source.resolveSibling(name.substring(0, name.length() - ".json".length()) + ".kstate");
            if (Files.exists(target)) {
                continue;
            }
            Files.copy(source, source.resolveSibling(name + ".v1.bak"), StandardCopyOption.REPLACE_EXISTING);
            Files.write(target, new KStateV2Codec().encode(flatten(root)));
            Files.delete(source);
            written.add(target);
        }
        return written;
    }

    /**
     * Restores the JSON document of an upgraded save.
     *
     * @param image {@code KStateV2} bytes
     * @return same document as the legacy file
     */
    public static JsonObject restore(byte[] image) {
        JsonObject root = new JsonObject();
        JsonObject variables = new JsonObject();
        new KStateV2Codec().decode(image).values().forEach((key, value) -> {
            if (key.startsWith(VARIABLE)) {
                variables.add(key.substring(VARIABLE.length()), scalar(value));
            } else if (key.startsWith(STRUCTURE)) {
                variables.add(key.substring(STRUCTURE.length()), JsonParser.parseString((String) value));
            } else {
                root.add(key, JsonParser.parseString((String) value));
            }
        });
        root.add("variables", variables);
        return root;
    }

    private static Map<String, Object> flatten(JsonObject root) {
        Map<String, Object> values = new LinkedHashMap<>();
        root.entrySet().forEach(entry -> {
            if (!"variables".equals(entry.getKey())) {
                values.put(entry.getKey(), entry.getValue().toString());
            }
        });
        root.getAsJsonObject("variables").entrySet().forEach(entry -> {
            JsonElement value = entry.getValue();
            if (value.isJsonNull()) {
                values.put(VARIABLE + entry.getKey(), null);
            } else if (value.isJsonPrimitive()) {
                values.put(VARIABLE + entry.getKey(), typed(value.getAsJsonPrimitive()));
            } else {
                values.put(STRUCTURE + entry.getKey(), value.toString());
            }
        });
        return values;
    }

    private static Object typed(JsonPrimitive value) {
        if (value.isBoolean()) {
            return value.getAsBoolean();
        }
        if (value.isString()) {
            return value.getAsString();
        }
        BigDecimal number = value.getAsBigDecimal();
        try {
            return number.longValueExact();
        } catch (ArithmeticException e) {
            return number;
        }
    }

    private static JsonElement scalar(Object value) {
        return switch (value) {
            case null -> JsonNull.INSTANCE;
            case Boolean flag -> new JsonPrimitive(flag);
            case Number number -> new JsonPrimitive(number);
            default -> new JsonPrimitive(value.toString());
        };
    }
}
