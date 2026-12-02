package de.swfdtf.assets;

import de.swfdtf.assets.TiledMap.Layer;
import de.swfdtf.assets.TiledMap.MapObject;
import de.swfdtf.assets.TiledMap.ObjectLayer;
import de.swfdtf.assets.TiledMap.Shape;
import de.swfdtf.assets.TiledMap.TileLayer;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des {@link TiledMapImporter} und {@link TiledMapRenderer} ({@code #5635}). Die Karten sind im Format der
 * Tiled-Dokumentation (TMX/TMJ) von Hand erzeugt; die Referenzbilder werden im Test unabhängig vom Renderer aus den
 * dokumentierten Flip-/Rotationsregeln berechnet.
 */
class TiledMapImporterTest {

    private static final int T = 4;
    private static final long H = TiledMap.FLIP_HORIZONTAL;
    private static final long V = TiledMap.FLIP_VERTICAL;
    private static final long D = TiledMap.FLIP_DIAGONAL;

    /** 5x3-Karte mit allen Flip-Kombinationen, rohe IDs inklusive Flags. */
    private static final long[] DATA = {
        1, 2, 3, 4, 5,
        6, 7, 8, 0, 1 | H,
        2 | V, 3 | D, 4 | D | H, 5 | H | V, 6 | D | V,
    };
    private static final long[] DATA_OVERLAY = {
        0, 0, 0, 0, 0,
        0, 8 | D | H | V, 0, 0, 0,
        0, 0, 0, 0, 0,
    };

    /** Tileset-Bild 16x8 (4x2 Kacheln à 4x4) als PPM; Pixel sind pro Position eindeutig. */
    private static byte[] tilesetPpm() {
        byte[] header = "P6\n16 8\n255\n".getBytes(StandardCharsets.US_ASCII);
        byte[] data = Arrays.copyOf(header, header.length + 16 * 8 * 3);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) {
                int o = header.length + 3 * (y * 16 + x);
                data[o] = (byte) (x * 15 + 10);
                data[o + 1] = (byte) (y * 30 + 10);
                data[o + 2] = (byte) ((x * 7 + y * 13) & 0xFF);
            }
        }
        return data;
    }

    private static TileImage tilesetImage() {
        ImportResult result = AssetImporter.execute(new PpmTextureImporter(), AssetGuid.newGuid(), tilesetPpm(),
                ImportSettings.EMPTY);
        return TileImage.fromKtex(result.artifact(PpmTextureImporter.ARTIFACT));
    }

    private static final String TILESET_TMX = "<tileset firstgid=\"1\" name=\"terrain\" tilewidth=\"4\""
            + " tileheight=\"4\" tilecount=\"8\" columns=\"4\">"
            + "<image source=\"terrain.png\" width=\"16\" height=\"8\"/>"
            + "<tile id=\"2\" type=\"water\"><properties><property name=\"walkable\" type=\"bool\" value=\"false\"/>"
            + "</properties></tile></tileset>";

    private static String encode(long[] data, String encoding) throws IOException {
        ByteBuffer buffer = ByteBuffer.allocate(data.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (long gid : data) {
            buffer.putInt((int) gid);
        }
        byte[] raw = buffer.array();
        return switch (encoding) {
            case "csv" -> Arrays.stream(data).mapToObj(Long::toString).collect(Collectors.joining(","));
            case "base64" -> Base64.getEncoder().encodeToString(raw);
            case "zlib" -> Base64.getEncoder().encodeToString(compress(new ByteArrayOutputStream(), raw, true));
            case "gzip" -> Base64.getEncoder().encodeToString(compress(new ByteArrayOutputStream(), raw, false));
            default -> throw new IllegalArgumentException(encoding);
        };
    }

    private static byte[] compress(ByteArrayOutputStream sink, byte[] raw, boolean zlib) throws IOException {
        try (OutputStream out = zlib ? new DeflaterOutputStream(sink) : new GZIPOutputStream(sink)) {
            out.write(raw);
        }
        return sink.toByteArray();
    }

    private static String dataElement(long[] data, String variant) throws IOException {
        return switch (variant) {
            case "csv" -> "<data encoding=\"csv\">\n" + encode(data, "csv") + "\n</data>";
            case "base64" -> "<data encoding=\"base64\">" + encode(data, "base64") + "</data>";
            case "zlib" -> "<data encoding=\"base64\" compression=\"zlib\">" + encode(data, "zlib") + "</data>";
            case "gzip" -> "<data encoding=\"base64\" compression=\"gzip\">" + encode(data, "gzip") + "</data>";
            case "xml" -> "<data>" + Arrays.stream(data).mapToObj(g -> "<tile gid=\"" + g + "\"/>")
                    .collect(Collectors.joining()) + "</data>";
            default -> throw new IllegalArgumentException(variant);
        };
    }

    private static String tmx(String variant, String tilesetXml) throws IOException {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <map version="1.10" tiledversion="1.10.2" orientation="orthogonal" renderorder="right-down"
                     width="5" height="3" tilewidth="4" tileheight="4" infinite="0" nextlayerid="6" nextobjectid="3">
                 <properties><property name="author" value="KAGAYAKI"/>
                  <property name="difficulty" type="int" value="3"/></properties>
                 %s
                 <imagelayer id="1" name="sky" offsetx="0" offsety="0"><image source="sky.png" width="20" height="12"/>
                 </imagelayer>
                 <layer id="2" name="ground" width="5" height="3"><properties>
                  <property name="solid" type="bool" value="true"/></properties>%s</layer>
                 <layer id="3" name="overlay" width="5" height="3">%s</layer>
                 <objectgroup id="4" name="things">
                  <object id="1" name="spawn" type="point" x="2" y="2"><point/></object>
                  <object id="2" name="zone" x="4" y="4" width="8" height="4"><polygon points="0,0 8,0 8,4"/>
                   <properties><property name="damage" type="float" value="1.5"/></properties></object>
                 </objectgroup>
                </map>
                """.formatted(tilesetXml, dataElement(DATA, variant), dataElement(DATA_OVERLAY, variant));
    }

    private static String dataJson(long[] data, boolean base64) {
        return base64 ? "\"" + safe(() -> encode(data, "zlib")) + "\",\"encoding\":\"base64\","
                + "\"compression\":\"zlib\"" : Arrays.toString(data);
    }

    private static String tmj(boolean base64, String tileset) {
        return """
                {"type":"map","version":"1.10","orientation":"orthogonal","renderorder":"right-down","infinite":false,
                 "width":5,"height":3,"tilewidth":4,"tileheight":4,
                 "properties":[{"name":"author","type":"string","value":"KAGAYAKI"},
                               {"name":"difficulty","type":"int","value":3}],
                 "tilesets":[%s],
                 "layers":[
                  {"id":1,"name":"sky","type":"imagelayer","image":"sky.png","visible":true,"opacity":1,
                   "offsetx":0,"offsety":0},
                  {"id":2,"name":"ground","type":"tilelayer","width":5,"height":3,"visible":true,"opacity":1,
                   "properties":[{"name":"solid","type":"bool","value":true}],"data":%s},
                  {"id":3,"name":"overlay","type":"tilelayer","width":5,"height":3,"visible":true,"opacity":1,
                   "data":%s},
                  {"id":4,"name":"things","type":"objectgroup","visible":true,"opacity":1,"objects":[
                   {"id":1,"name":"spawn","type":"point","x":2,"y":2,"point":true,"width":0,"height":0},
                   {"id":2,"name":"zone","x":4,"y":4,"width":8,"height":4,
                    "polygon":[{"x":0,"y":0},{"x":8,"y":0},{"x":8,"y":4}],
                    "properties":[{"name":"damage","type":"float","value":1.5}]}]}
                 ]}
                """.formatted(tileset, dataJson(DATA, base64), dataJson(DATA_OVERLAY, base64));
    }

    private interface IoSupplier {
        String get() throws IOException;
    }

    private static String safe(IoSupplier supplier) {
        try {
            return supplier.get();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static final String TILESET_TMJ = "{\"firstgid\":1,\"name\":\"terrain\",\"tilewidth\":4,\"tileheight\":4,"
            + "\"tilecount\":8,\"columns\":4,\"image\":\"terrain.png\",\"imagewidth\":16,\"imageheight\":8,"
            + "\"tiles\":[{\"id\":2,\"type\":\"water\",\"properties\":[{\"name\":\"walkable\",\"type\":\"bool\","
            + "\"value\":false}]}]}";

    // ------------------------------------------------------------------ Referenzrenderer

    /** Quellpixel der Kachel {@code id} an (x, y) nach den dokumentierten Flip-/Rotationsregeln von Tiled. */
    private static int expectedPixel(TileImage image, long raw, int x, int y) {
        int local = (int) (raw & TiledMap.GID_MASK) - 1;
        int ox = (local % 4) * T;
        int oy = (local / 4) * T;
        boolean h = (raw & H) != 0;
        boolean v = (raw & V) != 0;
        boolean d = (raw & D) != 0;
        int sx;
        int sy;
        if (!d) {
            sx = h ? T - 1 - x : x;
            sy = v ? T - 1 - y : y;
        } else if (h && !v) { // 90 Grad im Uhrzeigersinn
            sx = y;
            sy = T - 1 - x;
        } else if (!h && v) { // 270 Grad im Uhrzeigersinn
            sx = T - 1 - y;
            sy = x;
        } else if (h) { // D+H+V: Spiegelung an der Nebendiagonale
            sx = T - 1 - y;
            sy = T - 1 - x;
        } else { // nur D: Spiegelung an der Hauptdiagonale
            sx = y;
            sy = x;
        }
        return image.pixel(ox + sx, oy + sy);
    }

    private static int[] expectedFrame(TileImage tiles, TileImage sky) {
        int w = 5 * T;
        int hgt = 3 * T;
        int[] frame = new int[w * hgt];
        for (int y = 0; y < hgt; y++) {
            for (int x = 0; x < w; x++) {
                frame[y * w + x] = x < sky.width() && y < sky.height() ? sky.pixel(x, y) : 0;
            }
        }
        for (long[] layer : new long[][] {DATA, DATA_OVERLAY}) {
            for (int cy = 0; cy < 3; cy++) {
                for (int cx = 0; cx < 5; cx++) {
                    long raw = layer[cy * 5 + cx];
                    if ((raw & TiledMap.GID_MASK) == 0) {
                        continue;
                    }
                    for (int y = 0; y < T; y++) {
                        for (int x = 0; x < T; x++) {
                            frame[(cy * T + y) * w + cx * T + x] = expectedPixel(tiles, raw, x, y);
                        }
                    }
                }
            }
        }
        return frame;
    }

    private static TileImage sky() {
        int[] pixels = new int[20 * 12];
        Arrays.fill(pixels, 0xFF102030);
        return new TileImage(20, 12, pixels);
    }

    private static Function<String, TileImage> images(TileImage tiles) {
        return path -> path.equals("terrain.png") ? tiles : path.equals("sky.png") ? sky() : null;
    }

    private static byte[] importMap(String source, Function<String, byte[]> resolver) {
        return AssetImporter.execute(new TiledMapImporter(resolver), AssetGuid.newGuid(),
                source.getBytes(StandardCharsets.UTF_8), ImportSettings.EMPTY).artifact(TiledMapImporter.ARTIFACT);
    }

    // ------------------------------------------------------------------ Tests

    /** Akzeptanz: Beispielkarten importieren und rendern kachelgenau (alle Kodierungen, TMX und TMJ). */
    @Test
    void sampleMapsImportAndRenderTileExactlyInEveryEncoding() throws IOException {
        TileImage tiles = tilesetImage();
        int[] expected = expectedFrame(tiles, sky());
        byte[] reference = null;
        for (String variant : List.of("csv", "base64", "zlib", "gzip", "xml")) {
            byte[] artifact = importMap(tmx(variant, TILESET_TMX), null);
            reference = reference == null ? artifact : reference;
            assertArrayEquals(reference, artifact, "TMX/" + variant + " muss dasselbe Artefakt liefern");
            TiledMap map = TiledMapReader.read(artifact, null);
            assertArrayEquals(expected, TiledMapRenderer.render(map, images(tiles)).argb(), "TMX/" + variant);
        }
        for (boolean base64 : new boolean[] {false, true}) {
            byte[] artifact = importMap(tmj(base64, TILESET_TMJ), null);
            assertArrayEquals(reference, artifact, "TMJ base64=" + base64 + " muss dasselbe Artefakt liefern");
        }
    }

    @Test
    void externalTilesetsAreResolvedAndEmbedded() throws IOException {
        TileImage tiles = tilesetImage();
        String tsx = TILESET_TMX.replace("firstgid=\"1\" ", "");
        byte[] inline = importMap(tmx("csv", TILESET_TMX), null);
        byte[] externalTmx = importMap(tmx("csv", "<tileset firstgid=\"1\" source=\"terrain.tsx\"/>"),
                name -> name.equals("terrain.tsx") ? tsx.getBytes(StandardCharsets.UTF_8) : null);
        assertArrayEquals(inline, externalTmx);
        String tsj = TILESET_TMJ.replace("\"firstgid\":1,", "");
        byte[] externalTmj = importMap(tmj(false, "{\"firstgid\":1,\"source\":\"terrain.tsj\"}"),
                name -> name.equals("terrain.tsj") ? tsj.getBytes(StandardCharsets.UTF_8) : null);
        assertArrayEquals(inline, externalTmj);
        assertThrows(IllegalArgumentException.class, () -> importMap(
                tmx("csv", "<tileset firstgid=\"1\" source=\"missing.tsx\"/>"), n -> null));
        assertEquals(5 * T, TiledMapRenderer.render(TiledMapReader.read(externalTmx, null), images(tiles)).width());
    }

    @Test
    void layersObjectsAndCustomPropertiesAreImported() throws IOException {
        TiledMap map = TiledMapReader.read(importMap(tmx("zlib", TILESET_TMX), null), null);
        assertEquals(5, map.width());
        assertEquals(List.of("author", "difficulty"), map.properties().stream().map(TiledMap.Property::name).toList());
        assertEquals("int", map.properties().get(1).type());
        assertEquals("3", map.properties().get(1).value());
        assertEquals("water", map.tilesets().get(0).tiles().get(0).type());
        assertEquals("false", map.tilesets().get(0).tiles().get(0).properties().get(0).value());
        List<Layer> layers = map.layers();
        assertEquals(List.of("sky", "ground", "overlay", "things"), layers.stream().map(Layer::name).toList());
        TileLayer ground = (TileLayer) layers.get(1);
        assertEquals("true", ground.properties().get(0).value());
        assertEquals(1 | H, Integer.toUnsignedLong(ground.gids()[9]));
        assertEquals(6 | D | V, Integer.toUnsignedLong(ground.gids()[14]));
        ObjectLayer objects = (ObjectLayer) layers.get(3);
        MapObject zone = objects.objects().get(1);
        assertEquals(Shape.POLYGON, zone.shape());
        assertEquals(3, zone.points().size());
        assertEquals("1.5", zone.properties().get(0).value());
        assertEquals(Shape.POINT, objects.objects().get(0).shape());
        // Normalform ist idempotent.
        byte[] canonical = map.toCanonicalJson();
        assertArrayEquals(canonical, TiledMapReader.read(canonical, null).toCanonicalJson());
    }

    @Test
    void layerOpacityOffsetVisibilityAndRenderOrderAreHonoured() {
        TileImage tiles = tilesetImage();
        TiledMap.Tileset ts = new TiledMap.Tileset(1, "t", T, T, 8, 4, 0, 0, "terrain.png", 16, 8, List.of(),
                List.of());
        TileLayer solid = new TileLayer(1, "a", true, 1.0, 0, 0, List.of(), 1, 1, new int[] {1});
        TileLayer half = new TileLayer(2, "b", true, 0.5, 2, 0, List.of(), 1, 1, new int[] {2});
        TileLayer hidden = new TileLayer(3, "c", false, 1.0, 0, 0, List.of(), 1, 1, new int[] {3});
        TiledMap map = new TiledMap(2, 1, T, T, "right-down", "#FF000000", List.of(), List.of(ts),
                List.of(solid, half, hidden));
        TileImage out = TiledMapRenderer.render(map, images(tiles));
        assertEquals(8, out.width());
        assertEquals(tiles.pixel(0, 0), out.pixel(0, 0));
        int under = tiles.pixel(2, 0);
        int over = tiles.pixel(T, 0);
        // Pixel x=2: 'half' liegt um 2 Pixel versetzt, deckt die rechte Hälfte der ersten Kachel zu 50 %.
        int expectedRed = (int) Math.round(((over >> 16) & 0xFF) * 0.5 + ((under >> 16) & 0xFF) * 0.5);
        assertEquals(expectedRed, (out.pixel(2, 0) >> 16) & 0xFF);
        assertEquals(0xFF000000, out.pixel(7, 3) & 0xFF000000);
        TiledMap leftUp = new TiledMap(1, 1, T, T, "left-up", null, List.of(), List.of(ts), List.of(solid));
        assertEquals(tiles.pixel(0, 0), TiledMapRenderer.render(leftUp, images(tiles)).pixel(0, 0));
    }

    @Test
    void unsupportedFeaturesAreRejectedClearly() throws IOException {
        String hex = tmx("csv", TILESET_TMX).replace("orthogonal", "hexagonal");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> importMap(hex, null)).getMessage()
                .contains("orthogonale"));
        String infinite = tmx("csv", TILESET_TMX).replace("infinite=\"0\"", "infinite=\"1\"");
        assertThrows(IllegalArgumentException.class, () -> importMap(infinite, null));
        String zstd = tmx("zlib", TILESET_TMX).replace("compression=\"zlib\"", "compression=\"zstd\"");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> importMap(zstd, null)).getMessage()
                .contains("zstd"));
        assertThrows(IllegalArgumentException.class, () -> importMap("kein tiled", null));
        String doctype = "<!DOCTYPE map [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><map/>";
        assertThrows(IllegalArgumentException.class, () -> importMap(doctype, null));
        String truncated = tmx("base64", TILESET_TMX).replaceFirst("(<data encoding=\"base64\">)[^<]{12}", "$1AAAA");
        assertThrows(IllegalArgumentException.class, () -> importMap(truncated, null));
    }
}
