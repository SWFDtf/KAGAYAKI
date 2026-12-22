package de.swfdtf.web.keep;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import de.swfdtf.state.SaveValueCodec;
import de.swfdtf.tools.TeaVmReflectionScanner;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5469}: Der Web-Build deserialisiert alle Projekt-JSON-Typen (vom
 * {@link TeaVmReflectionScanner} ermittelt) in Chromium, Firefox und WebKit ohne {@code ClassNotFound}-Fehler.
 */
class JsonTypesBrowserTest {

    @Test
    void allProjectJsonTypesDeserializeInAllEngines() throws Exception {
        TeaVmReflectionScanner.Report report = TeaVmReflectionScanner.scanEngineJson(Map.of());
        assertTrue(report.unresolved().isEmpty(), report.unresolved().toString());
        Set<String> types = report.classes();
        assertTrue(types.contains("de.swfdtf.state.SaveSlotData")
                && types.contains("de.swfdtf.core.ProjectDescriptor"), types.toString());

        JsonObject schema = JsonSchema.of(types);
        JsonObject samples = new JsonObject();
        JsonBinder binder = new JsonBinder(schema);
        JsonObject expected = new JsonObject();
        Gson gson = SaveValueCodec.createGson(false);
        for (String type : types) {
            JsonElement sample = sample(schema, new JsonPrimitive(type), 0);
            samples.add(type, sample);
            expected.add(type, binder.write(binder.read(sample, new JsonPrimitive(type))));
            // Vergleich mit Gson auf der JVM: der Binder darf sich nicht anders verhalten als der Desktop.
            Object desktop = gson.fromJson(sample, Class.forName(type));
            assertEquals(expected.get(type), binder.write(desktop), type);
        }

        Path dir = WebPages.workDir("json-types");
        TeaVmWebBuilder.build(JsonTypesPage.class, dir, "app", types, Set.of());
        JsonObject input = new JsonObject();
        input.add("schema", schema);
        input.add("samples", samples);
        Files.writeString(dir.resolve("samples.json"), input.toString(), StandardCharsets.UTF_8);
        WebPages.writeIndex(dir, "app", "JSON-Typen");

        List<String> engines = new ArrayList<>();
        try (WebTestServer server = new WebTestServer(dir)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                page.navigate(server.url("index.html"));
                page.waitForSelector("body[data-result]");
                String result = page.getAttribute("body", "data-result");
                assertFalse(result.contains("ClassNotFound") || result.contains("FEHLER"), engine + ": " + result);
                JsonObject actual = JsonParser.parseString(result).getAsJsonObject();
                for (String type : types) {
                    assertEquals(normalized(expected.get(type)), normalized(actual.get(type)), engine + " " + type);
                }
                System.out.printf(Locale.ROOT, "WEB #5469 %s: %d/%d JSON-Typen deserialisiert%n",
                        engine, actual.size(), types.size());
                engines.add(engine);
            });
        }
        assertEquals(List.of("chromium", "firefox", "webkit"), engines);
    }

    /** Ein Wert je Typ, mit allen Feldern belegt (bis Tiefe 5). */
    private static JsonElement sample(JsonObject schema, JsonElement type, int depth) {
        if (type.isJsonObject()) {
            JsonObject generic = type.getAsJsonObject();
            if (generic.has("array")) {
                return list(sample(schema, generic.get("array"), depth + 1), 1);
            }
            JsonArray arguments = generic.getAsJsonArray("a");
            if (generic.get("c").getAsString().equals("java.util.Map")) {
                JsonObject map = new JsonObject();
                JsonElement key = sample(schema, arguments.get(0), depth + 1);
                map.add(key.getAsString(), sample(schema, arguments.get(1), depth + 1));
                return map;
            }
            return list(sample(schema, arguments.get(0), depth + 1), 1);
        }
        String name = type.getAsString();
        return switch (name) {
            case "java.lang.String", "java.lang.Object" -> new JsonPrimitive("x");
            case "boolean", "java.lang.Boolean" -> new JsonPrimitive(true);
            case "int", "java.lang.Integer", "long", "java.lang.Long" -> new JsonPrimitive(3);
            case "float", "java.lang.Float", "double", "java.lang.Double" -> new JsonPrimitive(0.5);
            case "java.time.Instant" -> new JsonPrimitive("2026-01-02T03:04:05Z");
            case "byte[]" -> new JsonPrimitive("AQID");
            case "de.swfdtf.math.ColorMatrix4f" -> list(new JsonPrimitive(1), 16);
            default -> object(schema, name, depth);
        };
    }

    private static JsonElement object(JsonObject schema, String name, int depth) {
        JsonObject layout = schema.getAsJsonObject(name);
        assertTrue(layout != null, "Kein Schema für " + name);
        if (layout.has("enum")) {
            try {
                return new JsonPrimitive(((Enum<?>) Class.forName(name).getEnumConstants()[0]).name());
            } catch (ClassNotFoundException ex) {
                throw new AssertionError(ex);
            }
        }
        JsonObject result = new JsonObject();
        if (depth < 5) {
            layout.getAsJsonObject("fields").entrySet()
                    .forEach(e -> result.add(e.getKey(), sample(schema, e.getValue(), depth + 1)));
        }
        return result;
    }

    private static JsonArray list(JsonElement item, int count) {
        JsonArray array = new JsonArray();
        for (int i = 0; i < count; i++) {
            array.add(item);
        }
        return array;
    }

    /** Null-Felder ignorieren, Zahlen einheitlich als {@code double}. */
    private static String normalized(JsonElement element) {
        return new Gson().toJson(new Gson().fromJson(element, Object.class));
    }
}
