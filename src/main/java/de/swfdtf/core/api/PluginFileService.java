package de.swfdtf.core.api;

/**
 * Host-Dateidienst für Plugins ({@code #2823}). Plugins erhalten ihn ausschließlich als Capability-Proxy; direkte
 * Aufrufe von {@code java.nio.file.Files} blockiert der Bytecode-Verifier ohne {@code fs.read}/{@code fs.write}.
 */
public interface PluginFileService {

    /**
     * Liest eine Datei relativ zum Daten-Verzeichnis des Plugins.
     *
     * @param path relativer Pfad
     * @return Dateiinhalt
     */
    @RequiresCapability(PluginCapability.FS_READ)
    byte[] read(String path);

    /**
     * Schreibt eine Datei relativ zum Daten-Verzeichnis des Plugins.
     *
     * @param path relativer Pfad
     * @param data Inhalt
     */
    @RequiresCapability(PluginCapability.FS_WRITE)
    void write(String path, byte[] data);

    /**
     * Liefert den Namen des Daten-Verzeichnisses (ohne Capability frei zugänglich).
     *
     * @return Verzeichnisname
     */
    String root();
}
