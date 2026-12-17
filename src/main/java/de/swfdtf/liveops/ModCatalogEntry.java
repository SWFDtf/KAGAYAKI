package de.swfdtf.liveops;

import java.util.Objects;

/**
 * Ein im Mod-Browser angebotener Mod ({@code #5849}): Installationsangebot plus Anzeigedaten.
 *
 * @param listing Installationsangebot (Mod-ID, Version, Prüfsumme, Verweis auf das Paket)
 * @param name Anzeigename
 * @param rating Bewertung von {@code 0.0} bis {@code 5.0}
 * @param sizeBytes Paketgröße in Bytes ({@code >= 0})
 * @param summary Kurztext als Vorschau; reiner Text ohne Bilder oder Verweise
 */
public record ModCatalogEntry(ModListing listing, String name, double rating, long sizeBytes, String summary) {

    /**
     * Prüft die Pflichtangaben und Wertebereiche.
     *
     * @throws IllegalArgumentException bei Bewertung außerhalb von 0 bis 5 oder negativer Größe
     */
    public ModCatalogEntry {
        Objects.requireNonNull(listing, "listing");
        Objects.requireNonNull(name, "name");
        if (!(rating >= 0.0 && rating <= 5.0)) {
            throw new IllegalArgumentException("Bewertung außerhalb 0 bis 5: " + rating);
        }
        if (sizeBytes < 0) {
            throw new IllegalArgumentException("Negative Größe: " + sizeBytes);
        }
        summary = summary != null ? summary : "";
    }
}
