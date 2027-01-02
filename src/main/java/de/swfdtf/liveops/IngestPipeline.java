package de.swfdtf.liveops;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Verarbeitung eingehender Ereignisse des Ingest-Servers ({@code #5835}): validiert gegen die eingebauten
 * Schemata, speichert gültige Zeilen und pflegt die Aggregate für das Dashboard ({@code #5837}, {@code #5838},
 * {@code #5836}, {@code #5839}).
 *
 * <p>Ungültige Zeilen (unbekannter Name oder Version, fehlende oder zusätzliche Felder, falscher Typ, unbekannter
 * Enum-Wert) werden verworfen und nur gezählt. Die Verarbeitung ist threadsicher.
 */
public final class IngestPipeline {

    /**
     * Ergebnis einer Stapelverarbeitung.
     *
     * @param accepted Anzahl gespeicherter Zeilen
     * @param rejected Anzahl verworfener Zeilen
     */
    public record Result(int accepted, int rejected) {
    }

    private static final Gson GSON = new Gson();
    private static final Map<String, Class<? extends TelemetryEvent>> BY_KEY = new HashMap<>();

    static {
        for (Class<? extends TelemetryEvent> type : TelemetryEvents.BUILT_IN) {
            TelemetrySchema schema = type.getAnnotation(TelemetrySchema.class);
            BY_KEY.put(schema.name() + "@" + schema.version(), type);
        }
    }

    private final EventStore store;
    private final Map<Integer, TreeMap<Integer, Long>> choices = new TreeMap<>();
    private final Map<Integer, TreeMap<String, Long>> chapters = new TreeMap<>();
    private final Map<Integer, Long> histogramPackets = new TreeMap<>();
    private long accepted;
    private long rejected;
    private long sessionsEnded;
    private long activeMillisTotal;
    private long lastActiveMillis;
    private long pauseMillisTotal;

    /**
     * Erstellt die Pipeline über einem Speicher.
     *
     * @param store Ziel für gültige Zeilen
     */
    public IngestPipeline(EventStore store) {
        this.store = store;
    }

    /**
     * Verarbeitet einen NDJSON-Stapel (eine Ereignis-Zeile je Zeile).
     *
     * @param ndjson Stapel mit Zeilen getrennt durch {@code \n}
     * @return Anzahl gespeicherter und verworfener Zeilen
     * @throws IOException bei Schreibfehlern im Speicher
     */
    public synchronized Result ingestEvents(String ndjson) throws IOException {
        int acceptedNow = 0;
        int rejectedNow = 0;
        for (String raw : ndjson.split("\n")) {
            String line = raw.strip();
            if (line.isEmpty()) {
                continue;
            }
            JsonObject obj = parseObject(line);
            Class<? extends TelemetryEvent> type = obj == null ? null : eventType(obj);
            if (type == null) {
                rejectedNow++;
                continue;
            }
            store.append(line);
            apply(type, obj);
            acceptedNow++;
        }
        accepted += acceptedNow;
        rejected += rejectedNow;
        store.flush();
        return new Result(acceptedNow, rejectedNow);
    }

    /**
     * Verarbeitet ein Frame-Zeit-Aggregat einer Szene ({@code #5839}).
     *
     * @param json Paket gemäß {@link FrameHistogram#toPacket(int)}
     * @return {@code true}, wenn das Paket gespeichert wurde
     * @throws IOException bei Schreibfehlern im Speicher
     */
    public synchronized boolean ingestHistogram(String json) throws IOException {
        String line = json.strip();
        JsonObject obj = parseObject(line);
        if (obj == null || !isHistogram(obj)) {
            rejected++;
            return false;
        }
        int scene = obj.get("scene").getAsInt();
        store.append(line);
        store.flush();
        histogramPackets.merge(scene, 1L, Long::sum);
        accepted++;
        return true;
    }

    /**
     * Exportiert alle gespeicherten Ereignisse einer Installations-ID als JSON (Art. 15 DSGVO, {@code #5829}).
     *
     * @param installationId pseudonyme Installations-ID
     * @return JSON-Dokument mit {@code installationId}, {@code count} und {@code events}
     * @throws IOException bei Lesefehlern im Speicher
     */
    public synchronized String exportByInstallationId(String installationId) throws IOException {
        List<String> matched = store.findByInstallationId(installationId);
        JsonObject root = new JsonObject();
        root.addProperty("installationId", installationId);
        root.addProperty("count", matched.size());
        JsonArray events = new JsonArray();
        for (String line : matched) {
            JsonObject parsed = parseObject(line);
            if (parsed != null) {
                events.add(parsed);
            }
        }
        root.add("events", events);
        return GSON.toJson(root);
    }

    /**
     * Entfernt alle gespeicherten Ereignisse einer Installations-ID (Art. 17 DSGVO, {@code #5829}).
     *
     * @param installationId pseudonyme Installations-ID
     * @return Anzahl gelöschter Ereignisse
     * @throws IOException bei Schreibfehlern im Speicher
     */
    public synchronized long deleteByInstallationId(String installationId) throws IOException {
        return store.deleteByInstallationId(installationId);
    }

    /**
     * Liefert das Dashboard als JSON: Auswahlverteilung je Menü, Sitzungsdaten, Kapitelfortschritt, Histogramme.
     *
     * @return JSON-Text
     */
    public synchronized String dashboardJson() {
        JsonObject root = new JsonObject();
        root.addProperty("accepted", accepted);
        root.addProperty("rejected", rejected);
        root.add("choices", choicesJson());
        JsonObject sessions = new JsonObject();
        sessions.addProperty("ended", sessionsEnded);
        sessions.addProperty("activeMillisTotal", activeMillisTotal);
        sessions.addProperty("lastActiveMillis", lastActiveMillis);
        sessions.addProperty("pauseMillisTotal", pauseMillisTotal);
        root.add("sessions", sessions);
        root.add("chapters", chaptersJson());
        JsonObject histograms = new JsonObject();
        histogramPackets.forEach((scene, n) -> histograms.addProperty(String.valueOf(scene), n));
        root.add("frameHistograms", histograms);
        return GSON.toJson(root);
    }

    private JsonObject choicesJson() {
        JsonObject menus = new JsonObject();
        choices.forEach((menu, options) -> {
            long total = options.values().stream().mapToLong(Long::longValue).sum();
            JsonObject entry = new JsonObject();
            entry.addProperty("total", total);
            JsonObject byOption = new JsonObject();
            options.forEach((option, count) -> {
                JsonObject o = new JsonObject();
                o.addProperty("count", count);
                o.addProperty("percent", Math.round(count * 10000.0 / total) / 100.0);
                byOption.add(String.valueOf(option), o);
            });
            entry.add("options", byOption);
            menus.add(String.valueOf(menu), entry);
        });
        return menus;
    }

    private JsonObject chaptersJson() {
        JsonObject all = new JsonObject();
        chapters.forEach((chapter, steps) -> {
            JsonObject entry = new JsonObject();
            steps.forEach(entry::addProperty);
            all.add(String.valueOf(chapter), entry);
        });
        return all;
    }

    private void apply(Class<? extends TelemetryEvent> type, JsonObject obj) {
        JsonObject fields = obj.getAsJsonObject("fields");
        if (type == TelemetryEvents.ChoiceSelected.class) {
            choices.computeIfAbsent(fields.get("menuId").getAsInt(), k -> new TreeMap<>())
                    .merge(fields.get("choiceIndex").getAsInt(), 1L, Long::sum);
        } else if (type == TelemetryEvents.SessionEnd.class) {
            sessionsEnded++;
            lastActiveMillis = fields.get("sessionMillis").getAsLong();
            activeMillisTotal += lastActiveMillis;
        } else if (type == TelemetryEvents.SessionPause.class) {
            pauseMillisTotal += fields.get("pauseMillis").getAsLong();
        } else if (type == TelemetryEvents.ChapterProgress.class) {
            chapters.computeIfAbsent(fields.get("chapterIndex").getAsInt(), k -> new TreeMap<>())
                    .merge(fields.get("step").getAsString(), 1L, Long::sum);
        }
    }

    private static Class<? extends TelemetryEvent> eventType(JsonObject obj) {
        JsonElement name = obj.get("event");
        JsonElement version = obj.get("v");
        JsonElement fields = obj.get("fields");
        if (!isString(name) || !isNumber(version) || fields == null || !fields.isJsonObject()) {
            return null;
        }
        JsonElement installationId = obj.get("installationId");
        if (installationId != null && (!isString(installationId) || installationId.getAsString().isBlank())) {
            return null;
        }
        Class<? extends TelemetryEvent> type = BY_KEY.get(name.getAsString() + "@" + version.getAsString());
        if (type == null || !fieldsMatch(type, fields.getAsJsonObject())) {
            return null;
        }
        return type;
    }

    private static boolean fieldsMatch(Class<?> type, JsonObject fields) {
        RecordComponent[] components = type.getRecordComponents();
        if (fields.size() != components.length) {
            return false;
        }
        for (RecordComponent component : components) {
            JsonElement value = fields.get(component.getName());
            if (value == null || !valueFits(component.getType(), value)) {
                return false;
            }
        }
        return true;
    }

    private static boolean valueFits(Class<?> type, JsonElement value) {
        if (type == boolean.class) {
            return value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean();
        }
        if (type.isEnum()) {
            return isString(value) && Arrays.stream(type.getEnumConstants())
                    .anyMatch(c -> ((Enum<?>) c).name().equals(value.getAsString()));
        }
        if (!isNumber(value)) {
            return false;
        }
        if (type == double.class || type == float.class) {
            return true;
        }
        BigDecimal n = value.getAsBigDecimal();
        if (n.signum() != 0 && n.stripTrailingZeros().scale() > 0) {
            return false;
        }
        if (type == int.class) {
            return n.compareTo(BigDecimal.valueOf(Integer.MIN_VALUE)) >= 0
                    && n.compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) <= 0;
        }
        return type == long.class && n.compareTo(BigDecimal.valueOf(Long.MIN_VALUE)) >= 0
                && n.compareTo(BigDecimal.valueOf(Long.MAX_VALUE)) <= 0;
    }

    private static boolean isHistogram(JsonObject obj) {
        JsonElement buckets = obj.get("buckets");
        if (!isString(obj.get("event")) || !FrameHistogram.EVENT_NAME.equals(obj.get("event").getAsString())
                || !isNumber(obj.get("v")) || obj.get("v").getAsInt() != FrameHistogram.VERSION
                || !isNumber(obj.get("scene")) || buckets == null || !buckets.isJsonArray()) {
            return false;
        }
        JsonArray counts = buckets.getAsJsonArray();
        if (counts.size() != FrameHistogram.BUCKETS) {
            return false;
        }
        for (JsonElement count : counts) {
            if (!isNumber(count) || count.getAsBigDecimal().signum() < 0) {
                return false;
            }
        }
        return true;
    }

    private static JsonObject parseObject(String line) {
        try {
            JsonElement element = JsonParser.parseString(line);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (RuntimeException malformed) {
            return null;
        }
    }

    private static boolean isString(JsonElement e) {
        return e instanceof JsonPrimitive p && p.isString();
    }

    private static boolean isNumber(JsonElement e) {
        return e instanceof JsonPrimitive p && p.isNumber();
    }
}
