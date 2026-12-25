package io.github.swfdtf.androidprobe;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.stream.Stream;

/**
 * Methoden, die Android erst nach Version 10 hat. {@code build.gradle} lenkt die Aufrufe der Engine beim Bauen
 * hierher um; so braucht es keine Desugaring-Bibliothek.
 */
public final class Compat {

    private static java.util.function.BiConsumer<String, Boolean> slots;

    private static java.util.function.Consumer<String> musicRoom;

    private Compat() {
    }

    static void setSlotListener(java.util.function.BiConsumer<String, Boolean> listener) {
        slots = listener;
    }

    public static void slot(String slotId, boolean saved) {
        if (slots != null) {
            slots.accept(slotId, saved);
        }
    }

    /** Hintergrund auf die Buehne ziehen. */
    public static de.swfdtf.graphics.SpriteNode fill(de.swfdtf.graphics.SpriteNode node) {
        node.setSize(1920, 1080);
        return node;
    }

    static void setMusicListener(java.util.function.Consumer<String> listener) {
        musicRoom = listener;
    }

    /** Aus dem Musikraum: {@code track} abspielen, {@code null} = Stopp. */
    public static void music(String track) {
        if (musicRoom != null) {
            musicRoom.accept(track);
        }
    }

    /** Vor Android 14 sind Records nach dem Bauen gewoehnliche Klassen. */
    public static boolean isRecord(Class<?> type) {
        return android.os.Build.VERSION.SDK_INT >= 34 && type.isRecord();
    }

    public static List<Object> toList(Stream<?> stream) {
        return Collections.unmodifiableList(new ArrayList<>(Arrays.asList(stream.toArray())));
    }

    public static Stream<String> lines(String text) {
        return new java.io.BufferedReader(new java.io.StringReader(text)).lines();
    }

    public static String formatted(String format, Object[] args) {
        return String.format(format, args);
    }

    public static boolean isEmpty(StringBuilder builder) {
        return builder.length() == 0;
    }

    public static void onSpinWait() {
        Thread.yield();
    }

    public static Matcher appendReplacement(Matcher matcher, StringBuilder target, String replacement) {
        StringBuffer buffer = new StringBuffer();
        matcher.appendReplacement(buffer, replacement);
        target.append(buffer);
        return matcher;
    }

    public static StringBuilder appendTail(Matcher matcher, StringBuilder target) {
        StringBuffer buffer = new StringBuffer();
        matcher.appendTail(buffer);
        return target.append(buffer);
    }

    public static byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        transferTo(in, out);
        return out.toByteArray();
    }

    public static long transferTo(InputStream in, OutputStream out) throws IOException {
        byte[] chunk = new byte[16384];
        long total = 0;
        for (int read = in.read(chunk); read >= 0; read = in.read(chunk)) {
            out.write(chunk, 0, read);
            total += read;
        }
        return total;
    }

    public static byte[] readNBytes(InputStream in, int count) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] chunk = new byte[16384];
        int left = count;
        while (left > 0) {
            int read = in.read(chunk, 0, Math.min(left, chunk.length));
            if (read < 0) {
                break;
            }
            out.write(chunk, 0, read);
            left -= read;
        }
        return out.toByteArray();
    }

    public static void writeBytes(ByteArrayOutputStream out, byte[] bytes) {
        out.write(bytes, 0, bytes.length);
    }

    public static String toString(ByteArrayOutputStream out, Charset charset) throws UnsupportedEncodingException {
        return out.toString(charset.name());
    }

    public static ByteBuffer get(ByteBuffer buffer, int index, byte[] target) {
        return get(buffer, index, target, 0, target.length);
    }

    public static ByteBuffer get(ByteBuffer buffer, int index, byte[] target, int offset, int length) {
        ByteBuffer view = buffer.duplicate();
        view.position(index);
        view.get(target, offset, length);
        return buffer;
    }

    public static ByteBuffer put(ByteBuffer buffer, int index, byte[] source) {
        return put(buffer, index, source, 0, source.length);
    }

    public static ByteBuffer put(ByteBuffer buffer, int index, byte[] source, int offset, int length) {
        ByteBuffer view = buffer.duplicate();
        view.position(index);
        view.put(source, offset, length);
        return buffer;
    }

    public static ByteBuffer put(ByteBuffer buffer, int index, ByteBuffer source, int offset, int length) {
        ByteBuffer view = buffer.duplicate();
        view.position(index);
        view.put(slice(source, offset, length));
        return buffer;
    }

    /** Wie auf dem JDK: eigener Ausschnitt ab {@code index}, Reihenfolge der Bytes wieder big-endian. */
    public static ByteBuffer slice(ByteBuffer buffer, int index, int length) {
        ByteBuffer view = buffer.duplicate();
        view.limit(index + length);
        view.position(index);
        return view.slice();
    }
}
