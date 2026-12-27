package de.swfdtf.web.desk;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.reflect.TypeToken;
import de.swfdtf.state.HistoryLog;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.state.SaveValueCodec;
import de.swfdtf.web.keep.JsonBinder;
import de.swfdtf.web.sub.de.swfdtf.core.ProjectDescriptorJson;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/** Ziele der beim Bauen umgeschriebenen Aufrufe ({@code build.DesktopWebPlugin}). */
public final class Compat {

    private Compat() {
    }

    /** Records sind im Browser gewöhnliche Klassen. */
    public static boolean isRecord(Class<?> type) {
        return false;
    }

    /** {@code java.text.Bidi} läuft im Browser nicht: rechtsläufige Schrift wird noch nicht umsortiert. */
    public static boolean requiresBidi(char[] text, int start, int limit) {
        return false;
    }

    /** Nur für Fehlertexte; anonyme Klassen gelten als gewöhnliche. */
    public static boolean isAnonymousClass(Class<?> type) {
        return false;
    }

    /** Es gibt keine virtuellen Fäden. */
    public static boolean isVirtual(Thread thread) {
        return false;
    }

    /** Ohne Wirkung. */
    public static void onSpinWait() {
        Thread.yield();
    }

    /** Wie {@code Matcher.appendReplacement} für {@link StringBuilder}. */
    public static Matcher appendReplacement(Matcher matcher, StringBuilder target, String replacement) {
        StringBuffer buffer = new StringBuffer();
        matcher.appendReplacement(buffer, replacement);
        target.append(buffer);
        return matcher;
    }

    /** Wie {@code Matcher.appendTail} für {@link StringBuilder}. */
    public static StringBuilder appendTail(Matcher matcher, StringBuilder target) {
        StringBuffer buffer = new StringBuffer();
        matcher.appendTail(buffer);
        return target.append(buffer);
    }

    /** Ersatz für {@code ConcurrentHashMap.newKeySet}. */
    public static Set<Object> newKeySet() {
        return Collections.newSetFromMap(new ConcurrentHashMap<>());
    }

    /** Vorgeladen wird im Browser nichts. */
    public static Object join(CompletableFuture<?> future) {
        return null;
    }

    /** Wie {@code Files.createDirectories}; TeaVM wirft bei vorhandenen Ordnern. */
    public static Path createDirectories(Path directory, FileAttribute<?>[] attributes) {
        directory.toFile().mkdirs();
        return directory;
    }

    /** Wie {@code Files.readString}. */
    public static String readString(Path path) throws IOException {
        return readString(path, StandardCharsets.UTF_8);
    }

    /** Wie {@code Files.readString}. */
    public static String readString(Path path, Charset charset) throws IOException {
        return new String(Files.readAllBytes(path), charset);
    }

    /** Threadpools laufen im Browser sofort im aufrufenden Faden. */
    public static ExecutorService pool(int threads, ThreadFactory factory) {
        return new Direct();
    }

    private static final class Direct extends AbstractExecutorService {
        private boolean closed;

        @Override
        public void execute(Runnable command) {
            command.run();
        }

        @Override
        public void shutdown() {
            closed = true;
        }

        @Override
        public List<Runnable> shutdownNow() {
            closed = true;
            return List.of();
        }

        @Override
        public boolean isShutdown() {
            return closed;
        }

        @Override
        public boolean isTerminated() {
            return closed;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return true;
        }
    }

    /** Gespeichertes JSON bleibt vorerst ungelesen (Reader). */
    public static Object unreadable(Gson gson, Reader reader, Class<?> type) {
        return null;
    }

    /** Wie oben, generischer Typ. */
    public static Object unreadable(Gson gson, Reader reader, Type type) {
        return null;
    }

    /** Wie oben, Text. */
    public static Object unreadable(Gson gson, String json, Class<?> type) {
        return null;
    }

    /** Wie oben, Text und generischer Typ. */
    public static Object unreadable(Gson gson, String json, Type type) {
        return null;
    }

    /** Wie oben, {@code TypeToken}. */
    public static Object unreadable(Gson gson, Reader reader, TypeToken<?> type) {
        return null;
    }

    /** Wie oben, Text und {@code TypeToken}. */
    public static Object unreadable(Gson gson, String json, TypeToken<?> type) {
        return null;
    }

    /** Wie oben, aus dem Baummodell. */
    public static Object unreadable(Gson gson, JsonElement json, Class<?> type) {
        return null;
    }

    /** Wie oben, Baummodell und generischer Typ. */
    public static Object unreadable(Gson gson, JsonElement json, Type type) {
        return null;
    }

    /** Wie oben, Baummodell und {@code TypeToken}. */
    public static Object unreadable(Gson gson, JsonElement json, TypeToken<?> type) {
        return null;
    }

    /** {@code project.vjava.json} ohne Gson-Reflexion. */
    public static Object descriptor(Gson gson, Reader reader, Class<?> type) throws IOException {
        StringWriter text = new StringWriter();
        char[] chunk = new char[4096];
        for (int read = reader.read(chunk); read >= 0; read = reader.read(chunk)) {
            text.write(chunk, 0, read);
        }
        return ProjectDescriptorJson.read(gson, text.toString());
    }

    private static JsonBinder binder;

    private static JsonBinder binder() {
        if (binder == null) {
            try {
                binder = new JsonBinder(JsonParser.parseString(
                        readString(Path.of("/game/save-schema.json"), StandardCharsets.UTF_8)).getAsJsonObject());
            } catch (IOException ex) {
                throw new JsonParseException(ex);
            }
        }
        return binder;
    }

    private static Object read(JsonElement json, Class<?> type) {
        try {
            return binder().read(json, new JsonPrimitive(type.getName()));
        } catch (ReflectiveOperationException ex) {
            throw new JsonParseException(ex);
        }
    }

    public static Object bound(Gson gson, JsonElement json, Class<?> type) {
        return read(json, type);
    }

    public static Object bound(Gson gson, Reader reader, Class<?> type) {
        return read(JsonParser.parseReader(reader), type);
    }

    // Die einzigen generischen Typen der Spielstände sind zwei Listen; ihr TypeToken gibt es im Browser nicht.
    public static Object bound(Gson gson, JsonElement json, Type type) {
        List<Object> list = new ArrayList<>();
        for (JsonElement item : json.getAsJsonArray()) {
            list.add(read(item, item.getAsJsonObject().has("entryId")
                    ? HistoryLog.HistoryEntry.class : SaveSlotData.SavedMod.class));
        }
        return list;
    }

    public static JsonElement toJsonTree(Gson gson, Object value) {
        try {
            return binder().write(value);
        } catch (ReflectiveOperationException ex) {
            throw new JsonParseException(ex);
        }
    }

    public static JsonElement toJsonTree(Gson gson, Object value, Type type) {
        return toJsonTree(gson, value);
    }

    public static void toJson(Gson gson, Object value, Appendable out) throws IOException {
        out.append(toJsonTree(gson, value).toString());
    }

    // Vorschaubild der Spielstände; STBImageWrite gibt es im Browser nicht.
    public static byte[] encodePng(int width, int height, byte[] rgba, boolean flip) {
        try {
            // Je Zeile ein Filterbyte 0 vor den Pixeln.
            byte[] lines = new byte[height * (width * 4 + 1)];
            for (int row = 0; row < height; row++) {
                System.arraycopy(rgba, (flip ? height - 1 - row : row) * width * 4, lines,
                        row * (width * 4 + 1) + 1, width * 4);
            }
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            png.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'});
            byte[] header = ByteBuffer.allocate(13).putInt(width).putInt(height)
                    .put(new byte[] {8, 6, 0, 0, 0}).array();
            chunk(png, "IHDR", header);
            chunk(png, "IDAT", deflate(lines, false));
            chunk(png, "IEND", new byte[0]);
            return png.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public static byte[] deflate(byte[] data, boolean raw) {
        Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, raw);
        deflater.setInput(data);
        deflater.finish();
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        byte[] buffer = new byte[65536];
        while (!deflater.finished()) {
            packed.write(buffer, 0, deflater.deflate(buffer));
        }
        deflater.end();
        return packed.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream png, String type, byte[] data) throws IOException {
        byte[] name = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32();
        crc.update(name);
        crc.update(data);
        png.write(ByteBuffer.allocate(4).putInt(data.length).array());
        png.write(name);
        png.write(data);
        png.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
    }

    private static JsonObject userTypes;

    // Eigene Typen aus Spielständen; Schlüssel wie in SaveValueCodec.
    public static Object decodeCustomObject(JsonObject object, ClassLoader loader) {
        String name = object.get("__vjavaClass").getAsString();
        try {
            if (userTypes == null) {
                userTypes = JsonParser.parseString(readString(Path.of("/game/save-types.json"),
                        StandardCharsets.UTF_8)).getAsJsonObject();
            }
            JsonObject layout = userTypes.getAsJsonObject(name);
            if (layout == null) {
                throw new IllegalStateException("Unbekannter Typ im Spielstand: " + name);
            }
            Class<?> type = Class.forName(name);
            JsonObject fields = layout.getAsJsonObject("fields");
            JsonObject values = object.has("fields") ? object.getAsJsonObject("fields") : new JsonObject();
            // Aufzählungen speichern nur ihren Namen; ihre Konstanten sind statische Felder.
            if (type.isEnum()) {
                return Class.forName(name).getDeclaredField(values.get("name").getAsString()).get(null);
            }
            JsonArray parameters = layout.getAsJsonArray("params");
            Class<?>[] parameterTypes = new Class<?>[parameters.size()];
            Object[] arguments = new Object[parameters.size()];
            Set<String> passed = new HashSet<>();
            for (int i = 0; i < arguments.length; i++) {
                String field = parameters.get(i).getAsString();
                passed.add(field);
                parameterTypes[i] = field(fields, field).getType();
                arguments[i] = coerce(SaveValueCodec.decode(values.get(field), loader), parameterTypes[i]);
            }
            Constructor<?> constructor = type.getDeclaredConstructor(parameterTypes);
            constructor.setAccessible(true);
            Object instance = constructor.newInstance(arguments);
            for (String key : fields.keySet()) {
                if (!passed.contains(key) && values.has(key)) {
                    Field field = field(fields, key);
                    if ((field.getModifiers() & Modifier.FINAL) == 0) {
                        field.setAccessible(true);
                        field.set(instance, coerce(SaveValueCodec.decode(values.get(key), loader), field.getType()));
                    }
                }
            }
            return instance;
        } catch (IOException | ReflectiveOperationException ex) {
            throw new IllegalStateException("Objekt nicht herstellbar: " + name, ex);
        }
    }

    private static Field field(JsonObject fields, String name) throws ReflectiveOperationException {
        return Class.forName(fields.get(name).getAsString()).getDeclaredField(name);
    }

    private static Object coerce(Object value, Class<?> type) {
        if (value instanceof Number number) {
            if (type == int.class || type == Integer.class) {
                return number.intValue();
            }
            if (type == long.class || type == Long.class) {
                return number.longValue();
            }
            if (type == float.class || type == Float.class) {
                return number.floatValue();
            }
            if (type == double.class || type == Double.class) {
                return number.doubleValue();
            }
            if (type == short.class || type == Short.class) {
                return number.shortValue();
            }
            if (type == byte.class || type == Byte.class) {
                return number.byteValue();
            }
        }
        if (value == null && type.isPrimitive()) {
            return type == boolean.class ? Boolean.FALSE : type == char.class ? (Object) '\0' : coerce(0, type);
        }
        return value;
    }
}
