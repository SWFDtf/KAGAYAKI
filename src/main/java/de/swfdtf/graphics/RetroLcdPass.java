package de.swfdtf.graphics;

/**
 * GameBoy- und E-Ink-Monochrom-Display-Emulator (#1568), CPU-Referenz.
 *
 * <p>Jedes Pixel folgt einem Ziel-Luminanzwert mit einer konfigurierbaren Reaktion pro Frame. Dadurch entsteht
 * das typische LCD-Nachleuchten und die Verzögerung bewegter Sprites. Der Zustand wird pro Pixel gehalten und auf
 * vier Stufen einer Handheld-Palette quantisiert. Ein Subpixel-Gitter dunkelt jede dritte Spalte und Zeile ab.</p>
 */
public final class RetroLcdPass {

    /** Vier Graustufen von dunkel nach hell, ARGB (DMG-Grün). */
    public static final int[] PALETTE = {0xFF0F380F, 0xFF306230, 0xFF8BAC0F, 0xFF9BBC0F};

    /** Dunkelfaktor des Subpixel-Gitters. */
    private static final float GRID_DARKENING = 0.85f;

    private final int width;
    private final int height;
    private final float response;
    private final float[] state;
    private boolean primed;

    /**
     * Erzeugt den Emulator.
     *
     * @param width    Bildbreite
     * @param height   Bildhöhe
     * @param response Reaktion pro Frame im Bereich (0, 1]; kleine Werte ergeben starkes Nachleuchten
     * @throws IllegalArgumentException bei ungültigen Maßen oder Reaktion
     */
    public RetroLcdPass(int width, int height, float response) {
        if (width < 1 || height < 1 || !(response > 0f && response <= 1f)) {
            throw new IllegalArgumentException("Ungültige Größe oder Reaktion");
        }
        this.width = width;
        this.height = height;
        this.response = response;
        this.state = new float[width * height];
    }

    /**
     * Verarbeitet einen Frame und liefert das Display-Bild.
     *
     * @param argb Eingabepixel als ARGB, Länge {@code width * height}
     * @return Ausgabepixel als ARGB aus {@link #PALETTE}
     * @throws IllegalArgumentException bei falscher Pixelanzahl
     */
    public int[] process(int[] argb) {
        if (argb.length != state.length) {
            throw new IllegalArgumentException("Pixelanzahl passt nicht zur Größe");
        }
        int[] out = new int[argb.length];
        for (int i = 0; i < argb.length; i++) {
            float target = luma(argb[i]);
            state[i] = primed ? state[i] + (target - state[i]) * response : target;
            int level = Math.min(PALETTE.length - 1, (int) (state[i] * PALETTE.length));
            int color = PALETTE[level];
            int x = i % width;
            int y = i / width;
            if (x % 3 == 2 || y % 3 == 2) {
                color = darken(color);
            }
            out[i] = color;
        }
        primed = true;
        return out;
    }

    /**
     * Luminanz eines Pixels nach Rec. 601.
     *
     * @param argb Pixel
     * @return Luminanz 0 bis 1
     */
    private static float luma(int argb) {
        float r = (argb >>> 16) & 0xFF;
        float g = (argb >>> 8) & 0xFF;
        float b = argb & 0xFF;
        return (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
    }

    /**
     * Dunkelt die Farbkanäle für das Subpixel-Gitter ab.
     *
     * @param argb Farbe
     * @return abgedunkelte Farbe mit unverändertem Alpha
     */
    private static int darken(int argb) {
        int r = (int) (((argb >>> 16) & 0xFF) * GRID_DARKENING);
        int g = (int) (((argb >>> 8) & 0xFF) * GRID_DARKENING);
        int b = (int) ((argb & 0xFF) * GRID_DARKENING);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
}
