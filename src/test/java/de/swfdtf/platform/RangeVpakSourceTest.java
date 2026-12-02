package de.swfdtf.platform;

import de.swfdtf.tools.VpakArchiver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link RangeVpakSource} ({@code #5439}): Start eines 800-MB-Spiels überträgt vor dem Titelbildschirm
 * weniger als 20 MB.
 */
class RangeVpakSourceTest {

    private static final long LIMIT = 20L * 1024 * 1024;

    @TempDir
    Path tmp;

    @Test
    void startOfEightHundredMegabyteGameTransfersLessThanTwentyMegabytesBeforeTitleScreen() throws IOException {
        RangeVpakFixture.Archive archive = RangeVpakFixture.create(tmp.resolve("game.vpak"));
        assertTrue(Files.size(archive.file()) >= RangeVpakFixture.ARCHIVE_SIZE, "Archiv ist 800 MB groß");
        try (RangeVpakFixture.RangeServer server = new RangeVpakFixture.RangeServer(archive.file())) {
            RangeVpakSource source = new RangeVpakSource(server.uri(), new HttpRangeFetcher(Duration.ofSeconds(30)));

            // Titelbildschirm: Skript, Hintergrund und Logo werden gebraucht, das Kapitel nicht.
            for (String path : List.of(RangeVpakFixture.TITLE_SCRIPT, RangeVpakFixture.TITLE_BACKGROUND,
                    RangeVpakFixture.TITLE_LOGO)) {
                assertArrayEquals(archive.contents().get(path), source.read(path), path);
            }

            assertTrue(source.exists(RangeVpakFixture.CHAPTER));
            assertTrue(server.sentBytes() < LIMIT, "Server lieferte " + server.sentBytes() + " Bytes");
            assertTrue(source.bytesTransferred() < LIMIT, "Client zählte " + source.bytesTransferred());
            assertEquals(server.sentBytes(), source.bytesTransferred());
            assertEquals(5, source.requestCount(), "Header, Verzeichnis, drei Einträge");
            System.out.println("#5439 Startübertragung: " + source.bytesTransferred() + " Bytes ("
                    + String.format("%.2f", source.bytesTransferred() / 1048576.0) + " MiB) von "
                    + RangeVpakFixture.ARCHIVE_SIZE / 1048576 + " MiB in " + source.requestCount() + " Requests");
        }
    }

    @Test
    void readingUnknownEntryFailsAndDoesNotTransferPayload() throws IOException {
        RangeVpakFixture.Archive archive = RangeVpakFixture.create(tmp.resolve("game.vpak"));
        try (RangeVpakFixture.RangeServer server = new RangeVpakFixture.RangeServer(archive.file())) {
            RangeVpakSource source = new RangeVpakSource(server.uri(), new HttpRangeFetcher(Duration.ofSeconds(30)));
            long before = source.requestCount();
            assertThrows(NoSuchFileException.class, () -> source.read("missing.png"));
            assertFalse(source.exists("missing.png"));
            assertEquals(before, source.requestCount());
            assertEquals(List.of(RangeVpakFixture.TITLE_BACKGROUND, RangeVpakFixture.TITLE_LOGO),
                    source.list("assets/title"));
        }
    }

    @Test
    void serverWithoutRangeSupportIsRejectedInsteadOfDownloadingEverything() throws IOException {
        RangeVpakFixture.Archive archive = RangeVpakFixture.create(tmp.resolve("game.vpak"));
        RangeFetcher fullOnly = (uri, offset, length) -> {
            throw new IOException("HTTP 200 statt 206");
        };
        try (RangeVpakFixture.RangeServer server = new RangeVpakFixture.RangeServer(archive.file())) {
            assertThrows(IOException.class, () -> new RangeVpakSource(server.uri(), fullOnly));
        }
    }

    @Test
    void remoteReadMatchesVpakArchiverOutput() throws IOException {
        Path project = tmp.resolve("project");
        Files.createDirectories(project.resolve("assets"));
        Files.writeString(project.resolve("project.vjava.json"), "{\"name\":\"t\"}");
        Files.writeString(project.resolve("assets/a.txt"), "Hallo Welt ".repeat(500));
        Files.write(project.resolve("assets/b.bin"), new byte[] {1, 2, 3, 4, 5});
        Path vpak = tmp.resolve("real.vpak");
        VpakArchiver.pack(project, vpak);
        Map<String, byte[]> expected;
        try (VpakArchiver.VpakArchive local = VpakArchiver.open(vpak)) {
            expected = new java.util.LinkedHashMap<>();
            for (VpakArchiver.VpakEntryInfo info : local.listEntries()) {
                expected.put(info.path(), local.readEntry(info.path()));
            }
        }
        try (RangeVpakFixture.RangeServer server = new RangeVpakFixture.RangeServer(vpak)) {
            RangeVpakSource source = new RangeVpakSource(server.uri(), new HttpRangeFetcher(Duration.ofSeconds(30)));
            assertEquals(expected.keySet().stream().sorted().toList(), source.list(""));
            for (Map.Entry<String, byte[]> e : expected.entrySet()) {
                assertArrayEquals(e.getValue(), source.read(e.getKey()), e.getKey());
            }
            assertEquals("Hallo Welt ".repeat(500),
                    new String(source.read("assets/a.txt"), StandardCharsets.UTF_8));
        }
    }

    @Test
    void corruptedPayloadIsDetectedByCrc() throws IOException {
        RangeVpakFixture.Archive archive = RangeVpakFixture.create(tmp.resolve("game.vpak"));
        try (RangeVpakFixture.RangeServer server = new RangeVpakFixture.RangeServer(archive.file())) {
            RangeVpakSource clean = new RangeVpakSource(server.uri(), new HttpRangeFetcher(Duration.ofSeconds(30)));
            RangeFetcher flipping = (uri, offset, length) -> {
                RangeFetcher.Part part = new HttpRangeFetcher(Duration.ofSeconds(30)).fetch(uri, offset, length);
                if (offset > 20 && length < 100) {
                    part.data()[part.data().length - 1] ^= 0x7f;
                }
                return part;
            };
            RangeVpakSource corrupt = new RangeVpakSource(server.uri(), flipping);
            assertArrayEquals(archive.contents().get(RangeVpakFixture.TITLE_SCRIPT),
                    clean.read(RangeVpakFixture.TITLE_SCRIPT));
            assertThrows(IOException.class, () -> corrupt.read(RangeVpakFixture.TITLE_SCRIPT));
        }
    }
}
