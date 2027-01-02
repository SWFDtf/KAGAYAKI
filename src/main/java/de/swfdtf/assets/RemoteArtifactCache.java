package de.swfdtf.assets;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import de.swfdtf.state.ContentHash;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * HTTP-Client für einen geteilten Team-Artefakt-Cache ({@code #5682}).
 *
 * <p>Lädt und veröffentlicht Einträge ({@code GET/PUT /entries/<hex>}) und Inhalts-Blobs
 * ({@code GET/PUT /blobs/<hex>}) kompatibel zum Layout von {@link ArtifactCache}. Alle geladenen Blobs werden
 * gegen ihren BLAKE3-Hash geprüft; beschädigte Antworten oder Netzwerkfehler werden sauber als Fehltreffer
 * behandelt, sodass der lokale Import unverändert weiterläuft. Ein eingebetteter {@link CacheServer} dient für
 * lokale Teams oder automatisierte Tests ohne externe Infrastruktur.</p>
 */
public final class RemoteArtifactCache {

    private static final String HEADER = "# KAGAYAKI artifact cache v1";
    private static final Pattern HEX_64 = Pattern.compile("[0-9a-f]{64}");
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private final URI baseUri;
    private final HttpClient client;
    private final AtomicLong localHits = new AtomicLong();
    private final AtomicLong remoteHits = new AtomicLong();
    private final AtomicLong remoteMisses = new AtomicLong();
    private final AtomicLong uploads = new AtomicLong();

    /**
     * Erzeugt einen Remote-Cache-Client mit Standard-{@link HttpClient}.
     *
     * @param baseUri Basis-URI des Cache-Servers (z. B. {@code http://127.0.0.1:8080})
     */
    public RemoteArtifactCache(URI baseUri) {
        this(baseUri, HttpClient.newBuilder().connectTimeout(REQUEST_TIMEOUT).build());
    }

    /**
     * Erzeugt einen Remote-Cache-Client mit übergebenem {@link HttpClient}.
     *
     * @param baseUri Basis-URI des Cache-Servers
     * @param client HTTP-Client
     */
    public RemoteArtifactCache(URI baseUri, HttpClient client) {
        Objects.requireNonNull(baseUri, "baseUri");
        this.client = Objects.requireNonNull(client, "client");
        String text = baseUri.toString();
        this.baseUri = URI.create(text.endsWith("/") ? text.substring(0, text.length() - 1) : text);
    }

    /**
     * Lädt ein Importergebnis zunächst aus dem lokalen Cache und bei Fehltreffer aus dem Remote-Cache
     * (inklusive Ablage im lokalen Cache).
     *
     * @param localCache lokaler Artefakt-Cache
     * @param guid Asset-GUID für das zurückgegebene Ergebnis
     * @param importerId Importer-ID
     * @param importerVersion Importer-Version
     * @param sourceHash Quell-Hash
     * @param settingsHash Einstellungs-Hash
     * @return Ergebnis bei lokalem oder entferntem Treffer, sonst leer
     */
    public Optional<ImportResult> load(ArtifactCache localCache, AssetGuid guid, String importerId,
            int importerVersion, ContentHash sourceHash, ContentHash settingsHash) {
        Objects.requireNonNull(localCache, "localCache");
        Optional<ImportResult> local = localCache.load(guid, importerId, importerVersion, sourceHash, settingsHash);
        if (local.isPresent()) {
            localHits.incrementAndGet();
            return local;
        }
        ContentHash key = ArtifactCache.keyOf(importerId, importerVersion, sourceHash, settingsHash);
        if (!fetchEntry(localCache, key)) {
            remoteMisses.incrementAndGet();
            return Optional.empty();
        }
        Optional<ImportResult> restored = localCache.load(guid, importerId, importerVersion, sourceHash, settingsHash);
        if (restored.isPresent()) {
            remoteHits.incrementAndGet();
        } else {
            remoteMisses.incrementAndGet();
        }
        return restored;
    }

    /**
     * Lädt einen einzelnen Cache-Eintrag samt fehlenden Blobs vom Server in den lokalen Cache.
     *
     * @param localCache lokaler Cache
     * @param key Cache-Schlüssel
     * @return {@code true}, wenn der Eintrag vollständig und hash-geprüft geladen wurde
     */
    public boolean fetchEntry(ArtifactCache localCache, ContentHash key) {
        Objects.requireNonNull(localCache, "localCache");
        Objects.requireNonNull(key, "key");
        Optional<byte[]> entryBytes = httpGet("/entries/" + key.toHex());
        if (entryBytes.isEmpty()) {
            return false;
        }
        String text = new String(entryBytes.get(), StandardCharsets.UTF_8);
        List<String> lines = text.lines().toList();
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            return false;
        }
        try {
            for (String line : lines.subList(1, lines.size())) {
                if (!line.startsWith("artifact=")) {
                    continue;
                }
                String[] parts = line.substring("artifact=".length()).split("=", 2);
                if (parts.length != 2 || !HEX_64.matcher(parts[1]).matches()) {
                    return false;
                }
                String blobHex = parts[1];
                Path blobFile = blobPath(localCache.directory(), blobHex);
                if (Files.isRegularFile(blobFile)) {
                    continue;
                }
                Optional<byte[]> blobBytes = httpGet("/blobs/" + blobHex);
                if (blobBytes.isEmpty() || !ContentHash.of(blobBytes.get()).toHex().equals(blobHex)) {
                    return false;
                }
                localCache.writer().write(blobFile, blobBytes.get());
            }
            localCache.writer().write(entryPath(localCache.directory(), key.toHex()), entryBytes.get());
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Veröffentlicht alle Einträge und zugehörigen Blobs eines lokalen Caches auf dem Remote-Server.
     *
     * @param localCache lokaler Cache
     * @return Anzahl hochgeladener Einträge
     * @throws IOException bei Lesefehlern im lokalen Cache
     */
    public int pushAll(ArtifactCache localCache) throws IOException {
        Objects.requireNonNull(localCache, "localCache");
        Path entriesRoot = localCache.directory().resolve("entries");
        if (!Files.isDirectory(entriesRoot)) {
            return 0;
        }
        int pushed = 0;
        try (Stream<Path> walk = Files.walk(entriesRoot)) {
            for (Path entryFile : walk.filter(Files::isRegularFile).toList()) {
                String keyHex = entryFile.getFileName().toString();
                if (!HEX_64.matcher(keyHex).matches()) {
                    continue;
                }
                if (pushEntry(localCache, keyHex, Files.readAllBytes(entryFile))) {
                    pushed++;
                }
            }
        }
        return pushed;
    }

    private boolean pushEntry(ArtifactCache localCache, String keyHex, byte[] entryBytes) throws IOException {
        List<String> lines = new String(entryBytes, StandardCharsets.UTF_8).lines().toList();
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            return false;
        }
        for (String line : lines.subList(1, lines.size())) {
            if (!line.startsWith("artifact=")) {
                continue;
            }
            String[] parts = line.substring("artifact=".length()).split("=", 2);
            if (parts.length != 2 || !HEX_64.matcher(parts[1]).matches()) {
                return false;
            }
            Path blobFile = blobPath(localCache.directory(), parts[1]);
            if (!Files.isRegularFile(blobFile) || !httpPut("/blobs/" + parts[1], Files.readAllBytes(blobFile))) {
                return false;
            }
        }
        boolean ok = httpPut("/entries/" + keyHex, entryBytes);
        if (ok) {
            uploads.incrementAndGet();
        }
        return ok;
    }

    private Optional<byte[]> httpGet(String path) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUri + path))
                    .timeout(REQUEST_TIMEOUT).GET().build();
            HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            return response.statusCode() == 200 ? Optional.of(response.body()) : Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private boolean httpPut(String path, byte[] body) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUri + path))
                    .timeout(REQUEST_TIMEOUT).PUT(HttpRequest.BodyPublishers.ofByteArray(body)).build();
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            return response.statusCode() == 200 || response.statusCode() == 201 || response.statusCode() == 204;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Anzahl lokaler Cache-Treffer.
     *
     * @return Zähler
     */
    public long localHits() {
        return localHits.get();
    }

    /**
     * Anzahl Treffer aus dem Remote-Cache.
     *
     * @return Zähler
     */
    public long remoteHits() {
        return remoteHits.get();
    }

    /**
     * Anzahl Fehltreffer (weder lokal noch remote vorhanden/gültig).
     *
     * @return Zähler
     */
    public long remoteMisses() {
        return remoteMisses.get();
    }

    /**
     * Anzahl erfolgreich hochgeladener Einträge.
     *
     * @return Zähler
     */
    public long uploads() {
        return uploads.get();
    }

    private static Path entryPath(Path cacheDir, String hex) {
        return cacheDir.resolve("entries").resolve(hex.substring(0, 2)).resolve(hex);
    }

    private static Path blobPath(Path cacheDir, String hex) {
        return cacheDir.resolve("blobs").resolve(hex.substring(0, 2)).resolve(hex);
    }

    /**
     * Eingebetteter HTTP-Cache-Server auf Basis des JDK-{@link HttpServer} für lokale Teams und Tests.
     */
    public static final class CacheServer implements AutoCloseable {

        private final HttpServer server;
        private final Path storageDir;
        private final AtomicArtifactWriter writer;

        /**
         * Startet einen Cache-Server auf dem gewünschten Port (0 = freier Port auf {@code 127.0.0.1}).
         *
         * @param storageDir Speicherverzeichnis des Servers
         * @param port Port (0 für ephemeren Port)
         * @throws IOException bei Start- oder Verzeichnisfehlern
         */
        public CacheServer(Path storageDir, int port) throws IOException {
            this.storageDir = Objects.requireNonNull(storageDir, "storageDir");
            Files.createDirectories(storageDir.resolve("entries"));
            Files.createDirectories(storageDir.resolve("blobs"));
            this.writer = new AtomicArtifactWriter(storageDir.resolve("tmp"));
            this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
            this.server.createContext("/entries/", ex -> handle(ex, "entries", false));
            this.server.createContext("/blobs/", ex -> handle(ex, "blobs", true));
            this.server.start();
        }

        /**
         * Basis-URI des laufenden Servers.
         *
         * @return URI
         */
        public URI baseUri() {
            return URI.create("http://127.0.0.1:" + server.getAddress().getPort());
        }

        private void handle(HttpExchange exchange, String bucket, boolean verifyHash) throws IOException {
            try (exchange) {
                String path = exchange.getRequestURI().getPath();
                String prefix = "/" + bucket + "/";
                String hex = path.startsWith(prefix) ? path.substring(prefix.length()) : "";
                if (!HEX_64.matcher(hex).matches()) {
                    exchange.sendResponseHeaders(400, -1);
                    return;
                }
                Path file = storageDir.resolve(bucket).resolve(hex.substring(0, 2)).resolve(hex);
                switch (exchange.getRequestMethod()) {
                    case "GET" -> {
                        if (!Files.isRegularFile(file)) {
                            exchange.sendResponseHeaders(404, -1);
                            return;
                        }
                        byte[] data = Files.readAllBytes(file);
                        exchange.sendResponseHeaders(200, data.length);
                        exchange.getResponseBody().write(data);
                    }
                    case "PUT" -> {
                        byte[] data = exchange.getRequestBody().readAllBytes();
                        if (verifyHash && !ContentHash.of(data).toHex().equals(hex)) {
                            exchange.sendResponseHeaders(400, -1);
                            return;
                        }
                        writer.write(file, data);
                        exchange.sendResponseHeaders(201, -1);
                    }
                    default -> exchange.sendResponseHeaders(405, -1);
                }
            }
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }
}
