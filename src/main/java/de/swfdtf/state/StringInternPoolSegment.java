package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * String table for binary saves ({@code #2253}): every distinct string is written once, the body refers to it by
 * index. Layout: string count, each string with its length, reference count, each reference.
 */
public final class StringInternPoolSegment {

    private StringInternPoolSegment() {
    }

    /**
     * Encodes a string sequence with deduplication.
     *
     * @param strings keys and values in body order
     * @return segment bytes
     */
    public static byte[] encode(List<String> strings) {
        Map<String, Integer> pool = new LinkedHashMap<>();
        int[] references = new int[strings.size()];
        for (int i = 0; i < references.length; i++) {
            references[i] = pool.computeIfAbsent(strings.get(i), s -> pool.size());
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        VarInt.writeUnsigned(out, pool.size());
        for (String s : pool.keySet()) {
            byte[] utf8 = s.getBytes(StandardCharsets.UTF_8);
            VarInt.writeUnsigned(out, utf8.length);
            out.writeBytes(utf8);
        }
        VarInt.writeUnsigned(out, references.length);
        for (int reference : references) {
            VarInt.writeUnsigned(out, reference);
        }
        return out.toByteArray();
    }

    /**
     * Restores the sequence.
     *
     * @param segment bytes from {@link #encode}
     * @return strings in body order; equal strings are the same instance
     * @throws IllegalArgumentException if the segment is damaged
     */
    public static List<String> decode(byte[] segment) {
        ByteBuffer in = ByteBuffer.wrap(segment);
        int distinct = count(in);
        List<String> pool = new ArrayList<>(distinct);
        for (int i = 0; i < distinct; i++) {
            byte[] utf8 = new byte[count(in)];
            in.get(utf8);
            pool.add(new String(utf8, StandardCharsets.UTF_8));
        }
        int total = count(in);
        List<String> strings = new ArrayList<>(total);
        for (int i = 0; i < total; i++) {
            long reference = VarInt.readUnsigned(in);
            if (reference < 0 || reference >= distinct) {
                throw new IllegalArgumentException("string reference out of range");
            }
            strings.add(pool.get((int) reference));
        }
        return strings;
    }

    private static int count(ByteBuffer in) {
        long value = VarInt.readUnsigned(in);
        if (value < 0 || value > in.remaining()) {
            throw new IllegalArgumentException("count exceeds segment");
        }
        return (int) value;
    }
}
