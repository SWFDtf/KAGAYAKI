package de.swfdtf.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Parst Tiled-Kachelanimationen und Wang-Sets aus TSX/TMX (XML) und TSJ/TMJ (JSON) und stellt eine einfache
 * Laufzeit-Abfrage für animierte Kacheln sowie Wang-Autotiling bereit ({@code #5660}).
 */
public final class TiledTileExtensions {

    /**
     * Einzelnes Animationsbild einer Kachel.
     *
     * @param tileId lokale Kachel-ID innerhalb des Tilesets
     * @param durationMillis Anzeigedauer in Millisekunden (&gt; 0)
     */
    public record AnimationFrame(int tileId, int durationMillis) {

        /**
         * Prüft die Dauer.
         *
         * @param tileId lokale Kachel-ID
         * @param durationMillis Dauer in Millisekunden
         */
        public AnimationFrame {
            if (durationMillis <= 0) {
                throw new IllegalArgumentException("Frame-Dauer muss positiv sein: " + durationMillis);
            }
        }
    }

    /**
     * Schleifenfähige Kachelanimation mit festen Frame-Dauern.
     *
     * @param baseTileId lokale Ausgangskachel-ID
     * @param frames unveränderliche Frame-Folge
     * @param totalDurationMillis Gesamtdauer eines Zyklus in Millisekunden
     */
    public record TileAnimation(int baseTileId, List<AnimationFrame> frames, long totalDurationMillis) {

        /**
         * Prüft die Frames.
         *
         * @param baseTileId Ausgangskachel
         * @param frames Frames
         * @param totalDurationMillis Gesamtdauer
         */
        public TileAnimation {
            frames = List.copyOf(Objects.requireNonNull(frames, "frames"));
            if (frames.isEmpty()) {
                throw new IllegalArgumentException("Animation darf nicht leer sein");
            }
            if (totalDurationMillis <= 0) {
                throw new IllegalArgumentException("Gesamtdauer muss positiv sein");
            }
        }

        /**
         * Erstellt eine Animation aus einer Frame-Liste und berechnet die Gesamtdauer.
         *
         * @param baseTileId lokale Ausgangskachel-ID
         * @param frames Frames
         * @return Animation
         */
        public static TileAnimation of(int baseTileId, List<AnimationFrame> frames) {
            long total = 0L;
            for (AnimationFrame frame : frames) {
                total += frame.durationMillis();
            }
            return new TileAnimation(baseTileId, frames, total);
        }

        /**
         * Bestimmt die anzuzeigende Kachel-ID zum Zeitpunkt {@code elapsedMillis} (zyklisch per Modulo).
         *
         * @param elapsedMillis verstrichene Zeit in Millisekunden (nicht negativ)
         * @return lokale Kachel-ID des aktiven Frames
         */
        public int tileIdAt(long elapsedMillis) {
            if (elapsedMillis < 0) {
                throw new IllegalArgumentException("elapsedMillis darf nicht negativ sein: " + elapsedMillis);
            }
            long position = elapsedMillis % totalDurationMillis;
            long cursor = 0L;
            for (AnimationFrame frame : frames) {
                cursor += frame.durationMillis();
                if (position < cursor) {
                    return frame.tileId();
                }
            }
            return frames.get(frames.size() - 1).tileId();
        }
    }

    /**
     * Farbe innerhalb eines Wang-Sets.
     *
     * @param name Name der Farbe
     * @param color Farbwert als Hex-String (z. B. {@code #ff0000})
     * @param tileId Repräsentationskachel (-1 falls ungesetzt)
     * @param probability relative Auswahlwahrscheinlichkeit
     */
    public record WangColor(String name, String color, int tileId, double probability) {
    }

    /**
     * Zuordnung einer Kachel zu den 8 Wang-Farbpositionen (im Uhrzeigersinn ab oben: N, NE, E, SE, S, SW, W, NW).
     *
     * @param tileId lokale Kachel-ID
     * @param wangIds 8 Wang-Farb-IDs (0 = ungesetzt)
     */
    public record WangTile(int tileId, int[] wangIds) {

        /**
         * Prüft die Länge und kopiert das Array.
         *
         * @param tileId lokale Kachel-ID
         * @param wangIds genau 8 Wang-IDs
         */
        public WangTile {
            if (wangIds.length != 8) {
                throw new IllegalArgumentException("WangTile benötigt genau 8 IDs, erhalten: " + wangIds.length);
            }
            wangIds = wangIds.clone();
        }

        /**
         * Liefert eine Kopie der 8 Wang-IDs.
         *
         * @return Array der Länge 8
         */
        @Override
        public int[] wangIds() {
            return wangIds.clone();
        }
    }

    /**
     * Wang-Set-Definition für Laufzeit-Autotiling.
     *
     * @param name Name des Wang-Sets
     * @param type Art ({@code corner}, {@code edge} oder {@code mixed})
     * @param colors definierte Farben
     * @param tiles zugeordnete Kacheln
     */
    public record WangSet(String name, String type, List<WangColor> colors, List<WangTile> tiles) {

        /**
         * Kopiert Listen unveränderlich.
         *
         * @param name Name
         * @param type Typ
         * @param colors Farben
         * @param tiles Kacheln
         */
        public WangSet {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(type, "type");
            colors = List.copyOf(Objects.requireNonNull(colors, "colors"));
            tiles = List.copyOf(Objects.requireNonNull(tiles, "tiles"));
        }

        /**
         * Sucht die erste Kachel, deren 8 Wang-IDs exakt zu {@code desiredWangIds} passen.
         *
         * @param desiredWangIds gesuchte 8 Wang-IDs (N, NE, E, SE, S, SW, W, NW)
         * @return passende lokale Kachel-ID oder leer
         */
        public OptionalInt matchTile(int[] desiredWangIds) {
            if (desiredWangIds.length != 8) {
                throw new IllegalArgumentException("desiredWangIds muss Länge 8 haben");
            }
            for (WangTile tile : tiles) {
                if (Arrays.equals(tile.wangIds, desiredWangIds)) {
                    return OptionalInt.of(tile.tileId());
                }
            }
            return OptionalInt.empty();
        }
    }

    /**
     * Extrahierte Animationen und Wang-Sets eines Tilesets.
     *
     * @param animations Animationen nach lokaler Ausgangskachel-ID
     * @param wangSets Wang-Sets in Dokumentreihenfolge
     */
    public record TilesetExtensions(Map<Integer, TileAnimation> animations, List<WangSet> wangSets) {

        /**
         * Kopiert Map und Liste unveränderlich.
         *
         * @param animations Animationen
         * @param wangSets Wang-Sets
         */
        public TilesetExtensions {
            animations = Collections.unmodifiableMap(new LinkedHashMap<>(
                    Objects.requireNonNull(animations, "animations")));
            wangSets = List.copyOf(Objects.requireNonNull(wangSets, "wangSets"));
        }
    }

    private TiledTileExtensions() {
    }

    /**
     * Parst Kachelanimationen und Wang-Sets aus einer TSX-/TMX- (XML) oder TSJ-/TMJ-Quelle (JSON).
     *
     * @param source UTF-8-Bytes
     * @return extrahierte Erweiterungen
     * @throws IllegalArgumentException bei ungültiger Quelle
     */
    public static TilesetExtensions parse(byte[] source) {
        String text = new String(source, StandardCharsets.UTF_8).strip();
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1).strip();
        }
        if (text.startsWith("{")) {
            return parseJson(JsonParser.parseString(text).getAsJsonObject());
        }
        if (text.startsWith("<")) {
            return parseXml(text);
        }
        throw new IllegalArgumentException("Weder XML (TSX/TMX) noch JSON (TSJ/TMJ)");
    }

    private static TilesetExtensions parseJson(JsonObject root) {
        Map<Integer, TileAnimation> animations = new LinkedHashMap<>();
        List<WangSet> wangSets = new ArrayList<>();
        if (root.has("tilesets")) {
            for (JsonElement ts : root.getAsJsonArray("tilesets")) {
                collectJsonTileset(ts.getAsJsonObject(), animations, wangSets);
            }
        } else {
            collectJsonTileset(root, animations, wangSets);
        }
        return new TilesetExtensions(animations, wangSets);
    }

    private static void collectJsonTileset(JsonObject ts, Map<Integer, TileAnimation> animations,
            List<WangSet> wangSets) {
        if (ts.has("tiles")) {
            for (JsonElement element : ts.getAsJsonArray("tiles")) {
                JsonObject tile = element.getAsJsonObject();
                if (!tile.has("animation")) {
                    continue;
                }
                int baseId = tile.get("id").getAsInt();
                List<AnimationFrame> frames = new ArrayList<>();
                for (JsonElement f : tile.getAsJsonArray("animation")) {
                    JsonObject frame = f.getAsJsonObject();
                    frames.add(new AnimationFrame(frame.get("tileid").getAsInt(),
                            frame.get("duration").getAsInt()));
                }
                if (!frames.isEmpty()) {
                    animations.put(baseId, TileAnimation.of(baseId, frames));
                }
            }
        }
        if (ts.has("wangsets")) {
            for (JsonElement wsElement : ts.getAsJsonArray("wangsets")) {
                JsonObject ws = wsElement.getAsJsonObject();
                List<WangColor> colors = new ArrayList<>();
                if (ws.has("colors")) {
                    for (JsonElement cElement : ws.getAsJsonArray("colors")) {
                        JsonObject c = cElement.getAsJsonObject();
                        colors.add(new WangColor(str(c, "name", ""), str(c, "color", ""),
                                integer(c, "tile", -1), number(c, "probability", 1.0)));
                    }
                }
                List<WangTile> tiles = new ArrayList<>();
                if (ws.has("wangtiles")) {
                    for (JsonElement tElement : ws.getAsJsonArray("wangtiles")) {
                        JsonObject t = tElement.getAsJsonObject();
                        JsonArray idsArray = t.getAsJsonArray("wangid");
                        int[] ids = new int[8];
                        for (int i = 0; i < Math.min(8, idsArray.size()); i++) {
                            ids[i] = idsArray.get(i).getAsInt();
                        }
                        tiles.add(new WangTile(t.get("tileid").getAsInt(), ids));
                    }
                }
                wangSets.add(new WangSet(str(ws, "name", ""), str(ws, "type", "mixed"), colors, tiles));
            }
        }
    }

    private static TilesetExtensions parseXml(String xml) {
        Document doc = parseXmlDocument(xml);
        Element root = doc.getDocumentElement();
        Map<Integer, TileAnimation> animations = new LinkedHashMap<>();
        List<WangSet> wangSets = new ArrayList<>();
        NodeList tileNodes = root.getElementsByTagName("tile");
        for (int i = 0; i < tileNodes.getLength(); i++) {
            Element tile = (Element) tileNodes.item(i);
            NodeList animNodes = tile.getElementsByTagName("animation");
            if (animNodes.getLength() == 0) {
                continue;
            }
            int baseId = Integer.parseInt(tile.getAttribute("id"));
            Element anim = (Element) animNodes.item(0);
            NodeList frameNodes = anim.getElementsByTagName("frame");
            List<AnimationFrame> frames = new ArrayList<>();
            for (int j = 0; j < frameNodes.getLength(); j++) {
                Element frame = (Element) frameNodes.item(j);
                frames.add(new AnimationFrame(Integer.parseInt(frame.getAttribute("tileid")),
                        Integer.parseInt(frame.getAttribute("duration"))));
            }
            if (!frames.isEmpty()) {
                animations.put(baseId, TileAnimation.of(baseId, frames));
            }
        }
        NodeList wsNodes = root.getElementsByTagName("wangset");
        for (int i = 0; i < wsNodes.getLength(); i++) {
            Element ws = (Element) wsNodes.item(i);
            List<WangColor> colors = new ArrayList<>();
            NodeList colorNodes = ws.getElementsByTagName("wangcolor");
            for (int j = 0; j < colorNodes.getLength(); j++) {
                Element c = (Element) colorNodes.item(j);
                colors.add(new WangColor(c.getAttribute("name"), c.getAttribute("color"),
                        parseInt(c.getAttribute("tile"), -1), parseDouble(c.getAttribute("probability"), 1.0)));
            }
            List<WangTile> tiles = new ArrayList<>();
            NodeList wtNodes = ws.getElementsByTagName("wangtile");
            for (int j = 0; j < wtNodes.getLength(); j++) {
                Element t = (Element) wtNodes.item(j);
                String[] parts = t.getAttribute("wangid").split(",");
                int[] ids = new int[8];
                for (int k = 0; k < Math.min(8, parts.length); k++) {
                    ids[k] = Integer.parseInt(parts[k].trim());
                }
                tiles.add(new WangTile(Integer.parseInt(t.getAttribute("tileid")), ids));
            }
            wangSets.add(new WangSet(ws.getAttribute("name"),
                    attr(ws, "type", "mixed"), colors, tiles));
        }
        return new TilesetExtensions(animations, wangSets);
    }

    private static Document parseXmlDocument(String text) {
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

    private static String str(JsonObject o, String key, String fallback) {
        return o.has(key) ? o.get(key).getAsString() : fallback;
    }

    private static int integer(JsonObject o, String key, int fallback) {
        return o.has(key) ? o.get(key).getAsInt() : fallback;
    }

    private static double number(JsonObject o, String key, double fallback) {
        return o.has(key) ? o.get(key).getAsDouble() : fallback;
    }

    private static int parseInt(String text, int fallback) {
        return text == null || text.isBlank() ? fallback : Integer.parseInt(text.trim());
    }

    private static double parseDouble(String text, double fallback) {
        return text == null || text.isBlank() ? fallback : Double.parseDouble(text.trim());
    }
}
