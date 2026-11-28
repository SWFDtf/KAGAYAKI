package de.swfdtf.core;

import java.io.IOException;
import java.util.List;

/**
 * Einheitliche Datenquelle des {@link VirtualFileSystem} ({@code #5424}).
 *
 * <p>Pfade sind relativ, mit {@code /} getrennt und bereits durch {@link VirtualFileSystem#normalizePath(String)}
 * normalisiert. Implementierungen: {@link DirectoryVfsSource}, {@link InMemoryVfsSource},
 * {@link HttpVfsSource} sowie {@code de.swfdtf.tools.VpakVfsSource} für {@code .vpak}-Archive.</p>
 */
public interface VfsSource {

    /**
     * Menschenlesbare Beschreibung der Quelle (für Logs und Fehlermeldungen).
     *
     * @return Beschreibung
     */
    String describe();

    /**
     * Prüft, ob eine Datei existiert.
     *
     * @param path normalisierter relativer Pfad
     * @return {@code true}, wenn lesbar vorhanden
     * @throws IOException bei Zugriffsfehlern der Quelle
     */
    boolean exists(String path) throws IOException;

    /**
     * Liest eine Datei vollständig.
     *
     * @param path normalisierter relativer Pfad
     * @return Dateiinhalt
     * @throws java.nio.file.NoSuchFileException wenn die Datei fehlt
     * @throws IOException                         bei Lesefehlern
     */
    byte[] read(String path) throws IOException;

    /**
     * Listet alle Dateien unterhalb eines Verzeichnisses (rekursiv, sortiert).
     *
     * @param directory normalisierter Verzeichnispfad ({@code ""} = Wurzel)
     * @return relative Dateipfade
     * @throws IOException bei Zugriffsfehlern
     */
    List<String> list(String directory) throws IOException;

    /**
     * Gibt an, ob in diese Quelle geschrieben werden kann.
     *
     * @return {@code true} bei beschreibbarer Quelle
     */
    default boolean writable() {
        return false;
    }

    /**
     * Schreibt eine Datei (atomar, soweit die Quelle es erlaubt).
     *
     * @param path normalisierter relativer Pfad
     * @param data Inhalt
     * @throws IOException wenn die Quelle schreibgeschützt ist oder das Schreiben scheitert
     */
    default void write(String path, byte[] data) throws IOException {
        throw new IOException("Schreibgeschützte VFS-Quelle: " + describe());
    }

    /**
     * Löscht eine Datei.
     *
     * @param path normalisierter relativer Pfad
     * @return {@code true}, wenn eine Datei gelöscht wurde
     * @throws IOException wenn die Quelle schreibgeschützt ist oder das Löschen scheitert
     */
    default boolean delete(String path) throws IOException {
        throw new IOException("Schreibgeschützte VFS-Quelle: " + describe());
    }
}
