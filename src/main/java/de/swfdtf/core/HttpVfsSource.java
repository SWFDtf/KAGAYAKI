package de.swfdtf.core;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLConnection;
import java.nio.file.NoSuchFileException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Schreibgeschützte {@link VfsSource} über HTTP-Fetch (Web-Ziel: {@code fetch()} relativ zur Spiel-URL)
 * ({@code #5424}).
 *
 * <p>Der eigentliche Transport ist über {@link Fetcher} austauschbar (Browser-{@code fetch}, Mock in Tests,
 * {@link #urlConnectionFetcher(Duration)} auf dem Desktop). Erfolgreich geladene Dateien werden im Speicher
 * zwischengespeichert. HTTP-Quellen sind nicht auflistbar; {@link #list(String)} liefert nur bereits geladene
 * Dateien.</p>
 */
public final class HttpVfsSource implements VfsSource {

    /** Transport-Abstraktion für einen einzelnen GET-Abruf. */
    @FunctionalInterface
    public interface Fetcher {

        /**
         * Lädt eine Ressource.
         *
         * @param uri absolute URI
         * @return Inhalt oder leer bei HTTP 404
         * @throws IOException bei anderen Fehlern
         */
        Optional<byte[]> fetch(URI uri) throws IOException;
    }

    private final URI baseUri;
    private final Fetcher fetcher;
    private final Map<String, byte[]> cache = new ConcurrentHashMap<>();

    /**
     * Erzeugt eine HTTP-Quelle.
     *
     * @param baseUri Basis-URI (wird um {@code /} ergänzt, falls nötig)
     * @param fetcher Transport
     */
    public HttpVfsSource(URI baseUri, Fetcher fetcher) {
        String text = baseUri.toString();
        this.baseUri = URI.create(text.endsWith("/") ? text : text + "/");
        this.fetcher = fetcher;
    }

    /**
     * Transport über {@link HttpURLConnection} ({@code java.base}, keine Zusatzmodule).
     *
     * @param timeout Verbindungs- und Lese-Timeout
     * @return Fetcher
     */
    public static Fetcher urlConnectionFetcher(Duration timeout) {
        return uri -> {
            URLConnection raw = uri.toURL().openConnection();
            if (!(raw instanceof HttpURLConnection connection)) {
                throw new IOException("Keine HTTP-URI: " + uri);
            }
            connection.setConnectTimeout((int) timeout.toMillis());
            connection.setReadTimeout((int) timeout.toMillis());
            try {
                int status = connection.getResponseCode();
                if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                    return Optional.empty();
                }
                if (status / 100 != 2) {
                    throw new IOException("HTTP " + status + " für " + uri);
                }
                try (InputStream in = connection.getInputStream()) {
                    return Optional.of(in.readAllBytes());
                }
            } finally {
                connection.disconnect();
            }
        };
    }

    /**
     * Basis-URI.
     *
     * @return Basis-URI mit abschließendem {@code /}
     */
    public URI baseUri() {
        return baseUri;
    }

    @Override
    public String describe() {
        return "http:" + baseUri;
    }

    @Override
    public boolean exists(String path) throws IOException {
        return load(path).isPresent();
    }

    @Override
    public byte[] read(String path) throws IOException {
        return load(path).orElseThrow(() -> new NoSuchFileException(describe() + path)).clone();
    }

    @Override
    public List<String> list(String directory) {
        String prefix = directory.isEmpty() ? "" : directory + "/";
        return cache.keySet().stream().filter(k -> k.startsWith(prefix)).sorted().toList();
    }

    private Optional<byte[]> load(String path) throws IOException {
        String normalized = VirtualFileSystem.normalizePath(path);
        byte[] cached = cache.get(normalized);
        if (cached != null) {
            return Optional.of(cached);
        }
        Optional<byte[]> fetched = fetcher.fetch(resolve(normalized));
        fetched.ifPresent(bytes -> cache.put(normalized, bytes.clone()));
        return fetched.map(byte[]::clone);
    }

    private URI resolve(String normalized) throws IOException {
        try {
            return baseUri.resolve(new URI(null, null, normalized, null));
        } catch (URISyntaxException e) {
            throw new IOException("Ungültiger VFS-Pfad für HTTP: " + normalized, e);
        }
    }
}
