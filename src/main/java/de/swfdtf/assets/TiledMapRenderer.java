package de.swfdtf.assets;

import de.swfdtf.assets.TiledMap.GroupLayer;
import de.swfdtf.assets.TiledMap.ImageLayer;
import de.swfdtf.assets.TiledMap.Layer;
import de.swfdtf.assets.TiledMap.MapObject;
import de.swfdtf.assets.TiledMap.ObjectLayer;
import de.swfdtf.assets.TiledMap.TileLayer;
import de.swfdtf.assets.TiledMap.Tileset;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Software-Renderer für {@link TiledMap}s mit pixelgenauer Kachelplatzierung nach den Regeln des Tiled-Editors
 * ({@code #5635}).
 *
 * <p>Regeln: Kachel (x, y) liegt bei {@code (x * tileWidth, y * tileHeight)} plus Ebenenversatz; größere Tileset-
 * Kacheln sind an der unteren linken Zellenecke ausgerichtet; die Zeichenreihenfolge folgt {@code renderorder};
 * Flip-Flags werden in der Reihenfolge Diagonale, Horizontale, Vertikale angewandt (damit ergibt D+H eine Drehung um
 * 90° im Uhrzeigersinn, H+V 180°, D+V 270°); Ebenen- und Gruppendeckkraft sowie -versatz werden akkumuliert;
 * unsichtbare Ebenen entfallen. Kachelobjekte (Objekte mit {@code gid}) werden in Originalgröße mit der unteren
 * linken Ecke bei {@code (x, y)} gezeichnet; Formobjekte (Rechteck, Ellipse, Polygon …) sind Editor-Overlays und
 * werden nicht gerendert. Die Komposition ist „Source over“ auf nicht vormultiplizierten ARGB-Pixeln.</p>
 */
public final class TiledMapRenderer {

    private TiledMapRenderer() {
    }

    /**
     * Rendert die Karte.
     *
     * @param map Karte
     * @param images liefert Bilder zu Tileset- und Bildebenen-Pfaden (kann {@code null} für fehlende Bilder
     *         liefern)
     * @return Bild der Größe {@code width * tileWidth} × {@code height * tileHeight}
     * @throws IllegalArgumentException wenn ein benötigtes Tileset-Bild fehlt
     */
    public static TileImage render(TiledMap map, Function<String, TileImage> images) {
        Objects.requireNonNull(images, "images");
        int width = map.width() * map.tileWidth();
        int height = map.height() * map.tileHeight();
        int[] canvas = new int[width * height];
        if (map.backgroundColor() != null) {
            Arrays.fill(canvas, parseColor(map.backgroundColor()));
        }
        drawLayers(map, map.layers(), 0, 0, 1.0, images, canvas, width, height);
        return new TileImage(width, height, canvas);
    }

    private static void drawLayers(TiledMap map, List<Layer> layers, double offsetX, double offsetY, double opacity,
            Function<String, TileImage> images, int[] canvas, int width, int height) {
        for (Layer layer : layers) {
            if (!layer.visible()) {
                continue;
            }
            double ox = offsetX + layer.offsetX();
            double oy = offsetY + layer.offsetY();
            double op = opacity * layer.opacity();
            switch (layer) {
                case TileLayer tiles -> drawTileLayer(map, tiles, (int) Math.round(ox), (int) Math.round(oy), op,
                        images, canvas, width, height);
                case ImageLayer image -> {
                    TileImage img = image.image().isEmpty() ? null : images.apply(image.image());
                    if (img != null) {
                        blit(canvas, width, height, img, 0, 0, img.width(), img.height(), false, false, false,
                                (int) Math.round(ox), (int) Math.round(oy), op);
                    }
                }
                case GroupLayer group -> drawLayers(map, group.layers(), ox, oy, op, images, canvas, width, height);
                case ObjectLayer objects -> {
                    for (MapObject object : objects.objects()) {
                        if (object.visible() && object.gid() != 0) {
                            drawGid(map, object.gid(), (int) Math.round(ox + object.x()),
                                    (int) Math.round(oy + object.y()), op, images, canvas, width, height);
                        }
                    }
                }
            }
        }
    }

    private static void drawTileLayer(TiledMap map, TileLayer layer, int ox, int oy, double opacity,
            Function<String, TileImage> images, int[] canvas, int width, int height) {
        String order = map.renderOrder();
        boolean down = order.endsWith("down");
        boolean right = order.startsWith("right");
        int[] gids = layer.gids();
        for (int j = 0; j < layer.height(); j++) {
            int y = down ? j : layer.height() - 1 - j;
            for (int i = 0; i < layer.width(); i++) {
                int x = right ? i : layer.width() - 1 - i;
                int gid = gids[y * layer.width() + x];
                if ((gid & TiledMap.GID_MASK) != 0) {
                    drawGid(map, Integer.toUnsignedLong(gid), ox + x * map.tileWidth(),
                            oy + (y + 1) * map.tileHeight(), opacity, images, canvas, width, height);
                }
            }
        }
    }

    /** Zeichnet eine Kachel, deren untere linke Ecke bei {@code (x, bottom)} liegt. */
    private static void drawGid(TiledMap map, long rawGid, int x, int bottom, double opacity,
            Function<String, TileImage> images, int[] canvas, int width, int height) {
        int gid = (int) (rawGid & TiledMap.GID_MASK);
        Tileset tileset = null;
        for (Tileset candidate : map.tilesets()) {
            if (candidate.firstGid() <= gid) {
                tileset = candidate;
            }
        }
        if (tileset == null) {
            return;
        }
        int local = gid - tileset.firstGid();
        if (local >= tileset.tileCount() || tileset.columns() <= 0) {
            return;
        }
        TileImage image = images.apply(tileset.image());
        if (image == null) {
            throw new IllegalArgumentException("Tileset-Bild fehlt: " + tileset.image());
        }
        int sx = tileset.margin() + (local % tileset.columns()) * (tileset.tileWidth() + tileset.spacing());
        int sy = tileset.margin() + (local / tileset.columns()) * (tileset.tileHeight() + tileset.spacing());
        boolean flipH = (rawGid & TiledMap.FLIP_HORIZONTAL) != 0;
        boolean flipV = (rawGid & TiledMap.FLIP_VERTICAL) != 0;
        boolean flipD = (rawGid & TiledMap.FLIP_DIAGONAL) != 0;
        int destHeight = flipD ? tileset.tileWidth() : tileset.tileHeight();
        blit(canvas, width, height, image, sx, sy, tileset.tileWidth(), tileset.tileHeight(), flipH, flipV, flipD,
                x, bottom - destHeight, opacity);
    }

    /** Kopiert ein Quellrechteck mit Flips an {@code (dx, dy)} (obere linke Ecke). */
    private static void blit(int[] canvas, int width, int height, TileImage src, int sx, int sy, int w, int h,
            boolean flipH, boolean flipV, boolean flipD, int dx, int dy, double opacity) {
        int destW = flipD ? h : w;
        int destH = flipD ? w : h;
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                int x = px;
                int y = py;
                int bw = w;
                int bh = h;
                if (flipD) {
                    x = py;
                    y = px;
                    bw = destW;
                    bh = destH;
                }
                if (flipH) {
                    x = bw - 1 - x;
                }
                if (flipV) {
                    y = bh - 1 - y;
                }
                int tx = dx + x;
                int ty = dy + y;
                int srcX = sx + px;
                int srcY = sy + py;
                if (tx < 0 || ty < 0 || tx >= width || ty >= height || srcX >= src.width() || srcY >= src.height()) {
                    continue;
                }
                canvas[ty * width + tx] = over(canvas[ty * width + tx], src.pixel(srcX, srcY), opacity);
            }
        }
    }

    private static int over(int dst, int src, double opacity) {
        int a = src >>> 24;
        if (a == 0) {
            return dst;
        }
        if (a == 255 && opacity >= 1.0) {
            return src;
        }
        double sa = a / 255.0 * opacity;
        double da = (dst >>> 24) / 255.0;
        double oa = sa + da * (1 - sa);
        if (oa <= 0) {
            return 0;
        }
        int out = (int) Math.round(oa * 255) << 24;
        for (int shift = 16; shift >= 0; shift -= 8) {
            double sc = (src >>> shift) & 0xFF;
            double dc = (dst >>> shift) & 0xFF;
            out |= (int) Math.round((sc * sa + dc * da * (1 - sa)) / oa) << shift;
        }
        return out;
    }

    private static int parseColor(String text) {
        String hex = text.startsWith("#") ? text.substring(1) : text;
        long value = Long.parseLong(hex, 16);
        return hex.length() <= 6 ? (int) (0xFF000000L | value) : (int) value;
    }
}
