package de.swfdtf.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.assets.TiledMap.MapObject;
import de.swfdtf.assets.TiledMap.Point;
import de.swfdtf.assets.TiledMap.Property;
import de.swfdtf.assets.TiledMap.Shape;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Löst Tiled-Objektvorlagen ({@code .tx} XML und {@code .tj} JSON) auf und führt Vorlagenwerte mit lokalen
 * Überschreibungen einer Objektinstanz zusammen ({@code #5661}).
 *
 * <p>Lokale Attribute (Name, Typ/Klasse, Position, Größe, Rotation, Sichtbarkeit, Form, Punkte, GID) sowie
 * lokale benutzerdefinierte Eigenschaften überschreiben die Werte der Vorlage. Nicht gesetzte Felder werden
 * aus der Vorlage übernommen.</p>
 */
public final class TiledTemplateResolver {

    /**
     * Geparste Objektvorlage.
     *
     * @param tilesetSource optionaler Tileset-Pfad aus der Vorlage (leer, falls keiner vorhanden)
     * @param defaultObject Standardobjekt der Vorlage
     */
    public record ObjectTemplate(String tilesetSource, MapObject defaultObject) {

        /**
         * Prüft das Standardobjekt.
         *
         * @param tilesetSource Tileset-Pfad
         * @param defaultObject Standardobjekt
         */
        public ObjectTemplate {
            tilesetSource = tilesetSource == null ? "" : tilesetSource;
            Objects.requireNonNull(defaultObject, "defaultObject");
        }
    }

    private TiledTemplateResolver() {
    }

    /**
     * Parst eine einzelne Vorlagendatei ({@code .tx} XML oder {@code .tj} JSON).
     *
     * @param source UTF-8-Bytes der Vorlage
     * @return geparste Vorlage
     * @throws IllegalArgumentException bei ungültiger Quelle
     */
    public static ObjectTemplate parseTemplate(byte[] source) {
        String text = new String(source, StandardCharsets.UTF_8).strip();
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1).strip();
        }
        if (text.startsWith("<")) {
            return parseXmlTemplate(text);
        }
        if (text.startsWith("{")) {
            return parseJsonTemplate(JsonParser.parseString(text).getAsJsonObject());
        }
        throw new IllegalArgumentException("Weder .tx (XML) noch .tj (JSON)");
    }

    /**
     * Löst alle Objekte in einer TMX- oder TMJ-Karte gegen ihre {@code template}-Verweise auf.
     *
     * @param mapSource UTF-8-Bytes der Karte
     * @param resolver löst {@code template}-Pfade zu Bytes auf
     * @return Liste aller aufgelösten Objekte in Dokumentreihenfolge
     * @throws IllegalArgumentException wenn eine referenzierte Vorlage nicht aufgelöst werden kann oder ungültig ist
     */
    public static List<MapObject> resolveMapObjects(byte[] mapSource, Function<String, byte[]> resolver) {
        Objects.requireNonNull(resolver, "resolver");
        String text = new String(mapSource, StandardCharsets.UTF_8).strip();
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1).strip();
        }
        if (text.startsWith("<")) {
            return resolveXmlMapObjects(text, resolver);
        }
        if (text.startsWith("{")) {
            return resolveJsonMapObjects(JsonParser.parseString(text).getAsJsonObject(), resolver);
        }
        throw new IllegalArgumentException("Weder TMX (XML) noch TMJ (JSON)");
    }

    /**
     * Verschmilzt eine Vorlage mit lokalen Überschreibungen aus einer Eigenschafts- und Attributmenge.
     *
     * @param template Vorlage
     * @param localId Objekt-ID
     * @param localName lokaler Name oder {@code null}
     * @param localType lokale Klasse oder {@code null}
     * @param localX lokales X oder {@code null}
     * @param localY lokales Y oder {@code null}
     * @param localWidth lokale Breite oder {@code null}
     * @param localHeight lokale Höhe oder {@code null}
     * @param localRotation lokale Rotation oder {@code null}
     * @param localGid lokale GID oder {@code null}
     * @param localVisible lokale Sichtbarkeit oder {@code null}
     * @param localProperties lokale Eigenschaften (überschreiben gleichnamige Vorlageneigenschaften)
     * @return aufgelöstes {@link MapObject}
     */
    public static MapObject merge(ObjectTemplate template, int localId, String localName, String localType,
            Double localX, Double localY, Double localWidth, Double localHeight, Double localRotation,
            Long localGid, Boolean localVisible, List<Property> localProperties) {
        MapObject base = template.defaultObject();
        Map<String, Property> mergedProps = new LinkedHashMap<>();
        for (Property p : base.properties()) {
            mergedProps.put(p.name(), p);
        }
        for (Property p : localProperties) {
            mergedProps.put(p.name(), p);
        }
        return new MapObject(
                localId,
                localName != null ? localName : base.name(),
                localType != null ? localType : base.type(),
                localX != null ? localX : base.x(),
                localY != null ? localY : base.y(),
                localWidth != null ? localWidth : base.width(),
                localHeight != null ? localHeight : base.height(),
                localRotation != null ? localRotation : base.rotation(),
                localGid != null ? localGid : base.gid(),
                localVisible != null ? localVisible : base.visible(),
                base.shape(),
                base.points(),
                List.copyOf(mergedProps.values())
        );
    }

    private static List<MapObject> resolveXmlMapObjects(String xml, Function<String, byte[]> resolver) {
        Document doc = parseXml(xml);
        NodeList nodes = doc.getDocumentElement().getElementsByTagName("object");
        List<MapObject> result = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element o = (Element) nodes.item(i);
            if (!o.hasAttribute("template")) {
                result.add(xmlObject(o));
                continue;
            }
            ObjectTemplate template = loadTemplate(resolver, o.getAttribute("template"));
            result.add(merge(
                    template,
                    Integer.parseInt(o.getAttribute("id")),
                    o.hasAttribute("name") ? o.getAttribute("name") : null,
                    o.hasAttribute("type") ? o.getAttribute("type")
                            : (o.hasAttribute("class") ? o.getAttribute("class") : null),
                    o.hasAttribute("x") ? Double.parseDouble(o.getAttribute("x")) : null,
                    o.hasAttribute("y") ? Double.parseDouble(o.getAttribute("y")) : null,
                    o.hasAttribute("width") ? Double.parseDouble(o.getAttribute("width")) : null,
                    o.hasAttribute("height") ? Double.parseDouble(o.getAttribute("height")) : null,
                    o.hasAttribute("rotation") ? Double.parseDouble(o.getAttribute("rotation")) : null,
                    o.hasAttribute("gid") ? Long.parseLong(o.getAttribute("gid")) : null,
                    o.hasAttribute("visible") ? !"0".equals(o.getAttribute("visible")) : null,
                    xmlProperties(o)
            ));
        }
        return List.copyOf(result);
    }

    private static List<MapObject> resolveJsonMapObjects(JsonObject map, Function<String, byte[]> resolver) {
        List<MapObject> result = new ArrayList<>();
        if (map.has("layers")) {
            collectJsonObjects(map.getAsJsonArray("layers"), resolver, result);
        }
        return List.copyOf(result);
    }

    private static void collectJsonObjects(JsonArray layers, Function<String, byte[]> resolver,
            List<MapObject> out) {
        for (JsonElement layerElement : layers) {
            JsonObject layer = layerElement.getAsJsonObject();
            String type = layer.get("type").getAsString();
            if ("group".equals(type) && layer.has("layers")) {
                collectJsonObjects(layer.getAsJsonArray("layers"), resolver, out);
                continue;
            }
            if (!"objectgroup".equals(type) || !layer.has("objects")) {
                continue;
            }
            for (JsonElement objElement : layer.getAsJsonArray("objects")) {
                JsonObject o = objElement.getAsJsonObject();
                if (!o.has("template")) {
                    out.add(jsonObject(o));
                    continue;
                }
                ObjectTemplate template = loadTemplate(resolver, o.get("template").getAsString());
                String localType = o.has("type") ? o.get("type").getAsString()
                        : (o.has("class") ? o.get("class").getAsString() : null);
                out.add(merge(
                        template,
                        o.get("id").getAsInt(),
                        o.has("name") ? o.get("name").getAsString() : null,
                        localType,
                        o.has("x") ? o.get("x").getAsDouble() : null,
                        o.has("y") ? o.get("y").getAsDouble() : null,
                        o.has("width") ? o.get("width").getAsDouble() : null,
                        o.has("height") ? o.get("height").getAsDouble() : null,
                        o.has("rotation") ? o.get("rotation").getAsDouble() : null,
                        o.has("gid") ? o.get("gid").getAsLong() : null,
                        o.has("visible") ? o.get("visible").getAsBoolean() : null,
                        jsonProperties(o)
                ));
            }
        }
    }

    private static ObjectTemplate loadTemplate(Function<String, byte[]> resolver, String path) {
        byte[] bytes = resolver.apply(path);
        if (bytes == null) {
            throw new IllegalArgumentException("Objektvorlage nicht auflösbar: " + path);
        }
        return parseTemplate(bytes);
    }

    private static ObjectTemplate parseXmlTemplate(String xml) {
        Element root = parseXml(xml).getDocumentElement();
        String tilesetSource = "";
        NodeList tsNodes = root.getElementsByTagName("tileset");
        if (tsNodes.getLength() > 0) {
            tilesetSource = ((Element) tsNodes.item(0)).getAttribute("source");
        }
        NodeList objNodes = root.getElementsByTagName("object");
        if (objNodes.getLength() == 0) {
            throw new IllegalArgumentException("Vorlage enthält kein <object>-Element");
        }
        return new ObjectTemplate(tilesetSource, xmlObject((Element) objNodes.item(0)));
    }

    private static ObjectTemplate parseJsonTemplate(JsonObject root) {
        String tilesetSource = "";
        if (root.has("tileset")) {
            JsonObject ts = root.getAsJsonObject("tileset");
            if (ts.has("source")) {
                tilesetSource = ts.get("source").getAsString();
            }
        }
        if (!root.has("object")) {
            throw new IllegalArgumentException("Vorlage enthält kein 'object'-Feld");
        }
        return new ObjectTemplate(tilesetSource, jsonObject(root.getAsJsonObject("object")));
    }

    private static MapObject xmlObject(Element o) {
        Shape shape = Shape.RECTANGLE;
        List<Point> points = new ArrayList<>();
        if (o.getElementsByTagName("ellipse").getLength() > 0) {
            shape = Shape.ELLIPSE;
        } else if (o.getElementsByTagName("point").getLength() > 0) {
            shape = Shape.POINT;
        } else {
            for (String tag : new String[] {"polygon", "polyline"}) {
                NodeList poly = o.getElementsByTagName(tag);
                if (poly.getLength() > 0) {
                    shape = "polygon".equals(tag) ? Shape.POLYGON : Shape.POLYLINE;
                    for (String pair : ((Element) poly.item(0)).getAttribute("points").strip().split("\\s+")) {
                        String[] xy = pair.split(",");
                        points.add(new Point(Double.parseDouble(xy[0]), Double.parseDouble(xy[1])));
                    }
                }
            }
        }
        int id = o.hasAttribute("id") ? Integer.parseInt(o.getAttribute("id")) : 0;
        String type = o.hasAttribute("type") ? o.getAttribute("type")
                : (o.hasAttribute("class") ? o.getAttribute("class") : "");
        return new MapObject(id, attr(o, "name", ""), type,
                parseDouble(o, "x", 0.0), parseDouble(o, "y", 0.0),
                parseDouble(o, "width", 0.0), parseDouble(o, "height", 0.0),
                parseDouble(o, "rotation", 0.0),
                o.hasAttribute("gid") ? Long.parseLong(o.getAttribute("gid")) : 0L,
                !"0".equals(attr(o, "visible", "1")), shape, points, xmlProperties(o));
    }

    private static MapObject jsonObject(JsonObject o) {
        Shape shape = Shape.RECTANGLE;
        List<Point> points = new ArrayList<>();
        if (o.has("ellipse") && o.get("ellipse").getAsBoolean()) {
            shape = Shape.ELLIPSE;
        } else if (o.has("point") && o.get("point").getAsBoolean()) {
            shape = Shape.POINT;
        } else if (o.has("polygon") || o.has("polyline")) {
            shape = o.has("polygon") ? Shape.POLYGON : Shape.POLYLINE;
            for (JsonElement p : o.getAsJsonArray(o.has("polygon") ? "polygon" : "polyline")) {
                JsonObject pt = p.getAsJsonObject();
                points.add(new Point(pt.get("x").getAsDouble(), pt.get("y").getAsDouble()));
            }
        }
        int id = o.has("id") ? o.get("id").getAsInt() : 0;
        String type = o.has("type") ? o.get("type").getAsString()
                : (o.has("class") ? o.get("class").getAsString() : "");
        return new MapObject(id, str(o, "name", ""), type,
                num(o, "x", 0.0), num(o, "y", 0.0),
                num(o, "width", 0.0), num(o, "height", 0.0),
                num(o, "rotation", 0.0),
                o.has("gid") ? o.get("gid").getAsLong() : 0L,
                !o.has("visible") || o.get("visible").getAsBoolean(),
                shape, points, jsonProperties(o));
    }

    private static List<Property> xmlProperties(Element owner) {
        List<Property> result = new ArrayList<>();
        NodeList containers = owner.getElementsByTagName("properties");
        for (int i = 0; i < containers.getLength(); i++) {
            Element container = (Element) containers.item(i);
            NodeList props = container.getElementsByTagName("property");
            for (int j = 0; j < props.getLength(); j++) {
                Element p = (Element) props.item(j);
                result.add(new Property(p.getAttribute("name"), attr(p, "type", "string"),
                        p.hasAttribute("value") ? p.getAttribute("value") : p.getTextContent()));
            }
        }
        return result;
    }

    private static List<Property> jsonProperties(JsonObject owner) {
        List<Property> result = new ArrayList<>();
        if (!owner.has("properties")) {
            return result;
        }
        for (JsonElement el : owner.getAsJsonArray("properties")) {
            JsonObject p = el.getAsJsonObject();
            result.add(new Property(p.get("name").getAsString(), str(p, "type", "string"),
                    p.has("value") ? p.get("value").getAsString() : ""));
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

    private static String attr(Element e, String name, String fallback) {
        return e.hasAttribute(name) ? e.getAttribute(name) : fallback;
    }

    private static double parseDouble(Element e, String name, double fallback) {
        return e.hasAttribute(name) ? Double.parseDouble(e.getAttribute(name)) : fallback;
    }

    private static String str(JsonObject o, String key, String fallback) {
        return o.has(key) ? o.get(key).getAsString() : fallback;
    }

    private static double num(JsonObject o, String key, double fallback) {
        return o.has(key) ? o.get(key).getAsDouble() : fallback;
    }
}
