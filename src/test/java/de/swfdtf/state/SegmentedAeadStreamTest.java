package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@code #2242}: Abschneiden oder Vertauschen zweier 64-KiB-Blöcke bricht den Lesevorgang sofort mit
 * {@link StreamTamperException} ab.
 */
class SegmentedAeadStreamTest {

    private static final int CHUNK = SegmentedAeadStream.CHUNK_SIZE;
    private static final int SEALED = CHUNK + SegmentedAeadStream.TAG_LENGTH;
    private static final int HEADER = SegmentedAeadStream.HEADER_LENGTH;

    private static final byte[] KEY = new byte[32];

    static {
        Arrays.fill(KEY, (byte) 0x42);
    }

    private static byte[] plaintext(int length) {
        byte[] data = new byte[length];
        new Random(length).nextBytes(data);
        return data;
    }

    private static byte[] encrypt(byte[] plain) throws IOException {
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        try (OutputStream out = SegmentedAeadStream.encrypting(sink, KEY)) {
            // ungleichmäßige Schreibgrößen über Chunk-Grenzen hinweg
            int pos = 0;
            int step = 1;
            while (pos < plain.length) {
                int n = Math.min(step, plain.length - pos);
                out.write(plain, pos, n);
                pos += n;
                step = step * 3 + 7;
            }
        }
        return sink.toByteArray();
    }

    /** Liest bis zum Ende oder zur Ausnahme und zählt die bis dahin ausgelieferten Klartext-Bytes. */
    private static long[] readCounting(byte[] sealed, byte[] key) {
        long delivered = 0;
        try (InputStream in = SegmentedAeadStream.decrypting(new ByteArrayInputStream(sealed), key)) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) >= 0) {
                delivered += n;
            }
            return new long[] {delivered, Long.MIN_VALUE};
        } catch (StreamTamperException e) {
            return new long[] {delivered, e.chunkIndex()};
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void roundTripsAcrossChunkBoundaries() throws IOException {
        for (int length : new int[] {0, 1, CHUNK - 1, CHUNK, CHUNK + 1, 3 * CHUNK, 5 * CHUNK + 123}) {
            byte[] plain = plaintext(length);
            byte[] sealed = encrypt(plain);
            int chunks = Math.max(1, (length + CHUNK - 1) / CHUNK);
            assertEquals(HEADER + length + (long) chunks * SegmentedAeadStream.TAG_LENGTH, sealed.length);
            try (InputStream in = SegmentedAeadStream.decrypting(new ByteArrayInputStream(sealed), KEY)) {
                assertArrayEquals(plain, in.readAllBytes(), "length " + length);
            }
        }
    }

    @Test
    void swappingTwo64KiBBlocksAbortsImmediately() throws IOException {
        byte[] sealed = encrypt(plaintext(5 * CHUNK + 123));
        byte[] swapped = sealed.clone();
        System.arraycopy(sealed, HEADER + SEALED, swapped, HEADER + 2 * SEALED, SEALED);
        System.arraycopy(sealed, HEADER + 2 * SEALED, swapped, HEADER + SEALED, SEALED);

        long[] result = readCounting(swapped, KEY);
        assertEquals(1, result[1], "Abbruch am ersten vertauschten Block");
        assertEquals(CHUNK, result[0], "nur Block 0 wurde ausgeliefert");
        assertThrows(StreamTamperException.class, () -> SegmentedAeadStream
                .decrypting(new ByteArrayInputStream(swapped), KEY).readAllBytes());
    }

    @Test
    void duplicatedBlockIsRejected() throws IOException {
        byte[] sealed = encrypt(plaintext(4 * CHUNK));
        byte[] replayed = sealed.clone();
        System.arraycopy(sealed, HEADER + SEALED, replayed, HEADER + 2 * SEALED, SEALED);
        long[] result = readCounting(replayed, KEY);
        assertEquals(2, result[1]);
        assertEquals(2L * CHUNK, result[0]);
    }

    @Test
    void truncationAtA64KiBBoundaryAbortsImmediately() throws IOException {
        byte[] sealed = encrypt(plaintext(5 * CHUNK + 123));
        // letzten (kurzen) Chunk sowie zwei volle Chunks abschneiden
        for (int keptChunks = 1; keptChunks <= 5; keptChunks++) {
            byte[] truncated = Arrays.copyOf(sealed, HEADER + keptChunks * SEALED);
            long[] result = readCounting(truncated, KEY);
            assertEquals(keptChunks - 1, result[1], "kept " + keptChunks);
            assertEquals((long) (keptChunks - 1) * CHUNK, result[0], "kept " + keptChunks);
        }
        // nur Header übrig
        assertEquals(0, readCounting(Arrays.copyOf(sealed, HEADER), KEY)[1]);
    }

    @Test
    void truncationInsideABlockAndWrongKeyAreRejected() throws IOException {
        byte[] sealed = encrypt(plaintext(3 * CHUNK));
        long[] mid = readCounting(Arrays.copyOf(sealed, HEADER + SEALED + 1000), KEY);
        assertEquals(1, mid[1]);
        assertEquals(CHUNK, mid[0]);

        byte[] otherKey = KEY.clone();
        otherKey[0] ^= 1;
        assertEquals(0, readCounting(sealed, otherKey)[1]);

        byte[] flipped = sealed.clone();
        flipped[10] ^= 1;
        assertEquals(0, readCounting(flipped, KEY)[1], "Header-Salt ist in die Schlüsselableitung gebunden");
        assertEquals(-1, readCounting(Arrays.copyOf(sealed, 3), KEY)[1]);
    }
}
