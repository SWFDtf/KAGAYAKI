package de.swfdtf.graphics.stage3d;

import java.io.IOException;

/** Woher der Renderer Dateien und Bilder bekommt; jede Plattform liefert eine eigene Fassung. */
public interface Stage3DAssets {

    /**
     * Dekodiertes Bild.
     *
     * @param width  Breite
     * @param height Hoehe
     * @param rgba   RGBA ohne Vormultiplikation, erste Zeile oben
     */
    record Image(int width, int height, byte[] rgba) {
    }

    /**
     * Liest ein Asset.
     *
     * @param path Asset-Pfad relativ zum Projekt
     * @return Inhalt
     * @throws IOException wenn es fehlt oder nicht lesbar ist
     */
    byte[] bytes(String path) throws IOException;

    /**
     * Ob sich eine seit dem letzten {@code true} angefragte Datei geaendert hat, neu entstanden oder verschwunden
     * ist. Danach wird neu mitgezaehlt. Quellen ohne veraenderliche Dateien melden nie etwas.
     *
     * @return {@code true}, wenn neu geladen werden soll
     */
    default boolean changed() {
        return false;
    }

    /**
     * Dekodiert ein PNG- oder JPEG-Bild.
     *
     * @param encoded kodierte Bytes
     * @param name    Name fuer Fehlermeldungen
     * @return Bild
     * @throws IllegalStateException wenn es nicht dekodierbar ist
     */
    Image decode(byte[] encoded, String name);

    /**
     * Liest und dekodiert ein Bild.
     *
     * @param path Asset-Pfad
     * @return Bild
     * @throws IOException wenn es fehlt oder nicht lesbar ist
     */
    default Image image(String path) throws IOException {
        return decode(bytes(path), path);
    }
}
