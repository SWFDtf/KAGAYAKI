package de.swfdtf.platform;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLConnection;
import java.time.Duration;

/**
 * {@link RangeFetcher} über {@link HttpURLConnection} ({@code java.base}) mit {@code Range}-Header ({@code #5439}).
 * Antwortet der Server mit {@code 200} statt {@code 206}, wird abgebrochen, statt das ganze Archiv zu laden.
 */
public final class HttpRangeFetcher implements RangeFetcher {

    private final Duration timeout;

    /**
     * Erzeugt den Fetcher.
     *
     * @param timeout Verbindungs- und Lese-Timeout
     */
    public HttpRangeFetcher(Duration timeout) {
        this.timeout = timeout;
    }

    @Override
    public Part fetch(URI uri, long offset, long length) throws IOException {
        if (offset < 0 || length <= 0) {
            throw new IllegalArgumentException("Ungültiger Bereich: " + offset + "+" + length);
        }
        URLConnection raw = uri.toURL().openConnection();
        if (!(raw instanceof HttpURLConnection connection)) {
            throw new IOException("Keine HTTP-URI: " + uri);
        }
        connection.setConnectTimeout((int) timeout.toMillis());
        connection.setReadTimeout((int) timeout.toMillis());
        connection.setRequestProperty("Range", "bytes=" + offset + "-" + (offset + length - 1));
        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_PARTIAL) {
                // Ein 200 würde den vollständigen Inhalt liefern; das gerade vermeiden wir.
                throw new IOException("HTTP " + status + " statt 206 für " + uri + " (Range nicht unterstützt?)");
            }
            long total = parseTotal(connection.getHeaderField("Content-Range"));
            try (InputStream in = connection.getInputStream()) {
                return new Part(in.readAllBytes(), total);
            }
        } finally {
            connection.disconnect();
        }
    }

    // Content-Range: bytes 0-19/838860800
    private static long parseTotal(String header) throws IOException {
        int slash = header == null ? -1 : header.lastIndexOf('/');
        if (slash < 0 || header.endsWith("*")) {
            throw new IOException("Content-Range ohne Gesamtlänge: " + header);
        }
        return Long.parseLong(header.substring(slash + 1).trim());
    }
}
