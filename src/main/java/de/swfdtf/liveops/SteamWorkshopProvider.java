package de.swfdtf.liveops;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * {@link ModProvider} über den Steam-Workshop ({@code #5847}); der Zugriff auf Steam läuft über {@link WorkshopUgc}.
 */
public final class SteamWorkshopProvider implements ModProvider {

    private final WorkshopUgc ugc;

    /**
     * Erzeugt den Anbieter.
     *
     * @param ugc UGC-Adapter
     */
    public SteamWorkshopProvider(WorkshopUgc ugc) {
        this.ugc = Objects.requireNonNull(ugc, "ugc");
    }

    /**
     * Veröffentlicht ein Paket.
     *
     * @param modId Mod-ID
     * @param version Version
     * @param zip Paket
     * @return Workshop-Objekt-ID
     * @throws IOException bei Fehlern oder zu großem Paket
     */
    public long publish(String modId, ModManifest.Version version, byte[] zip) throws IOException {
        if (zip.length > ModInstaller.MAX_PACKAGE_BYTES) {
            throw new IOException("Paket zu groß: " + modId);
        }
        return ugc.upload(modId, version, zip);
    }

    /**
     * Abonniert ein Objekt.
     *
     * @param itemId Objekt-ID
     * @throws IOException bei Fehlern
     */
    public void subscribe(long itemId) throws IOException {
        ugc.subscribe(itemId);
    }

    @Override
    public List<ModListing> subscribed() throws IOException {
        return ugc.subscribedItems();
    }

    @Override
    public byte[] download(ModListing listing) throws IOException {
        return ugc.content(Long.parseLong(listing.location()));
    }
}
