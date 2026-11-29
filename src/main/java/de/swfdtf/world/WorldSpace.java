package de.swfdtf.world;

import java.util.Objects;

/**
 * Ein durch Portale verbundener Raum ({@code #3826}): Außenwelt-Bereich (z. B. eine WorldPartition-Zelle) oder
 * gekapseltes Interior-Sublevel mit eigenem Koordinatensystem.
 *
 * @param id   eindeutige ID im {@link PortalGraph}
 * @param name Anzeigename
 * @param kind Art des Raums
 */
public record WorldSpace(int id, String name, Kind kind) {

    /**
     * Art eines Raums.
     */
    public enum Kind {
        /** Außenwelt. */
        EXTERIOR,
        /** Gekapseltes Interior-Sublevel. */
        INTERIOR
    }

    /**
     * Prüft die Komponenten.
     *
     * @param id   ID ({@code >= 0})
     * @param name Name
     * @param kind Art
     */
    public WorldSpace {
        if (id < 0) {
            throw new IllegalArgumentException("id < 0");
        }
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(kind, "kind");
    }
}
