package de.swfdtf.core;

import java.io.IOException;
import java.nio.file.Files;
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
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(Files::isRegularFile)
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
        return resolved;
    }
}
