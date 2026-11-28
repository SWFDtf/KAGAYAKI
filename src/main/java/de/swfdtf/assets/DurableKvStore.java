package de.swfdtf.assets;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.zip.CRC32C;

/**
 * Eingebetteter, absturzsicherer Key-Value-Store in reinem Java ({@code #5622}).
 *
 * <p>Ersatz für H2-MVStore ohne neue Abhängigkeit, mit derselben für die Import-Datenbank relevanten Semantik:
 * atomare, dauerhafte Transaktionen über mehrere Schlüssel, Wiederherstellung nach Absturz ohne Teilzustände und
 * Kompaktierung. Format:</p>
 * <ul>
 *   <li>Header {@code KKV1} (4 Byte), danach Transaktionsdatensätze
 *       {@code [Magic KTX1][int Länge][Payload][int CRC32C(Payload)]}.</li>
 *   <li>Payload: {@code int opCount} und je Operation {@code byte op (1 = put, 2 = delete)}, Schlüssel
 *       (UTF-8, längenpräfixiert) und bei {@code put} der Wert (längenpräfixiert).</li>
 *   <li>Ein {@link Transaction#commit()} schreibt genau einen Datensatz und erzwingt ihn per
 *       {@link FileChannel#force(boolean)} auf das Medium — das ist der Commit-Punkt.</li>
 *   <li>Beim Öffnen werden Datensätze bis zum ersten unvollständigen oder CRC-ungültigen Datensatz eingespielt;
 *       der abgerissene Rest wird abgeschnitten. Eine halb geschriebene Transaktion ist damit vollständig
 *       unsichtbar.</li>
 *   <li>{@link #compact()} schreibt einen Snapshot in eine temporäre Datei, erzwingt ihn und ersetzt die
 *       Logdatei per {@code ATOMIC_MOVE}; ein Absturz währenddessen hinterlässt die alte oder die neue Datei.</li>
 * </ul>
 * <p>Alle öffentlichen Methoden sind thread-sicher (synchronisiert).</p>
 */
public final class DurableKvStore implements AutoCloseable {

    private static final int FILE_MAGIC = 0x4B4B5631;
    private static final int TX_MAGIC = 0x4B545831;
    private static final byte OP_PUT = 1;
    private static final byte OP_DELETE = 2;
    private static final long AUTO_COMPACT_MIN_BYTES = 1L << 20;

    private final Path file;
    private final TreeMap<String, byte[]> data = new TreeMap<>();
    private FileChannel channel;
    private long liveBytes;
    private long discardedTailBytes;

    private DurableKvStore(Path file) {
        this.file = file;
    }

    /**
     * Öffnet (oder erzeugt) einen Store und spielt das Log ein.
     *
     * @param file Pfad der Store-Datei (Elternordner werden angelegt)
     * @return geöffneter Store
     * @throws IOException bei Ein-/Ausgabefehlern oder fremdem Dateiformat
     */
    public static DurableKvStore open(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        Path absolute = file.toAbsolutePath();
        if (absolute.getParent() != null) {
            Files.createDirectories(absolute.getParent());
        }
        Files.deleteIfExists(tempFileOf(absolute));
        DurableKvStore store = new DurableKvStore(absolute);
        store.recover();
        return store;
    }

    private static Path tempFileOf(Path file) {
        return file.resolveSibling(file.getFileName().toString() + ".compact");
    }

    private void recover() throws IOException {
        channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.READ,
                StandardOpenOption.WRITE);
        long size = channel.size();
        if (size < 4) {
            channel.truncate(0);
            ByteBuffer header = ByteBuffer.allocate(4).putInt(FILE_MAGIC).flip();
            writeFully(header, 0);
            channel.force(true);
            discardedTailBytes = size;
            return;
        }
        ByteBuffer all = ByteBuffer.allocate(Math.toIntExact(size));
        while (all.hasRemaining() && channel.read(all, all.position()) >= 0) {
            // weiterlesen
        }
        all.flip();
        if (all.getInt() != FILE_MAGIC) {
            channel.close();
            throw new IOException("Keine KAGAYAKI-Store-Datei: " + file);
        }
        long valid = 4;
        while (all.remaining() >= 8) {
            if (all.getInt() != TX_MAGIC) {
                break;
            }
            int length = all.getInt();
            if (length < 4 || all.remaining() < (long) length + 4) {
                break;
            }
            byte[] payload = new byte[length];
            all.get(payload);
            int crc = all.getInt();
            if (crc != crc32c(payload)) {
                break;
            }
            Map<String, byte[]> ops = decodePayload(payload);
            if (ops == null) {
                break;
            }
            applyOps(ops);
            valid = all.position();
        }
        discardedTailBytes = size - valid;
        if (discardedTailBytes > 0) {
            channel.truncate(valid);
            channel.force(true);
        }
        liveBytes = estimateLiveBytes();
    }

    private static Map<String, byte[]> decodePayload(byte[] payload) {
        ByteBuffer buf = ByteBuffer.wrap(payload);
        try {
            int count = buf.getInt();
            if (count < 0) {
                return null;
            }
            Map<String, byte[]> ops = new LinkedHashMap<>();
            for (int i = 0; i < count; i++) {
                byte op = buf.get();
                String key = new String(readBytes(buf), StandardCharsets.UTF_8);
                if (op == OP_PUT) {
                    ops.put(key, readBytes(buf));
                } else if (op == OP_DELETE) {
                    ops.put(key, null);
                } else {
                    return null;
                }
            }
            return buf.hasRemaining() ? null : ops;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static byte[] readBytes(ByteBuffer buf) {
        int len = buf.getInt();
        if (len < 0 || len > buf.remaining()) {
            throw new IllegalStateException("Ungültige Länge");
        }
        byte[] out = new byte[len];
        buf.get(out);
        return out;
    }

    private void applyOps(Map<String, byte[]> ops) {
        for (Map.Entry<String, byte[]> op : ops.entrySet()) {
            if (op.getValue() == null) {
                data.remove(op.getKey());
            } else {
                data.put(op.getKey(), op.getValue());
            }
        }
    }

    /**
     * Liest einen Wert.
     *
     * @param key Schlüssel
     * @return Kopie des Werts, falls vorhanden
     */
    public synchronized Optional<byte[]> get(String key) {
        byte[] value = data.get(key);
        return value == null ? Optional.empty() : Optional.of(value.clone());
    }

    /**
     * Liefert alle Schlüssel in sortierter Reihenfolge.
     *
     * @return Schlüsselliste (Kopie)
     */
    public synchronized List<String> keys() {
        return List.copyOf(data.keySet());
    }

    /**
     * Liefert die Anzahl der Einträge.
     *
     * @return Anzahl
     */
    public synchronized int size() {
        return data.size();
    }

    /**
     * Startet eine neue Transaktion. Bis zum {@link Transaction#commit()} ist nichts sichtbar oder persistiert.
     *
     * @return Transaktion
     */
    public Transaction begin() {
        return new Transaction();
    }

    /**
     * Liefert die aktuelle Größe der Logdatei.
     *
     * @return Bytes
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public synchronized long logSizeBytes() throws IOException {
        ensureOpen();
        return channel.size();
    }

    /**
     * Liefert die Anzahl der beim Öffnen verworfenen Bytes eines abgerissenen Log-Endes.
     *
     * @return verworfene Bytes (0 nach sauberem Schließen)
     */
    public synchronized long discardedTailBytes() {
        return discardedTailBytes;
    }

    /**
     * Schreibt den aktuellen Zustand als einzigen Datensatz neu (atomarer Snapshot-Austausch).
     *
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public synchronized void compact() throws IOException {
        ensureOpen();
        Path tmp = tempFileOf(file);
        byte[] record = encodeRecord(new LinkedHashMap<>(data));
        try (FileChannel out = FileChannel.open(tmp, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            ByteBuffer buf = ByteBuffer.allocate(4 + record.length).putInt(FILE_MAGIC).put(record).flip();
            while (buf.hasRemaining()) {
                out.write(buf);
            }
            out.force(true);
        }
        channel.close();
        Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        channel = FileChannel.open(file, StandardOpenOption.READ, StandardOpenOption.WRITE);
        liveBytes = channel.size();
    }

    @Override
    public synchronized void close() throws IOException {
        if (channel != null && channel.isOpen()) {
            channel.force(true);
            channel.close();
        }
    }

    private synchronized void commit(Map<String, byte[]> ops) throws IOException {
        ensureOpen();
        if (ops.isEmpty()) {
            return;
        }
        byte[] record = encodeRecord(ops);
        long end = channel.size();
        try {
            writeFully(ByteBuffer.wrap(record), end);
            channel.force(false);
        } catch (IOException ex) {
            try {
                channel.truncate(end);
            } catch (IOException suppressed) {
                ex.addSuppressed(suppressed);
            }
            throw ex;
        }
        applyOps(ops);
        liveBytes = estimateLiveBytes();
        if (end + record.length > AUTO_COMPACT_MIN_BYTES && end + record.length > 4 * liveBytes) {
            compact();
        }
    }

    private void ensureOpen() throws IOException {
        if (channel == null || !channel.isOpen()) {
            throw new IOException("Store ist geschlossen: " + file);
        }
    }

    private void writeFully(ByteBuffer buf, long position) throws IOException {
        long pos = position;
        while (buf.hasRemaining()) {
            pos += channel.write(buf, pos);
        }
    }

    private long estimateLiveBytes() {
        long total = 16;
        for (Map.Entry<String, byte[]> entry : data.entrySet()) {
            total += 9L + entry.getKey().length() * 3L + entry.getValue().length;
        }
        return total;
    }

    private static byte[] encodeRecord(Map<String, byte[]> ops) {
        try {
            ByteArrayOutputStream payloadBytes = new ByteArrayOutputStream();
            DataOutputStream payload = new DataOutputStream(payloadBytes);
            payload.writeInt(ops.size());
            for (Map.Entry<String, byte[]> op : ops.entrySet()) {
                byte[] key = op.getKey().getBytes(StandardCharsets.UTF_8);
                payload.writeByte(op.getValue() == null ? OP_DELETE : OP_PUT);
                payload.writeInt(key.length);
                payload.write(key);
                if (op.getValue() != null) {
                    payload.writeInt(op.getValue().length);
                    payload.write(op.getValue());
                }
            }
            payload.flush();
            byte[] body = payloadBytes.toByteArray();
            ByteBuffer record = ByteBuffer.allocate(12 + body.length);
            record.putInt(TX_MAGIC).putInt(body.length).put(body).putInt(crc32c(body));
            return record.array();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static int crc32c(byte[] data) {
        CRC32C crc = new CRC32C();
        crc.update(data, 0, data.length);
        return (int) crc.getValue();
    }

    /**
     * Gepufferte Schreibtransaktion. Nicht thread-sicher; nach {@link #commit()} unbrauchbar.
     */
    public final class Transaction {

        private final Map<String, byte[]> ops = new LinkedHashMap<>();
        private boolean done;

        private Transaction() {
        }

        /**
         * Setzt einen Wert.
         *
         * @param key Schlüssel
         * @param value Wert (wird kopiert)
         * @return diese Transaktion
         */
        public Transaction put(String key, byte[] value) {
            checkActive();
            ops.remove(Objects.requireNonNull(key, "key"));
            ops.put(key, Objects.requireNonNull(value, "value").clone());
            return this;
        }

        /**
         * Löscht einen Wert.
         *
         * @param key Schlüssel
         * @return diese Transaktion
         */
        public Transaction delete(String key) {
            checkActive();
            ops.remove(Objects.requireNonNull(key, "key"));
            ops.put(key, null);
            return this;
        }

        /**
         * Liefert die Anzahl gepufferter Operationen.
         *
         * @return Anzahl
         */
        public int size() {
            return ops.size();
        }

        /**
         * Schreibt alle Operationen atomar und dauerhaft.
         *
         * @throws IOException bei Ein-/Ausgabefehlern (dann ist nichts sichtbar)
         */
        public void commit() throws IOException {
            checkActive();
            done = true;
            DurableKvStore.this.commit(ops);
        }

        /** Verwirft die Transaktion. */
        public void rollback() {
            done = true;
            ops.clear();
        }

        private void checkActive() {
            if (done) {
                throw new IllegalStateException("Transaktion bereits abgeschlossen");
            }
        }
    }
}
