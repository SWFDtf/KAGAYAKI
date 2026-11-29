package de.swfdtf.vfx;

import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Partikel-Emitter als Datenmodell mit geordnetem Modul-Stack und {@code .kagvfx}-Serialisierung ({@code #4825}).
 *
 * <p>Ein Emitter besteht aus Kopfdaten (Name, Simulationsziel, Priorität für die Budget-Drosselung, maximale
 * Partikelzahl, Zyklusdauer, Schleife) und einem Stack aus {@link VfxModule}s. Gültig ist ein Stack nur, wenn die
 * Stufen nicht absteigen ({@code SPAWN → INIT → UPDATE → RENDER}), mindestens ein Spawn- und ein Render-Modul
 * existieren und kein Modultyp doppelt vorkommt; ungültige Stacks werden im Konstruktor und beim Laden mit
 * {@link VfxFormatException} abgelehnt.</p>
 *
 * <p>{@link #toJson()} schreibt kanonisches JSON (feste Schlüsselreihenfolge, zwei Leerzeichen Einrückung,
 * {@code \n}, Gleitkommazahlen per {@link Float#toString(float)}, abschließender Zeilenumbruch); {@link #fromJson}
 * liest strikt (Gson-{@link JsonReader} im Modus {@link Strictness#STRICT}, keine unbekannten oder doppelten
 * Schlüssel). Daher ist {@code toBytes(fromBytes(b))} für jede von {@link #toBytes()} erzeugte Datei
 * byte-identisch.</p>
 *
 * @param name Name
 * @param simulation Simulationsziel
 * @param priority Priorität {@code 0..1000} (höher = wichtiger)
 * @param maxParticles maximale gleichzeitig lebende Partikel
 * @param duration Zyklusdauer in Sekunden
 * @param looping Wiederholung des Zyklus
 * @param modules Modul-Stack (unveränderlich)
 */
public record EmitterAsset(String name, VfxSimTarget simulation, int priority, int maxParticles, float duration,
                           boolean looping, List<VfxModule> modules) {

    /** Dateiendung. */
    public static final String EXTENSION = ".kagvfx";
    /** Formatkennung im JSON. */
    public static final String FORMAT = "kagvfx";
    /** Formatversion. */
    public static final int VERSION = 1;

    private static final Set<String> HEADER_KEYS = Set.of("format", "version", "name", "simulation", "priority",
            "maxParticles", "duration", "looping", "modules");

    /**
     * Prüft Kopfdaten und Modul-Stack.
     *
     * @param name Name
     * @param simulation Simulationsziel
     * @param priority Priorität
     * @param maxParticles maximale Partikel
     * @param duration Zyklusdauer
     * @param looping Schleife
     * @param modules Module
     * @throws VfxFormatException bei ungültigen Werten oder ungültiger Modulreihenfolge
     */
    public EmitterAsset {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(simulation, "simulation");
        if (name.isBlank()) {
            throw new VfxFormatException("Emitter braucht einen Namen");
        }
        if (priority < 0 || priority > 1000) {
            throw new VfxFormatException("Priorität außerhalb 0..1000: " + priority);
        }
        if (maxParticles < 1 || maxParticles > 10_000_000) {
            throw new VfxFormatException("maxParticles außerhalb 1..10000000: " + maxParticles);
        }
        if (!Float.isFinite(duration) || duration <= 0f) {
            throw new VfxFormatException("duration muss > 0 sein");
        }
        modules = List.copyOf(modules);
        validateStack(name, modules);
    }

    private static void validateStack(String name, List<VfxModule> modules) {
        VfxStage previous = VfxStage.SPAWN;
        EnumSet<VfxModuleType> seen = EnumSet.noneOf(VfxModuleType.class);
        boolean spawn = false;
        boolean render = false;
        for (int i = 0; i < modules.size(); i++) {
            VfxModule module = modules.get(i);
            if (module.stage().ordinal() < previous.ordinal()) {
                throw new VfxFormatException("Ungültige Modulreihenfolge in '" + name + "': " + module.type()
                        + " (" + module.stage() + ") an Position " + i + " nach Stufe " + previous);
            }
            if (!seen.add(module.type())) {
                throw new VfxFormatException("Modul doppelt in '" + name + "': " + module.type());
            }
            previous = module.stage();
            spawn |= module.stage() == VfxStage.SPAWN;
            render |= module.stage() == VfxStage.RENDER;
            checkSemantics(module);
        }
        if (!spawn || !render) {
            throw new VfxFormatException("Emitter '" + name + "' braucht mindestens ein Spawn- und ein Render-Modul");
        }
    }

    private static void checkSemantics(VfxModule m) {
        switch (m.type()) {
            case SPAWN_RATE -> requireNonNegative(m, "rate");
            case SPAWN_BURST -> {
                if (m.intParam("count") < 0) {
                    throw new VfxFormatException("SPAWN_BURST.count muss >= 0 sein");
                }
                requireNonNegative(m, "time");
            }
            case INIT_LIFETIME -> {
                if (!(m.floatParam("min") > 0f) || m.floatParam("max") < m.floatParam("min")) {
                    throw new VfxFormatException("INIT_LIFETIME braucht 0 < min <= max");
                }
            }
            case INIT_VELOCITY_CONE -> {
                if (m.floatParam("speedMax") < m.floatParam("speedMin")) {
                    throw new VfxFormatException("INIT_VELOCITY_CONE braucht speedMin <= speedMax");
                }
            }
            case INIT_SIZE -> {
                if (m.floatParam("max") < m.floatParam("min")) {
                    throw new VfxFormatException("INIT_SIZE braucht min <= max");
                }
            }
            case UPDATE_DRAG, INIT_POSITION_SPHERE -> requireNonNegative(m, m.type() == VfxModuleType.UPDATE_DRAG
                    ? "drag" : "radius");
            default -> {
            }
        }
    }

    private static void requireNonNegative(VfxModule m, String param) {
        if (m.floatParam(param) < 0f) {
            throw new VfxFormatException(m.type() + "." + param + " muss >= 0 sein");
        }
    }

    /**
     * Sucht das Modul eines Typs.
     *
     * @param type Modultyp
     * @return Modul oder {@code null}
     */
    public VfxModule module(VfxModuleType type) {
        for (VfxModule m : modules) {
            if (m.type() == type) {
                return m;
            }
        }
        return null;
    }

    /**
     * Serialisiert kanonisch als JSON.
     *
     * @return {@code .kagvfx}-Text
     */
    public String toJson() {
        StringBuilder out = new StringBuilder(256 + modules.size() * 128);
        out.append("{\n");
        out.append("  \"format\": ").append(quote(FORMAT)).append(",\n");
        out.append("  \"version\": ").append(VERSION).append(",\n");
        out.append("  \"name\": ").append(quote(name)).append(",\n");
        out.append("  \"simulation\": ").append(quote(simulation.name())).append(",\n");
        out.append("  \"priority\": ").append(priority).append(",\n");
        out.append("  \"maxParticles\": ").append(maxParticles).append(",\n");
        out.append("  \"duration\": ").append(Float.toString(duration)).append(",\n");
        out.append("  \"looping\": ").append(looping).append(",\n");
        out.append("  \"modules\": [");
        for (int i = 0; i < modules.size(); i++) {
            VfxModule m = modules.get(i);
            out.append(i == 0 ? "\n" : ",\n");
            out.append("    {\n");
            out.append("      \"type\": ").append(quote(m.type().name())).append(",\n");
            out.append("      \"params\": {");
            int k = 0;
            for (Map.Entry<String, VfxParam> e : m.params().entrySet()) {
                out.append(k++ == 0 ? "\n" : ",\n");
                out.append("        ").append(quote(e.getKey())).append(": ");
                writeValue(out, e.getValue());
            }
            out.append(k == 0 ? "}\n" : "\n      }\n");
            out.append("    }");
        }
        out.append(modules.isEmpty() ? "]\n" : "\n  ]\n");
        out.append("}\n");
        return out.toString();
    }

    /**
     * Serialisiert als UTF-8-Bytes ({@code .kagvfx}).
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        return toJson().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Liest {@code .kagvfx}-Bytes (UTF-8, strikt).
     *
     * @param data Bytes
     * @return Emitter
     * @throws VfxFormatException bei ungültigem UTF-8, JSON oder Modul-Stack
     */
    public static EmitterAsset fromBytes(byte[] data) {
        try {
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(data)).toString();
            return fromJson(text);
        } catch (CharacterCodingException e) {
            throw new VfxFormatException("Kein gültiges UTF-8", e);
        }
    }

    /**
     * Liest {@code .kagvfx}-JSON strikt.
     *
     * @param json Text
     * @return Emitter
     * @throws VfxFormatException bei ungültigem JSON, unbekannten/doppelten Schlüsseln, falschen Typen oder
     *                            ungültiger Modulreihenfolge
     */
    public static EmitterAsset fromJson(String json) {
        try (JsonReader reader = new JsonReader(new StringReader(json))) {
            reader.setStrictness(Strictness.STRICT);
            Map<String, Object> header = new LinkedHashMap<>();
            List<VfxModule> modules = null;
            reader.beginObject();
            Set<String> keys = new HashSet<>();
            while (reader.hasNext()) {
                String key = reader.nextName();
                if (!HEADER_KEYS.contains(key) || !keys.add(key)) {
                    throw new VfxFormatException("Unbekannter oder doppelter Schlüssel: " + key);
                }
                switch (key) {
                    case "format", "name", "simulation" -> header.put(key, readString(reader));
                    case "version", "priority", "maxParticles" -> header.put(key, readInt(reader));
                    case "duration" -> header.put(key, readFloat(reader));
                    case "looping" -> header.put(key, readBool(reader));
                    default -> modules = readModules(reader);
                }
            }
            reader.endObject();
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new VfxFormatException("Daten nach dem JSON-Objekt");
            }
            if (keys.size() != HEADER_KEYS.size()) {
                throw new VfxFormatException("Pflichtschlüssel fehlen");
            }
            if (!FORMAT.equals(header.get("format")) || (int) header.get("version") != VERSION) {
                throw new VfxFormatException("Kein kagvfx v" + VERSION);
            }
            VfxSimTarget target;
            try {
                target = VfxSimTarget.valueOf((String) header.get("simulation"));
            } catch (IllegalArgumentException e) {
                throw new VfxFormatException("Unbekanntes Simulationsziel: " + header.get("simulation"), e);
            }
            return new EmitterAsset((String) header.get("name"), target, (int) header.get("priority"),
                    (int) header.get("maxParticles"), (float) header.get("duration"), (boolean) header.get("looping"),
                    modules);
        } catch (IOException | IllegalStateException | NumberFormatException e) {
            throw new VfxFormatException("Ungültiges kagvfx-JSON: " + e.getMessage(), e);
        }
    }

    private static List<VfxModule> readModules(JsonReader reader) throws IOException {
        List<VfxModule> modules = new ArrayList<>();
        reader.beginArray();
        while (reader.hasNext()) {
            reader.beginObject();
            VfxModuleType type = null;
            Map<String, VfxParam> params = null;
            Set<String> keys = new HashSet<>();
            while (reader.hasNext()) {
                String key = reader.nextName();
                if (!keys.add(key)) {
                    throw new VfxFormatException("Doppelter Schlüssel: " + key);
                }
                if ("type".equals(key)) {
                    String name = readString(reader);
                    try {
                        type = VfxModuleType.valueOf(name);
                    } catch (IllegalArgumentException e) {
                        throw new VfxFormatException("Unbekanntes Modul: " + name, e);
                    }
                } else if ("params".equals(key)) {
                    if (type == null) {
                        throw new VfxFormatException("\"type\" muss vor \"params\" stehen");
                    }
                    params = readParams(reader, type);
                } else {
                    throw new VfxFormatException("Unbekannter Modulschlüssel: " + key);
                }
            }
            reader.endObject();
            if (type == null || params == null) {
                throw new VfxFormatException("Modul braucht \"type\" und \"params\"");
            }
            modules.add(new VfxModule(type, params));
        }
        reader.endArray();
        return modules;
    }

    private static Map<String, VfxParam> readParams(JsonReader reader, VfxModuleType type) throws IOException {
        Map<String, VfxParam> params = new LinkedHashMap<>();
        reader.beginObject();
        while (reader.hasNext()) {
            String name = reader.nextName();
            VfxModuleType.ParamSpec spec = type.param(name);
            if (spec == null) {
                throw new VfxFormatException(type + ": unbekannter Parameter " + name);
            }
            if (params.containsKey(name)) {
                throw new VfxFormatException(type + ": doppelter Parameter " + name);
            }
            params.put(name, switch (spec.type()) {
                case FLOAT -> new VfxParam.FloatValue(readFloat(reader));
                case INT -> new VfxParam.IntValue(readInt(reader));
                case BOOL -> new VfxParam.BoolValue(readBool(reader));
                case STRING -> new VfxParam.TextValue(readString(reader));
                case VEC3 -> {
                    float[] v = readFloats(reader, 3);
                    yield new VfxParam.Vec3Value(v[0], v[1], v[2]);
                }
                case COLOR -> {
                    float[] v = readFloats(reader, 4);
                    yield new VfxParam.ColorValue(v[0], v[1], v[2], v[3]);
                }
            });
        }
        reader.endObject();
        return params;
    }

    private static float[] readFloats(JsonReader reader, int n) throws IOException {
        float[] v = new float[n];
        reader.beginArray();
        for (int i = 0; i < n; i++) {
            v[i] = readFloat(reader);
        }
        reader.endArray();
        return v;
    }

    private static String readString(JsonReader reader) throws IOException {
        expect(reader, JsonToken.STRING);
        return reader.nextString();
    }

    private static boolean readBool(JsonReader reader) throws IOException {
        expect(reader, JsonToken.BOOLEAN);
        return reader.nextBoolean();
    }

    private static int readInt(JsonReader reader) throws IOException {
        expect(reader, JsonToken.NUMBER);
        return Integer.parseInt(reader.nextString());
    }

    private static float readFloat(JsonReader reader) throws IOException {
        expect(reader, JsonToken.NUMBER);
        float value = Float.parseFloat(reader.nextString());
        VfxParam.requireFinite(value);
        return value;
    }

    private static void expect(JsonReader reader, JsonToken token) throws IOException {
        JsonToken actual = reader.peek();
        if (actual != token) {
            throw new VfxFormatException("Erwartet " + token + ", gefunden " + actual + " bei " + reader.getPath());
        }
    }

    private static void writeValue(StringBuilder out, VfxParam value) {
        switch (value) {
            case VfxParam.FloatValue f -> out.append(Float.toString(f.value()));
            case VfxParam.IntValue i -> out.append(i.value());
            case VfxParam.BoolValue b -> out.append(b.value());
            case VfxParam.TextValue t -> out.append(quote(t.value()));
            case VfxParam.Vec3Value v -> out.append('[').append(Float.toString(v.x())).append(", ")
                    .append(Float.toString(v.y())).append(", ").append(Float.toString(v.z())).append(']');
            case VfxParam.ColorValue c -> out.append('[').append(Float.toString(c.r())).append(", ")
                    .append(Float.toString(c.g())).append(", ").append(Float.toString(c.b())).append(", ")
                    .append(Float.toString(c.a())).append(']');
        }
    }

    private static String quote(String s) {
        StringBuilder out = new StringBuilder(s.length() + 2).append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20 || c == 0x2028 || c == 0x2029) {
                        out.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }
}
