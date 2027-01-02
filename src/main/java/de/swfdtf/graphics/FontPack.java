package de.swfdtf.graphics;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;

/**
 * Vorgebackene Glyph-Atlanten ({@code .msdfpack}, {@code #2721}): Der Build rastert sie auf allen Kernen, der Start
 * liest sie nur noch ein. Ein Eintrag gilt nur, solange die Schriftdatei unverändert ist (Länge und CRC).
 */
public final class FontPack {

    /** Dateiname unter {@code assets/fonts}. */
    public static final String FILE_NAME = "prebaked.msdfpack";

    private static final int MAGIC = 0x4B4D5031;

    private final Map<String, long[]> entries = new HashMap<>();
    private final Path file;

    private FontPack(Path file) {
        this.file = file;
    }

    private static String key(String font, int sizePx) {
        return font + "@" + sizePx;
    }

    private static long crc(byte[] bytes) {
        CRC32 crc = new CRC32();
        crc.update(bytes, 0, bytes.length);
        return crc.getValue();
    }

    /**
     * Backt jede Schrift in jeder Größe, parallel, und schreibt das Paket.
     *
     * @param target Zieldatei
     * @param fonts  Schriftname relativ zu {@code assets/fonts} und Dateiinhalt
     * @param sizes  Pixelgrößen
     * @return Zahl der gebackenen Atlanten
     * @throws IOException wenn die Datei nicht geschrieben werden kann
     */
    public static int bake(Path target, Map<String, byte[]> fonts, List<Integer> sizes) throws IOException {
        List<Map.Entry<String, byte[]>> blocks = fonts.entrySet().stream()
                .flatMap(font -> sizes.stream().map(size -> Map.entry(font, size)))
                .parallel()
                .map(job -> Map.entry(key(job.getKey().getKey(), job.getValue()),
                        block(job.getKey().getValue(), job.getValue())))
                .toList();
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(target)))) {
            out.writeInt(MAGIC);
            out.writeInt(blocks.size());
            for (Map.Entry<String, byte[]> entry : blocks) {
                out.writeUTF(entry.getKey());
                out.writeInt(entry.getValue().length);
                out.write(entry.getValue());
            }
        }
        return blocks.size();
    }

    private static byte[] block(byte[] font, int sizePx) {
        var bytes = new java.io.ByteArrayOutputStream();
        try (FontAtlas atlas = FontAtlas.fromTrueTypeBytes(font, sizePx, false);
                DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(font.length);
            out.writeLong(crc(font));
            atlas.writeBaked(out);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /** Liest nur das Verzeichnis; die Atlanten kommen erst bei Bedarf von der Platte. */
    static FontPack read(Path file) throws IOException {
        FontPack pack = new FontPack(file);
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("kein Schriftpaket: " + file);
            }
            long position = 8;
            for (int i = in.readInt(); i > 0; i--) {
                String name = in.readUTF();
                int length = in.readInt();
                position += 2 + name.getBytes(StandardCharsets.UTF_8).length + 4;
                pack.entries.put(name, new long[] {position, length});
                skip(in, length);
                position += length;
            }
        }
        return pack;
    }

    private static void skip(InputStream in, long count) throws IOException {
        for (long left = count; left > 0;) {
            long done = in.skip(left);
            if (done <= 0) {
                throw new IOException("Schriftpaket abgeschnitten");
            }
            left -= done;
        }
    }

    /** Atlas zu dieser Schrift und Größe oder {@code null}, wenn keiner passt. */
    FontAtlas atlas(String font, int sizePx, byte[] fontBytes) {
        long[] entry = entries.get(key(font, sizePx));
        if (entry == null) {
            return null;
        }
        try (InputStream raw = Files.newInputStream(file)) {
            skip(raw, entry[0]);
            DataInputStream in = new DataInputStream(new BufferedInputStream(raw, 65536));
            if (in.readInt() != fontBytes.length || in.readLong() != crc(fontBytes)) {
                return null;
            }
            return FontAtlas.fromBaked(fontBytes, sizePx, in);
        } catch (IOException e) {
            return null;
        }
    }
}
