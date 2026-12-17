package de.swfdtf.liveops;

import java.io.IOException;
import java.util.List;

/**
 * Schmale SPI über die Steamworks-UGC-Schnittstelle ({@code #5847}). Die Engine enthält keinen nativen Adapter; er
 * muss mit dem Steamworks-SDK implementiert werden.
 */
public interface WorkshopUgc {

    /**
     * Lädt ein Paket als neues Workshop-Objekt oder neue Fassung hoch.
     *
     * @param modId Mod-ID
     * @param version Version
     * @param zip Paket
     * @return Workshop-Objekt-ID
     * @throws IOException bei Fehlern
     */
    long upload(String modId, ModManifest.Version version, byte[] zip) throws IOException;

    /**
     * Abonniert ein Objekt.
     *
     * @param itemId Objekt-ID
     * @throws IOException bei Fehlern
     */
    void subscribe(long itemId) throws IOException;

    /**
     * Abonnierte Objekte; {@link ModListing#location()} ist die Objekt-ID.
     *
     * @return Abonnements
     * @throws IOException bei Fehlern
     */
    List<ModListing> subscribedItems() throws IOException;

    /**
     * Inhalt eines abonnierten Objekts als ZIP.
     *
     * @param itemId Objekt-ID
     * @return Paket
     * @throws IOException bei Fehlern
     */
    byte[] content(long itemId) throws IOException;
}
