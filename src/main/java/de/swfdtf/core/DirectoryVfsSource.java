package de.swfdtf.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;

/**
 * {@link VfsSource} auf einem Verzeichnis des Host-Dateisystems ({@code #5424}).
 *
 * <p>Alle Pfade werden relativ zur Wurzel aufgelöst; ein Ausbruch aus der Wurzel ist ausgeschlossen. Schreiben
 * erfolgt atomar über Temporärdatei und {@code ATOMIC_MOVE}.</p>
 */
public final class DirectoryVfsSource implements VfsSource {

    private final Path root;
    private final boolean writable;

    /**
     * Erzeugt eine Verzeichnisquelle.
     *
     * @param root     Wurzelverzeichnis (muss nicht existieren, wird bei Bedarf beim Schreiben angelegt)
     * @param writable ob Schreiben erlaubt ist
     */
    public DirectoryVfsSource(Path root, boolean writable) {
        this.root = root.toAbsolutePath().normalize();
        this.writable = writable;
    }

    /**
     * Wurzelverzeichnis.
     *
     * @return absolute, normalisierte Wurzel
     */
    public Path root() {
        return root;
    }

    @Override
    public String describe() {
        return "dir:" + root;
    }

    @Override
    public boolean exists(String path) {
        return Files.isRegularFile(resolve(path));
    }

    @Override
    public byte[] read(String path) throws IOException {
        Path file = resolve(path);
        if (!Files.isRegularFile(file)) {
            throw new NoSuchFileException(file.toString());
        }
        return Files.readAllBytes(file);
    }

    @Override
    public List<String> list(String directory) throws IOException {
        Path dir = resolve(directory);
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        Path realRoot = root.toRealPath();
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(Files::isRegularFile)
                    .filter(p -> isWithinRealRoot(p, realRoot))
                    .map(p -> root.relativize(p).toString().replace('\\', '/'))
                    .sorted()
                    .toList();
        }
    }

    @Override
    public boolean writable() {
        return writable;
    }

    @Override
    public void write(String path, byte[] data) throws IOException {
        if (!writable) {
            VfsSource.super.write(path, data);
        }
        Path file = resolve(path);
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), ".vfs-", ".tmp");
        try {
            Files.write(tmp, data);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    @Override
    public boolean delete(String path) throws IOException {
        if (!writable) {
            return VfsSource.super.delete(path);
        }
        return Files.deleteIfExists(resolve(path));
    }

    private Path resolve(String path) {
        Path resolved = root.resolve(VirtualFileSystem.normalizePath(path)).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("Pfad verlässt die Wurzel: " + path);
        }
        rejectSymlinkEscape(root, resolved, path);
        return resolved;
    }

    /**
     * Verhindert, dass ein Symlink innerhalb der Wurzel auf Dateien außerhalb zeigt (#3236).
     *
     * <p>Der nächste existierende Vorfahr des Pfads (ggf. der Pfad selbst, auch als defekter Link) wird über
     * {@link Path#toRealPath()} aufgelöst und muss unterhalb der realen Wurzel liegen.</p>
     *
     * @param root     autorisiertes Wurzelverzeichnis
     * @param resolved lexikalisch bereits geprüfter Zielpfad
     * @param path     ursprünglicher Pfad für die Fehlermeldung
     * @throws IllegalArgumentException wenn der Pfad über einen Symlink aus der Wurzel ausbricht
     */
    public static void rejectSymlinkEscape(Path root, Path resolved, String path) {
        if (!Files.exists(root)) {
            return;
        }
        Path probe = resolved;
        while (probe != null && !Files.exists(probe, LinkOption.NOFOLLOW_LINKS)) {
            probe = probe.getParent();
        }
        if (probe == null) {
            return;
        }
        try {
            if (!probe.toRealPath().startsWith(root.toRealPath())) {
                throw new IllegalArgumentException("Pfad verlässt die Wurzel über einen Symlink: " + path);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Pfad ist nicht auflösbar: " + path, e);
        }
    }

    private static boolean isWithinRealRoot(Path candidate, Path realRoot) {
        try {
            return candidate.toRealPath().startsWith(realRoot);
        } catch (IOException e) {
            return false;
        }
    }
}
