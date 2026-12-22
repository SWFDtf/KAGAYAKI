package de.swfdtf.platform;

import de.swfdtf.core.EngineLogger;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Größenbegrenzte, rotierende Logdatei als {@link EngineLogger}-Listener ({@code #5507}).
 *
 * <p>Jeder Start legt eine neue Datei an; überschreitet sie die Größengrenze, folgt die nächste. Insgesamt
 * bleiben höchstens {@code maxFiles} Dateien {@code kagayaki-*.log} erhalten, die ältesten werden gelöscht.
 * Schreibfehler werden ignoriert, Logging darf die Engine nicht anhalten.</p>
 */
public final class RotatingLogFile implements Consumer<EngineLogger.LogEntry>, AutoCloseable {

    /** Standard-Höchstzahl der Logdateien. */
    public static final int DEFAULT_MAX_FILES = 5;

    /** Standard-Größengrenze je Datei in Bytes. */
    public static final long DEFAULT_MAX_BYTES = 1024L * 1024L;

    private static final String PREFIX = "kagayaki-";
    private static final String SUFFIX = ".log";
    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final Path directory;
    private final int maxFiles;
    private final long maxBytes;

    private BufferedWriter writer;
    private Path currentFile;
    private long written;
    private long lastStamp;
    private boolean closed;

    private RotatingLogFile(Path directory, int maxFiles, long maxBytes) {
        this.directory = directory;
        this.maxFiles = maxFiles;
        this.maxBytes = maxBytes;
    }

    /**
     * Öffnet eine neue Logdatei und räumt alte weg.
     *
     * @param directory Logordner (wird angelegt)
     * @param maxFiles  Höchstzahl der Dateien ({@code >= 1})
     * @param maxBytes  Größengrenze je Datei ({@code >= 1})
     * @return offene Logdatei
     * @throws IOException wenn Ordner oder Datei nicht angelegt werden können
     */
    public static RotatingLogFile open(Path directory, int maxFiles, long maxBytes) throws IOException {
        if (maxFiles < 1 || maxBytes < 1) {
            throw new IllegalArgumentException("maxFiles und maxBytes müssen >= 1 sein");
        }
        Files.createDirectories(directory);
        RotatingLogFile log = new RotatingLogFile(directory, maxFiles, maxBytes);
        log.roll();
        return log;
    }

    /**
     * Aktuell beschriebene Datei.
     *
     * @return Pfad
     */
    public synchronized Path currentFile() {
        return currentFile;
    }

    @Override
    public synchronized void accept(EngineLogger.LogEntry entry) {
        if (closed) {
            return;
        }
        String line = entry.format() + System.lineSeparator();
        int bytes = line.getBytes(StandardCharsets.UTF_8).length;
        try {
            if (written > 0 && written + bytes > maxBytes) {
                roll();
            }
            writer.write(line);
            writer.flush();
            written += bytes;
        } catch (IOException ignored) {
            // Volle Platte o. Ä.: Eintrag verwerfen.
        }
    }

    @Override
    public synchronized void close() {
        closed = true;
        try {
            if (writer != null) {
                writer.close();
            }
        } catch (IOException ignored) {
            // Beim Beenden nichts mehr zu retten.
        }
    }

    private void roll() throws IOException {
        if (writer != null) {
            writer.close();
        }
        prune(maxFiles - 1);
        // Zeitstempel streng monoton, damit die Namenssortierung der Altersreihenfolge entspricht.
        lastStamp = Math.max(System.currentTimeMillis(), lastStamp + 1);
        Path file = directory.resolve(PREFIX + STAMP.format(java.time.Instant.ofEpochMilli(lastStamp)) + "-"
                + ProcessHandle.current().pid() + SUFFIX);
        writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
        currentFile = file;
        written = Files.size(file);
    }

    private void prune(int keep) throws IOException {
        List<Path> logs;
        try (Stream<Path> files = Files.list(directory)) {
            logs = files.filter(p -> {
                String name = p.getFileName().toString();
                return name.startsWith(PREFIX) && name.endsWith(SUFFIX);
            }).sorted().toList();
        }
        for (int i = 0; i < logs.size() - keep; i++) {
            Files.deleteIfExists(logs.get(i));
        }
    }
}
