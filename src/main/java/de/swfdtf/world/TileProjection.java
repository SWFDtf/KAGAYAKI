package de.swfdtf.world;

/**
 * Einheitlicher Adapter zwischen Kachelkoordinaten und Weltkoordinaten für orthogonale, isometrische (2:1-Diamond),
 * gestaffelt-isometrische und hexagonale (Pointy-/Flat-Top) Raster inklusive Screen-to-Tile-Picking ({@code #3830}).
 *
 * <p>Konvention: {@link #tileToWorld(int, int)} liefert den <b>Mittelpunkt</b> der Kachel; Kachel {@code (0, 0)}
 * liegt mit ihrem Mittelpunkt im Ursprung, die Y-Achse zeigt nach unten (Bildschirmkonvention). Alle Modi
 * unterstützen negative Koordinaten. Die Hex-Raster verwenden „Odd-R“- (Pointy) bzw. „Odd-Q“-Offsetkoordinaten
 * (ungerade Zeilen bzw. Spalten sind um eine halbe Kachel versetzt), die gestaffelte Isometrie versetzt ungerade
 * Zeilen um eine halbe Kachelbreite (Tiled-Konvention, Stagger-Achse Y). Bei Hex-Rastern mit ungleichmäßigem
 * Seitenverhältnis wird das Raster affin gestreckt, Picking bleibt exakt.</p>
 *
 * <p>Unveränderlich und thread-sicher.</p>
 */
public final class TileProjection {

    /** Projektionsmodus. */
    public enum Mode {
        /** Rechteckraster. */
        ORTHOGONAL,
        /** Isometrisches 2:1-Diamantraster, {@code x} nach rechts-unten, {@code y} nach links-unten. */
        ISOMETRIC,
        /** Gestaffelt-isometrisch (Diamant-Kacheln in versetzten Zeilen). */
        STAGGERED_ISOMETRIC,
        /** Hexagone mit Spitze nach oben, Odd-R-Offset. */
        HEX_POINTY,
        /** Hexagone mit flacher Oberkante, Odd-Q-Offset. */
        HEX_FLAT
    }

    /**
     * Kachelkoordinate.
     *
     * @param x Spalte
     * @param y Zeile
     */
    public record TilePos(int x, int y) {
    }

    /**
     * Weltkoordinate.
     *
     * @param x horizontale Position
     * @param y vertikale Position (nach unten wachsend)
     */
    public record WorldPos(double x, double y) {
    }

    private static final double SQRT3 = Math.sqrt(3.0);

    private final Mode mode;
    private final double tileWidth;
    private final double tileHeight;

    /**
     * Erzeugt eine Projektion.
     *
     * @param mode       Projektionsmodus
     * @param tileWidth  Kachelbreite (positiv, bei Hex: Flachbreite der umschließenden Box)
     * @param tileHeight Kachelhöhe (positiv)
     * @throws IllegalArgumentException bei nicht positiver Größe
     */
    public TileProjection(Mode mode, double tileWidth, double tileHeight) {
        if (!(tileWidth > 0.0) || !(tileHeight > 0.0)
                || Double.isInfinite(tileWidth) || Double.isInfinite(tileHeight)) {
            throw new IllegalArgumentException("Kachelgröße muss endlich und positiv sein");
        }
        this.mode = mode;
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
    }

    /**
     * Projektionsmodus.
     *
     * @return Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Kachelbreite.
     *
     * @return Breite
     */
    public double tileWidth() {
        return tileWidth;
    }

    /**
     * Kachelhöhe.
     *
     * @return Höhe
     */
    public double tileHeight() {
        return tileHeight;
    }

    /**
     * Mittelpunkt einer Kachel in Weltkoordinaten.
     *
     * @param tx Kachelspalte
     * @param ty Kachelzeile
     * @return Weltposition des Kachelmittelpunkts
     */
    public WorldPos tileToWorld(int tx, int ty) {
        switch (mode) {
            case ORTHOGONAL:
                return new WorldPos(tx * tileWidth, ty * tileHeight);
            case ISOMETRIC:
                return new WorldPos((tx - ty) * tileWidth * 0.5, (tx + ty) * tileHeight * 0.5);
            case STAGGERED_ISOMETRIC:
                return new WorldPos(tx * tileWidth + ((ty & 1) != 0 ? tileWidth * 0.5 : 0.0), ty * tileHeight * 0.5);
            case HEX_POINTY: {
                int q = tx - ((ty - (ty & 1)) >> 1);
                double unitX = SQRT3 * (q + ty * 0.5);
                double unitY = 1.5 * ty;
                return new WorldPos(unitX * (tileWidth / SQRT3), unitY * (tileHeight * 0.5));
            }
            default: {
                int r = ty - ((tx - (tx & 1)) >> 1);
                double unitX = 1.5 * tx;
                double unitY = SQRT3 * (r + tx * 0.5);
                return new WorldPos(unitX * (tileWidth * 0.5), unitY * (tileHeight / SQRT3));
            }
        }
    }

    /**
     * Kachel unter einem Weltpunkt (Picking).
     *
     * @param wx Weltposition X
     * @param wy Weltposition Y
     * @return Kachelkoordinate
     */
    public TilePos worldToTile(double wx, double wy) {
        switch (mode) {
            case ORTHOGONAL:
                return new TilePos(roundCell(wx / tileWidth), roundCell(wy / tileHeight));
            case ISOMETRIC: {
                double u = wx / (tileWidth * 0.5);
                double v = wy / (tileHeight * 0.5);
                return new TilePos(roundCell((u + v) * 0.5), roundCell((v - u) * 0.5));
            }
            case STAGGERED_ISOMETRIC:
                return pickStaggered(wx, wy);
            case HEX_POINTY: {
                double x = wx / (tileWidth / SQRT3);
                double y = wy / (tileHeight * 0.5);
                int[] axial = cubeRound(SQRT3 / 3.0 * x - y / 3.0, 2.0 / 3.0 * y);
                int row = axial[1];
                return new TilePos(axial[0] + ((row - (row & 1)) >> 1), row);
            }
            default: {
                double x = wx / (tileWidth * 0.5);
                double y = wy / (tileHeight / SQRT3);
                int[] axial = cubeRound(2.0 / 3.0 * x, -x / 3.0 + SQRT3 / 3.0 * y);
                int col = axial[0];
                return new TilePos(col, axial[1] + ((col - (col & 1)) >> 1));
            }
        }
    }

    private static int roundCell(double value) {
        return (int) Math.floor(value + 0.5);
    }

    /** Wählt unter den Kandidaten der umliegenden Zeilen die Raute mit der kleinsten Diamant-Norm. */
    private TilePos pickStaggered(double wx, double wy) {
        double halfW = tileWidth * 0.5;
        double halfH = tileHeight * 0.5;
        int baseRow = (int) Math.floor(wy / halfH);
        int bestX = 0;
        int bestY = 0;
        double best = Double.POSITIVE_INFINITY;
        for (int row = baseRow - 1; row <= baseRow + 2; row++) {
            double shift = (row & 1) != 0 ? halfW : 0.0;
            int col = roundCell((wx - shift) / tileWidth);
            double dx = Math.abs(wx - (col * tileWidth + shift)) / halfW;
            double dy = Math.abs(wy - row * halfH) / halfH;
            double norm = dx + dy;
            if (norm < best) {
                best = norm;
                bestX = col;
                bestY = row;
            }
        }
        return new TilePos(bestX, bestY);
    }

    /** Rundet gebrochene Axialkoordinaten über Würfelkoordinaten auf das nächste Hexagon. */
    private static int[] cubeRound(double q, double r) {
        double x = q;
        double z = r;
        double y = -x - z;
        double rx = Math.rint(x);
        double ry = Math.rint(y);
        double rz = Math.rint(z);
        double dx = Math.abs(rx - x);
        double dy = Math.abs(ry - y);
        double dz = Math.abs(rz - z);
        if (dx > dy && dx > dz) {
            rx = -ry - rz;
        } else if (dy > dz) {
            ry = -rx - rz;
        } else {
            rz = -rx - ry;
        }
        return new int[] {(int) rx, (int) rz};
    }
}
