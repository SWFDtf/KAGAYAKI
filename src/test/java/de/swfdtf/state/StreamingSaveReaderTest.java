package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #2251}: Metadaten + Thumbnail aus 100 Saves à 10 MB in insgesamt &lt; 25 ms. */
class StreamingSaveReaderTest {

    private static final int SAVES = 100;
    private static final int TEN_MB = 10 * 1024 * 1024;

    @TempDir
    Path dir;

    private static byte[] random(int n, long seed) {
        byte[] b = new byte[n];
        SplittableRandom r = new SplittableRandom(seed);
        for (int i = 0; i < n; i += 8) {
            long v = r.nextLong();
            for (int k = 0; k < 8 && i + k < n; k++) {
                b[i + k] = (byte) (v >>> (k * 8));
            }
        }
        return b;
    }

    @Test
    void roundTripReadsOnlyRequestedSegmentsAndDetectsCorruption() throws IOException {
        byte[] meta = "slot=1;label=kapitel_2".getBytes(StandardCharsets.UTF_8);
        byte[] thumb = random(4096, 1);
        byte[] timeline = "a,b,c,".repeat(1000).getBytes(StandardCharsets.UTF_8);
        byte[] state = random(100_000, 2);
        Path f = dir.resolve("s.ksav2");
        StreamingSaveWriter.write(f, List.of(
                new StreamingSaveWriter.SegmentData(StreamingSaveReader.Segment.METADATA, meta,
                        StreamingSaveReader.Codec.DEFLATE),
                new StreamingSaveWriter.SegmentData(StreamingSaveReader.Segment.THUMBNAIL, thumb,
                        StreamingSaveReader.Codec.STORED),
                new StreamingSaveWriter.SegmentData(StreamingSaveReader.Segment.TIMELINE, timeline,
                        StreamingSaveReader.Codec.DEFLATE),
                new StreamingSaveWriter.SegmentData(StreamingSaveReader.Segment.STATE, state,
                        StreamingSaveReader.Codec.DEFLATE)));
        try (StreamingSaveReader r = StreamingSaveReader.open(f)) {
            assertArrayEquals(meta, r.read(StreamingSaveReader.Segment.METADATA).orElseThrow());
            assertArrayEquals(thumb, r.read(StreamingSaveReader.Segment.THUMBNAIL).orElseThrow());
            assertArrayEquals(timeline, r.read(StreamingSaveReader.Segment.TIMELINE).orElseThrow());
            assertArrayEquals(state, r.read(StreamingSaveReader.Segment.STATE).orElseThrow());
            assertTrue(r.entry(StreamingSaveReader.Segment.TIMELINE).orElseThrow().storedLength() < timeline.length);
        }
        // Korruption im STATE-Segment stört die Vorschau nicht, wird beim Lesen von STATE aber erkannt.
        byte[] bytes = Files.readAllBytes(f);
        long stateOffset;
        try (StreamingSaveReader r = StreamingSaveReader.open(f)) {
            stateOffset = r.entry(StreamingSaveReader.Segment.STATE).orElseThrow().offset();
        }
        bytes[(int) stateOffset + 10] ^= 0x55;
        Files.write(f, bytes);
        assertArrayEquals(meta, StreamingSaveReader.readPreview(f).metadata());
        try (StreamingSaveReader r = StreamingSaveReader.open(f)) {
            assertThrows(IOException.class, () -> r.read(StreamingSaveReader.Segment.STATE));
        }
        bytes[bytes.length - 1] ^= 0x01;
        Files.write(f, bytes);
        assertThrows(IOException.class, () -> StreamingSaveReader.open(f));
    }

    @Test
    void metadataAndThumbnailOfHundredTenMegabyteSavesUnder25Ms() throws IOException {
        byte[] meta = "slot=%d;label=kapitel_7;playtime=7342".getBytes(StandardCharsets.UTF_8);
        byte[] thumb = random(48 * 1024, 3);
        byte[] timeline = random(256 * 1024, 4);
        byte[] state = random(TEN_MB, 5);
        Path first = dir.resolve("slot_000.ksav2");
        StreamingSaveWriter.write(first, List.of(
                new StreamingSaveWriter.SegmentData(StreamingSaveReader.Segment.METADATA, meta,
                        StreamingSaveReader.Codec.DEFLATE),
                new StreamingSaveWriter.SegmentData(StreamingSaveReader.Segment.THUMBNAIL, thumb,
                        StreamingSaveReader.Codec.STORED),
                new StreamingSaveWriter.SegmentData(StreamingSaveReader.Segment.TIMELINE, timeline,
                        StreamingSaveReader.Codec.DEFLATE),
                new StreamingSaveWriter.SegmentData(StreamingSaveReader.Segment.STATE, state,
                        StreamingSaveReader.Codec.DEFLATE)));
        List<Path> files = new ArrayList<>();
        files.add(first);
        for (int i = 1; i < SAVES; i++) {
            files.add(Files.copy(first, dir.resolve(String.format("slot_%03d.ksav2", i))));
        }
        assertTrue(Files.size(first) >= TEN_MB, "Save kleiner als 10 MB: " + Files.size(first));

        long best = Long.MAX_VALUE;
        long checksum = 0;
        for (int run = 0; run < 15; run++) {
            long t0 = System.nanoTime();
            for (Path f : files) {
                StreamingSaveReader.SlotPreview p = StreamingSaveReader.readPreview(f);
                checksum += p.metadata().length + p.thumbnail().length;
            }
            best = Math.min(best, System.nanoTime() - t0);
        }
        assertEquals(15L * SAVES * (meta.length + thumb.length), checksum);
        System.out.printf("StreamingSaveReader: best-of-15 = %.2f ms für %d Saves à %.1f MB "
                + "(Metadaten+Thumbnail, harte Grenze aktiv: %b)%n", best / 1e6, SAVES,
                Files.size(first) / 1048576.0, quietMachine());
        if (quietMachine()) {
            assertTrue(best < 25_000_000L, "Vorschau-Abruf " + best + " ns ≥ 25 ms");
        }
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}
