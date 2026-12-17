package de.swfdtf.platform;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link ResumableRangeDownloader} (#2844) gegen einen Loopback-Server: Abbruch bei 40 % und Fortsetzung nach
 * Server-Neustart exakt am letzten verifizierten 256-KB-Chunk.
 */
class ResumableRangeDownloaderTest {

    private static final int CHUNK = ResumableRangeDownloader.CHUNK_SIZE;
    private static final int SIZE = 4 * 1024 * 1024 + 1000;

    @TempDir
    Path dir;

    /** Lokaler HTTP-Server mit Range-Unterstützung; optional Verbindungsabbruch nach {@code abortAt} Bytes. */
    private static final class RangeServer implements AutoCloseable {
        private final HttpServer server;
        private final byte[] data;
        private final Long abortAt;
        final List<String> ranges = new ArrayList<>();

        RangeServer(int port, byte[] data, Long abortAt) throws IOException {
            this.data = data;
            this.abortAt = abortAt;
            this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
            server.setExecutor(Executors.newCachedThreadPool());
            server.createContext("/file.vpak", exchange -> {
                try {
                    if ("HEAD".equals(exchange.getRequestMethod())) {
                        exchange.getResponseHeaders().add("Accept-Ranges", "bytes");
                        exchange.sendResponseHeaders(200, data.length);
                        exchange.close();
                        return;
                    }
                    String header = exchange.getRequestHeaders().getFirst("Range");
                    String spec = header.substring("bytes=".length());
                    String[] parts = spec.split("-");
                    long start = Long.parseLong(parts[0]);
                    long end = Long.parseLong(parts[1]);
                    synchronized (ranges) {
                        ranges.add(header);
                    }
                    long stop = end + 1;
                    if (abortAt != null && start <= abortAt && abortAt <= end) {
                        // Abbruch simuliert: der Server liefert nur bis abortAt (kurze, aber gültige 206-Antwort).
                        stop = abortAt;
                    }
                    exchange.getResponseHeaders().add("Accept-Ranges", "bytes");
                    exchange.getResponseHeaders().add("Content-Range",
                            "bytes " + start + "-" + end + "/" + data.length);
                    exchange.sendResponseHeaders(206, stop - start);
                    try (OutputStream out = exchange.getResponseBody()) {
                        out.write(data, (int) start, (int) (stop - start));
                    }
                } catch (IOException ignored) {
                    // Absichtlicher Abbruch: Client sieht eine verkürzte Antwort.
                } finally {
                    exchange.close();
                }
            });
            server.start();
        }

        int port() {
            return server.getAddress().getPort();
        }

        @Override
        public void close() {
            server.stop(0);
            ((ExecutorService) server.getExecutor()).shutdownNow();
        }
    }

    private static byte[] sha256(byte[] bytes) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(bytes);
    }

    @Test
    @Timeout(120)
    void abortAt40PercentResumesAtLastVerifiedChunkAfterServerRestart() throws Exception {
        byte[] data = new byte[SIZE];
        new Random(42).nextBytes(data);
        long abortAt = (long) (SIZE * 0.4);
        Path target = dir.resolve("update.vpak");

        int port;
        try (RangeServer first = new RangeServer(0, data, abortAt)) {
            port = first.port();
            URI uri = URI.create("http://127.0.0.1:" + port + "/file.vpak");
            ResumableRangeDownloader aborted = new ResumableRangeDownloader(uri, target, Duration.ofSeconds(10));
            IOException failure = assertThrows(IOException.class, aborted::download,
                    "Abbruch muss als IOException sichtbar sein");
            assertFalse(Files.exists(target), "Ziel darf bei Abbruch nicht existieren");
            Path chunkLog = target.resolveSibling("update.vpak.part.chunks");
            assertTrue(Files.exists(chunkLog), "Chunk-Log fehlt; Fehler: " + failure
                    + " / Ursache: " + failure.getCause());
            List<String> chunks = Files.readAllLines(chunkLog);
            assertEquals((int) (abortAt / CHUNK), chunks.size(), "nur vollständig verifizierte Chunks gespeichert");
        }

        int lastVerifiedEnd = (int) (abortAt / CHUNK) * CHUNK;
        try (RangeServer restarted = new RangeServer(port, data, null)) {
            URI uri = URI.create("http://127.0.0.1:" + port + "/file.vpak");
            ResumableRangeDownloader resumed = new ResumableRangeDownloader(uri, target, Duration.ofSeconds(10));
            ResumableRangeDownloader.Result result = resumed.download();

            assertEquals(SIZE, result.totalBytes());
            assertEquals(lastVerifiedEnd / CHUNK, result.resumedFromChunk(), "Fortsetzung am letzten Chunk");
            // Längen-Probe (bytes=0-0) ist kein Chunk-Request und wird hier nicht gezählt.
            List<String> chunkRanges = restarted.ranges.stream().filter(r -> !"bytes=0-0".equals(r)).toList();
            assertEquals("bytes=" + lastVerifiedEnd + "-" + (lastVerifiedEnd + CHUNK - 1), chunkRanges.get(0),
                    "erster Range-Request nach Neustart startet exakt am letzten verifizierten 256-KB-Chunk");
            for (String range : chunkRanges) {
                long start = Long.parseLong(range.substring("bytes=".length(), range.indexOf('-')));
                assertTrue(start >= lastVerifiedEnd, "kein Rückfall vor den letzten verifizierten Chunk: " + range);
            }
            assertEquals(chunkRanges.size(), result.requests());
            assertArrayEquals(sha256(data), sha256(Files.readAllBytes(target)), "SHA-256 der Datei identisch");
            assertArrayEquals(data, Files.readAllBytes(target));
            assertEquals(hex(sha256(data)), result.sha256());
            assertFalse(Files.exists(target.resolveSibling("update.vpak.part.chunks")), "Chunk-Log aufgeräumt");
            assertFalse(Files.exists(target.resolveSibling("update.vpak.part")), "Teildatei verschoben");
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
