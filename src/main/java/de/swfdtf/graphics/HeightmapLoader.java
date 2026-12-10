package de.swfdtf.graphics;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Verlustfreier Import von 16-Bit-Ganzzahl- und 32-Bit-Gleitkomma-Heightmaps ({@code #3834}).
 *
 * <ul>
 *   <li><b>R16</b> ({@code .r16}/{@code .raw}): rohe vorzeichenlose 16-Bit-Werte, zeilenweise; {@link #mapR16} bildet
 *       die Datei ohne Kopie als direkten {@link ByteBuffer} ab (Quelle für {@code GL_R16}-Textur-Uploads),
 *       {@link #loadR16} normalisiert nach {@code v / 65535}.</li>
 *   <li><b>OpenEXR</b> ({@link #loadExr}): einkanalige oder mehrkanalige Scanline-Dateien mit {@code FLOAT}- oder
 *       {@code HALF}-Kanälen und Kompression {@code NONE}, {@code ZIPS} oder {@code ZIP}; gelesen wird der Kanal
 *       {@code Y}, {@code R}, {@code Z} oder {@code H} (in dieser Reihenfolge), sonst der erste. Kachel-, Deep- und
 *       Multipart-Dateien sowie die Kompressionen RLE/PIZ/PXR24/B44 werden mit einer Ausnahme abgelehnt.</li>
 * </ul>
 */
public final class HeightmapLoader {

    private static final int EXR_MAGIC = 0x01312F76;
    private static final int COMPRESSION_NONE = 0;
    private static final int COMPRESSION_ZIPS = 2;
    private static final int COMPRESSION_ZIP = 3;
    private static final String[] PREFERRED_CHANNELS = {"Y", "R", "Z", "H"};

    private HeightmapLoader() {
    }

    /**
     * Bildet eine rohe R16-Datei (little-endian) ohne Kopie in den Speicher ab.
     *
     * @param file   Datei mit {@code width · height · 2} Bytes
     * @param width  Breite in Samples
     * @param height Höhe in Samples
     * @return direkter, schreibgeschützter {@link ByteBuffer} (little-endian)
     * @throws IOException              bei Lesefehlern
     * @throws IllegalArgumentException wenn die Dateigröße nicht zu den Maßen passt
     */
    public static ByteBuffer mapR16(Path file, int width, int height) throws IOException {
        long expected = 2L * width * height;
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            if (channel.size() != expected) {
                throw new IllegalArgumentException("R16-Datei hat " + channel.size() + " statt " + expected + " Bytes");
            }
            return channel.map(FileChannel.MapMode.READ_ONLY, 0, expected).order(ByteOrder.LITTLE_ENDIAN);
        }
    }

    /**
     * Liest rohe 16-Bit-Werte und normalisiert sie verlustfrei nach {@code v / 65535}.
     *
     * @param raw    Daten ab {@code position()}, {@code width · height · 2} Bytes
     * @param width  Breite
     * @param height Höhe
     * @param order  Byte-Reihenfolge der Quelle
     * @return Höhenkarte (Ganzzahl-Quelle)
     * @throws IllegalArgumentException wenn zu wenig Daten vorliegen
     */
    public static HeightGrid loadR16(ByteBuffer raw, int width, int height, ByteOrder order) {
        Objects.requireNonNull(raw, "raw");
        int count = Math.multiplyExact(width, height);
        if (raw.remaining() < 2L * count) {
            throw new IllegalArgumentException("zu wenige R16-Daten");
        }
        ByteBuffer src = raw.duplicate().order(order);
        int base = src.position();
        float[] out = new float[count];
        IntStream.range(0, height).parallel().forEach(y -> {
            int row = y * width;
            for (int x = 0; x < width; x++) {
                out[row + x] = (src.getShort(base + 2 * (row + x)) & 0xFFFF) / 65535f;
            }
        });
        return new HeightGrid(width, height, out, true);
    }

    /**
     * Liest eine OpenEXR-Scanline-Datei.
     *
     * @param file komplette Datei (ab {@code position()})
     * @return Höhenkarte mit den unveränderten Gleitkommawerten (Gleitkomma-Quelle)
     * @throws IOException bei ungültigem oder nicht unterstütztem Format
     */
    public static HeightGrid loadExr(ByteBuffer file) throws IOException {
        ByteBuffer in = file.duplicate().order(ByteOrder.LITTLE_ENDIAN);
        int start = in.position();
        if (in.remaining() < 8 || in.getInt() != EXR_MAGIC) {
            throw new IOException("keine OpenEXR-Datei");
        }
        int version = in.getInt();
        if ((version & 0xFF) != 2 || (version & (0x200 | 0x1000 | 0x2000)) != 0) {
            throw new IOException("nur einteilige Scanline-EXR-Dateien (Version 2) werden unterstützt");
        }
        List<Channel> channels = new ArrayList<>();
        int compression = -1;
        int xMin = 0;
        int yMin = 0;
        int xMax = -1;
        int yMax = -1;
        while (true) {
            String name = readString(in);
            if (name.isEmpty()) {
                break;
            }
            String type = readString(in);
            int size = in.getInt();
            int next = in.position() + size;
            switch (name) {
                case "channels" -> {
                    while (true) {
                        String channelName = readString(in);
                        if (channelName.isEmpty()) {
                            break;
                        }
                        int pixelType = in.getInt();
                        in.position(in.position() + 4);
                        int xs = in.getInt();
                        int ys = in.getInt();
                        if (xs != 1 || ys != 1) {
                            throw new IOException("Kanal-Subsampling wird nicht unterstützt");
                        }
                        channels.add(new Channel(channelName, pixelType));
                    }
                }
                case "compression" -> compression = in.get();
                case "dataWindow" -> {
                    xMin = in.getInt();
                    yMin = in.getInt();
                    xMax = in.getInt();
                    yMax = in.getInt();
                }
                default -> {
                    // übrige Attribute (z. B. displayWindow, lineOrder) sind für Höhenkarten ohne Belang
                }
            }
            if (type.isEmpty()) {
                throw new IOException("Attribut ohne Typ");
            }
            in.position(next);
        }
        if (channels.isEmpty() || xMax < xMin || yMax < yMin) {
            throw new IOException("EXR ohne Kanäle oder Datenfenster");
        }
        int linesPerBlock = switch (compression) {
            case COMPRESSION_NONE, COMPRESSION_ZIPS -> 1;
            case COMPRESSION_ZIP -> 16;
            default -> throw new IOException("EXR-Kompression " + compression + " wird nicht unterstützt");
        };
        int width = xMax - xMin + 1;
        int height = yMax - yMin + 1;
        Channel wanted = pickChannel(channels);
        int bytesPerPixel = 0;
        int wantedOffset = 0;
        for (Channel c : channels) {
            if (c == wanted) {
                wantedOffset = bytesPerPixel;
            }
            bytesPerPixel += c.bytes();
        }
        int blocks = (height + linesPerBlock - 1) / linesPerBlock;
        long[] offsets = new long[blocks];
        for (int i = 0; i < blocks; i++) {
            offsets[i] = in.getLong();
        }
        float[] out = new float[Math.multiplyExact(width, height)];
        byte[] scratch = new byte[linesPerBlock * width * bytesPerPixel];
        byte[] packed = new byte[scratch.length];
        for (int b = 0; b < blocks; b++) {
            int at = start + (int) offsets[b];
            int y0 = in.getInt(at);
            int dataSize = in.getInt(at + 4);
            int lines = Math.min(linesPerBlock, height - (y0 - yMin));
            int rawSize = lines * width * bytesPerPixel;
            ByteBuffer block;
            if (compression == COMPRESSION_NONE || dataSize == rawSize) {
                block = in.duplicate().order(ByteOrder.LITTLE_ENDIAN);
                block.position(at + 8);
            } else {
                inflate(in, at + 8, dataSize, packed, rawSize);
                undoPredictorAndReorder(packed, scratch, rawSize);
                block = ByteBuffer.wrap(scratch).order(ByteOrder.LITTLE_ENDIAN);
            }
            int base = block.position();
            for (int line = 0; line < lines; line++) {
                int row = y0 - yMin + line;
                int lineBase = base + line * width * bytesPerPixel + wantedOffset * width;
                for (int x = 0; x < width; x++) {
                    out[row * width + x] = wanted.pixelType() == 1
                            ? Float.float16ToFloat(block.getShort(lineBase + 2 * x))
                            : block.getFloat(lineBase + 4 * x);
                }
            }
        }
        return new HeightGrid(width, height, out, false);
    }

    private static Channel pickChannel(List<Channel> channels) {
        for (String preferred : PREFERRED_CHANNELS) {
            for (Channel c : channels) {
                if (c.name().equals(preferred) && c.pixelType() != 0) {
                    return c;
                }
            }
        }
        for (Channel c : channels) {
            if (c.pixelType() != 0) {
                return c;
            }
        }
        throw new IllegalArgumentException("EXR ohne HALF-/FLOAT-Kanal");
    }

    private static void inflate(ByteBuffer in, int offset, int length, byte[] target, int expected)
            throws IOException {
        byte[] src = new byte[length];
        in.duplicate().position(offset).get(src);
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(src);
            int total = 0;
            while (total < expected && !inflater.finished()) {
                int n = inflater.inflate(target, total, expected - total);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                total += n;
            }
            if (total != expected) {
                throw new IOException("EXR-ZIP-Block hat " + total + " statt " + expected + " Bytes");
            }
        } catch (DataFormatException e) {
            throw new IOException("EXR-ZIP-Block ungültig", e);
        } finally {
            inflater.end();
        }
    }

    /** Kehrt Prädiktor ({@code p[i] = p[i-1] + d[i] − 128}) und Byte-Aufteilung (gerade/ungerade) um. */
    private static void undoPredictorAndReorder(byte[] packed, byte[] out, int size) {
        for (int i = 1; i < size; i++) {
            packed[i] = (byte) (packed[i - 1] + packed[i] - 128);
        }
        int half = (size + 1) / 2;
        for (int i = 0; i < half; i++) {
            out[2 * i] = packed[i];
            if (2 * i + 1 < size) {
                out[2 * i + 1] = packed[half + i];
            }
        }
    }

    private static String readString(ByteBuffer in) {
        int start = in.position();
        int end = start;
        while (in.get(end) != 0) {
            end++;
        }
        byte[] bytes = new byte[end - start];
        in.get(bytes);
        in.get();
        return new String(bytes, StandardCharsets.US_ASCII);
    }

    private record Channel(String name, int pixelType) {
        int bytes() {
            return pixelType == 1 ? 2 : 4;
        }
    }
}
