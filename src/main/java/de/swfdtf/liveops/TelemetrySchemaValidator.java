package de.swfdtf.liveops;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Schema-Validator und Encoder für {@link TelemetryEvent}s ({@code #5823}).
 *
 * <p>Ein Ereignistyp ist gültig, wenn er ein {@code record} mit {@link TelemetrySchema} (Name in {@code snake_case},
 * Version ≥ 1) ist und jede Komponente einen Namen aus {@link #ALLOWED_FIELDS} sowie einen strukturierten Typ
 * ({@code int}, {@code long}, {@code short}, {@code byte}, {@code double}, {@code float}, {@code boolean} oder ein
 * {@code enum}) besitzt. Freitext-Typen ({@code String}, {@code CharSequence}, {@code char}, Arrays, Collections,
 * {@code Object}, verschachtelte Records …) und unbekannte Feldnamen werden abgewiesen. Das Build-Gate
 * ({@code TelemetrySchemaGateTest}) wendet {@link #validateAll(Collection)} auf alle kompilierten Ereignistypen an,
 * so dass ein Verstoß den Build ({@code ./gradlew check}) bricht; {@link #encode(TelemetryEvent)} validiert
 * zusätzlich zur Laufzeit.
 */
public final class TelemetrySchemaValidator {

    /** Whitelist zulässiger Feldnamen (keine Freitext- oder Identifikationsfelder). */
    public static final Set<String> ALLOWED_FIELDS = Set.of(
            "platform", "engineMajor", "engineMinor", "chapterIndex", "playMillis", "frameP50Micros",
            "frameP99Micros", "sessionMillis", "choiceIndex", "crashKind", "settingIndex", "enabled",
            "menuId", "step", "pauseMillis");

    private static final Pattern EVENT_NAME = Pattern.compile("[a-z][a-z0-9_]{1,47}");
    private static final Set<Class<?>> STRUCTURED_TYPES = Set.of(
            int.class, long.class, short.class, byte.class, double.class, float.class, boolean.class);

    private static final Map<Class<?>, List<String>> CACHE = new ConcurrentHashMap<>();

    private TelemetrySchemaValidator() {
    }

    /**
     * Prüft einen Ereignistyp.
     *
     * @param type zu prüfende Klasse
     * @return Liste der Verstöße (leer = gültig)
     */
    public static List<String> validate(Class<?> type) {
        List<String> errors = new ArrayList<>();
        String n = type.getName();
        if (!TelemetryEvent.class.isAssignableFrom(type)) {
            errors.add(n + ": implementiert TelemetryEvent nicht");
        }
        if (!type.isRecord()) {
            errors.add(n + ": Telemetrie-Ereignisse müssen records sein");
            return errors;
        }
        TelemetrySchema schema = type.getAnnotation(TelemetrySchema.class);
        if (schema == null) {
            errors.add(n + ": @TelemetrySchema fehlt");
        } else {
            if (!EVENT_NAME.matcher(schema.name()).matches()) {
                errors.add(n + ": ungültiger Ereignisname '" + schema.name() + "'");
            }
            if (schema.version() < 1) {
                errors.add(n + ": Schemaversion muss ≥ 1 sein");
            }
        }
        for (RecordComponent c : type.getRecordComponents()) {
            if (!ALLOWED_FIELDS.contains(c.getName())) {
                errors.add(n + "." + c.getName() + ": unbekanntes Feld (nicht in der Whitelist)");
            }
            Class<?> t = c.getType();
            if (!STRUCTURED_TYPES.contains(t) && !t.isEnum()) {
                boolean freeText = CharSequence.class.isAssignableFrom(t) || t == char.class
                        || t == Character.class || t == char[].class || t == Object.class;
                errors.add(n + "." + c.getName() + ": " + (freeText ? "Freitextfeld" : "unstrukturierter Typ")
                        + " " + t.getSimpleName() + " ist verboten");
            }
        }
        return errors;
    }

    /**
     * Prüft mehrere Ereignistypen inklusive Eindeutigkeit von (Name, Version).
     *
     * @param types zu prüfende Klassen
     * @return alle Verstöße (leer = gültig)
     */
    public static List<String> validateAll(Collection<? extends Class<?>> types) {
        List<String> errors = new ArrayList<>();
        Map<String, String> seen = new HashMap<>();
        for (Class<?> type : types) {
            errors.addAll(validate(type));
            TelemetrySchema schema = type.getAnnotation(TelemetrySchema.class);
            if (schema != null) {
                String key = schema.name() + "@" + schema.version();
                String previous = seen.putIfAbsent(key, type.getName());
                if (previous != null) {
                    errors.add(type.getName() + ": Schema " + key + " bereits von " + previous + " belegt");
                }
            }
        }
        return errors;
    }

    /**
     * Kodiert ein Ereignis als kompaktes JSON; ungültige Ereignistypen werden abgewiesen.
     *
     * @param event Ereignis
     * @return UTF-8-JSON {@code {"event":…,"v":…,"fields":{…}}}
     * @throws IllegalArgumentException wenn der Ereignistyp das Schema verletzt
     */
    public static byte[] encode(TelemetryEvent event) {
        Class<?> type = event.getClass();
        List<String> errors = CACHE.computeIfAbsent(type, TelemetrySchemaValidator::validate);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("Telemetrie-Schema verletzt: " + errors);
        }
        TelemetrySchema schema = type.getAnnotation(TelemetrySchema.class);
        StringBuilder sb = new StringBuilder(96);
        sb.append("{\"event\":\"").append(schema.name()).append("\",\"v\":").append(schema.version())
                .append(",\"fields\":{");
        RecordComponent[] components = type.getRecordComponents();
        for (int i = 0; i < components.length; i++) {
            Object value;
            try {
                value = components[i].getAccessor().invoke(event);
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new IllegalArgumentException("Feld nicht lesbar: " + components[i].getName(), e);
            }
            if (i > 0) {
                sb.append(',');
            }
            sb.append('"').append(components[i].getName()).append("\":");
            if (value instanceof Enum<?> en) {
                sb.append('"').append(en.name()).append('"');
            } else if (value instanceof Double d && !Double.isFinite(d)
                    || value instanceof Float f && !Float.isFinite(f)) {
                sb.append("null");
            } else {
                sb.append(value);
            }
        }
        return sb.append("}}").toString().getBytes(StandardCharsets.UTF_8);
    }
}
