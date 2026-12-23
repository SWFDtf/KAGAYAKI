package de.swfdtf.graphics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Importer für Aseprite-Dateien ({@code .ase}/{@code .aseprite}) und den JSON-Sheet-Export ({@code #1483}).
 * Liefert je Bild ein komponiertes RGBA8-Bild (nicht vormultipliziert, Zeile 0 oben), Bilddauern, Tags und
 * Slice-Anker. Unterstützt RGBA, Graustufen und Palette, rohe, verknüpfte und komprimierte Cels sowie den
 * Blend-Modus Normal; andere Blend-Modi und Tilemaps werden mit {@link IllegalArgumentException} abgelehnt.
 */
public final class AsepriteAssetLoader {

    /**
     * Einzelbild.
     *
     * @param rgba       {@code width * height * 4} Bytes
     * @param durationMs Anzeigedauer in Millisekunden
     */
    public record Frame(byte[] rgba, int durationMs) {
    }

    /**
     * Animations-Tag.
     *
     * @param name      Name
     * @param from      erstes Bild
     * @param to        letztes Bild (einschließlich)
     * @param direction {@code forward}, {@code reverse}, {@code pingpong} oder {@code pingpong_reverse}
     * @param repeat    Wiederholungen, {@code 0} = endlos
     */
    public record Tag(String name, int from, int to, String direction, int repeat) {

        /**
         * Bildfolge eines Durchlaufs.
         *
         * @return Bildindizes
         */
        public List<Integer> sequence() {
            List<Integer> out = new ArrayList<>();
            for (int i = from; i <= to; i++) {
                out.add(direction.endsWith("reverse") ? from + to - i : i);
            }
            if (direction.startsWith("pingpong")) {
                for (int i = out.size() - 2; i > 0; i--) {
                    out.add(out.get(i));
                }
            }
            return out;
        }
    }

    /**
     * Slice-Schlüssel ab einem Bild.
     *
     * @param name    Slice
     * @param frame   ab diesem Bild gültig
     * @param x       links
     * @param y       oben
     * @param width   Breite
     * @param height  Höhe
     * @param pivotX  Anker X relativ zum Slice
     * @param pivotY  Anker Y relativ zum Slice
     * @param pivoted {@code true}, wenn ein Anker gesetzt ist
     */
    public record Slice(String name, int frame, int x, int y, int width, int height, int pivotX, int pivotY,
                        boolean pivoted) {
    }

    /**
     * Geladenes Sprite.
     *
     * @param width  Breite
     * @param height Höhe
     * @param frames Bilder
     * @param tags   Tags
     * @param slices Slice-Schlüssel
     */
    public record Sprite(int width, int height, List<Frame> frames, List<Tag> tags, List<Slice> slices) {
    }

    private record Layer(boolean visible, boolean group, boolean background, int level, int blend, int opacity) {
    }

    private record Cel(int layer, int x, int y, int opacity, int z, int width, int height, byte[] pixels, int link) {
    }

    private static final String[] DIRECTIONS = {"forward", "reverse", "pingpong", "pingpong_reverse"};

    private AsepriteAssetLoader() {
    }

    /**
     * Lädt eine Aseprite-Datei.
     *
     * @param file Pfad
     * @return Sprite
     * @throws IOException bei Lesefehlern
     */
    public static Sprite load(Path file) throws IOException {
        return parse(Files.readAllBytes(file));
    }

    /**
     * Parst den Inhalt einer Aseprite-Datei.
     *
     * @param data Dateiinhalt
     * @return Sprite
     * @throws IllegalArgumentException bei defekten oder nicht unterstützten Dateien
     */
    public static Sprite parse(byte[] data) {
        try {
            return read(ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN));
        } catch (java.nio.BufferUnderflowException | IndexOutOfBoundsException | DataFormatException e) {
            throw new IllegalArgumentException("defekte Aseprite-Datei", e);
        }
    }

    private static Sprite read(ByteBuffer in) throws DataFormatException {
        if (in.limit() < 128 || (in.getShort(4) & 0xFFFF) != 0xA5E0) {
            throw new IllegalArgumentException("keine Aseprite-Datei");
        }
        int frameCount = in.getShort(6) & 0xFFFF;
        int width = in.getShort(8) & 0xFFFF;
        int height = in.getShort(10) & 0xFFFF;
        int bytesPerPixel = (in.getShort(12) & 0xFFFF) / 8;
        boolean layerOpacity = (in.getInt(14) & 1) != 0;
        int transparent = in.get(28) & 0xFF;
        if (bytesPerPixel != 1 && bytesPerPixel != 2 && bytesPerPixel != 4) {
            throw new IllegalArgumentException("unbekannte Farbtiefe");
        }
        int[] palette = new int[256];
        boolean newPalette = false;
        List<Layer> layers = new ArrayList<>();
        List<List<Cel>> cels = new ArrayList<>();
        int[] durations = new int[frameCount];
        List<Tag> tags = new ArrayList<>();
        List<Slice> slices = new ArrayList<>();
        int position = 128;
        for (int f = 0; f < frameCount; f++) {
            in.position(position);
            int frameBytes = in.getInt();
            if ((in.getShort() & 0xFFFF) != 0xF1FA) {
                throw new IllegalArgumentException("defekter Frame-Kopf");
            }
            int chunks = in.getShort() & 0xFFFF;
            durations[f] = in.getShort() & 0xFFFF;
            in.getShort();
            int moreChunks = in.getInt();
            if (moreChunks != 0) {
                chunks = moreChunks;
            }
            cels.add(new ArrayList<>());
            int chunk = in.position();
            for (int c = 0; c < chunks; c++) {
                in.position(chunk);
                int size = in.getInt();
                int type = in.getShort() & 0xFFFF;
                int end = chunk + size;
                switch (type) {
                    case 0x2004 -> layers.add(readLayer(in, layerOpacity));
                    case 0x2005 -> cels.get(f).add(readCel(in, end, bytesPerPixel));
                    case 0x2019 -> {
                        newPalette = true;
                        readPalette(in, palette);
                    }
                    case 0x0004 -> {
                        if (!newPalette) {
                            readOldPalette(in, palette);
                        }
                    }
                    case 0x2018 -> readTags(in, tags);
                    case 0x2022 -> readSlice(in, slices);
                    default -> {
                        // Metadaten ohne Einfluss auf Pixel und Timing.
                    }
                }
                chunk = end;
            }
            position += frameBytes;
        }
        List<Frame> frames = new ArrayList<>();
        for (int f = 0; f < frameCount; f++) {
            byte[] canvas = new byte[width * height * 4];
            List<Cel> ordered = new ArrayList<>(cels.get(f));
            ordered.sort(Comparator.<Cel>comparingInt(c -> c.layer() + c.z()).thenComparingInt(Cel::z));
            for (Cel cel : ordered) {
                if (!visible(layers, cel.layer())) {
                    continue;
                }
                Layer layer = layers.get(cel.layer());
                if (layer.blend() != 0) {
                    throw new IllegalArgumentException("Blend-Modus " + layer.blend() + " nicht unterstützt");
                }
                Cel source = cel;
                if (cel.link() >= 0) {
                    source = cels.get(cel.link()).stream().filter(o -> o.layer() == cel.layer()).findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("verknüpftes Cel fehlt"));
                }
                draw(canvas, width, height, source, mul(source.opacity(), layer.opacity()), bytesPerPixel,
                        palette, layer.background() ? -1 : transparent);
            }
            frames.add(new Frame(canvas, durations[f]));
        }
        return new Sprite(width, height, frames, tags, slices);
    }

    private static Layer readLayer(ByteBuffer in, boolean useOpacity) {
        int flags = in.getShort() & 0xFFFF;
        int type = in.getShort() & 0xFFFF;
        int level = in.getShort() & 0xFFFF;
        in.getInt();
        int blend = in.getShort() & 0xFFFF;
        int opacity = in.get() & 0xFF;
        if (type == 2) {
            throw new IllegalArgumentException("Tilemap-Ebenen werden nicht unterstützt");
        }
        boolean visible = (flags & 1) != 0 && (flags & 64) == 0;
        return new Layer(visible, type == 1, (flags & 8) != 0, level, blend, useOpacity && type == 0 ? opacity : 255);
    }

    private static boolean visible(List<Layer> layers, int index) {
        Layer layer = layers.get(index);
        if (!layer.visible() || layer.group()) {
            return false;
        }
        int level = layer.level();
        for (int i = index - 1; i >= 0 && level > 0; i--) {
            Layer parent = layers.get(i);
            if (parent.group() && parent.level() < level) {
                if (!parent.visible()) {
                    return false;
                }
                level = parent.level();
            }
        }
        return true;
    }

    private static Cel readCel(ByteBuffer in, int end, int bytesPerPixel) throws DataFormatException {
        int layer = in.getShort() & 0xFFFF;
        int x = in.getShort();
        int y = in.getShort();
        int opacity = in.get() & 0xFF;
        int type = in.getShort() & 0xFFFF;
        int z = in.getShort();
        in.position(in.position() + 5);
        if (type == 1) {
            return new Cel(layer, x, y, opacity, z, 0, 0, null, in.getShort() & 0xFFFF);
        }
        if (type != 0 && type != 2) {
            throw new IllegalArgumentException("Cel-Typ " + type + " nicht unterstützt");
        }
        int w = in.getShort() & 0xFFFF;
        int h = in.getShort() & 0xFFFF;
        byte[] pixels = new byte[Math.multiplyExact(w * h, bytesPerPixel)];
        if (type == 0) {
            in.get(pixels);
        } else {
            byte[] packed = new byte[end - in.position()];
            in.get(packed);
            Inflater inflater = new Inflater();
            try {
                inflater.setInput(packed);
                int filled = 0;
                while (filled < pixels.length) {
                    int n = inflater.inflate(pixels, filled, pixels.length - filled);
                    if (n == 0) {
                        throw new DataFormatException("Cel-Daten zu kurz");
                    }
                    filled += n;
                }
            } finally {
                inflater.end();
            }
        }
        return new Cel(layer, x, y, opacity, z, w, h, pixels, -1);
    }

    private static void draw(byte[] canvas, int width, int height, Cel cel, int opacity, int bpp, int[] palette,
                             int transparent) {
        for (int cy = 0; cy < cel.height(); cy++) {
            for (int cx = 0; cx < cel.width(); cx++) {
                int px = cel.x() + cx;
                int py = cel.y() + cy;
                if (px < 0 || py < 0 || px >= width || py >= height) {
                    continue;
                }
                int s = (cy * cel.width() + cx) * bpp;
                int rgba;
                if (bpp == 4) {
                    rgba = pack(cel.pixels()[s], cel.pixels()[s + 1], cel.pixels()[s + 2], cel.pixels()[s + 3]);
                } else if (bpp == 2) {
                    byte v = cel.pixels()[s];
                    rgba = pack(v, v, v, cel.pixels()[s + 1]);
                } else {
                    int index = cel.pixels()[s] & 0xFF;
                    rgba = index == transparent ? 0 : palette[index];
                }
                blend(canvas, (py * width + px) * 4, rgba, opacity);
            }
        }
    }

    /** Normal-Blend mit der Ganzzahlrundung von Aseprite. */
    private static void blend(byte[] canvas, int at, int src, int opacity) {
        int sa = mul(src >>> 24, opacity);
        if (sa == 0) {
            return;
        }
        int ba = canvas[at + 3] & 0xFF;
        int ra = sa + ba - mul(ba, sa);
        for (int i = 0; i < 3; i++) {
            int s = (src >>> (8 * i)) & 0xFF;
            int b = canvas[at + i] & 0xFF;
            canvas[at + i] = (byte) (ba == 0 ? s : b + (s - b) * sa / ra);
        }
        canvas[at + 3] = (byte) ra;
    }

    private static int mul(int a, int b) {
        int t = a * b + 0x80;
        return ((t >> 8) + t) >> 8;
    }

    private static int pack(byte r, byte g, byte b, byte a) {
        return (r & 0xFF) | (g & 0xFF) << 8 | (b & 0xFF) << 16 | (a & 0xFF) << 24;
    }

    private static void readPalette(ByteBuffer in, int[] palette) {
        in.getInt();
        int first = in.getInt();
        int last = in.getInt();
        in.position(in.position() + 8);
        for (int i = first; i <= last; i++) {
            int flags = in.getShort();
            int color = pack(in.get(), in.get(), in.get(), in.get());
            if (i >= 0 && i < palette.length) {
                palette[i] = color;
            }
            if ((flags & 1) != 0) {
                string(in);
            }
        }
    }

    private static void readOldPalette(ByteBuffer in, int[] palette) {
        int packets = in.getShort() & 0xFFFF;
        int index = 0;
        for (int p = 0; p < packets; p++) {
            index += in.get() & 0xFF;
            int count = in.get() & 0xFF;
            for (int i = 0; i < (count == 0 ? 256 : count); i++) {
                palette[index++ & 0xFF] = pack(in.get(), in.get(), in.get(), (byte) 255);
            }
        }
    }

    private static void readTags(ByteBuffer in, List<Tag> tags) {
        int count = in.getShort() & 0xFFFF;
        in.position(in.position() + 8);
        for (int i = 0; i < count; i++) {
            int from = in.getShort() & 0xFFFF;
            int to = in.getShort() & 0xFFFF;
            int direction = in.get() & 0xFF;
            int repeat = in.getShort() & 0xFFFF;
            in.position(in.position() + 10);
            tags.add(new Tag(string(in), from, to, DIRECTIONS[direction], repeat));
        }
    }

    private static void readSlice(ByteBuffer in, List<Slice> slices) {
        int keys = in.getInt();
        int flags = in.getInt();
        in.getInt();
        String name = string(in);
        for (int i = 0; i < keys; i++) {
            int frame = in.getInt();
            int x = in.getInt();
            int y = in.getInt();
            int w = in.getInt();
            int h = in.getInt();
            if ((flags & 1) != 0) {
                in.position(in.position() + 16);
            }
            boolean pivot = (flags & 2) != 0;
            slices.add(new Slice(name, frame, x, y, w, h, pivot ? in.getInt() : 0, pivot ? in.getInt() : 0, pivot));
        }
    }

    private static String string(ByteBuffer in) {
        byte[] bytes = new byte[in.getShort() & 0xFFFF];
        in.get(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /**
     * Lädt den JSON-Sheet-Export (Frames als Array oder Objekt).
     *
     * @param json        JSON-Daten von {@code --data}
     * @param sheetRgba   RGBA8-Pixel des Sprite-Sheets
     * @param sheetWidth  Breite des Sheets
     * @return Sprite
     * @throws IllegalArgumentException bei rotierten Frames oder leerem Export
     */
    public static Sprite parseJson(String json, byte[] sheetRgba, int sheetWidth) {
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        JsonElement framesElement = root.get("frames");
        List<JsonElement> entries = new ArrayList<>();
        if (framesElement.isJsonArray()) {
            framesElement.getAsJsonArray().forEach(entries::add);
        } else {
            for (Map.Entry<String, JsonElement> e : framesElement.getAsJsonObject().entrySet()) {
                entries.add(e.getValue());
            }
        }
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("Export ohne Frames");
        }
        int width = 0;
        int height = 0;
        List<Frame> frames = new ArrayList<>();
        for (JsonElement element : entries) {
            JsonObject entry = element.getAsJsonObject();
            if (entry.has("rotated") && entry.get("rotated").getAsBoolean()) {
                throw new IllegalArgumentException("rotierte Frames werden nicht unterstützt");
            }
            JsonObject rect = entry.getAsJsonObject("frame");
            JsonObject offset = entry.getAsJsonObject("spriteSourceSize");
            JsonObject full = entry.getAsJsonObject("sourceSize");
            width = full.get("w").getAsInt();
            height = full.get("h").getAsInt();
            byte[] canvas = new byte[width * height * 4];
            int rowBytes = rect.get("w").getAsInt() * 4;
            for (int row = 0; row < rect.get("h").getAsInt(); row++) {
                System.arraycopy(sheetRgba,
                        ((rect.get("y").getAsInt() + row) * sheetWidth + rect.get("x").getAsInt()) * 4, canvas,
                        ((offset.get("y").getAsInt() + row) * width + offset.get("x").getAsInt()) * 4, rowBytes);
            }
            frames.add(new Frame(canvas, entry.get("duration").getAsInt()));
        }
        JsonObject meta = root.getAsJsonObject("meta");
        List<Tag> tags = new ArrayList<>();
        for (JsonElement element : array(meta, "frameTags")) {
            JsonObject t = element.getAsJsonObject();
            tags.add(new Tag(t.get("name").getAsString(), t.get("from").getAsInt(), t.get("to").getAsInt(),
                    t.get("direction").getAsString(), t.has("repeat") ? t.get("repeat").getAsInt() : 0));
        }
        List<Slice> slices = new ArrayList<>();
        for (JsonElement element : array(meta, "slices")) {
            JsonObject s = element.getAsJsonObject();
            for (JsonElement key : array(s, "keys")) {
                JsonObject k = key.getAsJsonObject();
                JsonObject b = k.getAsJsonObject("bounds");
                JsonObject p = k.getAsJsonObject("pivot");
                slices.add(new Slice(s.get("name").getAsString(), k.get("frame").getAsInt(), b.get("x").getAsInt(),
                        b.get("y").getAsInt(), b.get("w").getAsInt(), b.get("h").getAsInt(),
                        p == null ? 0 : p.get("x").getAsInt(), p == null ? 0 : p.get("y").getAsInt(), p != null));
            }
        }
        return new Sprite(width, height, frames, tags, slices);
    }

    private static JsonArray array(JsonObject object, String name) {
        return object != null && object.has(name) ? object.getAsJsonArray(name) : new JsonArray();
    }
}
