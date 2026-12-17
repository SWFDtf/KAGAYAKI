package de.swfdtf.liveops;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * Mod-Browser-Logik ({@code #5849}): Katalog anzeigen, Mod installieren und die Überlagerung sofort neu aufbauen,
 * damit die Installation ohne Neustart des Spiels wirkt. Die Paketprüfung (Prüfsumme, ID, Version, Zip-Slip,
 * Größenlimits) übernimmt {@link ModInstaller}.
 */
public final class ModBrowser {

    private final ModCatalog catalog;
    private final ModProvider provider;
    private final ModLibrary library;
    private final ModOverlay overlay;

    /**
     * Erzeugt den Browser.
     *
     * @param catalog Angebotsquelle
     * @param provider Anbieter für den Paket-Download
     * @param library installierte Mods
     * @param overlay Überlagerung, die nach jeder Installation neu aufgebaut wird
     */
    public ModBrowser(ModCatalog catalog, ModProvider provider, ModLibrary library, ModOverlay overlay) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.provider = Objects.requireNonNull(provider, "provider");
        this.library = Objects.requireNonNull(library, "library");
        this.overlay = Objects.requireNonNull(overlay, "overlay");
    }

    /**
     * Angebotene Mods.
     *
     * @return Einträge
     * @throws IOException bei Zugriffsfehlern
     */
    public List<ModCatalogEntry> entries() throws IOException {
        return catalog.entries();
    }

    /**
     * Prüft, ob das angebotene Paket oder eine neuere Version bereits installiert ist.
     *
     * @param entry Katalogeintrag
     * @return {@code true}, wenn nichts zu tun ist
     * @throws IOException bei Lesefehlern
     */
    public boolean isInstalled(ModCatalogEntry entry) throws IOException {
        return library.installed().stream().anyMatch(m -> m.manifest().id().equals(entry.listing().modId())
                && m.manifest().version().compareTo(entry.listing().version()) >= 0);
    }

    /**
     * Lädt, installiert und aktiviert einen Mod und baut die Überlagerung neu auf. Ein bereits aktueller Mod wird
     * nicht erneut geladen.
     *
     * @param entry Katalogeintrag
     * @return Manifest des installierten Mods
     * @throws IOException bei Download-, Prüf- oder Schreibfehlern
     */
    public synchronized ModManifest install(ModCatalogEntry entry) throws IOException {
        byte[] zip = provider.download(entry.listing());
        ModManifest manifest = ModInstaller.install(zip, entry.listing(), library.root());
        overlay.apply(library.loadOrder());
        return manifest;
    }
}
