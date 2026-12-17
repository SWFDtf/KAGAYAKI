package de.swfdtf.tools;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.NonWritableChannelException;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * SHA-256-Merkle-Tree über 64-KiB-Blöcke im Kopf eines {@code .vpak} mit Prüfung beim Lesen ({@code #2829}).
 *
 * <pre>
 * "VPAK" · u32 version = 4 · u32 blockSize · u64 payloadLength · root[32] · u32 leafCount · leaf[32]*leafCount
 * payload = unverändertes .vpak v3
 * </pre>
 * <p>Blatt = SHA-256(0x00 ‖ Block), Knoten = SHA-256(0x01 ‖ links ‖ rechts); ein einzelner Knoten ohne Partner wird
 * unverändert hochgereicht. Beim Öffnen wird nur der Kopf geprüft (Blätter gegen die Wurzel). Nutzdaten-Blöcke
 * werden erst beim Lesen gehasht; geliefert wird ausschließlich aus dem geprüften Puffer. Die Wurzel selbst schützt
 * nur gegen Beschädigung; gegen Angreifer muss sie signiert oder extern bekannt sein (Überladung mit
 * {@code expectedRoot}). {@link VpakV3Archive#open(Path)} erkennt das Format selbst.</p>
 */
public final class VpakMerkle {

    /** Formatversion versiegelter Container. */
    public static final int FORMAT_VERSION = 4;

    /** Blockgröße des Merkle-Baums. */
    public static final int BLOCK_SIZE = 64 * 1024;

    private static final int HASH = 32;
    private static final int FIXED_HEADER = 4 + 4 + 4 + 8 + HASH + 4;

    private VpakMerkle() {
    }

    /**
     * Versiegelt ein {@code .vpak} v3 mit einem Merkle-Baum.
     *
     * @param input  Archiv im Format v3
     * @param output Zieldatei (wird atomar ersetzt, darf gleich {@code input} sein)
     * @return Wurzel-Hash
     * @throws IOException wenn die Quelle kein v3-Archiv ist oder beim Schreiben
     */
    public static byte[] seal(Path input, Path output) throws IOException {
        if (!VpakV3Archive.isV3(input)) {
            throw new IOException("Nur .vpak v3 kann versiegelt werden: " + input);
        }
        Path tmp = Files.createTempFile(output.toAbsolutePath().getParent(), "merkle", ".part");
        try (FileChannel in = FileChannel.open(input, StandardOpenOption.READ);
             FileChannel out = FileChannel.open(tmp, StandardOpenOption.WRITE)) {
            long length = in.size();
            int count = Math.toIntExact((length + BLOCK_SIZE - 1) / BLOCK_SIZE);
            byte[] leaves = new byte[Math.multiplyExact(count, HASH)];
            long headerSize = FIXED_HEADER + (long) leaves.length;
            ByteBuffer block = ByteBuffer.allocate(BLOCK_SIZE);
            MessageDigest digest = sha256();
            for (int i = 0; i < count; i++) {
                long offset = (long) i * BLOCK_SIZE;
                block.clear().limit((int) Math.min(BLOCK_SIZE, length - offset));
                readFully(in, block, offset);
                System.arraycopy(leaf(digest, block.array(), block.limit()), 0, leaves, i * HASH, HASH);
                block.flip();
                writeFully(out, block, headerSize + offset);
            }
            byte[] root = root(leaves);
            ByteBuffer header = ByteBuffer.allocate(Math.toIntExact(headerSize));
            header.put(VpakArchiver.MAGIC.getBytes(StandardCharsets.US_ASCII)).putInt(FORMAT_VERSION)
                    .putInt(BLOCK_SIZE).putLong(length).put(root).putInt(count).put(leaves);
            writeFully(out, header.flip(), 0);
            out.force(true);
            move(tmp, output);
            return root;
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    /**
     * Liefert für versiegelte Archive eine prüfende Sicht auf die Nutzdaten, sonst den Kanal selbst.
     *
     * @param channel      Kanal der Archivdatei
     * @param expectedRoot erwartete Wurzel oder {@code null}
     * @return Kanal, der wie ein unversiegeltes Archiv gelesen wird
     * @throws IOException bei beschädigtem Kopf ({@link VpakIntegrityException}) oder Lesefehlern
     */
    static FileChannel unwrap(FileChannel channel, byte[] expectedRoot) throws IOException {
        long size = channel.size();
        ByteBuffer head = ByteBuffer.allocate(8);
        if (size >= 8) {
            readFully(channel, head, 0);
        }
        byte[] magic = VpakArchiver.MAGIC.getBytes(StandardCharsets.US_ASCII);
        boolean sealed = size >= 8 && head.getInt(4) == FORMAT_VERSION
                && java.util.Arrays.equals(head.array(), 0, 4, magic, 0, 4);
        if (!sealed) {
            if (expectedRoot != null) {
                throw new VpakIntegrityException("Archiv ist nicht versiegelt, Wurzel aber erwartet");
            }
            return channel;
        }
        if (size < FIXED_HEADER) {
            throw new VpakIntegrityException("Merkle-Kopf abgeschnitten");
        }
        ByteBuffer fixed = ByteBuffer.allocate(FIXED_HEADER);
        readFully(channel, fixed, 0);
        fixed.position(8);
        int blockSize = fixed.getInt();
        long length = fixed.getLong();
        byte[] root = new byte[HASH];
        fixed.get(root);
        int count = fixed.getInt();
        if (blockSize != BLOCK_SIZE || length <= 0 || length > size || count != (length + BLOCK_SIZE - 1) / BLOCK_SIZE
                || size != FIXED_HEADER + (long) count * HASH + length) {
            throw new VpakIntegrityException("Merkle-Kopf passt nicht zur Dateigröße");
        }
        ByteBuffer leaves = ByteBuffer.allocate(count * HASH);
        readFully(channel, leaves, FIXED_HEADER);
        if (!MessageDigest.isEqual(root(leaves.array()), root)
                || expectedRoot != null && !MessageDigest.isEqual(expectedRoot, root)) {
            throw new VpakIntegrityException("Merkle-Wurzel stimmt nicht");
        }
        return new VerifiedChannel(channel, FIXED_HEADER + (long) count * HASH, length, leaves.array());
    }

    private static byte[] leaf(MessageDigest digest, byte[] data, int length) {
        digest.reset();
        digest.update((byte) 0);
        digest.update(data, 0, length);
        return digest.digest();
    }

    private static byte[] root(byte[] leaves) {
        MessageDigest digest = sha256();
        byte[] level = leaves.clone();
        int nodes = level.length / HASH;
        while (nodes > 1) {
            int next = 0;
            for (int i = 0; i < nodes; i += 2) {
                if (i + 1 < nodes) {
                    digest.update((byte) 1);
                    digest.update(level, i * HASH, 2 * HASH);
                    System.arraycopy(digest.digest(), 0, level, next * HASH, HASH);
                } else {
                    System.arraycopy(level, i * HASH, level, next * HASH, HASH);
                }
                next++;
            }
            nodes = next;
        }
        return java.util.Arrays.copyOf(level, HASH);
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", ex);
        }
    }

    private static void readFully(FileChannel channel, ByteBuffer buffer, long position) throws IOException {
        long pos = position;
        while (buffer.hasRemaining()) {
            int n = channel.read(buffer, pos);
            if (n < 0) {
                throw new EOFException("Unerwartetes Dateiende bei " + pos);
            }
            pos += n;
        }
    }

    private static void writeFully(FileChannel channel, ByteBuffer buffer, long position) throws IOException {
        long pos = position;
        while (buffer.hasRemaining()) {
            pos += channel.write(buffer, pos);
        }
    }

    private static void move(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Nur-Lese-Sicht auf die Nutzdaten; jeder vom Datenträger geladene Block wird gegen sein Blatt geprüft. */
    static final class VerifiedChannel extends FileChannel {

        private final FileChannel file;
        private final long base;
        private final long length;
        private final byte[] leaves;
        private final MessageDigest digest = sha256();
        private final byte[] cache = new byte[BLOCK_SIZE];
        private int cached = -1;
        private long position;
        private long blocksVerified;

        private VerifiedChannel(FileChannel file, long base, long length, byte[] leaves) {
            this.file = file;
            this.base = base;
            this.length = length;
            this.leaves = leaves;
        }

        /** @return Anzahl der bisher gehashten Nutzdaten-Blöcke */
        synchronized long blocksVerified() {
            return blocksVerified;
        }

        private void load(int block) throws IOException {
            if (block == cached) {
                return;
            }
            cached = -1;
            long offset = (long) block * BLOCK_SIZE;
            int size = (int) Math.min(BLOCK_SIZE, length - offset);
            readFully(file, ByteBuffer.wrap(cache, 0, size), base + offset);
            blocksVerified++;
            byte[] actual = leaf(digest, cache, size);
            if (!java.util.Arrays.equals(actual, 0, HASH, leaves, block * HASH, (block + 1) * HASH)) {
                throw new VpakIntegrityException("Block " + block + " (Offset " + offset + ") manipuliert");
            }
            cached = block;
        }

        @Override
        public synchronized int read(ByteBuffer dst, long at) throws IOException {
            if (at >= length) {
                return -1;
            }
            int total = 0;
            long pos = at;
            while (dst.hasRemaining() && pos < length) {
                load((int) (pos / BLOCK_SIZE));
                int inBlock = (int) (pos % BLOCK_SIZE);
                int n = (int) Math.min(Math.min(BLOCK_SIZE - inBlock, length - pos), dst.remaining());
                dst.put(cache, inBlock, n);
                pos += n;
                total += n;
            }
            return total;
        }

        @Override
        public synchronized int read(ByteBuffer dst) throws IOException {
            int n = read(dst, position);
            position += Math.max(0, n);
            return n;
        }

        @Override
        public long read(ByteBuffer[] dsts, int offset, int count) throws IOException {
            long total = 0;
            for (int i = offset; i < offset + count; i++) {
                int n = read(dsts[i]);
                if (n < 0) {
                    return total == 0 ? -1 : total;
                }
                total += n;
            }
            return total;
        }

        @Override
        public long size() {
            return length;
        }

        @Override
        public synchronized long position() {
            return position;
        }

        @Override
        public synchronized FileChannel position(long newPosition) {
            position = newPosition;
            return this;
        }

        @Override
        protected void implCloseChannel() throws IOException {
            file.close();
        }

        @Override
        public int write(ByteBuffer src) {
            throw new NonWritableChannelException();
        }

        @Override
        public long write(ByteBuffer[] srcs, int offset, int count) {
            throw new NonWritableChannelException();
        }

        @Override
        public int write(ByteBuffer src, long at) {
            throw new NonWritableChannelException();
        }

        @Override
        public FileChannel truncate(long size) {
            throw new NonWritableChannelException();
        }

        @Override
        public void force(boolean metaData) {
            // nur lesend
        }

        @Override
        public long transferTo(long at, long count, WritableByteChannel target) {
            throw new UnsupportedOperationException("transferTo umginge die Prüfung");
        }

        @Override
        public long transferFrom(ReadableByteChannel src, long at, long count) {
            throw new NonWritableChannelException();
        }

        @Override
        public MappedByteBuffer map(MapMode mode, long at, long size) {
            throw new UnsupportedOperationException("Mapping umginge die Prüfung");
        }

        @Override
        public FileLock lock(long at, long size, boolean shared) {
            throw new UnsupportedOperationException("Keine Sperren auf der Nutzdaten-Sicht");
        }

        @Override
        public FileLock tryLock(long at, long size, boolean shared) {
            throw new UnsupportedOperationException("Keine Sperren auf der Nutzdaten-Sicht");
        }
    }
}
