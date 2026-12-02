package de.swfdtf.state;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.zip.CRC32C;

/**
 * Append-Only-Journal für State-Transaktionen vor der Checkpoint-Materialisierung ({@code #2248}).
 *
 * <p>Datei: {@code "KWAL" | Version 1 | Record*}; Record: {@code int Länge | int CRC32C(Länge ‖ Nutzlast) |
 * Nutzlast} (Big Endian). {@link CRC32C} nutzt die Hardware-Intrinsics der JVM (SSE4.2 / ARMv8-CRC). Jeder Record
 * wird mit einem einzigen {@code write} angehängt und optional per {@code force} synchronisiert.</p>
 *
 * <p>{@link #open(Path, boolean)} führt die Wiederherstellung aus: Records werden bis zum ersten unvollständigen
 * oder prüfsummenfalschen Record übernommen, der abgerissene Rest (z. B. nach Prozess-Kill mitten im Schreiben)
 * wird abgeschnitten. {@link #replay()} liefert die wiederhergestellten Transaktionen in Schreibreihenfolge.</p>
 */
public final class WriteAheadSaveLog implements AutoCloseable {

    /** Maximale Nutzlast eines Records (Schutz vor Müll-Längen). */
    public static final int MAX_RECORD_BYTES = 64 * 1024 * 1024;

    /** Länge des Dateiheaders. */
    public static final int FILE_HEADER_LENGTH = 5;

    /** Länge des Record-Headers (Länge + CRC32C). */
    public static final int RECORD_HEADER_LENGTH = 8;

    private static final byte[] MAGIC = {'K', 'W', 'A', 'L'};
    private static final byte VERSION = 1;

    /**
     * Ergebnis der Wiederherstellung beim Öffnen.
     *
     * @param recoveredRecords übernommene Records
     * @param truncatedBytes   abgeschnittene Bytes eines abgerissenen Endes
     */
    public record Recovery(int recoveredRecords, long truncatedBytes) {
    }

    private final FileChannel channel;
    private final boolean syncEachRecord;
    private final List<byte[]> recovered;
    private final Recovery recovery;
    private long appendedSinceOpen;

    private WriteAheadSaveLog(FileChannel channel, boolean syncEachRecord, List<byte[]> recovered,
                              Recovery recovery) {
        this.channel = channel;
        this.syncEachRecord = syncEachRecord;
        this.recovered = recovered;
        this.recovery = recovery;
    }

    /**
     * Öffnet (oder erzeugt) das Journal und stellt es wieder her.
     *
     * @param file           Journal-Datei
     * @param syncEachRecord {@code true}: {@code force} nach jedem Record (Dauerhaftigkeit gegen Stromausfall)
     * @return geöffnetes Journal
     * @throws IOException bei Ein-/Ausgabefehlern oder fremdem Dateiformat
     */
    public static WriteAheadSaveLog open(Path file, boolean syncEachRecord) throws IOException {
        FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.READ,
                StandardOpenOption.WRITE);
        try {
            long size = channel.size();
            if (size < FILE_HEADER_LENGTH) {
                channel.truncate(0);
                channel.write(ByteBuffer.wrap(new byte[] {MAGIC[0], MAGIC[1], MAGIC[2], MAGIC[3], VERSION}), 0);
                channel.force(true);
                channel.position(FILE_HEADER_LENGTH);
                return new WriteAheadSaveLog(channel, syncEachRecord, new ArrayList<>(),
                        new Recovery(0, size));
            }
            ByteBuffer header = ByteBuffer.allocate(FILE_HEADER_LENGTH);
            readFully(channel, header, 0);
            if (!Arrays.equals(Arrays.copyOf(header.array(), 4), MAGIC) || header.get(4) != VERSION) {
                throw new IOException("not a KAGAYAKI write-ahead log: " + file);
            }
            List<byte[]> records = new ArrayList<>();
            long pos = FILE_HEADER_LENGTH;
            ByteBuffer recordHeader = ByteBuffer.allocate(RECORD_HEADER_LENGTH);
            CRC32C crc = new CRC32C();
            while (pos + RECORD_HEADER_LENGTH <= size) {
                recordHeader.clear();
                readFully(channel, recordHeader, pos);
                int length = recordHeader.getInt(0);
                int storedCrc = recordHeader.getInt(4);
                if (length < 0 || length > MAX_RECORD_BYTES || pos + RECORD_HEADER_LENGTH + length > size) {
                    break;
                }
                ByteBuffer payload = ByteBuffer.allocate(length);
                readFully(channel, payload, pos + RECORD_HEADER_LENGTH);
                crc.reset();
                crc.update(recordHeader.array(), 0, 4);
                crc.update(payload.array());
                if ((int) crc.getValue() != storedCrc) {
                    break;
                }
                records.add(payload.array());
                pos += RECORD_HEADER_LENGTH + length;
            }
            long truncated = size - pos;
            if (truncated > 0) {
                channel.truncate(pos);
                channel.force(true);
            }
            channel.position(pos);
            return new WriteAheadSaveLog(channel, syncEachRecord, records, new Recovery(records.size(), truncated));
        } catch (IOException | RuntimeException e) {
            channel.close();
            throw e;
        }
    }

    /**
     * Rahmt eine Transaktion als Record (Länge, CRC32C, Nutzlast).
     *
     * @param payload Transaktion
     * @return Record-Bytes
     */
    public static byte[] frame(byte[] payload) {
        if (payload.length > MAX_RECORD_BYTES) {
            throw new IllegalArgumentException("record too large: " + payload.length);
        }
        ByteBuffer record = ByteBuffer.allocate(RECORD_HEADER_LENGTH + payload.length);
        record.putInt(payload.length);
        CRC32C crc = new CRC32C();
        crc.update(record.array(), 0, 4);
        crc.update(payload);
        record.putInt((int) crc.getValue()).put(payload);
        return record.array();
    }

    /**
     * Hängt eine Transaktion an.
     *
     * @param payload Transaktion
     * @throws IOException bei Schreibfehlern
     */
    public void append(byte[] payload) throws IOException {
        ByteBuffer record = ByteBuffer.wrap(frame(payload));
        while (record.hasRemaining()) {
            channel.write(record);
        }
        if (syncEachRecord) {
            channel.force(false);
        }
        appendedSinceOpen++;
    }

    /**
     * Beim Öffnen wiederhergestellte Transaktionen (Recovery-Replay), in Schreibreihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<byte[]> replay() {
        return Collections.unmodifiableList(recovered);
    }

    /**
     * Statistik der Wiederherstellung.
     *
     * @return Recovery-Ergebnis
     */
    public Recovery recovery() {
        return recovery;
    }

    /**
     * Seit dem Öffnen angehängte Records.
     *
     * @return Anzahl
     */
    public long appendedSinceOpen() {
        return appendedSinceOpen;
    }

    /**
     * Verwirft alle Records, nachdem der Checkpoint materialisiert und dauerhaft gespeichert wurde.
     *
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public void checkpointCompleted() throws IOException {
        channel.truncate(FILE_HEADER_LENGTH);
        channel.force(true);
        channel.position(FILE_HEADER_LENGTH);
        recovered.clear();
    }

    @Override
    public void close() throws IOException {
        channel.close();
    }

    private static void readFully(FileChannel channel, ByteBuffer buffer, long position) throws IOException {
        long pos = position;
        while (buffer.hasRemaining()) {
            int n = channel.read(buffer, pos);
            if (n < 0) {
                throw new IOException("unexpected end of write-ahead log");
            }
            pos += n;
        }
    }
}
