package de.swfdtf.ui;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Parser für TTML-/DFXP-Untertitel ({@code #2046}) in das {@link SubtitleTrack}-Modell.
 *
 * <p>Ausgewertet werden {@code tt}-Wurzelausdehnung, {@code styling/style} (mit {@code style}-Verweisen und
 * Vererbung {@code p -> span}), {@code layout/region} ({@code tts:origin}, {@code tts:extent},
 * {@code tts:displayAlign}, {@code tts:textAlign}), {@code body/div/p} mit {@code begin}/{@code end}/{@code dur}
 * sowie {@code span} und {@code br}. Gestaltung: {@code tts:color}, {@code tts:fontSize} ({@code px}, {@code %},
 * {@code c}), {@code tts:fontWeight}, {@code tts:fontStyle}, {@code tts:textDecoration},
 * {@code tts:textOutline}, {@code tts:textShadow}. Jeder Absatz wird zu einem Ereignis mit fester Position am
 * Regionsanker und Umbruchbreite = Regionsbreite. DOCTYPE-Deklarationen werden abgewiesen (XXE-Schutz).</p>
 */
public final class TtmlSubtitleParser {

    private static final int DEFAULT_WIDTH = 1920;
    private static final int DEFAULT_HEIGHT = 1080;
    private static final int DEFAULT_CELL_ROWS = 15;
    private static final Map<String, Integer> NAMED_COLORS = Map.ofEntries(
            Map.entry("white", 0xFFFFFFFF), Map.entry("black", 0xFF000000), Map.entry("red", 0xFFFF0000),
            Map.entry("lime", 0xFF00FF00), Map.entry("green", 0xFF008000), Map.entry("blue", 0xFF0000FF),
            Map.entry("yellow", 0xFFFFFF00), Map.entry("cyan", 0xFF00FFFF), Map.entry("aqua", 0xFF00FFFF),
            Map.entry("magenta", 0xFFFF00FF), Map.entry("transparent", 0x00000000));

    private TtmlSubtitleParser() {
    }

    /** Sammelt Gestaltungsattribute ({@code tts:*}) eines Elements samt Verweisen. */
    private record Attrs(Map<String, String> values) {

        Attrs merge(Attrs inner) {
            Map<String, String> merged = new LinkedHashMap<>(values);
            merged.putAll(inner.values);
            return new Attrs(merged);
        }

        String get(String key) {
            return values.get(key);
        }
    }

    private record Region(float x, float y, float width, float height, Attrs attrs) {
    }

    /**
     * Liest ein TTML-Dokument.
     *
     * @param xml TTML-Text
     * @return Spur mit einem Ereignis je {@code p}-Element mit gültiger Zeitangabe
     * @throws IllegalArgumentException bei ungültigem oder DOCTYPE-haltigem XML
     */
    public static SubtitleTrack parse(String xml) {
        if (xml == null) {
            throw new IllegalArgumentException("xml darf nicht null sein");
        }
        Document doc = readDocument(xml);
        Element root = doc.getDocumentElement();
        float width = DEFAULT_WIDTH;
        float height = DEFAULT_HEIGHT;
        String extent = attribute(root, "extent");
        if (extent != null) {
            String[] parts = extent.trim().split("\\s+");
            if (parts.length == 2 && parts[0].endsWith("px") && parts[1].endsWith("px")) {
                width = parseLength(parts[0], 0, 0);
                height = parseLength(parts[1], 0, 0);
            }
        }
        float cellRows = DEFAULT_CELL_ROWS;
        String cells = attribute(root, "cellResolution");
        if (cells != null && cells.trim().split("\\s+").length == 2) {
            cellRows = Math.max(1.0f, Float.parseFloat(cells.trim().split("\\s+")[1]));
        }
        Map<String, Attrs> styles = new HashMap<>();
        Map<String, Region> regions = new LinkedHashMap<>();
        collectStyles(root, styles);
        collectRegions(root, styles, regions, width, height);
        List<SubtitleTrack.Cue> cues = new ArrayList<>();
        for (Element p : elements(root, "p")) {
            SubtitleTrack.Cue cue = buildCue(p, styles, regions, width, height, cellRows);
            if (cue != null) {
                cues.add(cue);
            }
        }
        return new SubtitleTrack((int) width, (int) height, true, 0, Map.of(), cues);
    }

    private static Document readDocument(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new InputSource(new StringReader(xml)));
        } catch (ParserConfigurationException | java.io.IOException | org.xml.sax.SAXException ex) {
            throw new IllegalArgumentException("Ungültiges TTML: " + ex.getMessage(), ex);
        }
    }

    private static List<Element> elements(Element root, String localName) {
        List<Element> out = new ArrayList<>();
        NodeList all = root.getElementsByTagNameNS("*", localName);
        for (int i = 0; i < all.getLength(); i++) {
            out.add((Element) all.item(i));
        }
        return out;
    }

    private static String attribute(Element e, String localName) {
        NamedNodeMap map = e.getAttributes();
        for (int i = 0; i < map.getLength(); i++) {
            Node n = map.item(i);
            String name = n.getLocalName() != null ? n.getLocalName() : n.getNodeName();
            if (name.equals(localName)) {
                return n.getNodeValue();
            }
        }
        return null;
    }

    private static Attrs ownAttrs(Element e, Map<String, Attrs> styles) {
        Map<String, String> values = new LinkedHashMap<>();
        String refs = attribute(e, "style");
        Attrs merged = new Attrs(values);
        if (refs != null) {
            for (String ref : refs.trim().split("\\s+")) {
                Attrs referenced = styles.get(ref);
                if (referenced != null) {
                    merged = merged.merge(referenced);
                }
            }
        }
        Map<String, String> inline = new LinkedHashMap<>();
        NamedNodeMap map = e.getAttributes();
        for (int i = 0; i < map.getLength(); i++) {
            Node n = map.item(i);
            if ("http://www.w3.org/ns/ttml#styling".equals(n.getNamespaceURI())) {
                inline.put(n.getLocalName(), n.getNodeValue());
            }
        }
        return merged.merge(new Attrs(inline));
    }

    private static void collectStyles(Element root, Map<String, Attrs> styles) {
        for (Element style : elements(root, "style")) {
            String id = style.getAttributeNS("http://www.w3.org/XML/1998/namespace", "id");
            if (!id.isEmpty() && style.getParentNode() != null && "styling".equals(style.getParentNode()
                    .getLocalName())) {
                styles.put(id, ownAttrs(style, styles));
            }
        }
    }

    private static void collectRegions(Element root, Map<String, Attrs> styles, Map<String, Region> regions,
            float width, float height) {
        for (Element region : elements(root, "region")) {
            String id = region.getAttributeNS("http://www.w3.org/XML/1998/namespace", "id");
            Attrs attrs = ownAttrs(region, styles);
            float[] origin = pair(attrs.get("origin"), width, height, 0.0f, 0.0f);
            float[] extent = pair(attrs.get("extent"), width, height, width, height);
            regions.put(id, new Region(origin[0], origin[1], extent[0], extent[1], attrs));
        }
    }

    private static float[] pair(String value, float width, float height, float defX, float defY) {
        if (value == null) {
            return new float[]{defX, defY};
        }
        String[] parts = value.trim().split("\\s+");
        if (parts.length != 2) {
            return new float[]{defX, defY};
        }
        return new float[]{parseLength(parts[0], width, 0), parseLength(parts[1], height, 0)};
    }

    private static float parseLength(String value, float reference, float cell) {
        String v = value.trim();
        if (v.endsWith("%")) {
            return Float.parseFloat(v.substring(0, v.length() - 1)) / 100.0f * reference;
        }
        if (v.endsWith("px")) {
            return Float.parseFloat(v.substring(0, v.length() - 2));
        }
        if (v.endsWith("c")) {
            return Float.parseFloat(v.substring(0, v.length() - 1)) * cell;
        }
        return Float.parseFloat(v);
    }

    private static SubtitleTrack.Cue buildCue(Element p, Map<String, Attrs> styles, Map<String, Region> regions,
            float width, float height, float cellRows) {
        Long begin = parseTime(attribute(p, "begin"));
        Long end = parseTime(attribute(p, "end"));
        Long dur = parseTime(attribute(p, "dur"));
        if (begin == null || (end == null && dur == null)) {
            return null;
        }
        long endMs = end != null ? end : begin + dur;
        if (endMs <= begin) {
            return null;
        }
        String regionId = attribute(p, "region");
        Region region = regionId != null ? regions.get(regionId) : null;
        if (region == null) {
            region = new Region(0.0f, 0.0f, width, height, new Attrs(Map.of()));
        }
        Attrs pAttrs = region.attrs().merge(ownAttrs(p, styles));
        List<List<SubtitleTrack.Span>> lines = new ArrayList<>();
        List<SubtitleTrack.Span> current = new ArrayList<>();
        float cell = height / cellRows;
        collectInline(p, pAttrs, styles, current, lines, height, cell, true);
        lines.add(current);
        lines.removeIf(List::isEmpty);
        if (lines.isEmpty()) {
            return null;
        }
        String textAlign = pAttrs.get("textAlign") != null ? pAttrs.get("textAlign") : "start";
        String displayAlign = pAttrs.get("displayAlign") != null ? pAttrs.get("displayAlign") : "before";
        int horizontal = switch (textAlign) {
            case "center" -> 1;
            case "right", "end" -> 2;
            default -> 0;
        };
        int vertical = switch (displayAlign) {
            case "after" -> 0;
            case "center" -> 1;
            default -> 2;
        };
        int alignment = vertical * 3 + horizontal + 1;
        float posX = region.x() + (horizontal == 0 ? 0.0f : horizontal == 1 ? region.width() / 2.0f
                : region.width());
        float posY = region.y() + (vertical == 0 ? region.height() : vertical == 1 ? region.height() / 2.0f : 0.0f);
        return new SubtitleTrack.Cue(0, begin, endMs, "ttml", alignment, 0, 0, 0, posX, posY, null, 0, 0,
                region.width(), lines);
    }

    private static void collectInline(Node node, Attrs inherited, Map<String, Attrs> styles,
            List<SubtitleTrack.Span> current, List<List<SubtitleTrack.Span>> lines, float height, float cell,
            boolean isParagraph) {
        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.TEXT_NODE) {
                String text = child.getNodeValue().replaceAll("\\s+", " ");
                if (current.isEmpty()) {
                    text = text.stripLeading();
                }
                if (!text.isEmpty() && !(text.isBlank() && current.isEmpty())) {
                    current.add(span(text, inherited, height, cell));
                }
            } else if (child.getNodeType() == Node.ELEMENT_NODE) {
                Element e = (Element) child;
                String name = e.getLocalName();
                if ("br".equals(name)) {
                    lines.add(new ArrayList<>(current));
                    current.clear();
                } else if ("span".equals(name)) {
                    collectInline(e, inherited.merge(ownAttrs(e, styles)), styles, current, lines, height, cell,
                            false);
                }
            }
        }
        if (isParagraph && !current.isEmpty()) {
            int last = current.size() - 1;
            SubtitleTrack.Span tail = current.get(last);
            current.set(last, tail.withText(tail.text().stripTrailing()));
        }
    }

    private static SubtitleTrack.Span span(String text, Attrs a, float height, float cell) {
        float fontSize = height * 0.05f;
        String size = a.get("fontSize");
        if (size != null) {
            String first = size.trim().split("\\s+")[0];
            fontSize = first.endsWith("%") ? height * 0.05f * Float.parseFloat(first.substring(0,
                    first.length() - 1)) / 100.0f : parseLength(first, height, cell);
        }
        int color = a.get("color") != null ? parseColor(a.get("color"), 0xFFFFFFFF) : 0xFFFFFFFF;
        boolean bold = "bold".equals(a.get("fontWeight"));
        boolean italic = "italic".equals(a.get("fontStyle")) || "oblique".equals(a.get("fontStyle"));
        String decoration = a.get("textDecoration") != null ? a.get("textDecoration") : "";
        float outline = 0.0f;
        int outlineColor = 0xFF000000;
        if (a.get("textOutline") != null && !"none".equals(a.get("textOutline"))) {
            for (String token : a.get("textOutline").trim().split("\\s+")) {
                if (token.endsWith("px") || token.matches("[0-9.]+")) {
                    if (outline == 0.0f) {
                        outline = parseLength(token, 0, 0);
                    }
                } else {
                    outlineColor = parseColor(token, outlineColor);
                }
            }
        }
        float shadow = 0.0f;
        int shadowColor = 0xFF000000;
        if (a.get("textShadow") != null && !"none".equals(a.get("textShadow"))) {
            for (String token : a.get("textShadow").trim().split("\\s+")) {
                if (token.endsWith("px") || token.matches("-?[0-9.]+")) {
                    shadow = shadow == 0.0f ? parseLength(token, 0, 0) : shadow;
                } else {
                    shadowColor = parseColor(token, shadowColor);
                }
            }
        }
        return new SubtitleTrack.Span(text, fontSize, bold, italic, decoration.contains("underline"),
                decoration.contains("lineThrough"), 100.0f, 100.0f, 0.0f, color, color, outlineColor, shadowColor,
                outline, shadow, null, SubtitleTrack.KaraokeKind.NONE, 0L, 0L, List.of());
    }

    /** Liest Farbnamen, {@code #RRGGBB[AA]} und {@code rgb[a](...)}. */
    static int parseColor(String value, int fallback) {
        String v = value.trim().toLowerCase(Locale.ROOT);
        Integer named = NAMED_COLORS.get(v);
        if (named != null) {
            return named;
        }
        try {
            if (v.startsWith("#") && (v.length() == 7 || v.length() == 9)) {
                int rgb = Integer.parseInt(v.substring(1, 7), 16);
                int alpha = v.length() == 9 ? Integer.parseInt(v.substring(7, 9), 16) : 255;
                return (alpha << 24) | rgb;
            }
            if (v.startsWith("rgb")) {
                String inner = v.substring(v.indexOf('(') + 1, v.lastIndexOf(')'));
                String[] c = inner.split(",");
                int alpha = c.length == 4 ? Integer.parseInt(c[3].trim()) : 255;
                return (alpha << 24) | (Integer.parseInt(c[0].trim()) << 16) | (Integer.parseInt(c[1].trim()) << 8)
                        | Integer.parseInt(c[2].trim());
            }
        } catch (NumberFormatException | StringIndexOutOfBoundsException ex) {
            return fallback;
        }
        return fallback;
    }

    /** Liest Uhrzeit {@code hh:mm:ss[.fff]} und Offsets {@code 12.5s}, {@code 500ms}, {@code 2m}, {@code 1h}. */
    static Long parseTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.trim();
        try {
            if (v.contains(":")) {
                String[] parts = v.split(":");
                if (parts.length < 3) {
                    return null;
                }
                double seconds = Double.parseDouble(parts[2]);
                return Long.parseLong(parts[0]) * 3_600_000L + Long.parseLong(parts[1]) * 60_000L
                        + Math.round(seconds * 1000.0);
            }
            if (v.endsWith("ms")) {
                return Math.round(Double.parseDouble(v.substring(0, v.length() - 2)));
            }
            if (v.endsWith("h")) {
                return Math.round(Double.parseDouble(v.substring(0, v.length() - 1)) * 3_600_000.0);
            }
            if (v.endsWith("m")) {
                return Math.round(Double.parseDouble(v.substring(0, v.length() - 1)) * 60_000.0);
            }
            if (v.endsWith("s")) {
                return Math.round(Double.parseDouble(v.substring(0, v.length() - 1)) * 1000.0);
            }
        } catch (NumberFormatException ex) {
            return null;
        }
        return null;
    }
}
