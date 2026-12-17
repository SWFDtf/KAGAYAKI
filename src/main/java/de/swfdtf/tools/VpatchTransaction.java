package de.swfdtf.tools;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;

/**
 * Atomares In-Place-Anwenden mehrerer {@code .vpatch}-Dateien mit Write-Ahead-Journal ({@code #2830}).
 *
 * <p>Ablauf: Journal {@value #JOURNAL} mit allen Zielnamen schreiben (fsync), je Ziel das Original als
 * {@code <name>}{@value #BACKUP_SUFFIX} sichern (Hardlink, sonst Kopie mit atomarem Rename), dann jedes Ziel über
 * {@link VpakDeltaPatcher} neu bauen und atomar ersetzen. Erst die Zeile {@code COMMIT} macht die Transaktion
 * gültig. {@link #recover(Path)} stellt ohne {@code COMMIT} alle Originale wieder her; der Spielstart
 * ({@code StandaloneMain}) ruft es auf. Zielnamen sind reine Dateinamen im Verzeichnis (kein Pfad-Traversal).
 * Nicht für gleichzeitige Aufrufe auf demselben Verzeichnis gedacht.</p>
 */
public final class VpatchTransaction {

    /** Dateiname des Journals. */
    public static final String JOURNAL = ".vpatch.journal";

    /** Endung der Sicherungskopien. */
    public static final String BACKUP_SUFFIX = ".vpatch-bak";

    private static final String HEADER = "VPJ1";
    private static final String COMMIT = "COMMIT";
    private static final long MAX_JOURNAL = 1 << 20;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_][A-Za-z0-9._ -]{0,200}");

    private VpatchTransaction() {
    }

    /**
     * Wendet alle Patches als eine Transaktion an.
     *
     * @param directory Installationsverzeichnis
     * @param patches   Zieldateiname → Patch-Datei (Reihenfolge = Anwendungsreihenfolge)
     * @throws IOException bei jedem Fehler; die Originale sind dann wiederhergestellt
     */
    public static void apply(Path directory, Map<String, Path> patches) throws IOException {
        apply(directory, patches, (done, total) -> { });
    }

    static void apply(Path directory, Map<String, Path> patches, BiConsumer<Long, Long> progress) throws IOException {
        recover(directory);
        Map<String, Path> ordered = new LinkedHashMap<>(patches);
        long total = 0;
        StringBuilder journal = new StringBuilder(HEADER).append('\n');
        for (Map.Entry<String, Path> entry : ordered.entrySet()) {
            checkName(entry.getKey());
            if (!Files.isRegularFile(directory.resolve(entry.getKey()), LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Patch-Ziel fehlt: " + entry.getKey());
            }
            total += targetSize(entry.getValue());
            journal.append("F ").append(entry.getKey()).append('\n');
        }
        for (String name : ordered.keySet()) {
            // Ohne Journal übrig gebliebene Sicherungen sind veraltet.
            Files.deleteIfExists(directory.resolve(name + BACKUP_SUFFIX));
        }
        Path journalFile = directory.resolve(JOURNAL);
        append(journalFile, journal.toString(), StandardOpenOption.CREATE_NEW);
        boolean committed = false;
        try {
            for (String name : ordered.keySet()) {
                backup(directory.resolve(name), directory.resolve(name + BACKUP_SUFFIX));
            }
            syncDirectory(directory);
            long before = 0;
            long sum = total;
            for (Map.Entry<String, Path> entry : ordered.entrySet()) {
                long offset = before;
                Path target = directory.resolve(entry.getKey());
                VpakDeltaPatcher.applyPatch(directory.resolve(entry.getKey() + BACKUP_SUFFIX), entry.getValue(),
                        target, written -> progress.accept(offset + written, sum));
                before += Files.size(target);
            }
            syncDirectory(directory);
            append(journalFile, COMMIT + "\n", StandardOpenOption.APPEND);
            committed = true;
            recover(directory);
        } finally {
            if (!committed) {
                recover(directory);
            }
        }
    }

    /**
     * Schließt eine unterbrochene Transaktion ab: ohne {@code COMMIT} Rollback, sonst Aufräumen.
     *
     * @param directory Installationsverzeichnis
     * @return {@code true}, wenn ein Rollback durchgeführt wurde
     * @throws IOException wenn das Journal ungültig ist oder die Wiederherstellung scheitert
     */
    public static boolean recover(Path directory) throws IOException {
        Path journalFile = directory.resolve(JOURNAL);
        if (!Files.exists(journalFile, LinkOption.NOFOLLOW_LINKS)) {
            return false;
        }
        if (!Files.isRegularFile(journalFile, LinkOption.NOFOLLOW_LINKS) || Files.size(journalFile) > MAX_JOURNAL) {
            throw new IOException("Ungültiges Patch-Journal: " + journalFile);
        }
        String text = new String(Files.readAllBytes(journalFile), StandardCharsets.UTF_8);
        // Eine abgerissene letzte Zeile (ohne Zeilenende) zählt nicht.
        String[] lines = text.substring(0, text.lastIndexOf('\n') + 1).split("\n");
        List<String> names = new ArrayList<>();
        boolean committed = false;
        if (lines.length > 0 && HEADER.equals(lines[0])) {
            for (int i = 1; i < lines.length; i++) {
                if (COMMIT.equals(lines[i])) {
                    committed = true;
                } else if (lines[i].startsWith("F ")) {
                    String name = lines[i].substring(2);
                    checkName(name);
                    names.add(name);
                } else {
                    throw new IOException("Ungültige Journal-Zeile: " + journalFile);
                }
            }
        }
        for (String name : names) {
            Path backup = directory.resolve(name + BACKUP_SUFFIX);
            Path copy = directory.resolve(name + BACKUP_SUFFIX + ".tmp");
            if (committed) {
                Files.deleteIfExists(backup);
            } else if (Files.exists(backup, LinkOption.NOFOLLOW_LINKS)) {
                Path target = directory.resolve(name);
                if (Files.exists(target) && Files.isSameFile(target, backup)) {
                    Files.delete(backup);
                } else {
                    move(backup, target);
                }
            }
            Files.deleteIfExists(copy);
            deleteParts(directory, name);
        }
        syncDirectory(directory);
        Files.delete(journalFile);
        return !committed && !names.isEmpty();
    }

    private static void deleteParts(Path directory, String name) throws IOException {
        Pattern part = Pattern.compile(Pattern.quote(name) + "\\d+\\.part");
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory)) {
            for (Path file : files) {
                if (part.matcher(file.getFileName().toString()).matches()) {
                    Files.delete(file);
                }
            }
        }
    }

    private static void checkName(String name) throws IOException {
        if (name == null || !NAME.matcher(name).matches()) {
            throw new IOException("Unzulässiger Zielname: " + name);
        }
    }

    private static long targetSize(Path patch) throws IOException {
        try (DataInputStream in = new DataInputStream(Files.newInputStream(patch))) {
            in.skipNBytes(VpakDeltaPatcher.MAGIC.length() + 8 + 32);
            return in.readLong();
        }
    }

    private static void backup(Path target, Path backup) throws IOException {
        try {
            Files.createLink(backup, target);
        } catch (UnsupportedOperationException | FileSystemException ex) {
            Path tmp = backup.resolveSibling(backup.getFileName() + ".tmp");
            Files.copy(target, tmp, StandardCopyOption.REPLACE_EXISTING);
            try (FileChannel channel = FileChannel.open(tmp, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            move(tmp, backup);
        }
    }

    private static void append(Path file, String text, StandardOpenOption mode) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.WRITE, mode)) {
            ByteBuffer buffer = ByteBuffer.wrap(text.getBytes(StandardCharsets.UTF_8));
            while (buffer.hasRemaining()) {
                channel.write(buffer);
            }
            channel.force(true);
        }
    }

    private static void move(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void syncDirectory(Path directory) {
        try (FileChannel channel = FileChannel.open(directory, StandardOpenOption.READ)) {
            channel.force(true);
        } catch (IOException ex) {
            // Windows erlaubt kein fsync auf Verzeichnisse; die Dateiinhalte selbst sind bereits gesichert.
        }
    }
}
