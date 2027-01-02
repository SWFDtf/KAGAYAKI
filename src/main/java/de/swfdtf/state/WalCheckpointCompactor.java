package de.swfdtf.state;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Key-value journal whose write-ahead log is folded into a base file at a fixed size ({@code #2302}).
 *
 * <p>The base file is written beside the old one and moved into place before the log is truncated, so a crash
 * at any point leaves base plus log complete. Methods are synchronized; call {@link #put} from a save thread.</p>
 */
public final class WalCheckpointCompactor implements AutoCloseable {

    private final Path base;
    private final Path wal;
    private final long maxWalBytes;
    private final WriteAheadSaveLog log;
    private final Map<String, byte[]> state = new LinkedHashMap<>();

    private WalCheckpointCompactor(Path base, Path wal, long maxWalBytes, WriteAheadSaveLog log) {
        this.base = base;
        this.wal = wal;
        this.maxWalBytes = maxWalBytes;
        this.log = log;
    }

    /**
     * Opens and recovers the journal.
     *
     * @param base        base segment file
     * @param wal         log file
     * @param maxWalBytes log size that triggers a checkpoint
     * @return journal
     * @throws IOException on file errors
     */
    public static WalCheckpointCompactor open(Path base, Path wal, long maxWalBytes) throws IOException {
        WalCheckpointCompactor journal =
                new WalCheckpointCompactor(base, wal, maxWalBytes, WriteAheadSaveLog.open(wal, false));
        try {
            if (Files.exists(base)) {
                ByteBuffer in = ByteBuffer.wrap(Files.readAllBytes(base));
                while (in.hasRemaining()) {
                    int length = in.remaining() < 4 ? -1 : in.getInt();
                    if (length < 4 || length > in.remaining()) {
                        throw new IOException("corrupt base segment " + base);
                    }
                    byte[] record = new byte[length];
                    in.get(record);
                    journal.apply(record);
                }
            }
            journal.log.replay().forEach(journal::apply);
        } catch (IOException e) {
            journal.close();
            throw e;
        } catch (RuntimeException e) {
            journal.close();
            throw new IOException("corrupt journal " + base, e);
        }
        return journal;
    }

    /**
     * Stores a value.
     *
     * @param key   key
     * @param value value
     * @throws IOException on write errors
     */
    public synchronized void put(String key, byte[] value) throws IOException {
        byte[] record = record(key, value);
        log.append(record);
        apply(record);
        if (Files.size(wal) >= maxWalBytes) {
            checkpoint();
        }
    }

    /**
     * Writes the base file and truncates the log.
     *
     * @throws IOException on write errors
     */
    public synchronized void checkpoint() throws IOException {
        List<byte[]> records = new ArrayList<>();
        int size = 0;
        for (Map.Entry<String, byte[]> entry : state.entrySet()) {
            byte[] record = record(entry.getKey(), entry.getValue());
            records.add(record);
            size += 4 + record.length;
        }
        ByteBuffer out = ByteBuffer.allocate(size);
        records.forEach(record -> out.putInt(record.length).put(record));
        out.flip();
        Path temp = base.resolveSibling(base.getFileName() + ".tmp");
        try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            while (out.hasRemaining()) {
                channel.write(out);
            }
            channel.force(true);
        }
        Files.move(temp, base, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        syncDirectory(base.toAbsolutePath().getParent());
        log.checkpointCompleted();
    }

    /**
     * Reads a value.
     *
     * @param key key
     * @return value, or {@code null}
     */
    public synchronized byte[] get(String key) {
        byte[] value = state.get(key);
        return value == null ? null : value.clone();
    }

    @Override
    public synchronized void close() throws IOException {
        log.close();
    }

    /** Makes the rename durable before the log is truncated. */
    private static void syncDirectory(Path directory) {
        try (FileChannel channel = FileChannel.open(directory, StandardOpenOption.READ)) {
            channel.force(true);
        } catch (IOException unsupported) {
            // Windows cannot open a directory; NTFS journals the rename itself.
        }
    }

    private void apply(byte[] record) {
        int keyLength = record.length < 4 ? -1 : ByteBuffer.wrap(record).getInt();
        if (keyLength < 0 || keyLength > record.length - 4) {
            throw new IllegalArgumentException("corrupt journal record");
        }
        state.put(new String(record, 4, keyLength, StandardCharsets.UTF_8),
                Arrays.copyOfRange(record, 4 + keyLength, record.length));
    }

    private static byte[] record(String key, byte[] value) {
        byte[] name = key.getBytes(StandardCharsets.UTF_8);
        return ByteBuffer.allocate(4 + name.length + value.length).putInt(name.length).put(name).put(value).array();
    }
}
