package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(300)
class VpakMerkleTest {

    /** Deterministische Pseudozufallsbytes ohne 1-GB-Array im Heap. */
    private static final class Noise extends InputStream {
        private final SplittableRandom random = new SplittableRandom(2829);
        private long remaining;

        Noise(long size) {
            remaining = size;
        }

        @Override
        public int read() {
            if (remaining <= 0) {
                return -1;
            }
            remaining--;
            return random.nextInt(256);
        }

        @Override
        public int read(byte[] b, int off, int len) {
            if (remaining <= 0) {
                return -1;
            }
            int n = (int) Math.min(len, remaining);
            int i = 0;
            for (; i + 8 <= n; i += 8) {
                long v = random.nextLong();
                for (int k = 0; k < 8; k++) {
                    b[off + i + k] = (byte) (v >>> (8 * k));
                }
            }
            for (; i < n; i++) {
                b[off + i] = (byte) random.nextInt(256);
            }
            remaining -= n;
            return n;
        }
    }

    private static void flipByte(Path file, long offset) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "rw")) {
            raf.seek(offset);
            int b = raf.read();
            raf.seek(offset);
            raf.write(b ^ 0x01);
        }
    }

    private static long merkleHeader(Path sealed) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(sealed.toFile(), "r")) {
            raf.seek(4 + 4 + 4);
            long payload = raf.readLong();
            return Files.size(sealed) - payload;
        }
    }

    private static Path archive(Path dir, long size) throws IOException {
        Path vpak = dir.resolve("game.vpak");
        try (VpakV3Writer writer = new VpakV3Writer(vpak, new ZstdFrameCodec(), VpakV3Writer.DEFAULT_FRAME_SIZE)) {
            writer.addEntry("big.bin", new Noise(size));
        }
        return vpak;
    }

    @Test
    void singleByteManipulationInOneGibArchiveFailsWhenTheAffectedBlockIsRead(@TempDir Path dir) throws IOException {
        long size = 1L << 30;
        Path vpak = archive(dir, size);
        VpakMerkle.seal(vpak, vpak);
        assertTrue(Files.size(vpak) > size);
        long target = size / 2 + 12_345;
        // Dateiposition des Klartext-Bytes: Merkle-Kopf, v3-Kopf (20 B), je 128-KiB-Frame 16 B Rahmen (12 B davor).
        long frame = target / VpakV3Writer.DEFAULT_FRAME_SIZE;
        long payload = Files.size(vpak) - merkleHeader(vpak);
        long inPayload = 20 + frame * (VpakV3Writer.DEFAULT_FRAME_SIZE + 16) + 12
                + target % VpakV3Writer.DEFAULT_FRAME_SIZE;
        assertTrue(inPayload < payload);
        flipByte(vpak, merkleHeader(vpak) + inPayload);

        long start = System.nanoTime();
        try (VpakV3Archive archive = VpakV3Archive.open(vpak);
             VpakSeekableChannel channel = archive.openSeekable("big.bin")) {
            long afterOpen = archive.blocksVerified();
            assertTrue(afterOpen <= 8, "nur Inhaltsverzeichnis und Seek-Table: " + afterOpen);
            // Unbetroffene Bereiche bleiben lesbar; geprüft werden nur die gelesenen Blöcke.
            assertEquals(4096, channel.read(0, 4096).length);
            assertEquals(4096, channel.read(size - 4096, 4096).length);
            assertTrue(archive.blocksVerified() - afterOpen <= 6, "on-the-fly: " + archive.blocksVerified());
            System.out.printf("#2829 Blöcke nach open=%d, nach 2 Lesezugriffen=+%d, %d ms%n", afterOpen,
                    archive.blocksVerified() - afterOpen, (System.nanoTime() - start) / 1_000_000);
            assertThrows(VpakIntegrityException.class, () -> channel.read(target, 1));
        }
    }

    @Test
    void sealedArchiveReadsIdenticallyAndTamperedTreeIsRejected(@TempDir Path dir) throws IOException {
        Path vpak = archive(dir, 500_000);
        byte[] plain;
        try (VpakV3Archive archive = VpakV3Archive.open(vpak)) {
            plain = archive.read("big.bin");
            assertEquals(-1, archive.blocksVerified());
        }
        Path sealed = dir.resolve("sealed.vpak");
        byte[] root = VpakMerkle.seal(vpak, sealed);
        assertEquals(32, root.length);
        try (VpakV3Archive archive = VpakV3Archive.open(sealed)) {
            assertArrayEquals(plain, archive.read("big.bin"));
        }
        // Manipuliertes Blatt im Kopf.
        flipByte(sealed, 4 + 4 + 4 + 8 + 32 + 4 + 5);
        assertThrows(VpakIntegrityException.class, () -> VpakV3Archive.open(sealed).close());
    }
}
