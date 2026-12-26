package de.swfdtf.web.sub.de.swfdtf.graphics;

import de.swfdtf.graphics.Texture;

import java.nio.file.Path;

/**
 * Web-Ersatz für {@code de.swfdtf.graphics.TextureManager}: ohne OpenGL/STB gibt es keine Texturen; die
 * WebGL2-Darstellung folgt mit {@code #5436}.
 */
public final class TextureManager {

    private TextureManager() {
    }

    /**
     * Spielpakete gibt es im Browser nicht; die Bilder liegen neben der Seite.
     *
     * @param relativePath Pfad relativ zum Projekt
     * @return immer {@code false}
     */
    public boolean isPackaged(String relativePath) {
        return false;
    }

    /**
     * Lädt nichts.
     *
     * @param assetPath Asset-Pfad
     * @return immer {@code null}
     */
    public Texture loadTexture(String assetPath) {
        return null;
    }

    /**
     * Es ist nie eine Textur zwischengespeichert.
     *
     * @param assetPath Asset-Pfad
     * @return immer {@code null}
     */
    public Texture getCached(String assetPath) {
        return null;
    }

    /**
     * Schreibt im Browser keine Dateien.
     *
     * @param destination  Ziel
     * @param width        Breite
     * @param height       Höhe
     * @param straightRgba Pixel
     * @throws UnsupportedOperationException immer
     */
    public static void writePng(Path destination, int width, int height, byte[] straightRgba) {
        throw new UnsupportedOperationException("PNG-Export gibt es im Browser nicht");
    }
}
