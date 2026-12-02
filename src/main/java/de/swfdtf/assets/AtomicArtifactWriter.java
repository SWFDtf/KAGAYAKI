package de.swfdtf.assets;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Schreibt Artefakte atomar ({@code #5647}): erst vollständig in eine temporäre Datei in einem eigenen
 * Staging-Verzeichnis, dann {@code force} auf den Datenträger, zuletzt ein {@code ATOMIC_MOVE} an den Zielort.
 *
 * <p>Am Zielort existiert damit zu jedem Zeitpunkt entweder die vorherige oder die vollständig neue Datei, nie
 * ein Teilzustand. Bricht der Prozess hart ab, bleibt höchstens eine Datei im Staging-Verzeichnis zurück, das
 * von keinem Leser betrachtet wird und per {@link #sweepStale(Duration)} aufgeräumt wird. Bei
 * {@link IOException} und {@link RuntimeException} wird die temporäre Datei sofort gelöscht; ein {@link Error}
 * (z. B. simulierter Prozessabbruch im Test) lässt sie bewusst liegen. Thread-sicher.</p>
 */
public final class AtomicArtifactWriter {

    /** Schreibstufen, an denen eine {@link Probe} den Ablauf unterbrechen kann. */
    public enum Stage {
        /** Nach jedem geschriebenen Block der temporären Datei. */
        CHUNK_WRITTEN,
        /** Temporäre Datei vollständig geschrieben und synchronisiert, Umbenennen steht bevor. */
        BEFORE_MOVE,
        /** Zieldatei ist atomar ersetzt. */
        AFTER_MOVE
    }

    /** Beobachter für Fehlerinjektion in Tests; darf Exceptions oder Errors werfen, um einen Abbruch zu simulieren. */
    @FunctionalInterface
    public interface Probe {

        /** Probe ohne Wirkung. */
        Probe NONE = (stage, target, bytes) -> { };

        /**
         * Wird an jeder {@link Stage} aufgerufen.
         *
         * @param stage Schreibstufe
         * @param target endgültiger Zielpfad
         * @param bytesWritten bis dahin in die temporäre Datei geschriebene Bytes
         * @throws IOException zur Simulation eines Schreibfehlers
         */
        void reached(Stage stage, Path target, long bytesWritten) throws IOException;
    }

    /** Präfix temporärer Dateien. */
    public static final String TEMP_PREFIX = ".tmp-";

    private static final int CHUNK_SIZE = 4096;

    private final Path tempDirectory;
    private final Probe probe;

    /**
     * Erstellt einen Schreiber ohne Fehlerinjektion.
     *
     * @param tempDirectory Staging-Verzeichnis auf demselben Dateisystem wie die Ziele
     * @throws IOException wenn das Verzeichnis nicht angelegt werden kann
     */
    public AtomicArtifactWriter(Path tempDirectory) throws IOException {
        this(tempDirectory, Probe.NONE);
    }

    /**
     * Erstellt einen Schreiber mit Fehlerinjektion.
     *
     * @param tempDirectory Staging-Verzeichnis auf demselben Dateisystem wie die Ziele
     * @param probe Beobachter je Schreibstufe
     * @throws IOException wenn das Verzeichnis nicht angelegt werden kann
     */
    public AtomicArtifactWriter(Path tempDirectory, Probe probe) throws IOException {
        this.tempDirectory = Objects.requireNonNull(tempDirectory, "tempDirectory");
        this.probe = Objects.requireNonNull(probe, "probe");
        Files.createDirectories(tempDirectory);
    }

    /**
     * Schreibt {@code data} atomar nach {@code target} (legt Elternordner an, ersetzt eine vorhandene Datei).
     *
     * @param target Zielpfad
     * @param data Inhalt
     * @throws IOException bei Schreibfehlern; das Ziel bleibt dann unverändert
     */
    public void write(Path target, byte[] data) throws IOException {
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(tempDirectory, TEMP_PREFIX, ".part");
        try {
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                long written = 0;
                while (written < data.length) {
                    int length = (int) Math.min(CHUNK_SIZE, data.length - written);
                    ByteBuffer chunk = ByteBuffer.wrap(data, (int) written, length);
                    while (chunk.hasRemaining()) {
                        channel.write(chunk);
                    }
                    written += length;
                    probe.reached(Stage.CHUNK_WRITTEN, target, written);
                }
                channel.force(true);
            }
            probe.reached(Stage.BEFORE_MOVE, target, data.length);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            probe.reached(Stage.AFTER_MOVE, target, data.length);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temp);
            throw e;
        }
    }

    /**
     * Löscht liegengebliebene temporäre Dateien (Reste eines abgebrochenen Prozesses).
     *
     * @param minimumAge Mindestalter; jüngere Dateien könnten zu einem laufenden Schreibvorgang gehören
     * @return Anzahl gelöschter Dateien
     * @throws IOException bei Lesefehlern des Verzeichnisses
     */
    public int sweepStale(Duration minimumAge) throws IOException {
        Instant limit = Instant.now().minus(minimumAge);
        int removed = 0;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(tempDirectory, TEMP_PREFIX + "*")) {
            for (Path file : files) {
                FileTime modified = Files.getLastModifiedTime(file);
                if (!modified.toInstant().isAfter(limit) && Files.deleteIfExists(file)) {
                    removed++;
                }
            }
        }
        return removed;
    }

    /**
     * Liefert das Staging-Verzeichnis.
     *
     * @return Verzeichnis temporärer Dateien
     */
    public Path tempDirectory() {
        return tempDirectory;
    }
}
