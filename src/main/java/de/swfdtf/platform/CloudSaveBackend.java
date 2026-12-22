package de.swfdtf.platform;

import java.util.Optional;

/**
 * Cloud-Speicher einer Plattform, z. B. Steam Cloud, iCloud oder Google Drive ({@code #5496}).
 */
public interface CloudSaveBackend {

    /**
     * Anzeigename des Speichers.
     *
     * @return Name, nicht leer
     */
    String name();

    /**
     * Liest den Stand eines Steckplatzes.
     *
     * @param slot Steckplatzname
     * @return Stand oder leer, wenn keiner vorhanden ist
     */
    Optional<SaveVersion> read(String slot);

    /**
     * Schreibt den Stand eines Steckplatzes und ersetzt den bisherigen.
     *
     * @param slot    Steckplatzname
     * @param version neuer Stand
     */
    void write(String slot, SaveVersion version);
}
