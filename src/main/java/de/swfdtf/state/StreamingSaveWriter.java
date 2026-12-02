package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.zip.CRC32C;
import java.util.zip.Deflater;

/**
 * Schreibt segmentierte Spielstände mit TOC-Footer ({@code #2251}) für {@link StreamingSaveReader}.
 *
 * <p>Layout (Big-Endian): Header {@code "KSSV"} + Version ({@code u16}) + reserviert ({@code u16}); danach die
 * Segmente einzeln (je nach {@link StreamingSaveReader.Codec} roh oder Deflate-komprimiert); danach das TOC mit
 * {@code u32}-Anzahl und je Eintrag {@code u8} Segment, {@code u8} Codec, {@code i64} Offset, {@code i64}
 * gespeicherte Länge, {@code i64} Rohlänge, {@code u32} CRC32C der Rohdaten; am Dateiende der 16-Byte-Trailer
 * {@code i64} TOC-Offset, {@code i32} TOC-Länge, {@code "KSSF"}. Geschrieben wird atomar über eine
 * {@code .tmp}-Datei.</p>
 */
public final class StreamingSaveWriter {

    /** Dateikennung am Anfang. */
    static final int HEADER_MAGIC = 0x4B53_5356;
    /** Dateikennung am Ende. */
    static final int FOOTER_MAGIC = 0x4B53_5346;
    /** Formatversion. */
    static final int VERSION = 1;
    /** Headerlänge in Bytes. */
    static final int HEADER_BYTES = 8;
    /** Trailerlänge in Bytes. */
    static final int TRAILER_BYTES = 16;
    /** Länge eines TOC-Eintrags in Bytes. */
    static final int TOC_ENTRY_BYTES = 30;

    /**
     * Zu schreibendes Segment.
     *
     * @param segment Segmentart
     * @param data    Rohdaten
     * @param codec   Speicherform
     */
    public record SegmentData(StreamingSaveReader.Segment segment, byte[] data, StreamingSaveReader.Codec codec) {
        /** Prüft die Komponenten. */
        public SegmentData {
            Objects.requireNonNull(segment, "segment");
            Objects.requireNonNull(data, "data");
            Objects.requireNonNull(codec, "codec");
        }
    }

    private StreamingSaveWriter() {
    }

    /**
     * Schreibt einen Spielstand.
     *
     * @param target   Zieldatei
     * @param segments Segmente (jede Segmentart höchstens einmal)
     * @throws IOException bei E/A-Fehlern
     */
    public static void write(Path target, List<SegmentData> segments) throws IOException {
        Set<StreamingSaveReader.Segment> seen = EnumSet.noneOf(StreamingSaveReader.Segment.class);
        for (SegmentData s : segments) {
            if (!seen.add(s.segment())) {
                throw new IllegalArgumentException("Segment doppelt: " + s.segment());
            }
        }
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
        ByteBuffer toc = ByteBuffer.allocate(4 + segments.size() * TOC_ENTRY_BYTES);
        toc.putInt(segments.size());
        try (FileChannel ch = FileChannel.open(tmp, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                StandardOpenOption.TRUNCATE_EXISTING)) {
            writeFully(ch, ByteBuffer.allocate(HEADER_BYTES).putInt(HEADER_MAGIC).putShort((short) VERSION)
                    .putShort((short) 0).flip());
            for (SegmentData s : segments) {
                byte[] stored = s.codec() == StreamingSaveReader.Codec.DEFLATE ? deflate(s.data()) : s.data();
                CRC32C crc = new CRC32C();
                crc.update(s.data());
                toc.put((byte) s.segment().ordinal()).put((byte) s.codec().ordinal()).putLong(ch.position())
                        .putLong(stored.length).putLong(s.data().length).putInt((int) crc.getValue());
                writeFully(ch, ByteBuffer.wrap(stored));
            }
            long tocOffset = ch.position();
            writeFully(ch, toc.flip());
            writeFully(ch, ByteBuffer.allocate(TRAILER_BYTES).putLong(tocOffset).putInt(toc.limit())
                    .putInt(FOOTER_MAGIC).flip());
            ch.force(true);
        }
        Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static void writeFully(FileChannel ch, ByteBuffer buf) throws IOException {
        while (buf.hasRemaining()) {
            ch.write(buf);
        }
    }

    private static byte[] deflate(byte[] data) {
        Deflater deflater = new Deflater(Deflater.BEST_SPEED);
        try {
            deflater.setInput(data);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(64, data.length / 2));
            byte[] buf = new byte[64 * 1024];
            while (!deflater.finished()) {
                out.write(buf, 0, deflater.deflate(buf));
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }
}
