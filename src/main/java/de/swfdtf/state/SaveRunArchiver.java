package de.swfdtf.state;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Moves a finished run into a compressed {@code .varchive} and brings it back on demand ({@code #2387}). */
public final class SaveRunArchiver {

    private SaveRunArchiver() {
    }

    /**
     * Packs the files of a run and removes the originals once the archive is complete.
     *
     * @param run     directory with the files of one run, no subdirectories
     * @param archive target file
     * @throws IOException on file errors
     */
    public static void archive(Path run, Path archive) throws IOException {
        List<Path> files;
        try (Stream<Path> list = Files.list(run)) {
            files = list.filter(Files::isRegularFile).sorted().toList();
        }
        Path temp = archive.resolveSibling(archive.getFileName() + ".tmp");
        try (OutputStream out = Files.newOutputStream(temp); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.setLevel(Deflater.BEST_COMPRESSION);
            for (Path file : files) {
                zip.putNextEntry(new ZipEntry(file.getFileName().toString()));
                Files.copy(file, zip);
                zip.closeEntry();
            }
        }
        Files.move(temp, archive, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        for (Path file : files) {
            Files.delete(file);
        }
    }

    /**
     * Unpacks an archive; it stays in place.
     *
     * @param archive {@code .varchive}
     * @param run     target directory
     * @throws IOException on file errors or an entry that is not a plain file name
     */
    public static void restore(Path archive, Path run) throws IOException {
        Files.createDirectories(run);
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(archive))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                String name = entry.getName();
                if (entry.isDirectory() || !name.equals(Path.of(name).getFileName().toString()) || "..".equals(name)) {
                    throw new IOException("unexpected archive entry: " + name);
                }
                Files.copy(zip, run.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
}
