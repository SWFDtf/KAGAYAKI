package de.swfdtf.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.assets.TiledMap.GroupLayer;
import de.swfdtf.assets.TiledMap.ImageLayer;
import de.swfdtf.assets.TiledMap.Layer;
import de.swfdtf.assets.TiledMap.MapObject;
import de.swfdtf.assets.TiledMap.ObjectLayer;
import de.swfdtf.assets.TiledMap.Point;
import de.swfdtf.assets.TiledMap.Property;
import de.swfdtf.assets.TiledMap.Shape;
import de.swfdtf.assets.TiledMap.TileInfo;
import de.swfdtf.assets.TiledMap.TileLayer;
import de.swfdtf.assets.TiledMap.Tileset;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Liest Tiled-Karten im XML-Format (TMX) und im JSON-Format (TMJ) in ein {@link TiledMap} ({@code #5635}).
 *
 * <p>Unterstützt: orthogonale, endliche Karten; Kachel-Daten als CSV, Base64 (unkomprimiert, gzip, zlib) bzw. als
 * {@code <tile gid>}-Elemente und JSON-Zahlenfelder; Objekt-, Bild- und Gruppenebenen; eingebettete und externe
 * (TSX/TSJ, über den Resolver) Bild-Tilesets; Eigenschaften. Nicht unterstützt und mit
 * {@link IllegalArgumentException} abgewiesen: andere Orientierungen, unendliche Karten (Chunks), Zstandard,
 * Bildsammlungs-Tilesets. XML wird ohne DTD und ohne externe Entitäten geparst.</p>
 */
public final class TiledMapReader {

    private TiledMapReader() {
    }

    /**
     * Liest eine Karte; das Format (TMX/TMJ) wird am ersten Zeichen erkannt.
     *
     * @param source Quellbytes
     * @param resolver löst externe Tileset-Verweise ({@code source}) zu Bytes auf; darf {@code null} sein
     * @return Karte
     * @throws IllegalArgumentException bei ungültigen oder nicht unterstützten Quellen
     */
    public static TiledMap read(byte[] source, Function<String, byte[]> resolver) {
        String text = new String(source, StandardCharsets.UTF_8).strip();
        if (text.startsWith("﻿")) {
            text = text.substring(1).strip();
        }
        try {
            if (text.startsWith("<")) {
                return readXml(text, resolver);
            }
            if (text.startsWith("{")) {
                return readJson(JsonParser.parseString(text).getAsJsonObject(), resolver);
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException | IOException e) {
            throw new IllegalArgumentException("Tiled-Karte ungültig: " + e.getMessage(), e);
        }
        throw new IllegalArgumentException("Weder TMX (XML) noch TMJ (JSON)");
    }

    // ------------------------------------------------------------------ JSON

    private static TiledMap readJson(JsonObject map, Function<String, byte[]> resolver) throws IOException {
        checkOrthogonal(string(map, "orientation", "orthogonal"), bool(map, "infinite", false));
        List<Tileset> tilesets = new ArrayList<>();
        for (JsonElement element : array(map, "tilesets")) {
            JsonObject ts = element.getAsJsonObject();
            if (ts.has("source")) {
                byte[] external = external(resolver, ts.get("source").getAsString());
                String text = new String(external, StandardCharsets.UTF_8).strip();
                int firstGid = ts.get("firstgid").getAsInt();
                tilesets.add(text.startsWith("<") ? xmlTileset(parseXml(text).getDocumentElement(), firstGid)
                        : jsonTileset(JsonParser.parseString(text).getAsJsonObject(), firstGid));
            } else {
                tilesets.add(jsonTileset(ts, ts.get("firstgid").getAsInt()));
            }
        }
        return new TiledMap(map.get("width").getAsInt(), map.get("height").getAsInt(),
                map.get("tilewidth").getAsInt(), map.get("tileheight").getAsInt(),
                string(map, "renderorder", "right-down"), map.has("backgroundcolor")
                        ? map.get("backgroundcolor").getAsString() : null,
                jsonProperties(map), sorted(tilesets), jsonLayers(array(map, "layers")));
    }

    private static Tileset jsonTileset(JsonObject ts, int firstGid) {
        if (!ts.has("image")) {
            throw new IllegalArgumentException("Bildsammlungs-Tilesets werden nicht unterstützt: "
                    + string(ts, "name", "?"));
        }
        List<TileInfo> tiles = new ArrayList<>();
        for (JsonElement element : array(ts, "tiles")) {
            JsonObject tile = element.getAsJsonObject();
            tiles.add(new TileInfo(tile.get("id").getAsInt(), string(tile, "type", string(tile, "class", "")),
                    jsonProperties(tile)));
        }
        int tw = ts.get("tilewidth").getAsInt();
        int th = ts.get("tileheight").getAsInt();
        int iw = ts.get("imagewidth").getAsInt();
        int ih = ts.get("imageheight").getAsInt();
        int spacing = integer(ts, "spacing", 0);
        int margin = integer(ts, "margin", 0);
        int columns = integer(ts, "columns", (iw - 2 * margin + spacing) / (tw + spacing));
        int count = integer(ts, "tilecount", columns * ((ih - 2 * margin + spacing) / (th + spacing)));
        return new Tileset(firstGid, string(ts, "name", ""), tw, th, count, columns, spacing, margin,
                ts.get("image").getAsString(), iw, ih, jsonProperties(ts), tiles);
    }

    private static List<Layer> jsonLayers(JsonArray layers) throws IOException {
        List<Layer> result = new ArrayList<>();
        int index = 0;
        for (JsonElement element : layers) {
            JsonObject l = element.getAsJsonObject();
            int id = integer(l, "id", ++index);
            String name = string(l, "name", "");
            boolean visible = bool(l, "visible", true);
            double opacity = number(l, "opacity", 1.0);
            double ox = number(l, "offsetx", 0);
            double oy = number(l, "offsety", 0);
            List<Property> props = jsonProperties(l);
            switch (l.get("type").getAsString()) {
                case "tilelayer" -> {
                    int w = l.get("width").getAsInt();
                    int h = l.get("height").getAsInt();
                    result.add(new TileLayer(id, name, visible, opacity, ox, oy, props, w, h, jsonData(l, w, h)));
                }
                case "objectgroup" -> {
                    List<MapObject> objects = new ArrayList<>();
                    for (JsonElement o : array(l, "objects")) {
                        objects.add(jsonObject(o.getAsJsonObject()));
                    }
                    result.add(new ObjectLayer(id, name, visible, opacity, ox, oy, props, objects));
                }
                case "imagelayer" -> result.add(new ImageLayer(id, name, visible, opacity, ox, oy, props,
                        string(l, "image", "")));
                case "group" -> result.add(new GroupLayer(id, name, visible, opacity, ox, oy, props,
                        jsonLayers(array(l, "layers"))));
                default -> throw new IllegalArgumentException("Unbekannter Ebenentyp: " + l.get("type"));
            }
        }
        return result;
    }

    private static int[] jsonData(JsonObject layer, int width, int height) throws IOException {
        if (layer.has("chunks")) {
            throw new IllegalArgumentException("Unendliche Karten (Chunks) werden nicht unterstützt");
        }
        JsonElement data = layer.get("data");
        if (data.isJsonPrimitive()) {
            return decodeBinary(data.getAsString(), string(layer, "compression", ""), width * height);
        }
        JsonArray array = data.getAsJsonArray();
        int[] gids = new int[array.size()];
        for (int i = 0; i < gids.length; i++) {
            gids[i] = (int) array.get(i).getAsLong();
        }
        return gids;
    }

    private static MapObject jsonObject(JsonObject o) {
        Shape shape = Shape.RECTANGLE;
        List<Point> points = new ArrayList<>();
        if (bool(o, "ellipse", false)) {
            shape = Shape.ELLIPSE;
        } else if (bool(o, "point", false)) {
            shape = Shape.POINT;
        } else if (o.has("polygon") || o.has("polyline")) {
            shape = o.has("polygon") ? Shape.POLYGON : Shape.POLYLINE;
            for (JsonElement p : o.getAsJsonArray(o.has("polygon") ? "polygon" : "polyline")) {
                points.add(new Point(p.getAsJsonObject().get("x").getAsDouble(),
                        p.getAsJsonObject().get("y").getAsDouble()));
            }
        }
        return new MapObject(o.get("id").getAsInt(), string(o, "name", ""), string(o, "type", string(o, "class", "")),
                number(o, "x", 0), number(o, "y", 0), number(o, "width", 0), number(o, "height", 0),
                number(o, "rotation", 0), o.has("gid") ? o.get("gid").getAsLong() : 0, bool(o, "visible", true),
                shape, points, jsonProperties(o));
    }

    private static List<Property> jsonProperties(JsonObject owner) {
        List<Property> result = new ArrayList<>();
        for (JsonElement element : array(owner, "properties")) {
            JsonObject p = element.getAsJsonObject();
            result.add(new Property(p.get("name").getAsString(), string(p, "type", "string"),
                    p.has("value") ? p.get("value").getAsString() : ""));
        }
        return result;
    }

    private static JsonArray array(JsonObject o, String key) {
        return o.has(key) ? o.getAsJsonArray(key) : new JsonArray();
    }

    private static String string(JsonObject o, String key, String fallback) {
        return o.has(key) ? o.get(key).getAsString() : fallback;
    }

    private static int integer(JsonObject o, String key, int fallback) {
        return o.has(key) ? o.get(key).getAsInt() : fallback;
    }

    private static double number(JsonObject o, String key, double fallback) {
        return o.has(key) ? o.get(key).getAsDouble() : fallback;
    }

    private static boolean bool(JsonObject o, String key, boolean fallback) {
        return o.has(key) ? o.get(key).getAsBoolean() : fallback;
    }

    // ------------------------------------------------------------------ XML

    private static TiledMap readXml(String text, Function<String, byte[]> resolver) throws IOException {
        Element map = parseXml(text).getDocumentElement();
        checkOrthogonal(attr(map, "orientation", "orthogonal"), "1".equals(attr(map, "infinite", "0")));
        List<Tileset> tilesets = new ArrayList<>();
        for (Element ts : children(map, "tileset")) {
            int firstGid = Integer.parseInt(attr(ts, "firstgid", "1"));
            if (ts.hasAttribute("source")) {
                byte[] external = external(resolver, ts.getAttribute("source"));
                String external0 = new String(external, StandardCharsets.UTF_8).strip();
                tilesets.add(external0.startsWith("<") ? xmlTileset(parseXml(external0).getDocumentElement(), firstGid)
                        : jsonTileset(JsonParser.parseString(external0).getAsJsonObject(), firstGid));
            } else {
                tilesets.add(xmlTileset(ts, firstGid));
            }
        }
        return new TiledMap(Integer.parseInt(map.getAttribute("width")), Integer.parseInt(map.getAttribute("height")),
                Integer.parseInt(map.getAttribute("tilewidth")), Integer.parseInt(map.getAttribute("tileheight")),
                attr(map, "renderorder", "right-down"),
                map.hasAttribute("backgroundcolor") ? map.getAttribute("backgroundcolor") : null,
                xmlProperties(map), sorted(tilesets), xmlLayers(map));
    }

    private static Tileset xmlTileset(Element ts, int firstGid) {
        List<Element> images = children(ts, "image");
        if (images.isEmpty()) {
            throw new IllegalArgumentException("Bildsammlungs-Tilesets werden nicht unterstützt: "
                    + attr(ts, "name", "?"));
        }
        Element image = images.get(0);
        int tw = Integer.parseInt(ts.getAttribute("tilewidth"));
        int th = Integer.parseInt(ts.getAttribute("tileheight"));
        int iw = Integer.parseInt(image.getAttribute("width"));
        int ih = Integer.parseInt(image.getAttribute("height"));
        int spacing = Integer.parseInt(attr(ts, "spacing", "0"));
        int margin = Integer.parseInt(attr(ts, "margin", "0"));
        int columns = Integer.parseInt(attr(ts, "columns", String.valueOf((iw - 2 * margin + spacing)
                / (tw + spacing))));
        int count = Integer.parseInt(attr(ts, "tilecount", String.valueOf(columns
                * ((ih - 2 * margin + spacing) / (th + spacing)))));
        List<TileInfo> tiles = new ArrayList<>();
        for (Element tile : children(ts, "tile")) {
            tiles.add(new TileInfo(Integer.parseInt(tile.getAttribute("id")),
                    attr(tile, "type", attr(tile, "class", "")), xmlProperties(tile)));
        }
        return new Tileset(firstGid, attr(ts, "name", ""), tw, th, count, columns, spacing, margin,
                image.getAttribute("source"), iw, ih, xmlProperties(ts), tiles);
    }

    private static List<Layer> xmlLayers(Element parent) throws IOException {
        List<Layer> result = new ArrayList<>();
        int index = 0;
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (!(node instanceof Element l)) {
                continue;
            }
            String tag = l.getTagName();
            if (!List.of("layer", "objectgroup", "imagelayer", "group").contains(tag)) {
                continue;
            }
            int id = Integer.parseInt(attr(l, "id", String.valueOf(++index)));
            String name = attr(l, "name", "");
            boolean visible = !"0".equals(attr(l, "visible", "1"));
            double opacity = Double.parseDouble(attr(l, "opacity", "1"));
            double ox = Double.parseDouble(attr(l, "offsetx", "0"));
            double oy = Double.parseDouble(attr(l, "offsety", "0"));
            List<Property> props = xmlProperties(l);
            switch (tag) {
                case "layer" -> {
                    int w = Integer.parseInt(l.getAttribute("width"));
                    int h = Integer.parseInt(l.getAttribute("height"));
                    result.add(new TileLayer(id, name, visible, opacity, ox, oy, props, w, h, xmlData(l, w, h)));
                }
                case "objectgroup" -> {
                    List<MapObject> objects = new ArrayList<>();
                    for (Element o : children(l, "object")) {
                        objects.add(xmlObject(o));
                    }
                    result.add(new ObjectLayer(id, name, visible, opacity, ox, oy, props, objects));
                }
                case "imagelayer" -> {
                    List<Element> images = children(l, "image");
                    result.add(new ImageLayer(id, name, visible, opacity, ox, oy, props,
                            images.isEmpty() ? "" : images.get(0).getAttribute("source")));
                }
                default -> result.add(new GroupLayer(id, name, visible, opacity, ox, oy, props, xmlLayers(l)));
            }
        }
        return result;
    }

    private static int[] xmlData(Element layer, int width, int height) throws IOException {
        Element data = children(layer, "data").get(0);
        if (!children(data, "chunk").isEmpty()) {
            throw new IllegalArgumentException("Unendliche Karten (Chunks) werden nicht unterstützt");
        }
        String encoding = attr(data, "encoding", "");
        int expected = width * height;
        if (encoding.isEmpty()) {
            List<Element> tiles = children(data, "tile");
            int[] gids = new int[tiles.size()];
            for (int i = 0; i < gids.length; i++) {
                gids[i] = (int) Long.parseLong(attr(tiles.get(i), "gid", "0"));
            }
            return gids;
        }
        String content = data.getTextContent().strip();
        if ("csv".equals(encoding)) {
            String[] parts = content.split("\\s*,\\s*");
            int[] gids = new int[parts.length];
            for (int i = 0; i < gids.length; i++) {
                gids[i] = (int) Long.parseLong(parts[i].strip());
            }
            return gids;
        }
        if ("base64".equals(encoding)) {
            return decodeBinary(content, attr(data, "compression", ""), expected);
        }
        throw new IllegalArgumentException("Unbekannte Kodierung: " + encoding);
    }

    private static MapObject xmlObject(Element o) {
        Shape shape = Shape.RECTANGLE;
        List<Point> points = new ArrayList<>();
        if (!children(o, "ellipse").isEmpty()) {
            shape = Shape.ELLIPSE;
        } else if (!children(o, "point").isEmpty()) {
            shape = Shape.POINT;
        } else {
            for (String tag : new String[] {"polygon", "polyline"}) {
                List<Element> poly = children(o, tag);
                if (!poly.isEmpty()) {
                    shape = "polygon".equals(tag) ? Shape.POLYGON : Shape.POLYLINE;
                    for (String pair : poly.get(0).getAttribute("points").strip().split("\\s+")) {
                        String[] xy = pair.split(",");
                        points.add(new Point(Double.parseDouble(xy[0]), Double.parseDouble(xy[1])));
                    }
                }
            }
        }
        return new MapObject(Integer.parseInt(o.getAttribute("id")), attr(o, "name", ""),
                attr(o, "type", attr(o, "class", "")), Double.parseDouble(attr(o, "x", "0")),
                Double.parseDouble(attr(o, "y", "0")), Double.parseDouble(attr(o, "width", "0")),
                Double.parseDouble(attr(o, "height", "0")), Double.parseDouble(attr(o, "rotation", "0")),
                Long.parseLong(attr(o, "gid", "0")), !"0".equals(attr(o, "visible", "1")), shape, points,
                xmlProperties(o));
    }

    private static List<Property> xmlProperties(Element owner) {
        List<Property> result = new ArrayList<>();
        for (Element container : children(owner, "properties")) {
            for (Element p : children(container, "property")) {
                result.add(new Property(p.getAttribute("name"), attr(p, "type", "string"),
                        p.hasAttribute("value") ? p.getAttribute("value") : p.getTextContent()));
            }
        }
        return result;
    }

    private static Document parseXml(String text) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            return factory.newDocumentBuilder().parse(new InputSource(new StringReader(text)));
        } catch (ParserConfigurationException | org.xml.sax.SAXException | IOException e) {
            throw new IllegalArgumentException("XML ungültig: " + e.getMessage(), e);
        }
    }

    private static List<Element> children(Element parent, String tag) {
        List<Element> result = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element e && e.getTagName().equals(tag)) {
                result.add(e);
            }
        }
        return result;
    }

    private static String attr(Element e, String name, String fallback) {
        return e.hasAttribute(name) ? e.getAttribute(name) : fallback;
    }

    // ------------------------------------------------------------------ gemeinsam

    private static void checkOrthogonal(String orientation, boolean infinite) {
        if (!"orthogonal".equals(orientation)) {
            throw new IllegalArgumentException("Nur orthogonale Karten werden unterstützt: " + orientation);
        }
        if (infinite) {
            throw new IllegalArgumentException("Unendliche Karten (Chunks) werden nicht unterstützt");
        }
    }

    private static byte[] external(Function<String, byte[]> resolver, String source) {
        byte[] bytes = resolver == null ? null : resolver.apply(source);
        if (bytes == null) {
            throw new IllegalArgumentException("Externes Tileset nicht auflösbar: " + source);
        }
        return bytes;
    }

    private static List<Tileset> sorted(List<Tileset> tilesets) {
        List<Tileset> copy = new ArrayList<>(tilesets);
        copy.sort((a, b) -> Integer.compare(a.firstGid(), b.firstGid()));
        return copy;
    }

    private static int[] decodeBinary(String base64, String compression, int expectedCount) throws IOException {
        Objects.requireNonNull(base64, "data");
        byte[] raw = Base64.getMimeDecoder().decode(base64.strip());
        int expectedBytes = expectedCount * 4;
        byte[] bytes;
        switch (compression) {
            case "", "none" -> bytes = raw;
            case "gzip" -> bytes = inflate(new GZIPInputStream(new ByteArrayInputStream(raw)), expectedBytes);
            case "zlib" -> bytes = inflate(new InflaterInputStream(new ByteArrayInputStream(raw)), expectedBytes);
            default -> throw new IllegalArgumentException("Kompression nicht unterstützt (keine Bibliothek): "
                    + compression);
        }
        if (bytes.length != expectedBytes) {
            throw new IllegalArgumentException("Kacheldaten haben " + bytes.length + " Byte, erwartet "
                    + expectedBytes);
        }
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int[] gids = new int[expectedCount];
        for (int i = 0; i < gids.length; i++) {
            gids[i] = buffer.getInt();
        }
        return gids;
    }

    private static byte[] inflate(InputStream in, int expectedBytes) throws IOException {
        try (in) {
            byte[] bytes = in.readNBytes(expectedBytes + 1);
            if (bytes.length > expectedBytes) {
                throw new IllegalArgumentException("Kacheldaten größer als erwartet");
            }
            return bytes;
        }
    }
}
