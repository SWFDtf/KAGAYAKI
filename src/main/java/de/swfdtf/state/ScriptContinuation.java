package de.swfdtf.state;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Serialisierbare Coroutine-Continuations für Save/Load &amp; Rollback ({@code #1038}).
 *
 * <p>Ein AST- und interpreterunabhängiger Schnappschuss aller laufenden {@code async}-Skripte eines Schedulers:
 * je Coroutine Funktionsname, Zustand, Instruktionszeiger (Index des nächsten Ops der State-Machine), nächste
 * Quellzeile, lokale Slots sowie die Warte-Beziehungen ({@code waiter}/{@code child}) — zusammen der gesamte
 * asynchrone Ausführungsstack. Der Schnappschuss ist binär ({@link #toBytes()}, Format {@code KCNT1}) und als JSON
 * ({@link #toJson()}) kodierbar; beide Formate sind verlustfrei (Gleitkommazahlen als rohe IEEE-754-Bits).</p>
 *
 * <p>Erlaubte Slot-Werte: {@code null}, {@link Boolean}, {@link Long}, {@link Double}, {@link String},
 * {@link #UNIT}, {@link AdtValue} (Records/Enum-Varianten) und {@link CoroutineRef} (Verweis auf eine Coroutine
 * desselben Schnappschusses). Erzeugt und angewendet wird der Schnappschuss im Paket {@code de.swfdtf.parser}
 * ({@code CoroutineScheduler.capture()/restore(...)}).</p>
 *
 * @param tick       Tick-Zähler des Schedulers
 * @param coroutines alle erreichbaren Coroutines (IDs = Listenindex)
 * @param active     IDs der registrierten Coroutines in Scheduler-Reihenfolge
 */
public record ScriptContinuation(long tick, List<CoroutineState> coroutines, List<Integer> active) {

    /** Magic des Binärformats ({@code "KCNT"}). */
    public static final int MAGIC = 0x4B434E54;

    /** Formatversion. */
    public static final int VERSION = 1;

    /** Platzhalter für den vJava-Wert {@code Unit}. */
    public static final Object UNIT = new Object() {
        @Override
        public String toString() {
            return "Unit";
        }
    };

    private static final byte T_NULL = 0;
    private static final byte T_BOOL = 1;
    private static final byte T_LONG = 2;
    private static final byte T_DOUBLE = 3;
    private static final byte T_STRING = 4;
    private static final byte T_UNIT = 5;
    private static final byte T_ADT = 6;
    private static final byte T_COROUTINE = 7;

    /**
     * Kopiert die Listen.
     *
     * @param tick       Tick
     * @param coroutines Coroutines
     * @param active     aktive IDs
     */
    public ScriptContinuation {
        coroutines = List.copyOf(coroutines);
        active = List.copyOf(active);
    }

    /**
     * Zustand einer Coroutine.
     *
     * @param function       qualifizierter Funktionsname ({@code modul::name})
     * @param state          Zustandscode der State-Machine (interpreterdefiniert)
     * @param programCounter Index des nächsten Ops
     * @param line           Quellzeile des nächsten Ops ({@code 0} = unbekannt)
     * @param sleepRemaining verbleibende Schlafzeit in Sekunden
     * @param awaitPending   {@code true}, wenn das Ergebnis eines {@code await} beim Fortsetzen zu speichern ist
     * @param waiterId       ID der auf diese Coroutine wartenden Coroutine oder {@code -1}
     * @param childId        ID der erwarteten Kind-Coroutine oder {@code -1}
     * @param registered     beim Scheduler registriert
     * @param result         Rückgabewert (nur bei beendeten Coroutines)
     * @param slots          lokale Slots des Frames
     */
    public record CoroutineState(String function, int state, int programCounter, int line, double sleepRemaining,
                                 boolean awaitPending, int waiterId, int childId, boolean registered, Object result,
                                 List<Object> slots) {

        /**
         * Validiert und kopiert die Slots ({@code null}-Werte erlaubt).
         *
         * @param function       Funktion
         * @param state          Zustand
         * @param programCounter Programmzähler
         * @param line           Zeile
         * @param sleepRemaining Schlafzeit
         * @param awaitPending   wartendes Await-Ergebnis
         * @param waiterId       Wartender
         * @param childId        Kind
         * @param registered     registriert
         * @param result         Ergebnis
         * @param slots          Slots
         */
        public CoroutineState {
            Objects.requireNonNull(function, "function");
            checkValue(result);
            slots = Collections.unmodifiableList(new ArrayList<>(slots));
            for (Object slot : slots) {
                checkValue(slot);
            }
        }
    }

    /**
     * Interpreterunabhängiger Record/Enum-Wert.
     *
     * @param kind       Art (z. B. {@code RECORD}, {@code ENUM_VARIANT})
     * @param typeName   Typname
     * @param ctorName   Konstruktor-/Variantenname
     * @param fieldNames Feldnamen
     * @param values     Feldwerte (gleiche Regeln wie Slots)
     */
    public record AdtValue(String kind, String typeName, String ctorName, List<String> fieldNames,
                           List<Object> values) {

        /**
         * Validiert den Wert.
         *
         * @param kind       Art
         * @param typeName   Typ
         * @param ctorName   Konstruktor
         * @param fieldNames Felder
         * @param values     Werte
         */
        public AdtValue {
            fieldNames = List.copyOf(fieldNames);
            values = Collections.unmodifiableList(new ArrayList<>(values));
            for (Object value : values) {
                checkValue(value);
            }
        }
    }

    /**
     * Verweis auf eine Coroutine desselben Schnappschusses.
     *
     * @param id Coroutine-ID (Index in {@link ScriptContinuation#coroutines()})
     */
    public record CoroutineRef(int id) {
    }

    private static void checkValue(Object value) {
        if (value != null && !(value instanceof Boolean) && !(value instanceof Long) && !(value instanceof Double)
                && !(value instanceof String) && value != UNIT && !(value instanceof AdtValue)
                && !(value instanceof CoroutineRef)) {
            throw new IllegalArgumentException("value not serializable in a continuation: " + value + " ("
                    + value.getClass().getName() + ")");
        }
    }

    // ---- Binär ----

    /**
     * Kodiert den Schnappschuss binär ({@code KCNT1}, Big Endian).
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeLong(tick);
            out.writeInt(coroutines.size());
            for (CoroutineState c : coroutines) {
                out.writeUTF(c.function());
                out.writeInt(c.state());
                out.writeInt(c.programCounter());
                out.writeInt(c.line());
                out.writeLong(Double.doubleToRawLongBits(c.sleepRemaining()));
                out.writeBoolean(c.awaitPending());
                out.writeInt(c.waiterId());
                out.writeInt(c.childId());
                out.writeBoolean(c.registered());
                writeValue(out, c.result());
                out.writeInt(c.slots().size());
                for (Object slot : c.slots()) {
                    writeValue(out, slot);
                }
            }
            out.writeInt(active.size());
            for (int id : active) {
                out.writeInt(id);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Dekodiert einen binären Schnappschuss.
     *
     * @param data Bytes aus {@link #toBytes()}
     * @return Schnappschuss
     * @throws IllegalArgumentException bei falschem Format
     */
    public static ScriptContinuation fromBytes(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readInt() != MAGIC || in.readInt() != VERSION) {
                throw new IllegalArgumentException("not a KCNT1 continuation");
            }
            long tick = in.readLong();
            int n = in.readInt();
            List<CoroutineState> coroutines = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                String function = in.readUTF();
                int state = in.readInt();
                int pc = in.readInt();
                int line = in.readInt();
                double sleep = Double.longBitsToDouble(in.readLong());
                boolean pending = in.readBoolean();
                int waiter = in.readInt();
                int child = in.readInt();
                boolean registered = in.readBoolean();
                Object result = readValue(in);
                int slotCount = in.readInt();
                List<Object> slots = new ArrayList<>(slotCount);
                for (int s = 0; s < slotCount; s++) {
                    slots.add(readValue(in));
                }
                coroutines.add(new CoroutineState(function, state, pc, line, sleep, pending, waiter, child,
                        registered, result, slots));
            }
            int activeCount = in.readInt();
            List<Integer> active = new ArrayList<>(activeCount);
            for (int i = 0; i < activeCount; i++) {
                active.add(in.readInt());
            }
            return new ScriptContinuation(tick, coroutines, active);
        } catch (IOException e) {
            throw new IllegalArgumentException("truncated continuation", e);
        }
    }

    private static void writeValue(DataOutputStream out, Object value) throws IOException {
        if (value == null) {
            out.writeByte(T_NULL);
        } else if (value instanceof Boolean b) {
            out.writeByte(T_BOOL);
            out.writeBoolean(b);
        } else if (value instanceof Long l) {
            out.writeByte(T_LONG);
            out.writeLong(l);
        } else if (value instanceof Double d) {
            out.writeByte(T_DOUBLE);
            out.writeLong(Double.doubleToRawLongBits(d));
        } else if (value instanceof String s) {
            out.writeByte(T_STRING);
            out.writeUTF(s);
        } else if (value == UNIT) {
            out.writeByte(T_UNIT);
        } else if (value instanceof AdtValue adt) {
            out.writeByte(T_ADT);
            out.writeUTF(adt.kind());
            out.writeUTF(adt.typeName());
            out.writeUTF(adt.ctorName());
            out.writeInt(adt.fieldNames().size());
            for (String name : adt.fieldNames()) {
                out.writeUTF(name);
            }
            out.writeInt(adt.values().size());
            for (Object v : adt.values()) {
                writeValue(out, v);
            }
        } else {
            out.writeByte(T_COROUTINE);
            out.writeInt(((CoroutineRef) value).id());
        }
    }

    private static Object readValue(DataInputStream in) throws IOException {
        byte tag = in.readByte();
        return switch (tag) {
            case T_NULL -> null;
            case T_BOOL -> in.readBoolean();
            case T_LONG -> in.readLong();
            case T_DOUBLE -> Double.longBitsToDouble(in.readLong());
            case T_STRING -> in.readUTF();
            case T_UNIT -> UNIT;
            case T_ADT -> {
                String kind = in.readUTF();
                String type = in.readUTF();
                String ctor = in.readUTF();
                int nf = in.readInt();
                List<String> names = new ArrayList<>(nf);
                for (int i = 0; i < nf; i++) {
                    names.add(in.readUTF());
                }
                int nv = in.readInt();
                List<Object> values = new ArrayList<>(nv);
                for (int i = 0; i < nv; i++) {
                    values.add(readValue(in));
                }
                yield new AdtValue(kind, type, ctor, names, values);
            }
            case T_COROUTINE -> new CoroutineRef(in.readInt());
            default -> throw new IllegalArgumentException("unknown value tag " + tag);
        };
    }

    // ---- JSON ----

    /**
     * Kodiert den Schnappschuss als JSON (Gleitkommazahlen zusätzlich als rohe Bits, verlustfrei).
     *
     * @return JSON-Text
     */
    public String toJson() {
        JsonObject root = new JsonObject();
        root.addProperty("format", "KCNT" + VERSION);
        root.addProperty("tick", tick);
        JsonArray list = new JsonArray();
        for (CoroutineState c : coroutines) {
            JsonObject o = new JsonObject();
            o.addProperty("function", c.function());
            o.addProperty("state", c.state());
            o.addProperty("pc", c.programCounter());
            o.addProperty("line", c.line());
            o.addProperty("sleepBits", Double.doubleToRawLongBits(c.sleepRemaining()));
            o.addProperty("awaitPending", c.awaitPending());
            o.addProperty("waiter", c.waiterId());
            o.addProperty("child", c.childId());
            o.addProperty("registered", c.registered());
            o.add("result", valueJson(c.result()));
            JsonArray slots = new JsonArray();
            for (Object slot : c.slots()) {
                slots.add(valueJson(slot));
            }
            o.add("slots", slots);
            list.add(o);
        }
        root.add("coroutines", list);
        JsonArray act = new JsonArray();
        active.forEach(act::add);
        root.add("active", act);
        return root.toString();
    }

    /**
     * Dekodiert einen JSON-Schnappschuss.
     *
     * @param json JSON aus {@link #toJson()}
     * @return Schnappschuss
     * @throws IllegalArgumentException bei falschem Format
     */
    public static ScriptContinuation fromJson(String json) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!("KCNT" + VERSION).equals(root.get("format").getAsString())) {
            throw new IllegalArgumentException("not a KCNT1 continuation");
        }
        List<CoroutineState> coroutines = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("coroutines")) {
            JsonObject o = e.getAsJsonObject();
            List<Object> slots = new ArrayList<>();
            for (JsonElement s : o.getAsJsonArray("slots")) {
                slots.add(valueOf(s));
            }
            coroutines.add(new CoroutineState(o.get("function").getAsString(), o.get("state").getAsInt(),
                    o.get("pc").getAsInt(), o.get("line").getAsInt(),
                    Double.longBitsToDouble(o.get("sleepBits").getAsLong()), o.get("awaitPending").getAsBoolean(),
                    o.get("waiter").getAsInt(), o.get("child").getAsInt(), o.get("registered").getAsBoolean(),
                    valueOf(o.get("result")), slots));
        }
        List<Integer> active = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("active")) {
            active.add(e.getAsInt());
        }
        return new ScriptContinuation(root.get("tick").getAsLong(), coroutines, active);
    }

    private static JsonElement valueJson(Object value) {
        if (value == null) {
            return JsonNull.INSTANCE;
        }
        JsonObject o = new JsonObject();
        if (value instanceof Boolean b) {
            o.addProperty("t", "bool");
            o.addProperty("v", b);
        } else if (value instanceof Long l) {
            o.addProperty("t", "int");
            o.addProperty("v", l);
        } else if (value instanceof Double d) {
            o.addProperty("t", "float");
            o.addProperty("v", d.toString());
            o.addProperty("bits", Double.doubleToRawLongBits(d));
        } else if (value instanceof String s) {
            o.addProperty("t", "str");
            o.addProperty("v", s);
        } else if (value == UNIT) {
            o.addProperty("t", "unit");
        } else if (value instanceof AdtValue adt) {
            o.addProperty("t", "adt");
            o.addProperty("kind", adt.kind());
            o.addProperty("type", adt.typeName());
            o.addProperty("ctor", adt.ctorName());
            JsonArray names = new JsonArray();
            adt.fieldNames().forEach(names::add);
            o.add("fields", names);
            JsonArray values = new JsonArray();
            for (Object v : adt.values()) {
                values.add(valueJson(v));
            }
            o.add("values", values);
        } else {
            o.addProperty("t", "coroutine");
            o.addProperty("v", ((CoroutineRef) value).id());
        }
        return o;
    }

    private static Object valueOf(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        JsonObject o = element.getAsJsonObject();
        String t = o.get("t").getAsString();
        return switch (t) {
            case "bool" -> o.get("v").getAsBoolean();
            case "int" -> o.get("v").getAsLong();
            case "float" -> Double.longBitsToDouble(o.get("bits").getAsLong());
            case "str" -> o.get("v").getAsString();
            case "unit" -> UNIT;
            case "adt" -> {
                List<String> names = new ArrayList<>();
                for (JsonElement n : o.getAsJsonArray("fields")) {
                    names.add(n.getAsString());
                }
                List<Object> values = new ArrayList<>();
                for (JsonElement v : o.getAsJsonArray("values")) {
                    values.add(valueOf(v));
                }
                yield new AdtValue(o.get("kind").getAsString(), o.get("type").getAsString(),
                        o.get("ctor").getAsString(), names, values);
            }
            case "coroutine" -> new CoroutineRef(o.get("v").getAsInt());
            default -> throw new IllegalArgumentException("unknown value type " + t);
        };
    }
}
