package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@code #2248}: simulierter Prozess-Kill mitten im 50. WAL-Record stellt beim Neustart die ersten 49
 * Transaktionen vollständig wieder her.
 */
class WriteAheadSaveLogTest {

    private static byte[] transaction(int n) {
        return ("{\"tx\":" + n + ",\"set\":{\"affection.snow_white\":" + (n * 7) + ",\"chapter\":\"ch"
                + (n % 7) + "\"}}").repeat(1 + n % 3).getBytes(StandardCharsets.UTF_8);
    }

    private static void assertFirst(List<byte[]> replay, int count) {
        assertEquals(count, replay.size());
        for (int i = 0; i < count; i++) {
            assertArrayEquals(transaction(i + 1), replay.get(i), "transaction " + (i + 1));
        }
    }

    @Test
    void killMidwayThroughRecord50RecoversExactlyTheFirst49(@TempDir Path dir) throws IOException {
        Path wal = dir.resolve("session.kwal");
        long record50Start;
        try (WriteAheadSaveLog log = WriteAheadSaveLog.open(wal, true)) {
            for (int i = 1; i <= 49; i++) {
                log.append(transaction(i));
            }
            record50Start = Files.size(wal);
            log.append(transaction(50));
        }
        long record50End = Files.size(wal);
        assertEquals(WriteAheadSaveLog.RECORD_HEADER_LENGTH + transaction(50).length, record50End - record50Start);

        // Kill an jeder Byte-Position innerhalb des 50. Records (Header und Nutzlast).
        for (long cut = record50Start; cut < record50End; cut++) {
            Path crashed = dir.resolve("crash-" + cut + ".kwal");
            Files.copy(wal, crashed, StandardCopyOption.REPLACE_EXISTING);
            try (FileChannel ch = FileChannel.open(crashed, StandardOpenOption.WRITE)) {
                ch.truncate(cut);
            }
            try (WriteAheadSaveLog recovered = WriteAheadSaveLog.open(crashed, true)) {
                assertFirst(recovered.replay(), 49);
                assertEquals(49, recovered.recovery().recoveredRecords());
                assertEquals(cut - record50Start, recovered.recovery().truncatedBytes());
            }
            assertEquals(record50Start, Files.size(crashed), "abgerissenes Ende wird abgeschnitten");
            Files.delete(crashed);
        }

        // Vollständiges Journal: alle 50.
        try (WriteAheadSaveLog full = WriteAheadSaveLog.open(wal, true)) {
            assertFirst(full.replay(), 50);
        }
    }

    @Test
    void crashDuringTheSingleWriteOfRecord50(@TempDir Path dir) throws IOException {
        Path wal = dir.resolve("crash.kwal");
        try (WriteAheadSaveLog log = WriteAheadSaveLog.open(wal, false)) {
            for (int i = 1; i <= 49; i++) {
                log.append(transaction(i));
            }
        }
        // Prozess stirbt, nachdem nur die erste Hälfte des Frames im Page-Cache gelandet ist.
        byte[] frame = WriteAheadSaveLog.frame(transaction(50));
        try (FileChannel ch = FileChannel.open(wal, StandardOpenOption.WRITE, StandardOpenOption.APPEND)) {
            ch.write(ByteBuffer.wrap(frame, 0, frame.length / 2));
        }
        try (WriteAheadSaveLog log = WriteAheadSaveLog.open(wal, true)) {
            assertFirst(log.replay(), 49);
            // Nach der Wiederherstellung wird der 50. Record sauber neu geschrieben.
            log.append(transaction(50));
        }
        try (WriteAheadSaveLog log = WriteAheadSaveLog.open(wal, true)) {
            assertFirst(log.replay(), 50);
            assertEquals(0, log.recovery().truncatedBytes());
        }
    }

    @Test
    void corruptedRecord50FailsCrc32cAndIsDiscarded(@TempDir Path dir) throws IOException {
        Path wal = dir.resolve("bitrot.kwal");
        long record50Start;
        try (WriteAheadSaveLog log = WriteAheadSaveLog.open(wal, false)) {
            for (int i = 1; i <= 49; i++) {
                log.append(transaction(i));
            }
            record50Start = Files.size(wal);
            log.append(transaction(50));
        }
        byte[] bytes = Files.readAllBytes(wal);
        bytes[(int) record50Start + WriteAheadSaveLog.RECORD_HEADER_LENGTH + 3] ^= 0x20;
        Files.write(wal, bytes);
        try (WriteAheadSaveLog log = WriteAheadSaveLog.open(wal, false)) {
            assertFirst(log.replay(), 49);
        }
        // Müll-Länge im Header
        bytes = Files.readAllBytes(wal);
        Files.write(wal, ByteBuffer.allocate(bytes.length + 8).put(bytes).putInt(Integer.MAX_VALUE).putInt(0)
                .array());
        try (WriteAheadSaveLog log = WriteAheadSaveLog.open(wal, false)) {
            assertFirst(log.replay(), 49);
        }
    }

    @Test
    void checkpointClearsTheJournalAndForeignFilesAreRejected(@TempDir Path dir) throws IOException {
        Path wal = dir.resolve("cp.kwal");
        try (WriteAheadSaveLog log = WriteAheadSaveLog.open(wal, false)) {
            log.append(transaction(1));
            log.append(transaction(2));
            assertEquals(2, log.appendedSinceOpen());
            log.checkpointCompleted();
            log.append(transaction(1));
        }
        try (WriteAheadSaveLog log = WriteAheadSaveLog.open(wal, false)) {
            assertFirst(log.replay(), 1);
        }
        Path foreign = dir.resolve("foreign.kwal");
        Files.writeString(foreign, "NOT A WAL FILE");
        assertThrows(IOException.class, () -> WriteAheadSaveLog.open(foreign, false));
    }
}
