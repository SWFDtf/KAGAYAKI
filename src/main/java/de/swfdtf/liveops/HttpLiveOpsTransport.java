package de.swfdtf.liveops;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

/**
 * HTTP-Implementierung von {@link LiveOpsTransport} auf Basis von {@link HttpClient} ({@code #5822}).
 *
 * <p>Jede Anfrage wird als {@code POST} an {@code baseUri + path} gesendet. Es ist kein Endpunkt fest eingebaut; in
 * Tests zeigt die Basis-URI auf einen lokalen Loopback-Server.
 */
public final class HttpLiveOpsTransport implements LiveOpsTransport {

    private final URI baseUri;
    private final HttpClient client;
    private final Duration timeout;

    /**
     * Erzeugt den Transport.
     *
     * @param baseUri Basis-URI (sollte mit {@code /} enden)
     * @param timeout Zeitlimit je Anfrage
     */
    public HttpLiveOpsTransport(URI baseUri, Duration timeout) {
        this.baseUri = Objects.requireNonNull(baseUri, "baseUri");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        this.client = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    @Override
    public byte[] exchange(LiveOpsRequest request) throws IOException {
        HttpRequest http = HttpRequest.newBuilder(baseUri.resolve(request.path()))
                .timeout(timeout)
                .header("Content-Type", "application/octet-stream")
                .header("X-Kagayaki-Category", request.category().name())
                .POST(HttpRequest.BodyPublishers.ofByteArray(request.body()))
                .build();
        HttpResponse<byte[]> response;
        try {
            response = client.send(http, HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("LiveOps-Anfrage unterbrochen", e);
        }
        if (response.statusCode() >= 400) {
            throw new IOException("LiveOps-Server antwortete mit HTTP " + response.statusCode());
        }
        return response.body();
    }
}
