package de.swfdtf.liveops;

import java.io.IOException;
import java.util.List;

/**
 * Katalog der im Mod-Browser sichtbaren Mods ({@code #5849}). Die Quelle ist austauschbar, etwa ein Steam-Workshop
 * oder ein mod.io-Endpunkt; die Schnittstelle selbst öffnet keine Verbindung.
 */
public interface ModCatalog {

    /**
     * Angebotene Mods.
     *
     * @return Einträge
     * @throws IOException bei Zugriffsfehlern
     */
    List<ModCatalogEntry> entries() throws IOException;
}
