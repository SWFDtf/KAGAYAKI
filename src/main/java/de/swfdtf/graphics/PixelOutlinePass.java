package de.swfdtf.graphics;

/**
 * Pixel-Art-Outline-Auto-Generator (#1572), CPU-Referenz.
 *
 * <p>Transparente Pixel, die mindestens einen sichtbaren Nachbarn haben, werden mit der Umrissfarbe gefüllt. Dazu
 * zählen auch transparente Löcher im Sprite. Der Umriss ist genau 1 Pixel breit; sichtbare Pixel bleiben
 * unverändert. Nachbarschaft 4 erzeugt Kanten-, Nachbarschaft 8 auch Eckumrisse.</p>
 */
public final class PixelOutlinePass {

    private static final int[] DX4 = {1, -1, 0, 0};
    private static final int[] DY4 = {0, 0, 1, -1};
    private static final int[] DX8 = {1, -1, 0, 0, 1, 1, -1, -1};
    private static final int[] DY8 = {0, 0, 1, -1, 1, -1, 1, -1};

    private PixelOutlinePass() {
    }

    /**
     * Erzeugt einen Umriss um sichtbare Pixel.
     *
     * @param argb          Eingabepixel als ARGB, Länge {@code width * height}
     * @param width         Bildbreite
     * @param height        Bildhöhe
     * @param outlineArgb   Umrissfarbe als ARGB
     * @param eightNeighbour {@code true} für 8-Nachbarschaft, sonst 4-Nachbarschaft
     * @return neues Bild mit Umriss
     * @throws IllegalArgumentException bei falscher Pixelanzahl
     */
    public static int[] outline(int[] argb, int width, int height, int outlineArgb, boolean eightNeighbour) {
        if (width < 1 || height < 1 || argb.length != width * height) {
            throw new IllegalArgumentException("Pixelanzahl passt nicht zur Größe");
        }
        int[] dx = eightNeighbour ? DX8 : DX4;
        int[] dy = eightNeighbour ? DY8 : DY4;
        int[] out = argb.clone();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (alpha(argb[y * width + x]) != 0) {
                    continue;
                }
                for (int k = 0; k < dx.length; k++) {
                    int nx = x + dx[k];
                    int ny = y + dy[k];
                    if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
                        continue;
                    }
                    if (alpha(argb[ny * width + nx]) != 0) {
                        out[y * width + x] = outlineArgb;
                        break;
                    }
                }
            }
        }
        return out;
    }

    /**
     * Liefert den Alphakanal eines Pixels.
     *
     * @param argb Pixel
     * @return Alpha 0 bis 255
     */
    private static int alpha(int argb) {
        return (argb >>> 24) & 0xFF;
    }
}
