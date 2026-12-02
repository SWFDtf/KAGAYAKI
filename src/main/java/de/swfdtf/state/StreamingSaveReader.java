package de.swfdtf.state;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.zip.CRC32C;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Liest Spielstände von {@link StreamingSaveWriter} gezielt segmentweise ({@code #2251}): {@link #open(Path)}
 * liest nur den 16-Byte-Trailer und das TOC am Dateiende; {@link #read(Segment)} liest und dekomprimiert danach
 * ausschließlich das angeforderte Segment per positionsgenauem Kanal-Lesen — der Rest (z. B. ein 10-MB-
 * {@link Segment#STATE}) wird weder gelesen noch dekomprimiert.
 */
public final class StreamingSaveReader implements AutoCloseable {

    /** Segmentart. */
    public enum Segment {
        /** Slot-Metadaten. */
        METADATA,
        /** Vorschaubild (z. B. PNG). */
        THUMBNAIL,
        /** Timeline-/Verlaufsdaten. */
        TIMELINE,
        /** Spielzustand. */
        STATE
    }

    /** Speicherform eines Segments. */
    public enum Codec {
        /** Unverändert (z. B. bereits komprimiertes PNG). */
        STORED,
        /** Deflate-komprimiert. */
        DEFLATE
    }

    /**
     * TOC-Eintrag.
     *
     * @param segment      Segmentart
     * @param codec        Speicherform
     * @param offset       Byte-Offset in der Datei
     * @param storedLength gespeicherte Länge
     * @param rawLength    Rohlänge
     * @param crc32c       CRC32C der Rohdaten
     */
    public record TocEntry(Segment segment, Codec codec, long offset, long storedLength, long rawLength, int crc32c) {
    }

    /**
     * Vorschau eines Slots.
     *
     * @param metadata  Metadaten-Rohbytes
     * @param thumbnail Vorschaubild-Rohbytes
     */
    public record SlotPreview(byte[] metadata, byte[] thumbnail) {
    }

    private final FileChannel channel;
    private final Map<Segment, TocEntry> toc;

    private StreamingSaveReader(FileChannel channel, Map<Segment, TocEntry> toc) {
        this.channel = channel;
        this.toc = toc;
    }

    /**
     * Öffnet einen Spielstand und liest Trailer und TOC.
     *
     * @param file Datei
     * @return Reader (schließen!)
     * @throws IOException bei E/A-Fehlern oder beschädigtem Footer
     */
    public static StreamingSaveReader open(Path file) throws IOException {
        FileChannel ch = FileChannel.open(file, StandardOpenOption.READ);
        try {
            long size = ch.size();
            if (size < StreamingSaveWriter.HEADER_BYTES + StreamingSaveWriter.TRAILER_BYTES) {
                throw new IOException("Datei zu kurz für einen Streaming-Save: " + file);
            }
            int trailerBytes = StreamingSaveWriter.TRAILER_BYTES;
            ByteBuffer trailer = readAt(ch, size - trailerBytes, trailerBytes);
            long tocOffset = trailer.getLong();
            int tocLength = trailer.getInt();
            if (trailer.getInt() != StreamingSaveWriter.FOOTER_MAGIC || tocOffset < StreamingSaveWriter.HEADER_BYTES
                    || tocLength < 4 || tocOffset + tocLength != size - StreamingSaveWriter.TRAILER_BYTES) {
                throw new IOException("Beschädigter TOC-Footer: " + file);
            }
            ByteBuffer tocBuf = readAt(ch, tocOffset, tocLength);
            int count = tocBuf.getInt();
            if (count < 0 || 4L + (long) count * StreamingSaveWriter.TOC_ENTRY_BYTES != tocLength) {
                throw new IOException("Ungültige TOC-Länge: " + file);
            }
            Map<Segment, TocEntry> entries = new EnumMap<>(Segment.class);
            for (int i = 0; i < count; i++) {
                int seg = tocBuf.get();
                int codec = tocBuf.get();
                if (seg < 0 || seg >= Segment.values().length || codec < 0 || codec >= Codec.values().length) {
                    throw new IOException("Unbekanntes Segment/Codec im TOC: " + file);
                }
                TocEntry e = new TocEntry(Segment.values()[seg], Codec.values()[codec], tocBuf.getLong(),
                        tocBuf.getLong(), tocBuf.getLong(), tocBuf.getInt());
                if (e.offset() < StreamingSaveWriter.HEADER_BYTES || e.storedLength() < 0
                        || e.offset() + e.storedLength() > tocOffset || e.rawLength() < 0
                        || e.rawLength() > Integer.MAX_VALUE || e.storedLength() > Integer.MAX_VALUE) {
                    throw new IOException("TOC-Eintrag außerhalb der Datei: " + e.segment());
                }
                entries.put(e.segment(), e);
            }
            return new StreamingSaveReader(ch, entries);
        } catch (IOException | RuntimeException e) {
            ch.close();
            throw e;
        }
    }

    /**
     * Liest Metadaten und Vorschaubild eines Slots, ohne andere Segmente anzufassen.
     *
     * @param file Datei
     * @return Vorschau
     * @throws IOException bei E/A-Fehlern, fehlenden Segmenten oder Prüfsummenfehlern
     */
    public static SlotPreview readPreview(Path file) throws IOException {
        try (StreamingSaveReader reader = open(file)) {
            return new SlotPreview(reader.require(Segment.METADATA), reader.require(Segment.THUMBNAIL));
        }
    }

    /**
     * Liefert den TOC-Eintrag eines Segments.
     *
     * @param segment Segmentart
     * @return Eintrag, falls vorhanden
     */
    public Optional<TocEntry> entry(Segment segment) {
        return Optional.ofNullable(toc.get(segment));
    }

    /**
     * Liest genau ein Segment (Rohdaten, geprüft per CRC32C).
     *
     * @param segment Segmentart
     * @return Rohdaten, falls vorhanden
     * @throws IOException bei E/A-, Dekompressions- oder Prüfsummenfehlern
     */
    public Optional<byte[]> read(Segment segment) throws IOException {
        TocEntry e = toc.get(Objects.requireNonNull(segment, "segment"));
        if (e == null) {
            return Optional.empty();
        }
        ByteBuffer stored = readAt(channel, e.offset(), (int) e.storedLength());
        byte[] raw;
        if (e.codec() == Codec.STORED) {
            raw = stored.array();
        } else {
            raw = new byte[(int) e.rawLength()];
            Inflater inflater = new Inflater();
            try {
                inflater.setInput(stored.array());
                int n = 0;
                while (n < raw.length && !inflater.finished()) {
                    int got = inflater.inflate(raw, n, raw.length - n);
                    if (got == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                        break;
                    }
                    n += got;
                }
                if (n != raw.length) {
                    throw new IOException("Segment " + segment + " unvollständig dekomprimiert");
                }
            } catch (DataFormatException ex) {
                throw new IOException("Segment " + segment + " nicht dekomprimierbar", ex);
            } finally {
                inflater.end();
            }
        }
        if (raw.length != e.rawLength()) {
            throw new IOException("Längenfehler in Segment " + segment);
        }
        CRC32C crc = new CRC32C();
        crc.update(raw);
        if ((int) crc.getValue() != e.crc32c()) {
            throw new IOException("CRC32C-Fehler in Segment " + segment);
        }
        return Optional.of(raw);
    }

    private byte[] require(Segment segment) throws IOException {
        return read(segment).orElseThrow(() -> new IOException("Segment fehlt: " + segment));
    }

    @Override
    public void close() throws IOException {
        channel.close();
    }

    private static ByteBuffer readAt(FileChannel ch, long position, int length) throws IOException {
        ByteBuffer buf = ByteBuffer.allocate(length);
        while (buf.hasRemaining()) {
            if (ch.read(buf, position + buf.position()) < 0) {
                throw new IOException("Unerwartetes Dateiende");
            }
        }
        return buf.flip();
    }
}
