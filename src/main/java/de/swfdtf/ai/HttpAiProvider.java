package de.swfdtf.ai;

import com.google.gson.Gson;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Entfernter Anbieter über HTTP/JSON ({@code #6022}); gilt immer als Cloud-Anbieter ({@link #remote()}).
 *
 * <p>Protokoll: {@code POST} an den Endpunkt mit {@code {"model", "capability", "input", "parameters"}};
 * die Antwort liefert die Nutzdaten im Body, den MIME-Typ im {@code Content-Type} und die Modellversion im Header
 * {@code X-Model-Version}. Konkrete Cloud-APIs werden über eigene Adapter oder ein vorgeschaltetes Gateway
 * angebunden.</p>
 */
public final class HttpAiProvider implements AiProvider {

    /** Header mit der Modellversion. */
    public static final String MODEL_VERSION_HEADER = "X-Model-Version";

    private static final Gson GSON = new Gson();

    private final String id;
    private final URI endpoint;
    private final String model;
    private final Set<AiCapability> capabilities;
    private final HttpClient client;

    /**
     * Erzeugt den Anbieter.
     *
     * @param id Anbieter-ID
     * @param endpoint HTTP-Endpunkt
     * @param model Modellname
     * @param capabilities angebotene Fähigkeiten
     * @param client HTTP-Client (injizierbar für Tests)
     */
    public HttpAiProvider(String id, URI endpoint, String model, Set<AiCapability> capabilities, HttpClient client) {
        this.id = Objects.requireNonNull(id, "id");
        this.endpoint = Objects.requireNonNull(endpoint, "endpoint");
        this.model = Objects.requireNonNull(model, "model");
        this.capabilities = Set.copyOf(capabilities);
        this.client = Objects.requireNonNull(client, "client");
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public boolean remote() {
        return true;
    }

    @Override
    public Set<AiCapability> capabilities() {
        return capabilities;
    }

    @Override
    public AiResponse generate(AiRequest request) throws IOException {
        if (!supports(request.capability())) {
            throw new IllegalArgumentException(id + " bietet " + request.capability() + " nicht an");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("capability", request.capability().name());
        body.put("input", request.input());
        body.put("parameters", request.parameters());
        HttpRequest httpRequest = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                .build();
        HttpResponse<byte[]> response;
        try {
            response = client.send(httpRequest, HttpResponse.BodyHandlers.ofByteArray());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("KI-Anfrage unterbrochen", e);
        }
        if (response == null || response.statusCode() / 100 != 2) {
            throw new IOException("KI-Anbieter " + id + " antwortete mit Status "
                    + (response == null ? "-" : response.statusCode()));
        }
        String contentType = response.headers().firstValue("Content-Type").orElse("application/octet-stream");
        String version = response.headers().firstValue(MODEL_VERSION_HEADER).orElse("unknown");
        return new AiResponse(id, model, version, request.capability(), contentType, response.body());
    }
}
