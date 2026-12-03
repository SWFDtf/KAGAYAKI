package de.swfdtf.net;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.zip.GZIPOutputStream;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManagerFactory;

/**
 * Gesicherter Telemetrietransport ({@code #5834}): überträgt Ereignisbündel GZIP-komprimiert per HTTPS ausschließlich
 * über TLS 1.3 an einen konfigurierbaren (auch selbst gehosteten) Endpunkt.
 *
 * <p>Der Client lässt nur das Protokoll {@code TLSv1.3} zu; ein Server, der nur TLS 1.2 anbietet, scheitert im
 * Handshake. Zertifikatskette, Gültigkeitszeitraum und Hostname werden immer geprüft (HTTPS-Endpoint-Identification);
 * ungültige Zertifikate führen zu einer {@link IOException}, es wird nie ein Byte Nutzdaten gesendet. Selbst gehostete
 * Endpunkte mit eigener CA werden über einen expliziten Vertrauensspeicher ({@link KeyStore}) angebunden – eine
 * „alles vertrauen“-Option gibt es bewusst nicht.</p>
 *
 * <p>Zusammen mit {@link DurableEventQueue} nutzbar über {@link #batchSender()}. Thread-sicher (der {@link HttpClient}
 * ist es).</p>
 */
public final class TelemetryTransport {

    /** Einziges zugelassenes TLS-Protokoll. */
    public static final String REQUIRED_PROTOCOL = "TLSv1.3";

    private final URI endpoint;
    private final HttpClient client;
    private final Duration timeout;

    /**
     * Erzeugt einen Transport mit dem Standard-Vertrauensspeicher der JVM.
     *
     * @param endpoint Endpunkt (nur {@code https})
     * @param timeout  Zeitlimit für Verbindungsaufbau und Antwort
     */
    public TelemetryTransport(URI endpoint, Duration timeout) {
        this(endpoint, timeout, null);
    }

    /**
     * Erzeugt einen Transport mit eigenem Vertrauensspeicher (selbst gehosteter Endpunkt).
     *
     * @param endpoint   Endpunkt (nur {@code https})
     * @param timeout    Zeitlimit für Verbindungsaufbau und Antwort
     * @param trustStore Vertrauensspeicher mit der CA/dem Zertifikat des Endpunkts; {@code null} = JVM-Standard
     */
    public TelemetryTransport(URI endpoint, Duration timeout, KeyStore trustStore) {
        Objects.requireNonNull(endpoint, "endpoint");
        if (!"https".equalsIgnoreCase(endpoint.getScheme()) || endpoint.getHost() == null) {
            throw new IllegalArgumentException("telemetry endpoint must be an https URI");
        }
        this.endpoint = endpoint;
        this.timeout = timeout;
        try {
            SSLContext context = SSLContext.getInstance(REQUIRED_PROTOCOL);
            TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            factory.init(trustStore);
            context.init(null, factory.getTrustManagers(), null);
            SSLParameters parameters = new SSLParameters();
            parameters.setProtocols(new String[] {REQUIRED_PROTOCOL});
            parameters.setEndpointIdentificationAlgorithm("HTTPS");
            this.client = HttpClient.newBuilder()
                    .sslContext(context)
                    .sslParameters(parameters)
                    .connectTimeout(timeout)
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("TLS 1.3 is not available", e);
        }
    }

    /**
     * Endpunkt dieses Transports.
     *
     * @return Ziel-URI
     */
    public URI endpoint() {
        return endpoint;
    }

    /**
     * Komprimiert ein Ereignisbündel mit GZIP.
     *
     * @param bundle unkomprimierte Nutzdaten
     * @return GZIP-Bytes
     * @throws IOException bei Kompressionsfehlern
     */
    public static byte[] compress(byte[] bundle) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(bundle.length / 2 + 32);
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(bundle);
        }
        return out.toByteArray();
    }

    /**
     * Sendet ein Ereignisbündel komprimiert per HTTPS-POST ({@code Content-Encoding: gzip}).
     *
     * @param bundle unkomprimierte Nutzdaten
     * @throws IOException wenn der Handshake scheitert (TLS &lt; 1.3, ungültiges Zertifikat, falscher Hostname),
     *                     der Endpunkt nicht erreichbar ist oder nicht mit 2xx antwortet
     */
    public void send(byte[] bundle) throws IOException {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(timeout)
                .header("Content-Type", "application/octet-stream")
                .header("Content-Encoding", "gzip")
                .POST(HttpRequest.BodyPublishers.ofByteArray(compress(bundle)))
                .build();
        try {
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() / 100 != 2) {
                throw new IOException("telemetry endpoint answered HTTP " + response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("telemetry send interrupted", e);
        }
    }

    /**
     * Adapter für {@link DurableEventQueue}: ein Stapel wird als Bündel
     * {@code u32 count · (u64 sequence · u32 length · payload)*} gesendet.
     *
     * @return Versand-SPI der Ereigniswarteschlange
     */
    public DurableEventQueue.BatchSender batchSender() {
        return batch -> send(encode(batch));
    }

    /**
     * Serialisiert einen Stapel zu einem Bündel (Big-Endian).
     *
     * @param batch Ereignisse
     * @return Bündel-Bytes
     */
    static byte[] encode(List<DurableEventQueue.Entry> batch) {
        int size = 4;
        for (DurableEventQueue.Entry e : batch) {
            size += 12 + e.payload().length;
        }
        java.nio.ByteBuffer buffer = java.nio.ByteBuffer.allocate(size);
        buffer.putInt(batch.size());
        for (DurableEventQueue.Entry e : batch) {
            buffer.putLong(e.sequence()).putInt(e.payload().length).put(e.payload());
        }
        return buffer.array();
    }
}
