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
import java.util.List;
import java.util.Map;

/**
 * Updates several files of one directory together ({@code #2356}): old contents are kept aside under a durable
 * journal, and {@link #recover} puts them back if the commit did not finish.
 */
public final class AtomicMultiFileCommitBundle {

    private static final String JOURNAL = "commit.journal";
    private static final String UNDO = ".undo";

    private AtomicMultiFileCommitBundle() {
    }

    /**
     * Writes all files or, after recovery, none.
     *
     * @param directory directory
     * @param files     content per plain file name
     * @throws IOException on write errors
     */
    public static void commit(Path directory, Map<String, byte[]> files) throws IOException {
        recover(directory);
        List<String> journal = new ArrayList<>();
        for (String name : files.keySet()) {
            if (!name.equals(Path.of(name).getFileName().toString()) || name.contains("\n") || name.equals(JOURNAL)) {
                throw new IllegalArgumentException("plain file name expected: " + name);
            }
            boolean existed = Files.exists(directory.resolve(name));
            if (existed) {
                durableWrite(directory.resolve(name + UNDO), Files.readAllBytes(directory.resolve(name)));
            }
            journal.add((existed ? "=" : "+") + name);
        }
        Path temp = directory.resolve(JOURNAL + ".tmp");
        durableWrite(temp, String.join("\n", journal).getBytes(StandardCharsets.UTF_8));
        Files.move(temp, directory.resolve(JOURNAL), StandardCopyOption.ATOMIC_MOVE);
        for (Map.Entry<String, byte[]> file : files.entrySet()) {
            durableWrite(directory.resolve(file.getKey()), file.getValue());
        }
        // Removing the journal is the commit point.
        Files.delete(directory.resolve(JOURNAL));
        for (String name : files.keySet()) {
            Files.deleteIfExists(directory.resolve(name + UNDO));
        }
    }

    /**
     * Rolls an interrupted commit back. Call at start-up.
     *
     * @param directory directory
     * @return {@code true} if something was rolled back
     * @throws IOException on file errors
     */
    public static boolean recover(Path directory) throws IOException {
        Path journal = directory.resolve(JOURNAL);
        if (!Files.exists(journal)) {
            return false;
        }
        for (String line : Files.readAllLines(journal, StandardCharsets.UTF_8)) {
            Path file = directory.resolve(line.substring(1));
            if (line.charAt(0) == '+') {
                Files.deleteIfExists(file);
            } else {
                Path undo = directory.resolve(line.substring(1) + UNDO);
                // Copy, not move: a crash during recovery must be able to run it again.
                durableWrite(file, Files.readAllBytes(undo));
            }
        }
        Files.delete(journal);
        return true;
    }

    private static void durableWrite(Path file, byte[] content) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            ByteBuffer buffer = ByteBuffer.wrap(content);
            while (buffer.hasRemaining()) {
                channel.write(buffer);
            }
            channel.force(true);
        }
    }
}
