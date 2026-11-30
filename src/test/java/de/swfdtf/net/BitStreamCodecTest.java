package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5026}: Round-Trip-Fuzzing mit 1 Mio. Nachrichten ist verlustfrei (Ganzzahlen und
 * {@code FLOAT32} exakt, quantisierte Floats exakt gleich ihrem Quantisierungswert, erneutes Kodieren bitidentisch),
 * und Kodieren/Dekodieren erzeugt null Allokationen pro Nachricht.
 */
class BitStreamCodecTest {

    private static final int MESSAGES = 1_000_000;

    static BitStreamCodec playerState() {
        return BitStreamCodec.builder("PlayerState")
                .uint("entity", 20)
                .bool("grounded")
                .sint("health", 12)
                .varUint("tick")
                .varSint("score")
                .quantizedFloat("x", -512f, 512f, 18)
                .quantizedFloat("y", -64f, 256f, 14)
                .quantizedFloat("yaw", 0f, 6.2831855f, 9)
                .float32("velocity")
                .sint("big", 64)
                .uint("flags", 63)
                .build();
    }

    private static void randomize(BitStreamCodec codec, BitStreamCodec.Message m, SplittableRandom r) {
        m.setLong(0, r.nextInt(1 << 20));
        m.setBoolean(1, r.nextBoolean());
        m.setLong(2, r.nextInt(4096) - 2048);
        m.setLong(3, r.nextInt(4) == 0 ? r.nextLong() : r.nextInt(100_000));
        m.setLong(4, r.nextInt(4) == 0 ? r.nextLong() : r.nextInt(2001) - 1000);
        m.setFloat(5, (float) (r.nextDouble() * 1100 - 550));
        m.setFloat(6, (float) (r.nextDouble() * 320 - 64));
        m.setFloat(7, (float) (r.nextDouble() * 6.3));
        m.setFloat(8, Float.intBitsToFloat(r.nextInt()));
        m.setLong(9, r.nextLong());
        m.setLong(10, r.nextLong() >>> 1);
        for (int f = 0; f < codec.fieldCount(); f++) {
            if (codec.fieldKind(f) == BitStreamCodec.FieldKind.QUANTIZED_FLOAT && r.nextInt(50) == 0) {
                m.setFloat(f, r.nextBoolean() ? Float.NaN : Float.NEGATIVE_INFINITY);
            }
        }
    }

    @Test
    void roundTripFuzzingWithOneMillionMessagesIsLossless() {
        BitStreamCodec codec = playerState();
        BitStreamCodec.Message original = codec.newMessage();
        BitStreamCodec.Message decoded = codec.newMessage();
        BitStreamCodec.Message expected = codec.newMessage();
        BitWriter writer = new BitWriter(64);
        BitWriter rewriter = new BitWriter(64);
        BitReader reader = new BitReader(writer.buffer(), 0);
        SplittableRandom random = new SplittableRandom(5026);
        long totalBits = 0;
        for (int i = 0; i < MESSAGES; i++) {
            randomize(codec, original, random);
            writer.reset();
            codec.encode(original, writer);
            int length = writer.finish();
            totalBits += writer.bitsWritten();
            reader.reset(writer.buffer(), length);
            codec.decode(reader, decoded);
            assertTrue(reader.remainingBits() < 8, "alle Bits gelesen");
            for (int f = 0; f < codec.fieldCount(); f++) {
                expected.setLong(f, original.getLong(f));
                expected.setFloat(f, codec.roundTripFloat(f, original.getFloat(f)));
            }
            if (!expected.contentEquals(decoded)) {
                throw new AssertionError("Round-Trip verlustbehaftet bei Nachricht " + i);
            }
            rewriter.reset();
            codec.encode(decoded, rewriter);
            if (rewriter.finish() != length || rewriter.bitsWritten() != writer.bitsWritten()
                    || java.util.Arrays.mismatch(rewriter.buffer(), 0, length, writer.buffer(), 0, length) != -1) {
                throw new AssertionError("Re-Encode nicht bitidentisch bei Nachricht " + i);
            }
        }
        double avgBits = totalBits / (double) MESSAGES;
        System.out.printf("BitStreamCodec: %d Nachrichten, im Mittel %.1f Bit (max. %d)%n", MESSAGES, avgBits,
                codec.maxBits());
        assertTrue(avgBits < codec.maxBits());
    }

    @Test
    void codecProducesZeroAllocationsPerMessage() {
        BitStreamCodec codec = playerState();
        BitStreamCodec.Message[] pool = new BitStreamCodec.Message[256];
        SplittableRandom random = new SplittableRandom(1);
        for (int i = 0; i < pool.length; i++) {
            pool[i] = codec.newMessage();
            randomize(codec, pool[i], random);
        }
        BitStreamCodec.Message decoded = codec.newMessage();
        BitWriter writer = new BitWriter(64);
        BitReader reader = new BitReader(writer.buffer(), 0);
        long checksum = 0;
        for (int i = 0; i < 200_000; i++) {
            checksum += cycle(codec, pool[i & 255], decoded, writer, reader);
        }
        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        com.sun.management.ThreadMXBean hotspot = bean instanceof com.sun.management.ThreadMXBean h ? h : null;
        if (hotspot == null) {
            return;
        }
        long thread = Thread.currentThread().threadId();
        hotspot.setThreadAllocatedMemoryEnabled(true);
        long before = hotspot.getThreadAllocatedBytes(thread);
        for (int i = 0; i < MESSAGES; i++) {
            checksum += cycle(codec, pool[i & 255], decoded, writer, reader);
        }
        long allocated = hotspot.getThreadAllocatedBytes(thread) - before;
        System.out.println("BitStreamCodec: " + allocated + " B für " + MESSAGES + " Nachrichten (Prüfsumme "
                + checksum + ")");
        assertTrue(allocated < 1024, "null Allokationen pro Nachricht erwartet, gemessen " + allocated + " B");
    }

    private static long cycle(BitStreamCodec codec, BitStreamCodec.Message message, BitStreamCodec.Message decoded,
                              BitWriter writer, BitReader reader) {
        writer.reset();
        codec.encode(message, writer);
        int length = writer.finish();
        reader.reset(writer.buffer(), length);
        codec.decode(reader, decoded);
        return decoded.getLong(0) + length;
    }

    @Test
    void bitLevelPrimitivesAndSchemaValidation() {
        BitWriter w = new BitWriter(32);
        w.writeBits(0b101, 3);
        w.writeBits(-1L, 64);
        w.writeVarUnsigned(0);
        w.writeVarSigned(-3);
        w.writeBoolean(true);
        w.writeFloat(-0.0f);
        assertEquals(3 + 64 + 7 + (7 + 3) + 1 + 32, w.bitsWritten());
        int len = w.finish();
        assertEquals((w.bitsWritten() + 7) / 8, len);
        BitReader r = new BitReader(w.buffer(), len);
        assertEquals(0b101, r.readBits(3));
        assertEquals(-1L, r.readBits(64));
        assertEquals(0, r.readVarUnsigned());
        assertEquals(-3, r.readVarSigned());
        assertTrue(r.readBoolean());
        assertEquals(Float.floatToRawIntBits(-0.0f), Float.floatToRawIntBits(r.readFloat()));
        assertThrows(IllegalStateException.class, () -> r.readBits(9));

        assertEquals(0, BitWriter.quantize(Float.NaN, 0, 1, 8));
        assertEquals(255, BitWriter.quantize(2f, 0, 1, 8));
        assertEquals(1f, BitWriter.dequantize(255, 0, 1, 8));

        BitStreamCodec codec = playerState();
        assertEquals(5, codec.fieldIndex("x"));
        assertEquals("yaw", codec.fieldName(7));
        assertEquals(BitStreamCodec.FieldKind.FLOAT32, codec.fieldKind(8));
        assertNotEquals(codec.schemaHash(), BitStreamCodec.builder("PlayerState").uint("entity", 21).build()
                .schemaHash());
        assertEquals(codec.schemaHash(), playerState().schemaHash());
        BitStreamCodec.Message m = codec.newMessage().setLong(2, 5000);
        assertThrows(IllegalArgumentException.class, () -> codec.encode(m, new BitWriter(64)));
        assertThrows(IllegalArgumentException.class, () -> codec.fieldIndex("nope"));
        assertThrows(IllegalArgumentException.class, () -> BitStreamCodec.builder("x").bool("a").bool("a"));
        assertThrows(IllegalArgumentException.class, () -> BitStreamCodec.builder("x").quantizedFloat("a", 1, 1, 8));
        assertThrows(IllegalStateException.class, () -> BitStreamCodec.builder("x").build());
        assertThrows(IllegalStateException.class, () -> {
            BitWriter tiny = new BitWriter(1);
            tiny.writeBits(0, 16);
        });
    }
}
