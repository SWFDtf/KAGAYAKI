package de.swfdtf.tools;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Schreibt {@code .vpak}-Container im Format v3 mit Seekable-Frame-Einträgen ({@code #2824}).
 *
 * <p>Layout (Big Endian außer den Zstd-Strukturen):</p>
 * <pre>
 * Kopf (20 B)   "VPAK" · u32 version = 3 · u32 entryCount · u64 tocOffset
 * Einträge      je Eintrag: unabhängige Frames (je {@code frameSize} Bytes Klartext) + Seek-Table
 *               als Zstd-Skippable-Frame (Magic 0x184D2A5E) im Zstd-Seekable-Format:
 *               [u32 LE compressedSize · u32 LE decompressedSize · u32 LE XXH64-Low32]* ·
 *               u32 LE frameCount · u8 descriptor (Bit 7 = Checksummen) · u32 LE 0x8F92EAB1
 * TOC           je Eintrag: u16 Pfadlänge · UTF-8-Pfad · u8 codecId · u32 frameSize ·
 *               u64 uncompressedSize · u64 dataOffset · u64 storedSize (inkl. Seek-Table)
 * </pre>
 * <p>Mit {@link ZstdFrameCodec} ist jeder Eintrag ein gültiger Zstd-Seekable-Stream. Einträge werden gestreamt
 * geschrieben, sind also nicht durch den Heap begrenzt.</p>
 */
public final class VpakV3Writer implements AutoCloseable {

    /** Formatversion des Containers. */
    public static final int FORMAT_VERSION = 3;

    /** Standard-Framegröße (= maximale Zstd-Blockgröße). */
    public static final int DEFAULT_FRAME_SIZE = 128 * 1024;

    static final int HEADER_SIZE = 20;
    static final int SKIPPABLE_MAGIC = 0x184D2A5E;
    static final int SEEKABLE_MAGIC = 0x8F92EAB1;
    static final int SEEK_FOOTER_SIZE = 9;

    /**
     * Metadaten eines geschriebenen Eintrags.
     *
     * @param path             Archivpfad
     * @param codecId          Codec-Kennung
     * @param frameSize        Klartext-Bytes je Frame (letzter Frame ggf. kürzer)
     * @param uncompressedSize Klartextgröße
     * @param dataOffset       Dateiposition des ersten Frames
     * @param storedSize       gespeicherte Größe inklusive Seek-Table
     */
    public record EntryInfo(
            String path,
            int codecId,
            int frameSize,
            long uncompressedSize,
            long dataOffset,
            long storedSize
    ) {
    }

    private final FileChannel channel;
    private final VpakFrameCodec codec;
    private final int frameSize;
    private final List<EntryInfo> entries = new ArrayList<>();
    private final Set<String> paths = new HashSet<>();
    private long position = HEADER_SIZE;
    private boolean closed;

    /**
     * Öffnet eine neue Archivdatei (wird überschrieben).
     *
     * @param output    Zieldatei
     * @param codec     Frame-Codec
     * @param frameSize Klartext-Bytes je Frame (4 KiB .. 16 MiB)
     * @throws IOException wenn die Datei nicht angelegt werden kann
     */
    public VpakV3Writer(Path output, VpakFrameCodec codec, int frameSize) throws IOException {
        this.codec = Objects.requireNonNull(codec, "codec");
        if (frameSize < 4096 || frameSize > (16 << 20)) {
            throw new IllegalArgumentException("frameSize muss zwischen 4 KiB und 16 MiB liegen: " + frameSize);
        }
        this.frameSize = frameSize;
        this.channel = FileChannel.open(output, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                StandardOpenOption.TRUNCATE_EXISTING);
        writeFully(ByteBuffer.allocate(HEADER_SIZE), 0);
    }

    /**
     * Fügt einen Eintrag aus einem Byte-Array hinzu.
     *
     * @param path Archivpfad
     * @param data Inhalt
     * @return Metadaten
     * @throws IOException bei Schreibfehlern
     */
    public EntryInfo addEntry(String path, byte[] data) throws IOException {
        return addEntry(path, new java.io.ByteArrayInputStream(data));
    }

    /**
     * Fügt einen Eintrag gestreamt hinzu.
     *
     * @param path   Archivpfad
     * @param source Quelle (wird bis zum Ende gelesen, nicht geschlossen)
     * @return Metadaten
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public EntryInfo addEntry(String path, InputStream source) throws IOException {
        return addEntry(path, source, codec);
    }

    /** Wie oben mit eigenem Codec für diesen Eintrag ({@code #2828}). */
    EntryInfo addEntry(String path, InputStream source, VpakFrameCodec codec) throws IOException {
        ensureOpen();
        String normalized = Objects.requireNonNull(path, "path").replace('\\', '/');
        if (normalized.isEmpty() || !paths.add(normalized)) {
            throw new IllegalArgumentException("Ungültiger oder doppelter Archivpfad: " + path);
        }
        long dataOffset = position;
        byte[] buffer = new byte[frameSize];
        ByteBuffer table = ByteBuffer.allocate(1024).order(ByteOrder.LITTLE_ENDIAN);
        long total = 0;
        int frames = 0;
        while (true) {
            int filled = source.readNBytes(buffer, 0, frameSize);
            if (filled == 0) {
                break;
            }
            byte[] encoded = codec.encodeFrame(buffer, 0, filled);
            writeFully(ByteBuffer.wrap(encoded), position);
            position += encoded.length;
            if (table.remaining() < 12) {
                ByteBuffer grown = ByteBuffer.allocate(table.capacity() * 2).order(ByteOrder.LITTLE_ENDIAN);
                table.flip();
                grown.put(table);
                table = grown;
            }
            table.putInt(encoded.length).putInt(filled).putInt((int) ZstdFrameCodec.xxh64(buffer, 0, filled, 0L));
            total += filled;
            frames++;
            if (filled < frameSize) {
                break;
            }
        }
        table.flip();
        int contentSize = table.remaining() + SEEK_FOOTER_SIZE;
        ByteBuffer skippable = ByteBuffer.allocate(8 + contentSize).order(ByteOrder.LITTLE_ENDIAN);
        skippable.putInt(SKIPPABLE_MAGIC).putInt(contentSize).put(table)
                .putInt(frames).put((byte) 0x80).putInt(SEEKABLE_MAGIC);
        skippable.flip();
        writeFully(skippable, position);
        position += 8 + contentSize;
        EntryInfo info = new EntryInfo(normalized, codec.id(), frameSize, total, dataOffset, position - dataOffset);
        entries.add(info);
        return info;
    }

    /**
     * Liefert die bisher geschriebenen Einträge.
     *
     * @return unveränderliche Liste
     */
    public List<EntryInfo> entries() {
        return List.copyOf(entries);
    }

    /**
     * Schreibt Inhaltsverzeichnis und Kopf und schließt die Datei.
     *
     * @throws IOException bei Schreibfehlern
     */
    @Override
    public void close() throws IOException {
        if (closed) {
            return;
        }
        closed = true;
        try {
            long tocOffset = position;
            for (EntryInfo e : entries) {
                byte[] name = e.path().getBytes(StandardCharsets.UTF_8);
                ByteBuffer row = ByteBuffer.allocate(2 + name.length + 1 + 4 + 24).order(ByteOrder.BIG_ENDIAN);
                row.putShort((short) name.length).put(name).put((byte) e.codecId()).putInt(e.frameSize())
                        .putLong(e.uncompressedSize()).putLong(e.dataOffset()).putLong(e.storedSize());
                row.flip();
                writeFully(row, position);
                position += row.capacity();
            }
            ByteBuffer header = ByteBuffer.allocate(HEADER_SIZE).order(ByteOrder.BIG_ENDIAN);
            header.put(VpakArchiver.MAGIC.getBytes(StandardCharsets.US_ASCII)).putInt(FORMAT_VERSION)
                    .putInt(entries.size()).putLong(tocOffset);
            header.flip();
            writeFully(header, 0);
            channel.force(false);
        } finally {
            channel.close();
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("VpakV3Writer ist geschlossen");
        }
    }

    private void writeFully(ByteBuffer buffer, long at) throws IOException {
        long pos = at;
        while (buffer.hasRemaining()) {
            pos += channel.write(buffer, pos);
        }
    }
}
