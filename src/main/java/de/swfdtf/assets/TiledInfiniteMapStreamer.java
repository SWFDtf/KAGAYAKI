package de.swfdtf.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.InflaterInputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

/**
 * Zerlegt unendliche Tiled-Karten (TMJ/TMX mit {@code infinite}) in einzelne Chunk-Dateien und streamt sie
 * kamerabasiert unter Einhaltung eines harten Speicherbudgets ({@code #5659}).
 *
 * <p>Jeder Chunk wird im kompakten Binärformat {@code KTC1} (Little Endian: 4-Byte-Magic, {@code chunkX},
 * {@code chunkY}, {@code width}, {@code height}, danach {@code width * height} rohe 32-Bit-GIDs) atomar
 * unter {@code <storageDir>/<layer>/<chunkX>_<chunkY>.chunk} abgelegt. {@link #updateCamera(double, double,
 * double, double)} lädt nur sichtbare Chunks (zuzüglich konfigurierbarem Rand in Chunks) und verdrängt entfernte
 * Chunks per LRU, sobald {@link #maxResidentBytes()} überschritten wird (Standard: 64 MiB).</p>
 */
public final class TiledInfiniteMapStreamer {

    /** Standard-Speicherlimit für geladene Chunks: 64 MiB. */
    public static final long DEFAULT_MAX_RESIDENT_BYTES = 64L * 1024L * 1024L;

    private static final byte[] MAGIC = {'K', 'T', 'C', '1'};
    private static final int HEADER_BYTES = 20;

    /**
     * Eindeutiger Schlüssel eines Chunks innerhalb einer Kachelebene.
     *
     * @param layerName Ebenenname
     * @param chunkX X-Index des Chunks (in Chunk-Einheiten)
     * @param chunkY Y-Index des Chunks (in Chunk-Einheiten)
     */
    public record ChunkKey(String layerName, int chunkX, int chunkY) {

        /**
         * Prüft den Ebenennamen.
         *
         * @param layerName Ebenenname
         * @param chunkX X-Index
         * @param chunkY Y-Index
         */
        public ChunkKey {
            Objects.requireNonNull(layerName, "layerName");
            if (layerName.isBlank() || layerName.contains("..") || layerName.indexOf('/') >= 0
                    || layerName.indexOf('\\') >= 0) {
                throw new IllegalArgumentException("Ungültiger Ebenenname: '" + layerName + "'");
            }
        }
    }

    /**
     * Einzelner Kachel-Chunk einer unendlichen Karte.
     *
     * @param key Chunk-Schlüssel
     * @param width Breite in Kacheln
     * @param height Höhe in Kacheln
     * @param gids rohe 32-Bit-Kachel-IDs inklusive Flip-Flags ({@code width * height})
     */
    public record TiledChunk(ChunkKey key, int width, int height, int[] gids) {

        /**
         * Prüft Größe und kopiert die IDs.
         *
         * @param key Chunk-Schlüssel
         * @param width Breite
         * @param height Höhe
         * @param gids rohe IDs
         */
        public TiledChunk {
            Objects.requireNonNull(key, "key");
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Chunk-Größe muss positiv sein: " + width + "x" + height);
            }
            if (gids.length != width * height) {
                throw new IllegalArgumentException("Chunk " + key + ": " + gids.length + " IDs, erwartet "
                        + (width * height));
            }
            gids = gids.clone();
        }

        /**
         * Liefert eine Kopie der rohen Kachel-IDs.
         *
         * @return Kachel-IDs
         */
        @Override
        public int[] gids() {
            return gids.clone();
        }

        /**
         * Geschätzter Speicherbedarf dieses Chunks im RAM in Bytes.
         *
         * @return Bytes
         */
        public long memoryBytes() {
            return HEADER_BYTES + (long) gids.length * Integer.BYTES;
        }
    }

    private final Path storageDir;
    private final AtomicArtifactWriter writer;
    private final int tileWidth;
    private final int tileHeight;
    private final int chunkWidth;
    private final int chunkHeight;
    private final int marginChunks;
    private final long maxResidentBytes;
    private final Set<String> layers = new HashSet<>();
    private final LinkedHashMap<ChunkKey, TiledChunk> resident = new LinkedHashMap<>(64, 0.75f, true);
    private long residentBytes;
    private long peakResidentBytes;
    private long loads;
    private long evictions;

    /**
     * Erzeugt einen Streamer mit dem Standard-Limit von 64 MiB.
     *
     * @param storageDir Zielverzeichnis für gespeicherte Chunk-Dateien
     * @param tileWidth Kachelbreite in Pixeln
     * @param tileHeight Kachelhöhe in Pixeln
     * @param chunkWidth Chunk-Breite in Kacheln
     * @param chunkHeight Chunk-Höhe in Kacheln
     * @param marginChunks zusätzlicher Vorlade-Rand in Chunks rund um die Kamera
     * @throws IOException wenn das Verzeichnis nicht angelegt werden kann
     */
    public TiledInfiniteMapStreamer(Path storageDir, int tileWidth, int tileHeight,
            int chunkWidth, int chunkHeight, int marginChunks) throws IOException {
        this(storageDir, tileWidth, tileHeight, chunkWidth, chunkHeight, marginChunks, DEFAULT_MAX_RESIDENT_BYTES);
    }

    /**
     * Erzeugt einen Streamer mit explizitem Speicherbudget.
     *
     * @param storageDir Zielverzeichnis für gespeicherte Chunk-Dateien
     * @param tileWidth Kachelbreite in Pixeln
     * @param tileHeight Kachelhöhe in Pixeln
     * @param chunkWidth Chunk-Breite in Kacheln
     * @param chunkHeight Chunk-Höhe in Kacheln
     * @param marginChunks zusätzlicher Vorlade-Rand in Chunks rund um die Kamera
     * @param maxResidentBytes maximale Byte-Zahl gleichzeitig geladener Chunks
     * @throws IOException wenn das Verzeichnis nicht angelegt werden kann
     */
    public TiledInfiniteMapStreamer(Path storageDir, int tileWidth, int tileHeight,
            int chunkWidth, int chunkHeight, int marginChunks, long maxResidentBytes) throws IOException {
        this.storageDir = Objects.requireNonNull(storageDir, "storageDir");
        if (tileWidth <= 0 || tileHeight <= 0 || chunkWidth <= 0 || chunkHeight <= 0) {
            throw new IllegalArgumentException("Kachel- und Chunk-Abmessungen müssen positiv sein");
        }
        if (marginChunks < 0 || maxResidentBytes <= 0) {
            throw new IllegalArgumentException("Ungültiges Rand- oder Speicherbudget");
        }
        this.tileWidth = tileWidth;
        this.tileHeight = tileHeight;
        this.chunkWidth = chunkWidth;
        this.chunkHeight = chunkHeight;
        this.marginChunks = marginChunks;
        this.maxResidentBytes = maxResidentBytes;
        Files.createDirectories(storageDir);
        this.writer = new AtomicArtifactWriter(storageDir.resolve(".tmp"));
    }

    /**
     * Registriert eine Ebene für kamerabasiertes Nachladen.
     *
     * @param layerName Ebenenname
     */
    public void registerLayer(String layerName) {
        new ChunkKey(layerName, 0, 0);
        layers.add(layerName);
    }

    /**
     * Speichert einen einzelnen Chunk atomar auf der Platte.
     *
     * @param chunk Chunk
     * @throws IOException bei Schreibfehlern
     */
    public void storeChunk(TiledChunk chunk) throws IOException {
        Objects.requireNonNull(chunk, "chunk");
        layers.add(chunk.key().layerName());
        Path file = chunkFile(chunk.key());
        Files.createDirectories(file.getParent());
        writer.write(file, encodeChunk(chunk));
    }

    /**
     * Zerlegt eine unendliche TMJ- oder TMX-Karte in einzelne Chunk-Dateien und speichert sie in diesem Streamer.
     *
     * @param source UTF-8-Bytes der TMJ- oder TMX-Datei
     * @return Anzahl geschriebener Chunks
     * @throws IOException bei Lese-/Schreibfehlern
     * @throws IllegalArgumentException bei ungültiger oder nicht unterstützter Quelle
     */
    public int ingestMap(byte[] source) throws IOException {
        String text = new String(source, StandardCharsets.UTF_8).strip();
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1).strip();
        }
        if (text.startsWith("{")) {
            return ingestJson(JsonParser.parseString(text).getAsJsonObject());
        }
        if (text.startsWith("<")) {
            return ingestXml(text);
        }
        throw new IllegalArgumentException("Weder TMX (XML) noch TMJ (JSON)");
    }

    /**
     * Aktualisiert die Kamera: lädt alle fehlenden Chunks im Sichtbereich (plus Rand) und verdrängt bei
     * Überschreitung des Speicherbudgets die am längsten ungenutzten Chunks außerhalb des Sichtbereichs.
     *
     * @param viewX linke Kante des Sichtbereichs in Weltpixeln
     * @param viewY obere Kante des Sichtbereichs in Weltpixeln
     * @param viewWidth Breite des Sichtbereichs in Weltpixeln
     * @param viewHeight Höhe des Sichtbereichs in Weltpixeln
     * @return Anzahl in diesem Aufruf geladener Chunks
     * @throws IOException bei Lesefehlern
     */
    public int updateCamera(double viewX, double viewY, double viewWidth, double viewHeight) throws IOException {
        double chunkPxW = (double) chunkWidth * tileWidth;
        double chunkPxH = (double) chunkHeight * tileHeight;
        int minCx = (int) Math.floor(viewX / chunkPxW) - marginChunks;
        int minCy = (int) Math.floor(viewY / chunkPxH) - marginChunks;
        int maxCx = (int) Math.floor((viewX + viewWidth) / chunkPxW) + marginChunks;
        int maxCy = (int) Math.floor((viewY + viewHeight) / chunkPxH) + marginChunks;

        int loadedNow = 0;
        Set<ChunkKey> visible = new HashSet<>();
        for (String layer : layers) {
            for (int cy = minCy; cy <= maxCy; cy++) {
                for (int cx = minCx; cx <= maxCx; cx++) {
                    ChunkKey key = new ChunkKey(layer, cx, cy);
                    visible.add(key);
                    if (resident.containsKey(key)) {
                        resident.get(key);
                        continue;
                    }
                    Path file = chunkFile(key);
                    if (!Files.isRegularFile(file)) {
                        continue;
                    }
                    TiledChunk chunk = decodeChunk(key, Files.readAllBytes(file));
                    long bytes = chunk.memoryBytes();
                    evictIfNeeded(bytes, visible);
                    if (bytes <= maxResidentBytes) {
                        resident.put(key, chunk);
                        residentBytes += bytes;
                        peakResidentBytes = Math.max(peakResidentBytes, residentBytes);
                        loads++;
                        loadedNow++;
                    }
                }
            }
        }
        evictIfNeeded(0L, visible);
        return loadedNow;
    }

    /**
     * Liefert einen aktuell geladenen Chunk aus dem Speicher.
     *
     * @param key Chunk-Schlüssel
     * @return geladener Chunk oder leer
     */
    public Optional<TiledChunk> residentChunk(ChunkKey key) {
        return Optional.ofNullable(resident.get(key));
    }

    /**
     * Anzahl aktuell im Speicher gehaltener Chunks.
     *
     * @return Anzahl
     */
    public int residentCount() {
        return resident.size();
    }

    /**
     * Aktueller geschätzter Speicherbedarf der geladenen Chunks in Bytes.
     *
     * @return Bytes
     */
    public long residentBytes() {
        return residentBytes;
    }

    /**
     * Höchster bisher beobachteter Speicherbedarf in Bytes.
     *
     * @return Spitzenwert in Bytes
     */
    public long peakResidentBytes() {
        return peakResidentBytes;
    }

    /**
     * Konfigurierte Speicher-Obergrenze in Bytes.
     *
     * @return Limit in Bytes
     */
    public long maxResidentBytes() {
        return maxResidentBytes;
    }

    /**
     * Gesamtzahl der von der Platte geladenen Chunks.
     *
     * @return Ladezähler
     */
    public long loadCount() {
        return loads;
    }

    /**
     * Gesamtzahl der verdrängten Chunks.
     *
     * @return Verdrängungszähler
     */
    public long evictionCount() {
        return evictions;
    }

    private void evictIfNeeded(long incomingBytes, Set<ChunkKey> visible) {
        if (residentBytes + incomingBytes <= maxResidentBytes) {
            return;
        }
        Iterator<Map.Entry<ChunkKey, TiledChunk>> it = resident.entrySet().iterator();
        while (it.hasNext() && residentBytes + incomingBytes > maxResidentBytes) {
            Map.Entry<ChunkKey, TiledChunk> entry = it.next();
            if (!visible.contains(entry.getKey())) {
                residentBytes -= entry.getValue().memoryBytes();
                it.remove();
                evictions++;
            }
        }
        if (residentBytes + incomingBytes > maxResidentBytes) {
            Iterator<Map.Entry<ChunkKey, TiledChunk>> fallback = resident.entrySet().iterator();
            while (fallback.hasNext() && residentBytes + incomingBytes > maxResidentBytes) {
                Map.Entry<ChunkKey, TiledChunk> entry = fallback.next();
                residentBytes -= entry.getValue().memoryBytes();
                fallback.remove();
                evictions++;
            }
        }
    }

    private Path chunkFile(ChunkKey key) {
        return storageDir.resolve(key.layerName()).resolve(key.chunkX() + "_" + key.chunkY() + ".chunk");
    }

    private int ingestJson(JsonObject map) throws IOException {
        if (!map.has("layers")) {
            return 0;
        }
        int count = 0;
        for (JsonElement element : map.getAsJsonArray("layers")) {
            JsonObject layer = element.getAsJsonObject();
            if (!"tilelayer".equals(layer.get("type").getAsString()) || !layer.has("chunks")) {
                continue;
            }
            String layerName = layer.get("name").getAsString();
            String compression = layer.has("compression") ? layer.get("compression").getAsString() : "";
            for (JsonElement chunkElement : layer.getAsJsonArray("chunks")) {
                JsonObject c = chunkElement.getAsJsonObject();
                int x = c.get("x").getAsInt();
                int y = c.get("y").getAsInt();
                int w = c.get("width").getAsInt();
                int h = c.get("height").getAsInt();
                int[] gids = decodeJsonChunkData(c.get("data"), compression, w * h);
                int chunkX = Math.floorDiv(x, chunkWidth);
                int chunkY = Math.floorDiv(y, chunkHeight);
                storeChunk(new TiledChunk(new ChunkKey(layerName, chunkX, chunkY), w, h, gids));
                count++;
            }
        }
        return count;
    }

    private int ingestXml(String xml) throws IOException {
        Document doc = parseXml(xml);
        NodeList layerNodes = doc.getDocumentElement().getElementsByTagName("layer");
        int count = 0;
        for (int i = 0; i < layerNodes.getLength(); i++) {
            Element layer = (Element) layerNodes.item(i);
            String layerName = layer.getAttribute("name");
            NodeList dataNodes = layer.getElementsByTagName("data");
            if (dataNodes.getLength() == 0) {
                continue;
            }
            Element data = (Element) dataNodes.item(0);
            String encoding = data.getAttribute("encoding");
            String compression = data.getAttribute("compression");
            NodeList chunks = data.getElementsByTagName("chunk");
            for (int j = 0; j < chunks.getLength(); j++) {
                Element c = (Element) chunks.item(j);
                int x = Integer.parseInt(c.getAttribute("x"));
                int y = Integer.parseInt(c.getAttribute("y"));
                int w = Integer.parseInt(c.getAttribute("width"));
                int h = Integer.parseInt(c.getAttribute("height"));
                int[] gids = decodeXmlChunkData(c.getTextContent().strip(), encoding, compression, w * h);
                int chunkX = Math.floorDiv(x, chunkWidth);
                int chunkY = Math.floorDiv(y, chunkHeight);
                storeChunk(new TiledChunk(new ChunkKey(layerName, chunkX, chunkY), w, h, gids));
                count++;
            }
        }
        return count;
    }

    private static byte[] encodeChunk(TiledChunk chunk) {
        int[] gids = chunk.gids;
        ByteBuffer buffer = ByteBuffer.allocate(HEADER_BYTES + gids.length * Integer.BYTES)
                .order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(MAGIC);
        buffer.putInt(chunk.key().chunkX());
        buffer.putInt(chunk.key().chunkY());
        buffer.putInt(chunk.width());
        buffer.putInt(chunk.height());
        for (int gid : gids) {
            buffer.putInt(gid);
        }
        return buffer.array();
    }

    private static TiledChunk decodeChunk(ChunkKey key, byte[] raw) {
        if (raw.length < HEADER_BYTES) {
            throw new IllegalArgumentException("Chunk-Datei zu kurz: " + key);
        }
        ByteBuffer buffer = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
        for (byte b : MAGIC) {
            if (buffer.get() != b) {
                throw new IllegalArgumentException("Ungültige Chunk-Signatur: " + key);
            }
        }
        buffer.getInt();
        buffer.getInt();
        int width = buffer.getInt();
        int height = buffer.getInt();
        int count = width * height;
        if (raw.length != HEADER_BYTES + count * Integer.BYTES) {
            throw new IllegalArgumentException("Chunk-Länge stimmt nicht: " + key);
        }
        int[] gids = new int[count];
        for (int i = 0; i < count; i++) {
            gids[i] = buffer.getInt();
        }
        return new TiledChunk(key, width, height, gids);
    }

    private static int[] decodeJsonChunkData(JsonElement data, String compression, int expectedCount)
            throws IOException {
        if (data.isJsonPrimitive()) {
            return decodeBase64(data.getAsString(), compression, expectedCount);
        }
        JsonArray array = data.getAsJsonArray();
        int[] gids = new int[array.size()];
        for (int i = 0; i < gids.length; i++) {
            gids[i] = (int) array.get(i).getAsLong();
        }
        return gids;
    }

    private static int[] decodeXmlChunkData(String content, String encoding, String compression, int expectedCount)
            throws IOException {
        if ("csv".equals(encoding)) {
            String[] parts = content.split("\\s*,\\s*");
            int[] gids = new int[parts.length];
            for (int i = 0; i < gids.length; i++) {
                gids[i] = (int) Long.parseLong(parts[i].strip());
            }
            return gids;
        }
        if ("base64".equals(encoding)) {
            return decodeBase64(content, compression, expectedCount);
        }
        throw new IllegalArgumentException("Nicht unterstützte Chunk-Kodierung: " + encoding);
    }

    private static int[] decodeBase64(String content, String compression, int expectedCount) throws IOException {
        byte[] raw = Base64.getMimeDecoder().decode(content.strip());
        int expectedBytes = expectedCount * 4;
        byte[] bytes = switch (compression) {
            case "", "none" -> raw;
            case "gzip" -> inflate(new GZIPInputStream(new ByteArrayInputStream(raw)), expectedBytes);
            case "zlib" -> inflate(new InflaterInputStream(new ByteArrayInputStream(raw)), expectedBytes);
            default -> throw new IllegalArgumentException("Nicht unterstützte Kompression: " + compression);
        };
        if (bytes.length != expectedBytes) {
            throw new IllegalArgumentException("Chunk hat " + bytes.length + " Byte, erwartet " + expectedBytes);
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
                throw new IllegalArgumentException("Chunk-Daten größer als erwartet");
            }
            return bytes;
        }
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
}
