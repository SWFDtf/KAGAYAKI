package de.swfdtf.platform;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Lädt eine große Datei per {@code HEAD} plus {@code Range: bytes=...}-Requests in 256-KB-Chunks und setzt nach einem
 * Verbindungsabbruch automatisch am letzten verifizierten Chunk fort ({@code #2844}).
 *
 * <p>Fortschritt liegt in zwei Dateien neben dem Ziel: {@code <ziel>.part} (Teildaten) und
 * {@code <ziel>.part.chunks} (eine SHA-256-Zeile je vollständig geschriebenem Chunk). Beim Start werden alle
 * vorhandenen Chunks gegen ihren gespeicherten Hash geprüft; der erste fehlerhafte oder unvollständige Chunk und alles
 * danach wird verworfen. Ein Chunk gilt erst als verifiziert, wenn seine Bytes vollständig empfangen, geschrieben und
 * gehasht wurden. Ein Teilchunk wird nie als Fortschritt gespeichert. Die fertige Datei wird atomar an das Ziel
 * verschoben. Nicht thread-sicher; eine Instanz lädt eine Datei.</p>
 */
public final class ResumableRangeDownloader {

    /** Chunkgröße in Bytes (256 KiB). */
    public static final int CHUNK_SIZE = 256 * 1024;

    private static final String PART_SUFFIX = ".part";
    private static final String CHUNKS_SUFFIX = ".part.chunks";
    private static final HexFormat HEX = HexFormat.of();

    private final URI uri;
    private final Path target;
    private final Path partFile;
    private final Path chunkFile;
    private final HttpClient client;
    private final Duration timeout;

    /**
     * Ergebnis eines Download-Laufs.
     *
     * @param totalBytes       Gesamtlänge laut {@code HEAD}
     * @param resumedFromChunk Index des ersten Chunks, der in diesem Lauf neu geladen wurde
     * @param requests         Anzahl der {@code Range}-Requests in diesem Lauf
     * @param sha256           SHA-256 der fertigen Datei
     */
    public record Result(long totalBytes, int resumedFromChunk, int requests, String sha256) {
    }

    /**
     * Erzeugt einen Downloader.
     *
     * @param uri     HTTP(S)-URI der Ressource
     * @param target  Zieldatei nach erfolgreichem Download
     * @param timeout Verbindungs- und Antwort-Timeout je Request
     */
    public ResumableRangeDownloader(URI uri, Path target, Duration timeout) {
        this.uri = uri;
        this.target = target;
        this.partFile = target.resolveSibling(target.getFileName() + PART_SUFFIX);
        this.chunkFile = target.resolveSibling(target.getFileName() + CHUNKS_SUFFIX);
        this.timeout = timeout;
        this.client = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    /**
     * Liefert die Gesamtlänge per {@code HEAD}; verlangt {@code Accept-Ranges: bytes}.
     *
     * @return Länge in Bytes
     * @throws IOException wenn der Server keine Ranges unterstützt oder keine Länge meldet
     */
    public long head() throws IOException {
        HttpRequest head = HttpRequest.newBuilder(uri)
                .method("HEAD", HttpRequest.BodyPublishers.noBody())
                .timeout(timeout)
                .build();
        HttpResponse<Void> response = send(head, HttpResponse.BodyHandlers.discarding());
        Optional<String> ranges = response.headers().firstValue("Accept-Ranges");
        if (ranges.isEmpty() || !"bytes".equalsIgnoreCase(ranges.get().trim())) {
            throw new IOException("Server unterstützt keine Byte-Ranges: " + uri);
        }
        long length = response.headers().firstValueAsLong("Content-Length").orElse(-1L);
        if (length >= 0) {
            return length;
        }
        return probeLength();
    }

    /**
     * Ermittelt die Gesamtlänge über ein {@code bytes=0-0}-Probe aus dem {@code Content-Range}-Header, falls der
     * {@code HEAD}-Response keine {@code Content-Length} trägt.
     */
    private long probeLength() throws IOException {
        HttpRequest probe = HttpRequest.newBuilder(uri)
                .header("Range", "bytes=0-0")
                .timeout(timeout)
                .GET()
                .build();
        HttpResponse<byte[]> response = send(probe, HttpResponse.BodyHandlers.ofByteArray());
        String contentRange = response.headers().firstValue("Content-Range").orElse("");
        int slash = contentRange.lastIndexOf('/');
        if (response.statusCode() != 206 || slash < 0) {
            throw new IOException("Keine Längenangabe vom Server: " + uri);
        }
        try {
            return Long.parseLong(contentRange.substring(slash + 1).trim());
        } catch (NumberFormatException e) {
            throw new IOException("Ungültiges Content-Range: " + contentRange, e);
        }
    }

    /**
     * Lädt die Datei bis zum Ende, ab dem letzten verifizierten Chunk, falls ein Teilstand existiert.
     *
     * @return Ergebnis mit Hash der fertigen Datei
     * @throws IOException bei Netzwerkfehlern (Fortschritt bleibt erhalten) oder ungültigem Server
     */
    public Result download() throws IOException {
        long total = head();
        List<String> verified = loadVerifiedChunks(total);
        int chunkCount = (int) ((total + CHUNK_SIZE - 1) / CHUNK_SIZE);
        int resumedFrom = verified.size();
        int requests = 0;
        try (RandomAccessFile out = new RandomAccessFile(partFile.toFile(), "rw")) {
            out.setLength(Math.min(total, (long) verified.size() * CHUNK_SIZE));
            for (int index = verified.size(); index < chunkCount; index++) {
                long start = (long) index * CHUNK_SIZE;
                long end = Math.min(total, start + CHUNK_SIZE) - 1;
                byte[] chunk = fetchRange(start, end);
                requests++;
                out.seek(start);
                out.write(chunk);
                out.getFD().sync();
                String hash = sha256Hex(chunk);
                Files.writeString(chunkFile, hash + "\n", StandardCharsets.US_ASCII,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                verified.add(hash);
            }
        }
        String fileHash = sha256Hex(partFile);
        Files.move(partFile, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        Files.deleteIfExists(chunkFile);
        return new Result(total, resumedFrom, requests, fileHash);
    }

    private List<String> loadVerifiedChunks(long total) throws IOException {
        List<String> verified = new ArrayList<>();
        if (!Files.exists(chunkFile) || !Files.exists(partFile)) {
            Files.deleteIfExists(chunkFile);
            Files.deleteIfExists(partFile);
            return verified;
        }
        List<String> recorded = Files.readAllLines(chunkFile, StandardCharsets.US_ASCII);
        try (RandomAccessFile in = new RandomAccessFile(partFile.toFile(), "r")) {
            for (String expected : recorded) {
                int index = verified.size();
                long start = (long) index * CHUNK_SIZE;
                if (start >= total || in.length() < Math.min(total, start + CHUNK_SIZE)) {
                    break;
                }
                byte[] bytes = new byte[(int) (Math.min(total, start + CHUNK_SIZE) - start)];
                in.seek(start);
                in.readFully(bytes);
                if (!sha256Hex(bytes).equals(expected)) {
                    break;
                }
                verified.add(expected);
            }
        }
        rewriteChunks(verified);
        return verified;
    }

    private void rewriteChunks(List<String> verified) throws IOException {
        if (verified.isEmpty()) {
            Files.deleteIfExists(chunkFile);
            return;
        }
        Files.writeString(chunkFile, String.join("\n", verified) + "\n", StandardCharsets.US_ASCII);
    }

    private byte[] fetchRange(long start, long end) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("Range", "bytes=" + start + "-" + end)
                .timeout(timeout)
                .GET()
                .build();
        HttpResponse<byte[]> response = send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 206) {
            throw new IOException("Erwartet 206 für Range, erhalten " + response.statusCode());
        }
        byte[] body = response.body();
        long expectedLength = end - start + 1;
        if (body.length != expectedLength) {
            throw new IOException("Chunk unvollständig: " + body.length + " statt " + expectedLength);
        }
        return body;
    }

    /**
     * Sendet einen Request und begrenzt Kopf- und Body-Empfang durch {@link #timeout} (der Request-Timeout von
     * {@link HttpRequest} gilt nur für die Kopfzeilen).
     */
    private <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) throws IOException {
        CompletableFuture<HttpResponse<T>> pending = client.sendAsync(request, handler);
        try {
            return pending.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            pending.cancel(true);
            Thread.currentThread().interrupt();
            throw new IOException("Download unterbrochen: " + uri, e);
        } catch (ExecutionException e) {
            throw new IOException("Anfrage fehlgeschlagen: " + uri, e.getCause());
        } catch (TimeoutException e) {
            pending.cancel(true);
            throw new IOException("Zeitüberschreitung beim Laden: " + uri, e);
        }
    }

    private static String sha256Hex(Path file) throws IOException {
        return sha256Hex(Files.readAllBytes(file));
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            return HEX.formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).toLowerCase(Locale.ROOT);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", e);
        }
    }
}
