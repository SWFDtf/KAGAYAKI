package de.swfdtf.platform;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * Testhilfe für {@code #5439}: baut ein 800-MB-{@code .vpak} (Format 1, dünn besetzte Datei) mit echten
 * Titelbildschirm-Einträgen und einem 790 MB großen Kapitel, und stellt es über einen Range-fähigen lokalen
 * HTTP-Server bereit, der die ausgelieferten Bytes zählt. Wird auch vom Source-Set {@code nativeIntegration}
 * verwendet.
 */
public final class RangeVpakFixture {

    /** Gesamtgröße des Archivs (800 MB). */
    public static final long ARCHIVE_SIZE = 800L * 1024 * 1024;
    /** Pfad des Hintergrundbilds des Titelbildschirms. */
    public static final String TITLE_BACKGROUND = "assets/title/background.bin";
    /** Pfad des Logos des Titelbildschirms. */
    public static final String TITLE_LOGO = "assets/title/logo.bin";
    /** Pfad des Skripts des Titelbildschirms. */
    public static final String TITLE_SCRIPT = "scripts/title.vjava";
    /** Pfad des riesigen Kapitels, das beim Start nie gelesen wird. */
    public static final String CHAPTER = "assets/chapter1.bin";

    private RangeVpakFixture() {
    }

    /**
     * Ein erzeugtes Archiv.
     *
     * @param file     Archivdatei
     * @param contents unkomprimierter Inhalt der echten Einträge
     */
    public record Archive(Path file, Map<String, byte[]> contents) {
    }

    /**
     * Erzeugt das Archiv.
     *
     * @param file Zielpfad
     * @return Archiv samt Inhalten
     * @throws IOException bei Schreibfehlern
     */
    public static Archive create(Path file) throws IOException {
        Map<String, byte[]> contents = new LinkedHashMap<>();
        Random random = new Random(5439);
        byte[] background = new byte[6 * 1024 * 1024];
        random.nextBytes(background);
        byte[] logo = new byte[512 * 1024];
        random.nextBytes(logo);
        contents.put(TITLE_BACKGROUND, background);
        contents.put(TITLE_LOGO, logo);
        contents.put(TITLE_SCRIPT, "label start:\n  show title\n".getBytes(StandardCharsets.UTF_8));

        record Stored(String path, long offset, long uncompressed, long compressed, long crc) {
        }

        java.util.List<Stored> stored = new java.util.ArrayList<>();
        try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "rw")) {
            raf.setLength(0);
            raf.seek(20);
            for (Map.Entry<String, byte[]> e : contents.entrySet()) {
                byte[] packed = deflate(e.getValue());
                long offset = raf.getFilePointer();
                raf.write(packed);
                CRC32 crc = new CRC32();
                crc.update(e.getValue());
                stored.add(new Stored(e.getKey(), offset, e.getValue().length, packed.length, crc.getValue()));
            }
            // Riesiges Kapitel im dünn besetzten Bereich: wird nie gelesen, daher keine echten Bytes nötig.
            long chapterOffset = raf.getFilePointer();
            long tocOffset = ARCHIVE_SIZE;
            stored.add(new Stored(CHAPTER, chapterOffset, tocOffset - chapterOffset, tocOffset - chapterOffset, 0));
            raf.setLength(tocOffset);

            ByteBuffer toc = ByteBuffer.allocate(stored.stream()
                    .mapToInt(s -> 4 + s.path().getBytes(StandardCharsets.UTF_8).length + 32).sum());
            toc.order(ByteOrder.BIG_ENDIAN);
            for (Stored s : stored) {
                byte[] name = s.path().getBytes(StandardCharsets.UTF_8);
                toc.putInt(name.length).put(name).putLong(s.offset()).putLong(s.uncompressed())
                        .putLong(s.compressed()).putLong(s.crc());
            }
            raf.seek(tocOffset);
            raf.write(toc.array());
            ByteBuffer header = ByteBuffer.allocate(20).order(ByteOrder.BIG_ENDIAN);
            header.put("VPAK".getBytes(StandardCharsets.US_ASCII)).putInt(1).putInt(stored.size())
                    .putLong(tocOffset);
            raf.seek(0);
            raf.write(header.array());
        }
        return new Archive(file, contents);
    }

    private static byte[] deflate(byte[] input) {
        Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION);
        deflater.setInput(input);
        deflater.finish();
        byte[] buffer = new byte[input.length + input.length / 100 + 1024];
        int length = 0;
        while (!deflater.finished()) {
            length += deflater.deflate(buffer, length, buffer.length - length);
        }
        deflater.end();
        return java.util.Arrays.copyOf(buffer, length);
    }

    /** Lokaler HTTP-Server mit {@code Range}-Unterstützung, der gelieferte Bytes zählt. */
    public static final class RangeServer implements AutoCloseable {

        private final HttpServer server;
        private final AtomicLong sentBytes = new AtomicLong();
        private final AtomicLong requests = new AtomicLong();

        /**
         * Startet den Server auf einem freien Port der Loopback-Schnittstelle.
         *
         * @param file Archivdatei, erreichbar unter {@code /game.vpak}
         * @throws IOException wenn kein Port gebunden werden kann
         */
        public RangeServer(Path file) throws IOException {
            server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/game.vpak", exchange -> serve(exchange, file));
            // Leere Startseite, damit ein Browser-Test eine same-origin-Seite hat (zählt nicht als Archivbytes).
            server.createContext("/index.html", exchange -> {
                byte[] html = "<!doctype html><html><body>kagayaki</body></html>".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "text/html");
                exchange.sendResponseHeaders(200, html.length);
                try (exchange; OutputStream out = exchange.getResponseBody()) {
                    out.write(html);
                }
            });
            server.start();
        }

        /**
         * URL des Archivs.
         *
         * @return URI
         */
        public URI uri() {
            return URI.create("http://localhost:" + server.getAddress().getPort() + "/game.vpak");
        }

        /**
         * Basis-URL des Servers.
         *
         * @return URI ohne Pfad
         */
        public URI origin() {
            return URI.create("http://localhost:" + server.getAddress().getPort());
        }

        /**
         * Bisher ausgelieferte Nutzbytes.
         *
         * @return Bytes
         */
        public long sentBytes() {
            return sentBytes.get();
        }

        /**
         * Anzahl bedienter Requests.
         *
         * @return Requests
         */
        public long requests() {
            return requests.get();
        }

        private void serve(HttpExchange exchange, Path file) throws IOException {
            requests.incrementAndGet();
            try (exchange; RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
                long total = raf.length();
                String range = exchange.getRequestHeaders().getFirst("Range");
                exchange.getResponseHeaders().add("Accept-Ranges", "bytes");
                exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
                if (range == null || !range.startsWith("bytes=")) {
                    // Ohne Range würde der Server alles liefern: bewusst als Fehler zählbar machen.
                    exchange.sendResponseHeaders(416, -1);
                    return;
                }
                String[] parts = range.substring(6).split("-");
                long start = Long.parseLong(parts[0]);
                long end = Math.min(Long.parseLong(parts[1]), total - 1);
                int length = (int) (end - start + 1);
                byte[] body = new byte[length];
                raf.seek(start);
                raf.readFully(body);
                exchange.getResponseHeaders().add("Content-Range", "bytes " + start + "-" + end + "/" + total);
                exchange.sendResponseHeaders(206, length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(body);
                }
                sentBytes.addAndGet(length);
            }
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }
}
