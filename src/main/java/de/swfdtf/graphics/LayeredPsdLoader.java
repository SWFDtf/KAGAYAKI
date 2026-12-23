package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Lädt Ebenen aus Photoshop-PSD-Dateien (#1564) als {@link Document} mit Reihenfolge, Offsets, Deckkraft und
 * Blend-Modus. Unterstützt 8-Bit-RGB(A) im PSD-Format (Version 1) mit unkomprimierten und PackBits-(RLE-)Kanälen.
 *
 * <p>Ebenen liegen in Dateireihenfolge vor: Index 0 ist die unterste Ebene. Pixel werden als nicht-vormultiplizierte
 * RGBA-Bytes (ARGB-{@code int}) gespeichert. Krita-{@code .kra}-Dateien und PSB (Version 2) sind nicht
 * unterstützt.</p>
 */
public final class LayeredPsdLoader {

    /** Erwartete Signatur am Dateianfang. */
    private static final int SIGNATURE = 0x38425053;

    /**
     * Eine Ebene des Dokuments.
     *
     * @param name      Ebenenname
     * @param left      x-Offset der Ebene im Dokument
     * @param top       y-Offset der Ebene im Dokument
     * @param width     Breite in Pixeln
     * @param height    Höhe in Pixeln
     * @param opacity   Deckkraft 0 bis 255
     * @param blendKey  vierstelliger Blend-Modus-Schlüssel, z. B. {@code norm} oder {@code mul }
     * @param visible   {@code true}, wenn die Ebene sichtbar ist
     * @param argb      Pixel als ARGB, zeilenweise, Länge {@code width * height}
     */
    public record Layer(String name, int left, int top, int width, int height, int opacity, String blendKey,
            boolean visible, int[] argb) {

        /**
         * Erzeugt eine Ebene mit defensiver Kopie der Pixel.
         */
        public Layer {
            argb = argb.clone();
        }

        /**
         * Liefert eine Kopie der Pixel.
         *
         * @return ARGB-Pixel der Ebene
         */
        @Override
        public int[] argb() {
            return argb.clone();
        }
    }

    /**
     * Ein geladenes PSD-Dokument.
     *
     * @param width  Dokumentbreite
     * @param height Dokumenthöhe
     * @param layers Ebenen von unten nach oben
     */
    public record Document(int width, int height, List<Layer> layers) {
    }

    private LayeredPsdLoader() {
    }

    /**
     * Lädt ein PSD-Dokument aus Bytes.
     *
     * @param data Dateiinhalt
     * @return geladenes Dokument
     * @throws IllegalArgumentException bei falscher Signatur, nicht unterstützter Version/Farbtiefe oder
     *                                  abgeschnittenen Daten
     */
    public static Document load(byte[] data) {
        ByteBuffer buf = ByteBuffer.wrap(data);
        if (buf.remaining() < 26 || buf.getInt() != SIGNATURE) {
            throw new IllegalArgumentException("Keine PSD-Datei (Signatur fehlt)");
        }
        int version = Short.toUnsignedInt(buf.getShort());
        if (version != 1) {
            throw new IllegalArgumentException("Nur PSD Version 1 wird unterstützt (PSB nicht): " + version);
        }
        buf.position(buf.position() + 6);
        int channels = Short.toUnsignedInt(buf.getShort());
        int height = buf.getInt();
        int width = buf.getInt();
        int depth = Short.toUnsignedInt(buf.getShort());
        int colorMode = Short.toUnsignedInt(buf.getShort());
        if (depth != 8 || colorMode != 3) {
            throw new IllegalArgumentException("Nur 8-Bit RGB/RGBA unterstützt (Tiefe " + depth + ", Modus "
                    + colorMode + ")");
        }
        if (channels < 3 || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Ungültige Kanal- oder Größenangaben");
        }
        skipSection(buf);
        skipSection(buf);
        int layerSectionLength = buf.getInt();
        int sectionEnd = checkedPosition(buf, layerSectionLength);
        List<Layer> layers = new ArrayList<>();
        if (layerSectionLength > 0) {
            int infoLength = buf.getInt();
            int infoEnd = checkedPosition(buf, infoLength);
            layers = readLayers(buf);
            buf.position(infoEnd);
        }
        buf.position(sectionEnd);
        return new Document(width, height, List.copyOf(layers));
    }

    /**
     * Liest die Ebenenrecords und anschließend die Kanaldaten aller Ebenen.
     *
     * @param buf Lesepuffer, zeigt auf den Ebenenzähler
     * @return Ebenen in Dateireihenfolge
     */
    private static List<Layer> readLayers(ByteBuffer buf) {
        int count = buf.getShort();
        int layerCount = Math.abs(count);
        if (layerCount > 4096) {
            throw new IllegalArgumentException("Unplausible Ebenenanzahl: " + layerCount);
        }
        List<LayerRecord> records = new ArrayList<>(layerCount);
        for (int i = 0; i < layerCount; i++) {
            records.add(readRecord(buf));
        }
        List<Layer> layers = new ArrayList<>(layerCount);
        for (LayerRecord rec : records) {
            int w = rec.right - rec.left;
            int h = rec.bottom - rec.top;
            int[] argb = new int[Math.max(0, w) * Math.max(0, h)];
            int[][] planes = new int[rec.channelIds.length][];
            for (int c = 0; c < rec.channelIds.length; c++) {
                int start = buf.position();
                int compression = Short.toUnsignedInt(buf.getShort());
                int dataLength = rec.channelLengths[c] - 2;
                if (dataLength < 0 || start + rec.channelLengths[c] > buf.limit()) {
                    throw new IllegalArgumentException("Kanaldaten abgeschnitten");
                }
                planes[c] = decodePlane(buf, compression, w, h, dataLength);
                buf.position(start + rec.channelLengths[c]);
            }
            int alphaIndex = -1;
            int[] colorIndex = new int[3];
            Arrays.fill(colorIndex, -1);
            for (int c = 0; c < rec.channelIds.length; c++) {
                int id = rec.channelIds[c];
                if (id == -1) {
                    alphaIndex = c;
                } else if (id >= 0 && id <= 2) {
                    colorIndex[id] = c;
                }
            }
            for (int p = 0; p < argb.length; p++) {
                int r = colorIndex[0] >= 0 ? planes[colorIndex[0]][p] : 0;
                int g = colorIndex[1] >= 0 ? planes[colorIndex[1]][p] : 0;
                int b = colorIndex[2] >= 0 ? planes[colorIndex[2]][p] : 0;
                int a = alphaIndex >= 0 ? planes[alphaIndex][p] : 255;
                argb[p] = (a << 24) | (r << 16) | (g << 8) | b;
            }
            layers.add(new Layer(rec.name, rec.left, rec.top, Math.max(0, w), Math.max(0, h), rec.opacity,
                    rec.blendKey, rec.visible, argb));
        }
        return layers;
    }

    /**
     * Ein Ebenenrecord vor dem Dekodieren der Pixel.
     */
    private static final class LayerRecord {
        private int top;
        private int left;
        private int bottom;
        private int right;
        private int[] channelIds;
        private int[] channelLengths;
        private String blendKey;
        private int opacity;
        private boolean visible;
        private String name;
    }

    private static LayerRecord readRecord(ByteBuffer buf) {
        LayerRecord rec = new LayerRecord();
        rec.top = buf.getInt();
        rec.left = buf.getInt();
        rec.bottom = buf.getInt();
        rec.right = buf.getInt();
        int channelCount = Short.toUnsignedInt(buf.getShort());
        if (channelCount > 56) {
            throw new IllegalArgumentException("Unplausible Kanalanzahl: " + channelCount);
        }
        rec.channelIds = new int[channelCount];
        rec.channelLengths = new int[channelCount];
        for (int c = 0; c < channelCount; c++) {
            rec.channelIds[c] = buf.getShort();
            rec.channelLengths[c] = buf.getInt();
        }
        byte[] signature = new byte[4];
        buf.get(signature);
        if (!"8BIM".equals(new String(signature, StandardCharsets.US_ASCII))) {
            throw new IllegalArgumentException("Ebenenrecord ohne 8BIM-Signatur");
        }
        byte[] blend = new byte[4];
        buf.get(blend);
        rec.blendKey = new String(blend, StandardCharsets.US_ASCII);
        rec.opacity = Byte.toUnsignedInt(buf.get());
        buf.get();
        int flags = Byte.toUnsignedInt(buf.get());
        rec.visible = (flags & 0x02) == 0;
        buf.get();
        int extraLength = buf.getInt();
        int extraEnd = checkedPosition(buf, extraLength);
        skipSection(buf);
        skipSection(buf);
        int nameLength = Byte.toUnsignedInt(buf.get());
        byte[] nameBytes = new byte[nameLength];
        buf.get(nameBytes);
        rec.name = new String(nameBytes, StandardCharsets.UTF_8);
        buf.position(extraEnd);
        return rec;
    }

    /**
     * Dekodiert eine Kanalebene zu Bytes in Zeilenform.
     *
     * @param buf         Lesepuffer, zeigt auf die Kompressionsangabe
     * @param compression 0 für unkomprimiert, 1 für PackBits
     * @param w           Ebenenbreite
     * @param h           Ebenenhöhe
     * @param dataLength  Länge der Kanaldaten ohne Kompressionsangabe
     * @return Pixelwerte 0 bis 255, Länge {@code w * h}
     */
    private static int[] decodePlane(ByteBuffer buf, int compression, int w, int h, int dataLength) {
        int pixels = Math.max(0, w) * Math.max(0, h);
        int[] out = new int[pixels];
        if (pixels == 0) {
            return out;
        }
        if (compression == 0) {
            if (dataLength < pixels) {
                throw new IllegalArgumentException("Unkomprimierte Kanaldaten zu kurz");
            }
            for (int i = 0; i < pixels; i++) {
                out[i] = Byte.toUnsignedInt(buf.get());
            }
            return out;
        }
        if (compression != 1) {
            throw new IllegalArgumentException("Nicht unterstützte Kompression: " + compression);
        }
        int[] rowLengths = new int[h];
        for (int y = 0; y < h; y++) {
            rowLengths[y] = Short.toUnsignedInt(buf.getShort());
        }
        for (int y = 0; y < h; y++) {
            int rowEnd = buf.position() + rowLengths[y];
            if (rowEnd > buf.limit()) {
                throw new IllegalArgumentException("PackBits-Zeile abgeschnitten");
            }
            int x = 0;
            while (buf.position() < rowEnd && x < w) {
                int n = buf.get();
                if (n >= 0) {
                    for (int k = 0; k <= n && x < w; k++) {
                        out[y * w + x++] = Byte.toUnsignedInt(buf.get());
                    }
                } else if (n != -128) {
                    int value = Byte.toUnsignedInt(buf.get());
                    for (int k = 0; k < 1 - n && x < w; k++) {
                        out[y * w + x++] = value;
                    }
                }
            }
            buf.position(rowEnd);
        }
        return out;
    }

    /**
     * Überspringt einen Abschnitt mit vorangestellter 4-Byte-Länge.
     *
     * @param buf Lesepuffer
     */
    private static void skipSection(ByteBuffer buf) {
        int length = buf.getInt();
        buf.position(checkedPosition(buf, length));
    }

    /**
     * Berechnet die Endposition eines Abschnitts und prüft, dass sie im Puffer liegt.
     *
     * @param buf    Lesepuffer
     * @param length Länge des Abschnitts ab der aktuellen Position
     * @return absolute Endposition
     */
    private static int checkedPosition(ByteBuffer buf, int length) {
        if (length < 0 || (long) buf.position() + length > buf.limit()) {
            throw new IllegalArgumentException("PSD-Abschnitt über das Dateiende hinaus");
        }
        return buf.position() + length;
    }
}
