package de.swfdtf.core;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeMap;

/**
 * Liest CBOR-Frames selbstgebauter Controller ({@code #2539}): eine Map aus kurzen Textschlüsseln und
 * vorzeichenlosen Ganzzahlen.
 *
 * @param values Schlüssel und Werte
 */
public record CborControlFrame(Map<String, Integer> values) {

    private static final int POT_RANGE = 1024;

    /**
     * Liest einen Frame.
     *
     * @param data Bytes des Frames
     * @return Frame
     * @throws IllegalArgumentException bei abgeschnittenen oder anderen Daten
     */
    public static CborControlFrame parse(byte[] data) {
        int[] at = {0};
        int entries = read(data, at, 5);
        Map<String, Integer> values = new TreeMap<>();
        for (int i = 0; i < entries; i++) {
            int length = read(data, at, 3);
            if (length > data.length - at[0]) {
                throw new IllegalArgumentException("Schlüssel abgeschnitten");
            }
            String key = new String(data, at[0], length, StandardCharsets.UTF_8);
            at[0] += length;
            values.put(key, read(data, at, 0));
        }
        return new CborControlFrame(Map.copyOf(values));
    }

    /**
     * Liefert die gedrückte Taste.
     *
     * @return Tastennummer aus {@code btn}
     */
    public OptionalInt button() {
        Integer b = values.get("btn");
        return b == null ? OptionalInt.empty() : OptionalInt.of(b);
    }

    /**
     * Liefert das Potentiometer aus {@code pot}.
     *
     * @return Wert in {@code [0, 1]}
     */
    public float potentiometer() {
        return Math.min(1.0f, values.getOrDefault("pot", 0) / (float) POT_RANGE);
    }

    private static int read(byte[] data, int[] at, int major) {
        int head = next(data, at);
        if (head >>> 5 != major) {
            throw new IllegalArgumentException("Unerwarteter CBOR-Typ " + (head >>> 5));
        }
        int info = head & 0x1F;
        if (info < 24) {
            return info;
        }
        if (info > 25) {
            throw new IllegalArgumentException("Zu große Zahl");
        }
        int value = next(data, at);
        return info == 24 ? value : value << 8 | next(data, at);
    }

    private static int next(byte[] data, int[] at) {
        if (at[0] >= data.length) {
            throw new IllegalArgumentException("Frame abgeschnitten");
        }
        return data[at[0]++] & 0xFF;
    }
}
