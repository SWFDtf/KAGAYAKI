package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für das binäre {@code KStateV2}-Containerformat ({@code #2222}).
 */
class KStateV2CodecTest {

    private static Map<String, Object> state(int keys) {
        Map<String, Object> state = new TreeMap<>();
        for (int i = 0; i < keys; i++) {
            String key = "story.var." + i;
            switch (i % 5) {
                case 0 -> state.put(key, i);
                case 1 -> state.put(key, (long) i * 1_000_003L);
                case 2 -> state.put(key, (i & 8) == 0);
                case 3 -> state.put(key, i * 0.25);
                default -> state.put(key, "wert-" + i);
            }
        }
        return state;
    }

    /**
     * Akzeptanz {@code #2222}: 10.000 State-Keys werden in < 1,5 ms serialisiert (bester Lauf nach
     * JIT-Aufwärmphase) und verlustfrei zurückgelesen.
     */
    @Test
    void serializesTenThousandKeysUnderOnePointFiveMillis() {
        Map<String, Object> state = state(10_000);
        KStateV2Codec codec = new KStateV2Codec();
        byte[] encoded = null;
        for (int i = 0; i < 300; i++) {
            encoded = codec.encode(state);
        }
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 100; i++) {
            long start = System.nanoTime();
            encoded = codec.encode(state);
            best = Math.min(best, System.nanoTime() - start);
        }
        System.out.printf("KStateV2: 10.000 Keys in %.3f ms (bester Lauf), %d Byte%n", best / 1e6, encoded.length);
        assertTrue(best < 1_500_000L, "Serialisierung zu langsam: " + best + " ns");
        assertEquals(0, encoded.length % KStateV2Codec.HEADER_SIZE, "64-Byte-Alignment");
        KStateV2Codec.Snapshot decoded = codec.decode(encoded);
        assertEquals(state, decoded.values());
    }

    @Test
    void headerLayoutUsesMagicVersionAndDeterministicFingerprint() {
        KStateV2Codec codec = new KStateV2Codec();
        Map<String, Object> unordered = new LinkedHashMap<>();
        unordered.put("b", 2);
        unordered.put("a", "x");
        byte[] first = codec.encode(unordered);
        byte[] second = codec.encode(new TreeMap<>(unordered));
        assertArrayEquals(first, second, "Kodierung unabhängig von Map-Reihenfolge");
        assertEquals("KST2", new String(first, 0, 4, StandardCharsets.US_ASCII));
        assertEquals(KStateV2Codec.FORMAT_VERSION, first[4]);
        Map<String, Object> retyped = new TreeMap<>(unordered);
        retyped.put("b", 2L);
        long fpA = codec.decode(first).schemaFingerprint();
        long fpB = codec.decode(codec.encode(retyped)).schemaFingerprint();
        assertNotEquals(fpA, fpB, "Typänderung ändert den Schema-Fingerprint");
        assertEquals(42L, codec.decode(codec.encode(unordered, 42L)).schemaFingerprint());
    }

    @Test
    void roundTripsAllValueTypes() {
        Map<String, Object> state = new TreeMap<>();
        state.put("int.min", Integer.MIN_VALUE);
        state.put("int.neg", -5);
        state.put("long.max", Long.MAX_VALUE);
        state.put("long.min", Long.MIN_VALUE);
        state.put("float", 1.5f);
        state.put("double.nan", Double.NaN);
        state.put("bool", true);
        state.put("nothing", null);
        state.put("unicode", "輝き – Grüße");
        state.put("bytes", new byte[] {1, 2, 3});
        KStateV2Codec codec = new KStateV2Codec();
        Map<String, Object> back = codec.decode(codec.encode(state)).values();
        assertEquals(state.size(), back.size());
        state.forEach((k, v) -> {
            if (v instanceof byte[] bytes) {
                assertArrayEquals(bytes, (byte[]) back.get(k));
            } else {
                assertEquals(v, back.get(k), k);
            }
        });
        assertArrayEquals(new byte[] {(byte) 0xAC, 0x02}, KStateV2Codec.leb128(300));
    }

    /**
     * Akzeptanz {@code #2222}: jedes manipulierte Header-Byte wird mit {@link CorruptSaveHeaderException}
     * abgelehnt; ebenso Payload-Manipulation und Kürzung.
     */
    @Test
    void rejectsEveryTamperedHeaderByte() {
        KStateV2Codec codec = new KStateV2Codec();
        byte[] encoded = codec.encode(state(100));
        for (int i = 0; i < KStateV2Codec.HEADER_SIZE; i++) {
            for (int bit = 0; bit < 8; bit++) {
                byte[] tampered = encoded.clone();
                tampered[i] ^= (byte) (1 << bit);
                assertThrows(CorruptSaveHeaderException.class, () -> codec.decode(tampered), "Byte " + i);
            }
        }
        byte[] payloadTampered = encoded.clone();
        payloadTampered[KStateV2Codec.HEADER_SIZE + 10] ^= 0x40;
        assertThrows(CorruptSaveHeaderException.class, () -> codec.decode(payloadTampered));
        byte[] truncated = java.util.Arrays.copyOf(encoded, encoded.length - 64);
        assertThrows(CorruptSaveHeaderException.class, () -> codec.decode(truncated));
    }

    /**
     * Stellt sicher, dass auch manipulierte Null-Padding-Bytes (zwischen Payload-Ende und 64-Byte-Grenze)
     * mit {@link CorruptSaveHeaderException} abgelehnt werden ({@code #3263}).
     */
    @Test
    void rejectsTamperedPaddingBytes() {
        KStateV2Codec codec = new KStateV2Codec();
        Map<String, Object> sample = new TreeMap<>();
        sample.put("flag", true);
        sample.put("gold", 42);
        sample.put("hero", "Lena");
        sample.put("hp", 99.5);
        byte[] encoded = codec.encode(sample);
        int payloadLength = (encoded[20] & 0xFF)
                | (encoded[21] & 0xFF) << 8
                | (encoded[22] & 0xFF) << 16
                | (encoded[23] & 0xFF) << 24;
        int paddingStart = KStateV2Codec.HEADER_SIZE + payloadLength;
        assertTrue(paddingStart < encoded.length, "Test-State sollte Alignment-Padding enthalten");
        for (int i = paddingStart; i < encoded.length; i++) {
            for (int bit = 0; bit < 8; bit++) {
                byte[] tampered = encoded.clone();
                tampered[i] ^= (byte) (1 << bit);
                int byteIndex = i;
                assertThrows(CorruptSaveHeaderException.class, () -> codec.decode(tampered),
                        "Padding-Byte " + byteIndex);
            }
        }
        assertEquals(sample, codec.decode(encoded).values());
    }
}
