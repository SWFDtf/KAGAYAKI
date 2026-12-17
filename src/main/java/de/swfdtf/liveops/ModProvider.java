package de.swfdtf.liveops;

import java.io.IOException;
import java.util.List;

/**
 * Gemeinsame Mod-Schnittstelle für Vertriebsplattformen ({@code #5847}, {@code #5848}). Pakete sind ZIP-Archive mit
 * {@code mod.toml} in der Wurzel.
 */
public interface ModProvider {

    /**
     * Abonnierte Mods mit ihrer aktuellen Version.
     *
     * @return Abonnements
     * @throws IOException bei Zugriffsfehlern
     */
    List<ModListing> subscribed() throws IOException;

    /**
     * Lädt ein Paket.
     *
     * @param listing Eintrag aus {@link #subscribed()}
     * @return ZIP-Bytes (höchstens {@link ModInstaller#MAX_PACKAGE_BYTES})
     * @throws IOException bei Zugriffsfehlern
     */
    byte[] download(ModListing listing) throws IOException;
}
