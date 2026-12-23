package de.swfdtf.graphics;

/**
 * CPU-Referenz für die 2D-Mode-7-Horizontebene ({@code #1586}).
 *
 * <p>Oberhalb der Horizontlinie liegt ein Himmelsgradient von {@code skyTop} bis {@code skyHorizon}. Unterhalb
 * wird eine Bodenkarte mit perspektivischer Projektion gezeichnet: Die Tiefe {@code z = cameraHeight / dy} wächst
 * zum Horizont hin. Ein tiefenbasierter Nebel {@code f = 1 - exp(-fogDensity * z)} mischt den Boden zur
 * Horizontfarbe, sodass die Linie ohne Kante in den Himmel übergeht.
 *
 * <p>Die GPU-Variante mit Shader ist noch nicht gebaut; diese Klasse liefert die Referenzfarben für Tests.
 */
public final class Mode7HorizonPass {

    private final int width;
    private final int height;
    private final double horizonRow;
    private final double cameraHeight;
    private final double fogDensity;
    private final int skyTop;
    private final int skyHorizon;
    private final int groundA;
    private final int groundB;

    /**
     * Konfiguriert die Ebene.
     *
     * @param width Breite in Pixeln, positiv
     * @param height Höhe in Pixeln, positiv
     * @param horizonRow Zeile der Horizontlinie, im Bereich {@code (0, height)}
     * @param cameraHeight Kamerahöhe über der Ebene, positiv
     * @param fogDensity Nebeldichte, nicht negativ
     * @param skyTop Himmelsfarbe am oberen Bildrand als {@code ARGB}
     * @param skyHorizon Himmelsfarbe an der Horizontlinie als {@code ARGB}
     * @param groundA erste Farbe des Bodenschachbretts als {@code ARGB}
     * @param groundB zweite Farbe des Bodenschachbretts als {@code ARGB}
     */
    public Mode7HorizonPass(int width, int height, double horizonRow, double cameraHeight, double fogDensity,
                            int skyTop, int skyHorizon, int groundA, int groundB) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Größe muss positiv sein");
        }
        if (horizonRow <= 0.0 || horizonRow >= height) {
            throw new IllegalArgumentException("Horizontzeile muss im Bild liegen");
        }
        if (cameraHeight <= 0.0 || fogDensity < 0.0) {
            throw new IllegalArgumentException("Kamerahöhe positiv, Nebeldichte nicht negativ");
        }
        this.width = width;
        this.height = height;
        this.horizonRow = horizonRow;
        this.cameraHeight = cameraHeight;
        this.fogDensity = fogDensity;
        this.skyTop = skyTop;
        this.skyHorizon = skyHorizon;
        this.groundA = groundA;
        this.groundB = groundB;
    }

    /**
     * Rendert die komplette Ebene.
     *
     * @return Pixel als {@code ARGB}, zeilenweise von oben nach unten
     */
    public int[] render() {
        int[] out = new int[width * height];
        double focal = width / 2.0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                out[y * width + x] = y < horizonRow
                        ? lerp(skyTop, skyHorizon, y / horizonRow)
                        : groundPixel(x, y, focal);
            }
        }
        return out;
    }

    private int groundPixel(int x, int y, double focal) {
        double dy = y - horizonRow + 0.5;
        double z = cameraHeight / dy;
        double worldX = (x - width / 2.0) * z / focal;
        boolean checker = (Math.floor(worldX) + Math.floor(z)) % 2 == 0;
        int ground = checker ? groundA : groundB;
        double fog = 1.0 - Math.exp(-fogDensity * z);
        return lerp(ground, skyHorizon, fog);
    }

    private static int lerp(int a, int b, double t) {
        double k = Math.max(0.0, Math.min(1.0, t));
        int r = channel(a, 16, b, 16, k);
        int g = channel(a, 8, b, 8, k);
        int bl = channel(a, 0, b, 0, k);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static int channel(int a, int shiftA, int b, int shiftB, double k) {
        double ca = (a >> shiftA) & 0xFF;
        double cb = (b >> shiftB) & 0xFF;
        return (int) Math.round(ca + (cb - ca) * k);
    }
}
