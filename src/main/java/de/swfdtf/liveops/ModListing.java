package de.swfdtf.liveops;

import java.util.Objects;

/**
 * Ein abonnierter Mod bei einem {@link ModProvider}.
 *
 * @param modId Mod-ID, muss der ID im Paket-Manifest entsprechen
 * @param version aktuell angebotene Version
 * @param md5 MD5 des Pakets (hex) oder {@code null}
 * @param location anbieterspezifischer Verweis auf das Paket
 */
public record ModListing(String modId, ModManifest.Version version, String md5, String location) {

    /** Prüft die Pflichtangaben. */
    public ModListing {
        Objects.requireNonNull(modId, "modId");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(location, "location");
    }
}
