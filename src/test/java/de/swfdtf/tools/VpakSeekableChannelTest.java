package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #2824}: {@code VpakSeekableChannel.read(offset, len)} liest 64 KB aus der Mitte eines
 * 500-MB-Eintrags in &lt; 2 ms, ohne den Eintrag vorher komplett zu dekomprimieren.
 */
class VpakSeekableChannelTest {

    private static final long BIG_SIZE = 500L * 1024 * 1024;
    private static final int READ_LEN = 64 * 1024;

    @TempDir
    Path work;

    /** Deterministische Testdaten mit wahlfreiem Zugriff: Pseudozufall, jedes 16. MiB konstant (RLE). */
    static byte byteAt(long i) {
        if (((i >>> 20) & 15) == 0) {
            return 0x5A;
        }
        long z = (i >>> 3) * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z ^= z >>> 31;
        return (byte) (z >>> ((i & 7) * 8));
    }

    /** Streamt {@link #byteAt(long)} ohne die Daten im Heap zu halten. */
    static final class GeneratedStream extends InputStream {
        private final long length;
        private long pos;

        GeneratedStream(long length) {
            this.length = length;
        }

        @Override
        public int read() {
            return pos < length ? byteAt(pos++) & 0xFF : -1;
        }

        @Override
        public int read(byte[] b, int off, int len) {
            if (pos >= length) {
                return -1;
            }
            int n = (int) Math.min(len, length - pos);
            for (int i = 0; i < n; i++) {
                b[off + i] = byteAt(pos + i);
            }
            pos += n;
            return n;
        }
    }

    private static byte[] expected(long offset, int len) {
        byte[] out = new byte[len];
        for (int i = 0; i < len; i++) {
            out[i] = byteAt(offset + i);
        }
        return out;
    }

    @Test
    void reads64KibFromTheMiddleOfA500MbEntryInUnderTwoMillisecondsWithoutFullDecompression() throws IOException {
        Path vpak = work.resolve("big.vpak");
        try (VpakV3Writer writer = new VpakV3Writer(vpak, new ZstdFrameCodec(), VpakV3Writer.DEFAULT_FRAME_SIZE)) {
            writer.addEntry("project.vjava.json", "{\"name\":\"demo\"}".getBytes(StandardCharsets.UTF_8));
            writer.addEntry("assets/video/big.bin", new GeneratedStream(BIG_SIZE));
            writer.addEntry("assets/after.txt", "danach".getBytes(StandardCharsets.UTF_8));
        }
        assertTrue(VpakV3Archive.isV3(vpak));
        assertTrue(Files.size(vpak) < BIG_SIZE + BIG_SIZE / 10, "Raw-Frames + RLE-Frames");

        try (VpakV3Archive archive = VpakV3Archive.open(vpak);
             VpakSeekableChannel channel = archive.openSeekable("assets/video/big.bin")) {
            assertEquals(BIG_SIZE, channel.size());
            assertEquals(4000, channel.frameCount());
            assertEquals(0, channel.framesDecoded(), "Öffnen liest nur die Seek-Table");

            long middle = BIG_SIZE / 2 + 12_345;
            byte[] first = channel.read(middle, READ_LEN);
            assertArrayEquals(expected(middle, READ_LEN), first);
            assertTrue(channel.framesDecoded() <= 2, "nur überdeckende Frames: " + channel.framesDecoded());
            assertTrue(channel.compressedBytesRead() <= 2L * (VpakV3Writer.DEFAULT_FRAME_SIZE + 64),
                    "gelesene komprimierte Bytes: " + channel.compressedBytesRead());

            // Aufwärmen (JIT), dann 31 Lesezugriffe auf jeweils andere Frames der Mitte messen.
            for (int i = 0; i < 300; i++) {
                channel.read((i * 7_919L * 131_071L) % (BIG_SIZE - READ_LEN), READ_LEN);
            }
            long[] nanos = new long[31];
            for (int i = 0; i < nanos.length; i++) {
                long offset = BIG_SIZE / 2 + (i - 15) * 3L * VpakV3Writer.DEFAULT_FRAME_SIZE + 777;
                long t0 = System.nanoTime();
                byte[] data = channel.read(offset, READ_LEN);
                nanos[i] = System.nanoTime() - t0;
                assertEquals(READ_LEN, data.length);
                assertEquals(byteAt(offset + READ_LEN - 1), data[READ_LEN - 1]);
            }
            Arrays.sort(nanos);
            double medianMs = nanos[nanos.length / 2] / 1e6;
            System.out.printf("#2824 64-KiB-Lesezugriff Mitte 500 MiB: Median %.3f ms, bester %.3f ms, "
                    + "schlechtester %.3f ms%n", medianMs, nanos[0] / 1e6, nanos[nanos.length - 1] / 1e6);
            assertTrue(medianMs < 2.0, "Median " + medianMs + " ms");
            assertTrue(channel.framesDecoded() < 1_000, "nie komplett dekomprimiert: " + channel.framesDecoded());

            // Lesen über SeekableByteChannel-API inkl. RLE-Region und Eintragsende.
            ByteBuffer buffer = ByteBuffer.allocate(100);
            channel.position(16L * 1024 * 1024 - 50);
            assertEquals(100, channel.read(buffer));
            assertArrayEquals(expected(16L * 1024 * 1024 - 50, 100), buffer.array());
            assertEquals(10, channel.read(BIG_SIZE - 10, 64).length);
            assertEquals(-1, channel.read(BIG_SIZE, new byte[4], 0, 4));
            assertArrayEquals("danach".getBytes(StandardCharsets.UTF_8), archive.read("assets/after.txt"));
        }
    }

    @Test
    void zstdFramesAreSpecConformantAndChecksummed() throws IOException {
        ZstdFrameCodec codec = new ZstdFrameCodec();
        assertEquals(0xEF46DB3751D8E999L, ZstdFrameCodec.xxh64(new byte[0], 0, 0, 0L));
        assertEquals(0x44BC2CF5AD770999L, ZstdFrameCodec.xxh64("abc".getBytes(StandardCharsets.US_ASCII), 0, 3, 0L));

        byte[] rle = new byte[300_000];
        Arrays.fill(rle, (byte) 7);
        byte[] rleFrame = codec.encodeFrame(rle, 0, rle.length);
        assertTrue(rleFrame.length < 32, "RLE-Blöcke: " + rleFrame.length);
        assertEquals(0x28, rleFrame[0] & 0xFF);
        assertEquals(0xFD2FB528, ByteBuffer.wrap(rleFrame, 0, 4).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt());
        byte[] back = new byte[rle.length];
        assertEquals(rle.length, codec.decodeFrame(rleFrame, 0, rleFrame.length, back, 0, rle.length));
        assertArrayEquals(rle, back);

        byte[] mixed = expected(1L << 20, 70_000);
        byte[] frame = codec.encodeFrame(mixed, 0, mixed.length);
        byte[] out = new byte[mixed.length];
        codec.decodeFrame(frame, 0, frame.length, out, 0, mixed.length);
        assertArrayEquals(mixed, out);
        frame[20] ^= 1;
        assertThrows(IOException.class, () -> codec.decodeFrame(frame, 0, frame.length, out, 0, mixed.length));

        byte[] compressedBlock = {0x28, (byte) 0xB5, 0x2F, (byte) 0xFD, 0x20, 0x04, 0x25, 0x00, 0x00};
        assertThrows(IOException.class, () -> codec.decodeFrame(compressedBlock, 0, compressedBlock.length,
                new byte[4], 0, 4));
    }

    @Test
    void deflateFramesVfsAccessAndNativeCodecReplacement() throws IOException {
        Path vpak = work.resolve("deflate.vpak");
        byte[] text = "KAGAYAKI vpak v3 ".repeat(20_000).getBytes(StandardCharsets.UTF_8);
        try (VpakV3Writer writer = new VpakV3Writer(vpak, new DeflateFrameCodec(), 16 * 1024)) {
            writer.addEntry("tl/de/text.txt", text);
            writer.addEntry("tl/de/empty.txt", new byte[0]);
        }
        assertTrue(Files.size(vpak) < text.length / 10, "Deflate komprimiert: " + Files.size(vpak));
        try (VpakV3Archive archive = VpakV3Archive.open(vpak)) {
            assertArrayEquals(text, archive.read("tl/de/text.txt"));
            assertEquals(0, archive.read("tl/de/empty.txt").length);
            assertEquals(List.of("tl/de/empty.txt", "tl/de/text.txt"), archive.list("tl/de"));
            assertTrue(archive.exists("tl/de/text.txt"));
            assertFalse(archive.exists("nope"));
            try (VpakSeekableChannel channel = archive.openSeekable("tl/de/text.txt")) {
                assertArrayEquals(Arrays.copyOfRange(text, 100_000, 100_500), channel.read(100_000, 500));
                assertEquals(1, channel.framesDecoded());
            }
        }

        // Nativer Codec ersetzt die Referenz unter gleicher ID (SPI).
        Path zstd = work.resolve("zstd.vpak");
        try (VpakV3Writer writer = new VpakV3Writer(zstd, new ZstdFrameCodec(), 4096)) {
            writer.addEntry("a.bin", expected(0, 10_000));
        }
        AtomicInteger nativeCalls = new AtomicInteger();
        VpakFrameCodec nativeZstd = new VpakFrameCodec() {
            private final ZstdFrameCodec delegate = new ZstdFrameCodec();

            @Override
            public int id() {
                return ZstdFrameCodec.ID;
            }

            @Override
            public String name() {
                return "zstd-native";
            }

            @Override
            public byte[] encodeFrame(byte[] src, int off, int len) {
                return delegate.encodeFrame(src, off, len);
            }

            @Override
            public int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected)
                    throws IOException {
                nativeCalls.incrementAndGet();
                return delegate.decodeFrame(frame, off, len, dst, dstOff, expected);
            }
        };
        try (VpakV3Archive archive = VpakV3Archive.open(zstd, List.of(nativeZstd))) {
            assertArrayEquals(expected(0, 10_000), archive.read("a.bin"));
            assertEquals(3, nativeCalls.get());
        }

        // v1-Archive bleiben Sache von VpakArchiver; v3 wird erkannt, v1 abgewiesen.
        Path other = work.resolve("v1.vpak");
        try (FileChannel ch = FileChannel.open(other, StandardOpenOption.CREATE, StandardOpenOption.WRITE)) {
            ch.write(ByteBuffer.wrap(new byte[]{'V', 'P', 'A', 'K', 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}));
        }
        assertFalse(VpakV3Archive.isV3(other));
        assertThrows(IOException.class, () -> VpakV3Archive.open(other));
        assertThrows(IOException.class, () -> VpakArchiver.open(zstd));
    }
}
