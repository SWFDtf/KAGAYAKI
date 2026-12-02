package de.swfdtf.assets;

import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * Unveränderliches Datenmodell einer importierten Tiled-Karte ({@code #5635}): orthogonale, endliche Karten mit
 * Kachel-, Objekt-, Bild- und Gruppenebenen, eingebetteten Tilesets (Bildtilesets), Flip-Flags in den rohen
 * Kachel-IDs und benutzerdefinierten Eigenschaften.
 *
 * <p>{@link #toCanonicalJson()} serialisiert das Modell deterministisch in ein TMJ-kompatibles JSON (Kacheldaten
 * immer als unkomprimierte Zahlenfelder, externe Tilesets eingebettet); {@link TiledMapReader} liest es wieder ein.
 * Das Importergebnis ist damit unabhängig davon, ob die Quelle TMX oder TMJ, CSV oder Base64 war.</p>
 *
 * @param width Breite in Kacheln
 * @param height Höhe in Kacheln
 * @param tileWidth Kachelbreite in Pixeln
 * @param tileHeight Kachelhöhe in Pixeln
 * @param renderOrder Zeichenreihenfolge ({@code right-down}, {@code right-up}, {@code left-down}, {@code left-up})
 * @param backgroundColor Hintergrundfarbe wie in Tiled ({@code #AARRGGBB}/{@code #RRGGBB}) oder {@code null}
 * @param properties benutzerdefinierte Eigenschaften der Karte
 * @param tilesets Tilesets nach {@code firstGid} aufsteigend
 * @param layers Ebenen von unten nach oben
 */
public record TiledMap(int width, int height, int tileWidth, int tileHeight, String renderOrder,
        String backgroundColor, List<Property> properties, List<Tileset> tilesets, List<Layer> layers) {

    /** Flip-Flag: horizontal spiegeln. */
    public static final long FLIP_HORIZONTAL = 0x80000000L;
    /** Flip-Flag: vertikal spiegeln. */
    public static final long FLIP_VERTICAL = 0x40000000L;
    /** Flip-Flag: diagonal (Anti-Diagonale) spiegeln. */
    public static final long FLIP_DIAGONAL = 0x20000000L;
    /** Flag: 120°-Rotation (nur hexagonale Karten, hier unbenutzt). */
    public static final long ROTATE_HEX_120 = 0x10000000L;
    /** Maske der reinen Kachel-ID ohne Flags. */
    public static final int GID_MASK = 0x0FFFFFFF;

    /**
     * Kopiert die Listen.
     *
     * @param width Breite in Kacheln
     * @param height Höhe in Kacheln
     * @param tileWidth Kachelbreite
     * @param tileHeight Kachelhöhe
     * @param renderOrder Zeichenreihenfolge
     * @param backgroundColor Hintergrundfarbe oder {@code null}
     * @param properties Eigenschaften
     * @param tilesets Tilesets
     * @param layers Ebenen
     */
    public TiledMap {
        Objects.requireNonNull(renderOrder, "renderOrder");
        properties = List.copyOf(properties);
        tilesets = List.copyOf(tilesets);
        layers = List.copyOf(layers);
    }

    /**
     * Benutzerdefinierte Eigenschaft.
     *
     * @param name Name
     * @param type Tiled-Typ ({@code string}, {@code int}, {@code float}, {@code bool}, {@code color}, {@code file},
     *         {@code object})
     * @param value Wert als Text
     */
    public record Property(String name, String type, String value) {
    }

    /**
     * Zusatzdaten einer einzelnen Tileset-Kachel.
     *
     * @param id lokale Kachel-ID
     * @param type benutzerdefinierter Typ (leer, wenn nicht gesetzt)
     * @param properties Eigenschaften der Kachel
     */
    public record TileInfo(int id, String type, List<Property> properties) {

        /**
         * Kopiert die Liste.
         *
         * @param id lokale Kachel-ID
         * @param type Typ
         * @param properties Eigenschaften
         */
        public TileInfo {
            properties = List.copyOf(properties);
        }
    }

    /**
     * Bildbasiertes Tileset.
     *
     * @param firstGid erste globale Kachel-ID
     * @param name Name
     * @param tileWidth Kachelbreite
     * @param tileHeight Kachelhöhe
     * @param tileCount Kachelanzahl
     * @param columns Spaltenanzahl
     * @param spacing Abstand zwischen Kacheln
     * @param margin Rand um das Bild
     * @param image Bildpfad (wie in der Quelle, relativ zur Karte bzw. zum Tileset)
     * @param imageWidth Bildbreite
     * @param imageHeight Bildhöhe
     * @param properties Eigenschaften des Tilesets
     * @param tiles Zusatzdaten einzelner Kacheln
     */
    public record Tileset(int firstGid, String name, int tileWidth, int tileHeight, int tileCount, int columns,
            int spacing, int margin, String image, int imageWidth, int imageHeight, List<Property> properties,
            List<TileInfo> tiles) {

        /**
         * Kopiert die Listen.
         *
         * @param firstGid erste globale ID
         * @param name Name
         * @param tileWidth Kachelbreite
         * @param tileHeight Kachelhöhe
         * @param tileCount Kachelanzahl
         * @param columns Spalten
         * @param spacing Abstand
         * @param margin Rand
         * @param image Bildpfad
         * @param imageWidth Bildbreite
         * @param imageHeight Bildhöhe
         * @param properties Eigenschaften
         * @param tiles Kachel-Zusatzdaten
         */
        public Tileset {
            properties = List.copyOf(properties);
            tiles = List.copyOf(tiles);
        }
    }

    /** Gemeinsame Eigenschaften aller Ebenenarten. */
    public sealed interface Layer permits TileLayer, ObjectLayer, ImageLayer, GroupLayer {

        /**
         * Liefert die Ebenen-ID.
         *
         * @return ID
         */
        int id();

        /**
         * Liefert den Namen.
         *
         * @return Name
         */
        String name();

        /**
         * Liefert die Sichtbarkeit.
         *
         * @return {@code true} wenn sichtbar
         */
        boolean visible();

        /**
         * Liefert die Deckkraft (0–1).
         *
         * @return Deckkraft
         */
        double opacity();

        /**
         * Liefert den horizontalen Versatz in Pixeln.
         *
         * @return Versatz
         */
        double offsetX();

        /**
         * Liefert den vertikalen Versatz in Pixeln.
         *
         * @return Versatz
         */
        double offsetY();

        /**
         * Liefert die Eigenschaften.
         *
         * @return unveränderliche Liste
         */
        List<Property> properties();
    }

    /**
     * Kachelebene; {@code gids} enthält zeilenweise die rohen 32-Bit-IDs inklusive Flip-Flags.
     *
     * @param id Ebenen-ID
     * @param name Name
     * @param visible sichtbar
     * @param opacity Deckkraft
     * @param offsetX Versatz X
     * @param offsetY Versatz Y
     * @param properties Eigenschaften
     * @param width Breite in Kacheln
     * @param height Höhe in Kacheln
     * @param gids rohe Kachel-IDs ({@code width * height})
     */
    public record TileLayer(int id, String name, boolean visible, double opacity, double offsetX, double offsetY,
            List<Property> properties, int width, int height, int[] gids) implements Layer {

        /**
         * Prüft die Größe und kopiert die Daten.
         *
         * @param id Ebenen-ID
         * @param name Name
         * @param visible sichtbar
         * @param opacity Deckkraft
         * @param offsetX Versatz X
         * @param offsetY Versatz Y
         * @param properties Eigenschaften
         * @param width Breite
         * @param height Höhe
         * @param gids rohe IDs
         */
        public TileLayer {
            if (gids.length != width * height) {
                throw new IllegalArgumentException("Ebene '" + name + "': " + gids.length + " Kacheln, erwartet "
                        + width * height);
            }
            properties = List.copyOf(properties);
            gids = gids.clone();
        }

        /**
         * Liefert eine Kopie der rohen Kachel-IDs.
         *
         * @return IDs inklusive Flip-Flags, zeilenweise
         */
        @Override
        public int[] gids() {
            return gids.clone();
        }
    }

    /**
     * Punkt eines Polygons oder Linienzugs.
     *
     * @param x X relativ zum Objekt
     * @param y Y relativ zum Objekt
     */
    public record Point(double x, double y) {
    }

    /** Form eines Objekts. */
    public enum Shape {
        /** Rechteck (oder Kachelobjekt, wenn {@code gid != 0}). */
        RECTANGLE,
        /** Ellipse. */
        ELLIPSE,
        /** Punkt. */
        POINT,
        /** Geschlossenes Polygon. */
        POLYGON,
        /** Offener Linienzug. */
        POLYLINE
    }

    /**
     * Objekt einer Objektebene.
     *
     * @param id Objekt-ID
     * @param name Name
     * @param type Typ/Klasse (leer, wenn nicht gesetzt)
     * @param x X in Pixeln
     * @param y Y in Pixeln
     * @param width Breite
     * @param height Höhe
     * @param rotation Rotation in Grad
     * @param gid rohe Kachel-ID (0 ohne Kachel)
     * @param visible sichtbar
     * @param shape Form
     * @param points Punkte für Polygon/Linienzug
     * @param properties Eigenschaften
     */
    public record MapObject(int id, String name, String type, double x, double y, double width, double height,
            double rotation, long gid, boolean visible, Shape shape, List<Point> points,
            List<Property> properties) {

        /**
         * Kopiert die Listen.
         *
         * @param id ID
         * @param name Name
         * @param type Typ
         * @param x X
         * @param y Y
         * @param width Breite
         * @param height Höhe
         * @param rotation Rotation
         * @param gid rohe Kachel-ID
         * @param visible sichtbar
         * @param shape Form
         * @param points Punkte
         * @param properties Eigenschaften
         */
        public MapObject {
            points = List.copyOf(points);
            properties = List.copyOf(properties);
        }
    }

    /**
     * Objektebene.
     *
     * @param id Ebenen-ID
     * @param name Name
     * @param visible sichtbar
     * @param opacity Deckkraft
     * @param offsetX Versatz X
     * @param offsetY Versatz Y
     * @param properties Eigenschaften
     * @param objects Objekte
     */
    public record ObjectLayer(int id, String name, boolean visible, double opacity, double offsetX, double offsetY,
            List<Property> properties, List<MapObject> objects) implements Layer {

        /**
         * Kopiert die Listen.
         *
         * @param id Ebenen-ID
         * @param name Name
         * @param visible sichtbar
         * @param opacity Deckkraft
         * @param offsetX Versatz X
         * @param offsetY Versatz Y
         * @param properties Eigenschaften
         * @param objects Objekte
         */
        public ObjectLayer {
            properties = List.copyOf(properties);
            objects = List.copyOf(objects);
        }
    }

    /**
     * Bildebene.
     *
     * @param id Ebenen-ID
     * @param name Name
     * @param visible sichtbar
     * @param opacity Deckkraft
     * @param offsetX Versatz X
     * @param offsetY Versatz Y
     * @param properties Eigenschaften
     * @param image Bildpfad
     */
    public record ImageLayer(int id, String name, boolean visible, double opacity, double offsetX, double offsetY,
            List<Property> properties, String image) implements Layer {

        /**
         * Kopiert die Liste.
         *
         * @param id Ebenen-ID
         * @param name Name
         * @param visible sichtbar
         * @param opacity Deckkraft
         * @param offsetX Versatz X
         * @param offsetY Versatz Y
         * @param properties Eigenschaften
         * @param image Bildpfad
         */
        public ImageLayer {
            properties = List.copyOf(properties);
        }
    }

    /**
     * Gruppenebene.
     *
     * @param id Ebenen-ID
     * @param name Name
     * @param visible sichtbar
     * @param opacity Deckkraft
     * @param offsetX Versatz X
     * @param offsetY Versatz Y
     * @param properties Eigenschaften
     * @param layers Kindebenen
     */
    public record GroupLayer(int id, String name, boolean visible, double opacity, double offsetX, double offsetY,
            List<Property> properties, List<Layer> layers) implements Layer {

        /**
         * Kopiert die Listen.
         *
         * @param id Ebenen-ID
         * @param name Name
         * @param visible sichtbar
         * @param opacity Deckkraft
         * @param offsetX Versatz X
         * @param offsetY Versatz Y
         * @param properties Eigenschaften
         * @param layers Kindebenen
         */
        public GroupLayer {
            properties = List.copyOf(properties);
            layers = List.copyOf(layers);
        }
    }

    /**
     * Serialisiert die Karte deterministisch als kompaktes TMJ-kompatibles JSON.
     *
     * @return UTF-8-Bytes
     */
    public byte[] toCanonicalJson() {
        StringWriter out = new StringWriter();
        try (JsonWriter w = new JsonWriter(out)) {
            w.beginObject();
            w.name("type").value("map");
            w.name("orientation").value("orthogonal");
            w.name("infinite").value(false);
            w.name("renderorder").value(renderOrder);
            w.name("width").value(width);
            w.name("height").value(height);
            w.name("tilewidth").value(tileWidth);
            w.name("tileheight").value(tileHeight);
            if (backgroundColor != null) {
                w.name("backgroundcolor").value(backgroundColor);
            }
            writeProperties(w, properties);
            w.name("tilesets").beginArray();
            for (Tileset tileset : tilesets) {
                writeTileset(w, tileset);
            }
            w.endArray();
            writeLayers(w, layers);
            w.endObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void writeProperties(JsonWriter w, List<Property> properties) throws IOException {
        if (properties.isEmpty()) {
            return;
        }
        w.name("properties").beginArray();
        for (Property property : properties) {
            w.beginObject().name("name").value(property.name()).name("type").value(property.type())
                    .name("value").value(property.value()).endObject();
        }
        w.endArray();
    }

    private static void writeTileset(JsonWriter w, Tileset t) throws IOException {
        w.beginObject();
        w.name("firstgid").value(t.firstGid());
        w.name("name").value(t.name());
        w.name("tilewidth").value(t.tileWidth());
        w.name("tileheight").value(t.tileHeight());
        w.name("tilecount").value(t.tileCount());
        w.name("columns").value(t.columns());
        w.name("spacing").value(t.spacing());
        w.name("margin").value(t.margin());
        w.name("image").value(t.image());
        w.name("imagewidth").value(t.imageWidth());
        w.name("imageheight").value(t.imageHeight());
        writeProperties(w, t.properties());
        if (!t.tiles().isEmpty()) {
            w.name("tiles").beginArray();
            for (TileInfo tile : t.tiles()) {
                w.beginObject().name("id").value(tile.id()).name("type").value(tile.type());
                writeProperties(w, tile.properties());
                w.endObject();
            }
            w.endArray();
        }
        w.endObject();
    }

    private static void writeLayers(JsonWriter w, List<Layer> layers) throws IOException {
        w.name("layers").beginArray();
        for (Layer layer : layers) {
            w.beginObject();
            w.name("id").value(layer.id());
            w.name("name").value(layer.name());
            w.name("visible").value(layer.visible());
            w.name("opacity").value(layer.opacity());
            w.name("offsetx").value(layer.offsetX());
            w.name("offsety").value(layer.offsetY());
            writeProperties(w, layer.properties());
            switch (layer) {
                case TileLayer tile -> {
                    w.name("type").value("tilelayer");
                    w.name("width").value(tile.width());
                    w.name("height").value(tile.height());
                    w.name("data").beginArray();
                    for (int gid : tile.gids) {
                        w.value(Integer.toUnsignedLong(gid));
                    }
                    w.endArray();
                }
                case ObjectLayer objects -> {
                    w.name("type").value("objectgroup");
                    w.name("objects").beginArray();
                    for (MapObject object : objects.objects()) {
                        writeObject(w, object);
                    }
                    w.endArray();
                }
                case ImageLayer image -> {
                    w.name("type").value("imagelayer");
                    w.name("image").value(image.image());
                }
                case GroupLayer group -> {
                    w.name("type").value("group");
                    writeLayers(w, group.layers());
                }
            }
            w.endObject();
        }
        w.endArray();
    }

    private static void writeObject(JsonWriter w, MapObject o) throws IOException {
        w.beginObject();
        w.name("id").value(o.id());
        w.name("name").value(o.name());
        w.name("type").value(o.type());
        w.name("x").value(o.x());
        w.name("y").value(o.y());
        w.name("width").value(o.width());
        w.name("height").value(o.height());
        w.name("rotation").value(o.rotation());
        w.name("visible").value(o.visible());
        if (o.gid() != 0) {
            w.name("gid").value(o.gid());
        }
        switch (o.shape()) {
            case ELLIPSE -> w.name("ellipse").value(true);
            case POINT -> w.name("point").value(true);
            case POLYGON, POLYLINE -> {
                w.name(o.shape() == Shape.POLYGON ? "polygon" : "polyline").beginArray();
                for (Point p : o.points()) {
                    w.beginObject().name("x").value(p.x()).name("y").value(p.y()).endObject();
                }
                w.endArray();
            }
            case RECTANGLE -> { }
        }
        writeProperties(w, o.properties());
        w.endObject();
    }
}
