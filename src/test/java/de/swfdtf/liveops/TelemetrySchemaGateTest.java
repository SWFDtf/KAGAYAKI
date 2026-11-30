package de.swfdtf.liveops;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5823}: der Schema-Validator weist Ereignisse mit unbekannten oder Freitextfeldern beim Build ab.
 *
 * <p>{@link #allCompiledTelemetryEventsSatisfyTheSchema()} ist das Build-Gate: Es durchsucht die kompilierten
 * Produktionsklassen nach allen {@link TelemetryEvent}-Implementierungen und lässt {@code ./gradlew check} bei
 * jedem Verstoß scheitern.
 */
class TelemetrySchemaGateTest {

    @TelemetrySchema(name = "bad_free_text", version = 1)
    record FreeTextEvent(int chapterIndex, String playerName) implements TelemetryEvent {
    }

    @TelemetrySchema(name = "bad_unknown_field", version = 1)
    record UnknownFieldEvent(int chapterIndex, long deviceSerial) implements TelemetryEvent {
    }

    @TelemetrySchema(name = "bad_chars", version = 1)
    record CharArrayEvent(char[] enabled) implements TelemetryEvent {
    }

    @TelemetrySchema(name = "bad_list", version = 1)
    record ListEvent(List<Integer> choiceIndex) implements TelemetryEvent {
    }

    record MissingSchemaEvent(int chapterIndex) implements TelemetryEvent {
    }

    @TelemetrySchema(name = "chapter_reached", version = 1)
    record DuplicateSchemaEvent(int chapterIndex) implements TelemetryEvent {
    }

    @TelemetrySchema(name = "ok_event", version = 2)
    record GoodEvent(TelemetryEvents.Platform platform, boolean enabled, double playMillis) implements TelemetryEvent {
    }

    @Test
    void allCompiledTelemetryEventsSatisfyTheSchema() throws Exception {
        List<Class<?>> found = discoverProductionEventTypes();
        assertTrue(found.containsAll(TelemetryEvents.BUILT_IN), "eingebaute Ereignisse nicht gefunden: " + found);
        List<String> violations = TelemetrySchemaValidator.validateAll(found);
        assertTrue(violations.isEmpty(), "Telemetrie-Schema verletzt:\n" + String.join("\n", violations));
    }

    @Test
    void freeTextAndUnknownFieldsAreRejected() {
        List<String> freeText = TelemetrySchemaValidator.validate(FreeTextEvent.class);
        assertEquals(2, freeText.size(), freeText.toString());
        assertTrue(freeText.stream().anyMatch(e -> e.contains("playerName") && e.contains("Freitextfeld")));
        assertTrue(freeText.stream().anyMatch(e -> e.contains("playerName") && e.contains("unbekanntes Feld")));

        List<String> unknown = TelemetrySchemaValidator.validate(UnknownFieldEvent.class);
        assertEquals(1, unknown.size(), unknown.toString());
        assertTrue(unknown.get(0).contains("deviceSerial") && unknown.get(0).contains("unbekanntes Feld"));

        assertTrue(TelemetrySchemaValidator.validate(CharArrayEvent.class).get(0).contains("Freitextfeld"));
        assertTrue(TelemetrySchemaValidator.validate(ListEvent.class).get(0).contains("unstrukturierter Typ"));
        assertTrue(TelemetrySchemaValidator.validate(MissingSchemaEvent.class).get(0).contains("@TelemetrySchema"));
        assertTrue(TelemetrySchemaValidator.validate(String.class).size() >= 2);
        assertTrue(TelemetrySchemaValidator.validate(GoodEvent.class).isEmpty());

        List<Class<?>> withDuplicate = new ArrayList<>(TelemetryEvents.BUILT_IN);
        withDuplicate.add(DuplicateSchemaEvent.class);
        assertTrue(TelemetrySchemaValidator.validateAll(withDuplicate).stream()
                .anyMatch(e -> e.contains("chapter_reached@1")));
    }

    @Test
    void buildGateFailsWhenAnOffendingEventIsPartOfTheBuild() {
        List<Class<?>> build = new ArrayList<>(TelemetryEvents.BUILT_IN);
        build.add(FreeTextEvent.class);
        build.add(UnknownFieldEvent.class);
        assertEquals(3, TelemetrySchemaValidator.validateAll(build).size());
    }

    @Test
    void encoderEmitsVersionedJsonAndRefusesInvalidEvents() {
        byte[] json = TelemetrySchemaValidator.encode(
                new TelemetryEvents.SessionStart(TelemetryEvents.Platform.MACOS, 1, 0));
        assertEquals("{\"event\":\"session_start\",\"v\":1,\"fields\":{\"platform\":\"MACOS\",\"engineMajor\":1,"
                + "\"engineMinor\":0}}", new String(json, StandardCharsets.UTF_8));
        assertThrows(IllegalArgumentException.class,
                () -> TelemetrySchemaValidator.encode(new FreeTextEvent(1, "Max Mustermann")));
    }

    private static List<Class<?>> discoverProductionEventTypes() throws IOException, URISyntaxException {
        Path root = Path.of(TelemetryEvent.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<Class<?>> result = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : walk.filter(f -> f.toString().endsWith(".class")).toList()) {
                String name = root.relativize(p).toString().replace('\\', '/').replace('/', '.');
                name = name.substring(0, name.length() - ".class".length());
                if (!name.startsWith("de.swfdtf.") || name.endsWith("package-info")) {
                    continue;
                }
                Class<?> c;
                try {
                    c = Class.forName(name, false, TelemetrySchemaGateTest.class.getClassLoader());
                } catch (ClassNotFoundException | LinkageError e) {
                    continue;
                }
                if (TelemetryEvent.class.isAssignableFrom(c) && c != TelemetryEvent.class) {
                    result.add(c);
                }
            }
        }
        return result;
    }
}
