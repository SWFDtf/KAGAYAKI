package de.swfdtf.tools;

import de.swfdtf.core.VfsSource;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Schreibgeschützte {@link VfsSource} auf einem {@code .vpak}-Archiv ({@code #5424}).
 *
 * <p>Liest Einträge CRC32-verifiziert über {@link VpakArchiver.VpakArchive}, ohne das Archiv zu entpacken.</p>
 */
public final class VpakVfsSource implements VfsSource, AutoCloseable {

    private final Path archivePath;
    private final VpakArchiver.VpakArchive archive;

    /**
     * Öffnet ein unverschlüsseltes Archiv.
     *
     * @param archivePath Pfad der {@code .vpak}-Datei
     * @throws IOException wenn das Archiv nicht gelesen werden kann
     */
    public VpakVfsSource(Path archivePath) throws IOException {
        this(archivePath, null);
    }

    /**
     * Öffnet ein (optional verschlüsseltes) Archiv.
     *
     * @param archivePath   Pfad der {@code .vpak}-Datei
     * @param decryptionKey Passphrase für Format v2 oder {@code null}
     * @throws IOException wenn das Archiv nicht gelesen werden kann
     */
    public VpakVfsSource(Path archivePath, String decryptionKey) throws IOException {
        this.archivePath = archivePath;
        this.archive = VpakArchiver.open(archivePath, decryptionKey);
    }

    @Override
    public String describe() {
        return "vpak:" + archivePath;
    }

    @Override
    public synchronized boolean exists(String path) {
        return archive.contains(path);
    }

    @Override
    public synchronized byte[] read(String path) throws IOException {
        return archive.readEntry(path);
    }

    @Override
    public synchronized List<String> list(String directory) {
        String prefix = directory.isEmpty() ? "" : directory + "/";
        return archive.listEntries().stream()
                .map(VpakArchiver.VpakEntryInfo::path)
                .filter(p -> p.startsWith(prefix))
                .sorted()
                .toList();
    }

    @Override
    public synchronized void close() throws IOException {
        archive.close();
    }
}
