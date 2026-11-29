package de.swfdtf.gameplay;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * JSON- und Binär-Serialisierung von {@link ItemInstance}s ({@code #4023}). Gespeichert wird nur die Definitions-ID;
 * beim Laden wird sie über die {@link ItemRegistry} aufgelöst, sodass die Definitionsreferenz erhalten bleibt.
 *
 * <p>JSON: {@code {"format":"kagayaki.item/1","uuid":…,"item":…,"count":…,"durability":…,"data":{…}}}, jeder
 * {@link TagValue} als {@code {"t":<typ>,"v":<wert>}}; {@code long} als Dezimal-String, {@code double} als
 * IEEE-754-Bitmuster (Hex-String) — dadurch bitgenau. Binär (Big Endian): Magic {@code KITM}, Version, UUID,
 * ID, Anzahl, Haltbarkeit, Daten in Präfixnotation mit Typ-Byte.</p>
 */
public final class ItemInstanceCodec {

    /** Magic-Zahl {@code KITM}. */
    public static final int MAGIC = 0x4B49544D;
    /** Formatversion. */
    public static final int VERSION = 1;
    /** Format-Kennung im JSON. */
    public static final String JSON_FORMAT = "kagayaki.item/1";

    private static final Gson GSON = new Gson();
    private static final int T_BOOL = 1;
    private static final int T_INT = 2;
    private static final int T_LONG = 3;
    private static final int T_DOUBLE = 4;
    private static final int T_STRING = 5;
    private static final int T_LIST = 6;
    private static final int T_COMPOUND = 7;

    private ItemInstanceCodec() {
    }

    /**
     * Serialisiert eine Instanz nach JSON.
     *
     * @param item Instanz
     * @return JSON-Text
     */
    public static String toJson(ItemInstance item) {
        return GSON.toJson(toJsonTree(item));
    }

    /**
     * Serialisiert eine Instanz in einen JSON-Baum.
     *
     * @param item Instanz
     * @return JSON-Objekt
     */
    public static JsonObject toJsonTree(ItemInstance item) {
        JsonObject root = new JsonObject();
        root.addProperty("format", JSON_FORMAT);
        root.addProperty("uuid", item.uuid().toString());
        root.addProperty("item", item.definition().id());
        root.addProperty("count", item.count());
        root.addProperty("durability", item.durability());
        root.add("data", tagToJson(item.data()));
        return root;
    }

    /**
     * Liest eine Instanz aus JSON.
     *
     * @param json     JSON-Text
     * @param registry Registry zur Auflösung der Definition
     * @return Instanz
     * @throws IllegalArgumentException bei unbekanntem Format oder unbekannter Item-ID
     */
    public static ItemInstance fromJson(String json, ItemRegistry registry) {
        return fromJsonTree(JsonParser.parseString(json).getAsJsonObject(), registry);
    }

    /**
     * Liest eine Instanz aus einem JSON-Baum.
     *
     * @param root     JSON-Objekt
     * @param registry Registry
     * @return Instanz
     */
    public static ItemInstance fromJsonTree(JsonObject root, ItemRegistry registry) {
        if (!JSON_FORMAT.equals(root.get("format").getAsString())) {
            throw new IllegalArgumentException("Unbekanntes Item-Format: " + root.get("format"));
        }
        TagValue data = tagFromJson(root.get("data"));
        return new ItemInstance(UUID.fromString(root.get("uuid").getAsString()),
                registry.get(root.get("item").getAsString()), root.get("count").getAsInt(),
                root.get("durability").getAsInt(), (TagValue.CompoundTag) data);
    }

    /**
     * Serialisiert eine Instanz binär.
     *
     * @param item Instanz
     * @return Bytes
     */
    public static byte[] toBinary(ItemInstance item) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeShort(VERSION);
            out.writeLong(item.uuid().getMostSignificantBits());
            out.writeLong(item.uuid().getLeastSignificantBits());
            writeString(out, item.definition().id());
            out.writeInt(item.count());
            out.writeInt(item.durability());
            writeTag(out, item.data());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Liest eine Instanz aus Binärdaten.
     *
     * @param data     Bytes
     * @param registry Registry
     * @return Instanz
     * @throws IllegalArgumentException bei falscher Magic/Version oder abgeschnittenen Daten
     */
    public static ItemInstance fromBinary(byte[] data, ItemRegistry registry) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readInt() != MAGIC) {
                throw new IllegalArgumentException("Keine KITM-Daten");
            }
            int version = in.readUnsignedShort();
            if (version != VERSION) {
                throw new IllegalArgumentException("Nicht unterstützte KITM-Version " + version);
            }
            UUID uuid = new UUID(in.readLong(), in.readLong());
            ItemDefinition def = registry.get(readString(in));
            int count = in.readInt();
            int durability = in.readInt();
            TagValue tag = readTag(in);
            if (!(tag instanceof TagValue.CompoundTag compound)) {
                throw new IllegalArgumentException("Item-Daten müssen ein Verbund sein");
            }
            return new ItemInstance(uuid, def, count, durability, compound);
        } catch (IOException e) {
            throw new IllegalArgumentException("Abgeschnittene KITM-Daten", e);
        }
    }

    private static JsonObject tagToJson(TagValue tag) {
        JsonObject o = new JsonObject();
        switch (tag) {
            case TagValue.BoolTag b -> {
                o.addProperty("t", "bool");
                o.addProperty("v", b.value());
            }
            case TagValue.IntTag i -> {
                o.addProperty("t", "int");
                o.addProperty("v", i.value());
            }
            case TagValue.LongTag l -> {
                o.addProperty("t", "long");
                o.addProperty("v", Long.toString(l.value()));
            }
            case TagValue.DoubleTag d -> {
                o.addProperty("t", "double");
                o.addProperty("v", Long.toHexString(Double.doubleToRawLongBits(d.value())));
            }
            case TagValue.StringTag s -> {
                o.addProperty("t", "string");
                o.addProperty("v", s.value());
            }
            case TagValue.ListTag list -> {
                o.addProperty("t", "list");
                JsonArray arr = new JsonArray();
                for (TagValue v : list.values()) {
                    arr.add(tagToJson(v));
                }
                o.add("v", arr);
            }
            case TagValue.CompoundTag c -> {
                o.addProperty("t", "compound");
                JsonObject map = new JsonObject();
                for (Map.Entry<String, TagValue> e : c.values().entrySet()) {
                    map.add(e.getKey(), tagToJson(e.getValue()));
                }
                o.add("v", map);
            }
        }
        return o;
    }

    private static TagValue tagFromJson(JsonElement element) {
        JsonObject o = element.getAsJsonObject();
        JsonElement v = o.get("v");
        return switch (o.get("t").getAsString()) {
            case "bool" -> new TagValue.BoolTag(v.getAsBoolean());
            case "int" -> new TagValue.IntTag(v.getAsInt());
            case "long" -> new TagValue.LongTag(Long.parseLong(v.getAsString()));
            case "double" -> new TagValue.DoubleTag(Double.longBitsToDouble(Long.parseUnsignedLong(
                    v.getAsString(), 16)));
            case "string" -> new TagValue.StringTag(v.getAsString());
            case "list" -> {
                List<TagValue> values = new ArrayList<>();
                for (JsonElement e : v.getAsJsonArray()) {
                    values.add(tagFromJson(e));
                }
                yield new TagValue.ListTag(values);
            }
            case "compound" -> {
                TreeMap<String, TagValue> map = new TreeMap<>();
                for (Map.Entry<String, JsonElement> e : v.getAsJsonObject().entrySet()) {
                    map.put(e.getKey(), tagFromJson(e.getValue()));
                }
                yield new TagValue.CompoundTag(map);
            }
            default -> throw new IllegalArgumentException("Unbekannter Tag-Typ: " + o.get("t"));
        };
    }

    private static void writeTag(DataOutputStream out, TagValue tag) throws IOException {
        switch (tag) {
            case TagValue.BoolTag b -> {
                out.writeByte(T_BOOL);
                out.writeBoolean(b.value());
            }
            case TagValue.IntTag i -> {
                out.writeByte(T_INT);
                out.writeInt(i.value());
            }
            case TagValue.LongTag l -> {
                out.writeByte(T_LONG);
                out.writeLong(l.value());
            }
            case TagValue.DoubleTag d -> {
                out.writeByte(T_DOUBLE);
                out.writeLong(Double.doubleToRawLongBits(d.value()));
            }
            case TagValue.StringTag s -> {
                out.writeByte(T_STRING);
                writeString(out, s.value());
            }
            case TagValue.ListTag list -> {
                out.writeByte(T_LIST);
                out.writeInt(list.values().size());
                for (TagValue v : list.values()) {
                    writeTag(out, v);
                }
            }
            case TagValue.CompoundTag c -> {
                out.writeByte(T_COMPOUND);
                out.writeInt(c.values().size());
                for (Map.Entry<String, TagValue> e : c.values().entrySet()) {
                    writeString(out, e.getKey());
                    writeTag(out, e.getValue());
                }
            }
        }
    }

    private static TagValue readTag(DataInputStream in) throws IOException {
        int type = in.readUnsignedByte();
        return switch (type) {
            case T_BOOL -> new TagValue.BoolTag(in.readBoolean());
            case T_INT -> new TagValue.IntTag(in.readInt());
            case T_LONG -> new TagValue.LongTag(in.readLong());
            case T_DOUBLE -> new TagValue.DoubleTag(Double.longBitsToDouble(in.readLong()));
            case T_STRING -> new TagValue.StringTag(readString(in));
            case T_LIST -> {
                int n = in.readInt();
                List<TagValue> values = new ArrayList<>(Math.min(n, 1024));
                for (int i = 0; i < n; i++) {
                    values.add(readTag(in));
                }
                yield new TagValue.ListTag(values);
            }
            case T_COMPOUND -> {
                int n = in.readInt();
                TreeMap<String, TagValue> map = new TreeMap<>();
                for (int i = 0; i < n; i++) {
                    String key = readString(in);
                    map.put(key, readTag(in));
                }
                yield new TagValue.CompoundTag(map);
            }
            default -> throw new IllegalArgumentException("Unbekannter Tag-Typ " + type);
        };
    }

    private static void writeString(DataOutputStream out, String s) throws IOException {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        out.writeInt(b.length);
        out.write(b);
    }

    private static String readString(DataInputStream in) throws IOException {
        int n = in.readInt();
        if (n < 0 || n > in.available()) {
            throw new IOException("Ungültige String-Länge " + n);
        }
        byte[] b = new byte[n];
        in.readFully(b);
        return new String(b, StandardCharsets.UTF_8);
    }
}
