package de.swfdtf.tools;

import de.swfdtf.core.Xxh3;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

/**
 * Delta-Patches ({@code .vpatch}) zwischen zwei {@code .vpak}-Versionen per FastCDC und bsdiff mit atomarem
 * Ziel-Rebuild ({@code #2827}).
 *
 * <p>Erzeugung: Beide Archive werden parallel mit {@link FastCdcChunker} in inhaltsdefinierte Chunks zerlegt
 * (XXH3-64 + Länge als Chunk-Schlüssel, SHA-256 über die ganze Datei). Neue Chunks, die im alten Archiv vorkommen,
 * werden zu {@code COPY}-Bereichen zusammengefasst; zusammenhängende unbekannte Bereiche werden per {@link BsDiff}
 * gegen den alten Bereich zwischen den benachbarten Treffern kodiert (oder als Deflate-{@code INSERT}, falls
 * kleiner). Anwendung: Der Zielinhalt wird in eine temporäre Datei im Zielverzeichnis geschrieben, dabei per
 * SHA-256 gegen den im Patch hinterlegten Hash geprüft und erst dann per {@code ATOMIC_MOVE} an die Zielstelle
 * verschoben — bei jedem Fehler bleibt das Ziel unverändert.</p>
 *
 * <pre>
 * "VPATCH01" · u64 oldSize · sha256(old) · u64 newSize · sha256(new) · u32 opCount · ops
 * COPY   = u8 1 · u64 oldOffset · u64 length
 * INSERT = u8 2 · u64 length · u32 storedLength · deflate(bytes)
 * BSDIFF = u8 3 · u64 oldOffset · u32 oldLength · u32 newLength · u32 patchLength · KBSDIFF1-Delta
 * </pre>
 */
public final class VpakDeltaPatcher {

    /** Magic des Patch-Formats. */
    public static final String MAGIC = "VPATCH01";

    private static final int OP_COPY = 1;
    private static final int OP_INSERT = 2;
    private static final int OP_BSDIFF = 3;
    private static final int MAX_LITERAL = 32 << 20;
    private static final int IO_BUFFER = 4 << 20;
    private static final int PROGRESS_STEP = 64 << 10;

    /**
     * Statistik einer Patch-Erzeugung.
     *
     * @param patchSize      Größe der {@code .vpatch}-Datei
     * @param oldChunks      Chunks im alten Archiv
     * @param newChunks      Chunks im neuen Archiv
     * @param copiedBytes    aus dem alten Archiv übernommene Bytes
     * @param literalBytes   per bsdiff/INSERT kodierte neue Bytes
     * @param copyOps        Anzahl {@code COPY}-Operationen
     * @param bsdiffOps      Anzahl {@code BSDIFF}-Operationen
     * @param insertOps      Anzahl {@code INSERT}-Operationen
     */
    public record PatchStats(
            long patchSize,
            int oldChunks,
            int newChunks,
            long copiedBytes,
            long literalBytes,
            int copyOps,
            int bsdiffOps,
            int insertOps
    ) {
    }

    private record ChunkIndex(long size, long[] offsets, int[] lengths, long[] keys, byte[] sha256) {
    }

    private VpakDeltaPatcher() {
    }

    /**
     * Erzeugt einen Patch von {@code oldFile} nach {@code newFile}.
     *
     * @param oldFile   alte Archivversion
     * @param newFile   neue Archivversion
     * @param patchFile Zieldatei des Patches (wird atomar geschrieben)
     * @param chunker   Chunker (z. B. {@link FastCdcChunker#forArchives()})
     * @return Statistik
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static PatchStats createPatch(Path oldFile, Path newFile, Path patchFile, FastCdcChunker chunker)
            throws IOException {
        CompletableFuture<ChunkIndex> oldFuture = CompletableFuture.supplyAsync(() -> index(oldFile, chunker));
        ChunkIndex newIndex = index(newFile, chunker);
        ChunkIndex oldIndex;
        try {
            oldIndex = oldFuture.join();
        } catch (CompletionException ex) {
            throw ex.getCause() instanceof IOException io ? io : new IOException(ex.getCause());
        }
        Map<Long, Long> oldByKey = new HashMap<>(oldIndex.keys().length * 2);
        for (int i = oldIndex.keys().length - 1; i >= 0; i--) {
            oldByKey.put(oldIndex.keys()[i], oldIndex.offsets()[i]);
        }

        ByteArrayOutputStream opsBytes = new ByteArrayOutputStream();
        DataOutputStream ops = new DataOutputStream(opsBytes);
        int[] counts = new int[4];
        long copied = 0;
        long literal = 0;
        try (FileChannel oldChannel = FileChannel.open(oldFile, StandardOpenOption.READ);
             FileChannel newChannel = FileChannel.open(newFile, StandardOpenOption.READ)) {
            long copyOld = -1;
            long copyLen = 0;
            long lastCopyEnd = 0;
            long litStart = -1;
            long litEnd = -1;
            for (int i = 0; i <= newIndex.keys().length; i++) {
                boolean end = i == newIndex.keys().length;
                Long match = end ? null : oldByKey.get(newIndex.keys()[i]);
                if (!end && match == null) {
                    if (copyLen > 0) {
                        writeCopy(ops, copyOld, copyLen, counts);
                        lastCopyEnd = copyOld + copyLen;
                        copyLen = 0;
                    }
                    if (litStart < 0) {
                        litStart = newIndex.offsets()[i];
                    }
                    litEnd = newIndex.offsets()[i] + newIndex.lengths()[i];
                    if (litEnd - litStart >= MAX_LITERAL) {
                        literal += litEnd - litStart;
                        writeLiteral(ops, oldChannel, newChannel, litStart, litEnd, lastCopyEnd, -1, counts);
                        lastCopyEnd = Math.min(oldIndex.size(), lastCopyEnd + (litEnd - litStart));
                        litStart = -1;
                    }
                    continue;
                }
                if (litStart >= 0) {
                    long nextOld = end ? oldIndex.size() : match;
                    literal += litEnd - litStart;
                    writeLiteral(ops, oldChannel, newChannel, litStart, litEnd, lastCopyEnd, nextOld, counts);
                    litStart = -1;
                }
                if (end) {
                    break;
                }
                int len = newIndex.lengths()[i];
                copied += len;
                if (copyLen > 0 && copyOld + copyLen == match) {
                    copyLen += len;
                } else {
                    if (copyLen > 0) {
                        writeCopy(ops, copyOld, copyLen, counts);
                        lastCopyEnd = copyOld + copyLen;
                    }
                    copyOld = match;
                    copyLen = len;
                }
            }
            if (copyLen > 0) {
                writeCopy(ops, copyOld, copyLen, counts);
            }
        }

        Path tmp = Files.createTempFile(patchFile.toAbsolutePath().getParent(), "vpatch", ".part");
        try {
            try (OutputStream raw = Files.newOutputStream(tmp); DataOutputStream out = new DataOutputStream(raw)) {
                out.write(MAGIC.getBytes(StandardCharsets.US_ASCII));
                out.writeLong(oldIndex.size());
                out.write(oldIndex.sha256());
                out.writeLong(newIndex.size());
                out.write(newIndex.sha256());
                out.writeInt(counts[OP_COPY] + counts[OP_INSERT] + counts[OP_BSDIFF]);
                opsBytes.writeTo(out);
            }
            Files.move(tmp, patchFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(tmp);
        }
        return new PatchStats(Files.size(patchFile), oldIndex.keys().length, newIndex.keys().length, copied,
                literal, counts[OP_COPY], counts[OP_BSDIFF], counts[OP_INSERT]);
    }

    /**
     * Wendet einen Patch an und ersetzt {@code target} atomar durch das bit-identische neue Archiv.
     *
     * <p>{@code target} darf gleich {@code oldFile} sein (In-place-Update).</p>
     *
     * @param oldFile   alte Archivversion (wird per Größe und SHA-256 geprüft)
     * @param patchFile Patch
     * @param target    Zielpfad
     * @return SHA-256 des geschriebenen Ziels (gleich dem im Patch hinterlegten Hash)
     * @throws IOException wenn Quelle oder Patch nicht passen oder das Ergebnis nicht verifiziert werden kann;
     *                     das Ziel bleibt dann unverändert
     */
    public static byte[] applyPatch(Path oldFile, Path patchFile, Path target) throws IOException {
        return applyPatch(oldFile, patchFile, target, written -> { });
    }

    /** Wie oben; {@code progress} erhält je 64 KiB die geschriebenen Zielbytes ({@code #2830}). */
    static byte[] applyPatch(Path oldFile, Path patchFile, Path target, java.util.function.LongConsumer progress)
            throws IOException {
        Path dir = target.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        Path tmp = Files.createTempFile(dir, target.getFileName().toString(), ".part");
        boolean moved = false;
        try (DataInputStream patch = new DataInputStream(
                new java.io.BufferedInputStream(Files.newInputStream(patchFile), 1 << 16))) {
            byte[] magic = new byte[MAGIC.length()];
            patch.readFully(magic);
            if (!MAGIC.equals(new String(magic, StandardCharsets.US_ASCII))) {
                throw new IOException("Keine .vpatch-Datei: " + patchFile);
            }
            long oldSize = patch.readLong();
            byte[] oldSha = patch.readNBytes(32);
            long newSize = patch.readLong();
            byte[] newSha = patch.readNBytes(32);
            int opCount = patch.readInt();
            if (Files.size(oldFile) != oldSize || !Arrays.equals(sha256(oldFile), oldSha)) {
                throw new IOException("Quellarchiv passt nicht zum Patch (Größe/SHA-256): " + oldFile);
            }
            MessageDigest digest = sha256Digest();
            long written = 0;
            try (FileChannel oldChannel = FileChannel.open(oldFile, StandardOpenOption.READ);
                 FileChannel out = FileChannel.open(tmp, StandardOpenOption.WRITE,
                         StandardOpenOption.TRUNCATE_EXISTING)) {
                ByteBuffer buffer = ByteBuffer.allocate(IO_BUFFER);
                for (int op = 0; op < opCount; op++) {
                    int type = patch.readUnsignedByte();
                    byte[] produced = null;
                    if (type == OP_COPY) {
                        long from = patch.readLong();
                        long len = patch.readLong();
                        if (from < 0 || len < 0 || from + len > oldSize) {
                            throw new IOException("COPY außerhalb des Quellarchivs");
                        }
                        long done = 0;
                        while (done < len) {
                            buffer.clear().limit((int) Math.min(PROGRESS_STEP, len - done));
                            readFully(oldChannel, buffer, from + done);
                            buffer.flip();
                            digest.update(buffer.array(), 0, buffer.limit());
                            writeFully(out, buffer);
                            done += buffer.limit();
                            progress.accept(written + done);
                        }
                        written += len;
                    } else if (type == OP_INSERT) {
                        long len = patch.readLong();
                        int stored = patch.readInt();
                        produced = inflate(patch.readNBytes(stored), len);
                    } else if (type == OP_BSDIFF) {
                        long from = patch.readLong();
                        int oldLen = patch.readInt();
                        int newLen = patch.readInt();
                        int patchLen = patch.readInt();
                        if (from < 0 || oldLen < 0 || from + oldLen > oldSize) {
                            throw new IOException("BSDIFF-Quelle außerhalb des Quellarchivs");
                        }
                        ByteBuffer oldRegion = ByteBuffer.allocate(oldLen);
                        readFully(oldChannel, oldRegion, from);
                        produced = BsDiff.patch(oldRegion.array(), patch.readNBytes(patchLen));
                        if (produced.length != newLen) {
                            throw new IOException("BSDIFF-Ergebnis hat falsche Länge");
                        }
                    } else {
                        throw new IOException("Unbekannte .vpatch-Operation " + type);
                    }
                    if (produced != null) {
                        digest.update(produced);
                        for (int at = 0; at < produced.length; at += PROGRESS_STEP) {
                            int step = Math.min(PROGRESS_STEP, produced.length - at);
                            writeFully(out, ByteBuffer.wrap(produced, at, step));
                            written += step;
                            progress.accept(written);
                        }
                    }
                }
                if (patch.read() != -1) {
                    throw new IOException("Überzählige Daten am Ende des Patches");
                }
                out.force(true);
            }
            byte[] actual = digest.digest();
            if (written != newSize || !Arrays.equals(actual, newSha)) {
                throw new IOException("Ziel-Verifikation fehlgeschlagen (SHA-256/Größe) — Ziel unverändert");
            }
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            moved = true;
            return actual;
        } finally {
            if (!moved) {
                Files.deleteIfExists(tmp);
            }
        }
    }

    /**
     * Berechnet SHA-256 einer Datei.
     *
     * @param file Datei
     * @return 32-Byte-Hash
     * @throws IOException bei Lesefehlern
     */
    public static byte[] sha256(Path file) throws IOException {
        MessageDigest digest = sha256Digest();
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[IO_BUFFER];
            int n;
            while ((n = in.read(buffer)) > 0) {
                digest.update(buffer, 0, n);
            }
        }
        return digest.digest();
    }

    // ------------------------------------------------------------------------------------------------------------

    private static ChunkIndex index(Path file, FastCdcChunker chunker) {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            MessageDigest digest = sha256Digest();
            List<long[]> rows = new ArrayList<>();
            long size = chunker.chunk(channel, (offset, data, off, len) -> {
                digest.update(data, off, len);
                long key = Xxh3.hash64(data, off, len, 0L) ^ (len * 0x9E3779B97F4A7C15L);
                rows.add(new long[]{offset, len, key});
            });
            long[] offsets = new long[rows.size()];
            int[] lengths = new int[rows.size()];
            long[] keys = new long[rows.size()];
            for (int i = 0; i < rows.size(); i++) {
                offsets[i] = rows.get(i)[0];
                lengths[i] = (int) rows.get(i)[1];
                keys[i] = rows.get(i)[2];
            }
            return new ChunkIndex(size, offsets, lengths, keys, digest.digest());
        } catch (IOException ex) {
            throw new CompletionException(ex);
        }
    }

    private static void writeCopy(DataOutputStream ops, long from, long len, int[] counts) throws IOException {
        ops.writeByte(OP_COPY);
        ops.writeLong(from);
        ops.writeLong(len);
        counts[OP_COPY]++;
    }

    private static void writeLiteral(DataOutputStream ops, FileChannel oldChannel, FileChannel newChannel,
                                     long start, long end, long oldFrom, long oldTo, int[] counts)
            throws IOException {
        int len = (int) (end - start);
        ByteBuffer fresh = ByteBuffer.allocate(len);
        readFully(newChannel, fresh, start);
        byte[] data = fresh.array();
        byte[] inserted = deflate(data);

        long oldSize = oldChannel.size();
        long from = Math.min(oldFrom, oldSize);
        long to = oldTo > from ? oldTo : from + len + 256 * 1024L;
        to = Math.min(Math.min(to, oldSize), from + Math.max(len * 2L, 1 << 20));
        byte[] bsdiff = null;
        int oldLen = (int) Math.max(0, to - from);
        if (oldLen > 0) {
            ByteBuffer oldRegion = ByteBuffer.allocate(oldLen);
            readFully(oldChannel, oldRegion, from);
            bsdiff = BsDiff.diff(oldRegion.array(), data);
        }
        if (bsdiff != null && bsdiff.length < inserted.length) {
            ops.writeByte(OP_BSDIFF);
            ops.writeLong(from);
            ops.writeInt(oldLen);
            ops.writeInt(len);
            ops.writeInt(bsdiff.length);
            ops.write(bsdiff);
            counts[OP_BSDIFF]++;
        } else {
            ops.writeByte(OP_INSERT);
            ops.writeLong(len);
            ops.writeInt(inserted.length);
            ops.write(inserted);
            counts[OP_INSERT]++;
        }
    }

    private static byte[] deflate(byte[] data) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(data);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(64, data.length / 2));
            byte[] buf = new byte[64 * 1024];
            while (!deflater.finished()) {
                out.write(buf, 0, deflater.deflate(buf));
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private static byte[] inflate(byte[] stored, long expected) throws IOException {
        if (expected < 0 || expected > Integer.MAX_VALUE - 8) {
            throw new IOException("Ungültige INSERT-Länge");
        }
        try (InputStream in = new InflaterInputStream(new java.io.ByteArrayInputStream(stored), new Inflater())) {
            byte[] out = in.readNBytes((int) expected);
            if (out.length != expected || in.read() != -1) {
                throw new IOException("INSERT-Block hat falsche Länge");
            }
            return out;
        }
    }

    private static MessageDigest sha256Digest() {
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
                throw new java.io.EOFException("Unerwartetes Dateiende bei " + pos);
            }
            pos += n;
        }
    }

    private static void writeFully(FileChannel channel, ByteBuffer buffer) throws IOException {
        while (buffer.hasRemaining()) {
            channel.write(buffer);
        }
    }
}
