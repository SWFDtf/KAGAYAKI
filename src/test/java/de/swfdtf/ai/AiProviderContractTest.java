package de.swfdtf.ai;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Vertragstest der KI-Anbieter-SPI gegen lokalen Mock und HTTP-Mock ({@code #6022}).
 */
class AiProviderContractTest {

    private static final Set<AiCapability> CLOUD_CAPS =
            EnumSet.of(AiCapability.TEXT_GENERATION, AiCapability.IMAGE_GENERATION);

    private HttpServer server;
    private final AtomicInteger serverRequests = new AtomicInteger();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/v1/generate", exchange -> {
            serverRequests.incrementAndGet();
            byte[] request = exchange.getRequestBody().readAllBytes();
            byte[] body = ("cloud:" + new String(request, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
            exchange.getResponseHeaders().add(HttpAiProvider.MODEL_VERSION_HEADER, "2.1.0");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private AiProvider provider(String kind) {
        return switch (kind) {
            case "local" -> new LocalMockAiProvider("local-mock");
            case "http" -> new HttpAiProvider("cloud-mock",
                    URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/generate"),
                    "cloud-model", CLOUD_CAPS, HttpClient.newHttpClient());
            default -> throw new IllegalArgumentException(kind);
        };
    }

    private static AiProjectPolicy policyFor(AiProvider provider) {
        return provider.remote() ? AiProjectPolicy.allowCloud(provider.id()) : AiProjectPolicy.LOCAL_ONLY;
    }

    @ParameterizedTest
    @ValueSource(strings = {"local", "http"})
    void everySupportedCapabilityAnswersWithModelMetadata(String kind) throws IOException {
        AiProvider provider = provider(kind);
        assertFalse(provider.id().isBlank());
        assertFalse(provider.capabilities().isEmpty());
        for (AiCapability capability : AiCapability.values()) {
            assertEquals(provider.capabilities().contains(capability), provider.supports(capability));
        }
        AiProviderRegistry registry = new AiProviderRegistry(policyFor(provider));
        registry.register(provider);
        assertEquals(provider.capabilities(), registry.availableCapabilities());
        for (AiCapability capability : provider.capabilities()) {
            AiResponse response = registry.generate(new AiRequest(capability, "Schneewittchen im Wald",
                    Map.of("seed", "7")));
            assertEquals(provider.id(), response.providerId());
            assertEquals(capability, response.capability());
            assertFalse(response.model().isBlank());
            assertFalse(response.modelVersion().isBlank());
            assertFalse(response.contentType().isBlank());
            assertTrue(response.data().length > 0);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"local", "http"})
    void unsupportedCapabilityIsRejected(String kind) {
        AiProvider provider = provider(kind);
        AiCapability missing = provider.remote() ? AiCapability.SPEECH_SYNTHESIS : null;
        if (missing == null) {
            provider = new LocalMockAiProvider("text-only", EnumSet.of(AiCapability.TEXT_GENERATION));
            missing = AiCapability.IMAGE_GENERATION;
        }
        AiProvider target = provider;
        AiRequest request = AiRequest.of(missing, "x");
        assertThrows(IllegalArgumentException.class, () -> target.generate(request));
        AiProviderRegistry registry = new AiProviderRegistry(policyFor(target));
        registry.register(target);
        assertThrows(AiAccessDeniedException.class, () -> registry.generate(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {"local", "http"})
    void deterministicForEqualRequests(String kind) throws IOException {
        AiProvider provider = provider(kind);
        AiRequest request = AiRequest.of(AiCapability.TEXT_GENERATION, "Spieglein, Spieglein");
        assertEquals(provider.generate(request).text(), provider.generate(request).text());
    }

    @Test
    void cloudProviderWithoutProjectReleaseSendsNoExternalRequest() throws IOException {
        AiProvider cloud = provider("http");
        AiProviderRegistry registry = new AiProviderRegistry(AiProjectPolicy.LOCAL_ONLY);
        registry.register(cloud);
        AiRequest request = AiRequest.of(AiCapability.TEXT_GENERATION, "geheim");

        assertTrue(registry.availableCapabilities().isEmpty());
        assertThrows(AiAccessDeniedException.class, () -> registry.generate(request));
        assertThrows(AiAccessDeniedException.class, () -> registry.generate("cloud-mock", request));
        registry.setPolicy(new AiProjectPolicy(true, Set.of("anderer-anbieter")));
        assertThrows(AiAccessDeniedException.class, () -> registry.generate(request));
        registry.setPolicy(new AiProjectPolicy(false, Set.of("cloud-mock")));
        assertThrows(AiAccessDeniedException.class, () -> registry.generate("cloud-mock", request));
        assertEquals(0, serverRequests.get(), "ohne Freigabe darf kein externer Request entstehen");

        registry.setPolicy(AiProjectPolicy.allowCloud("cloud-mock"));
        AiResponse response = registry.generate(request);
        assertEquals(1, serverRequests.get());
        assertEquals("2.1.0", response.modelVersion());
        assertTrue(response.text().startsWith("cloud:"), response.text());
        assertTrue(response.text().contains("\"input\":\"geheim\""), response.text());
    }

    @Test
    void mockedHttpClientIsNeverTouchedWithoutRelease() {
        HttpClient client = mock(HttpClient.class);
        AiProvider cloud = new HttpAiProvider("cloud", URI.create("https://ai.example.invalid/v1"), "m",
                CLOUD_CAPS, client);
        AiProviderRegistry registry = new AiProviderRegistry(AiProjectPolicy.LOCAL_ONLY);
        registry.register(cloud);
        for (AiCapability capability : CLOUD_CAPS) {
            assertThrows(AiAccessDeniedException.class, () -> registry.generate(AiRequest.of(capability, "p")));
        }
        verifyNoInteractions(client);
    }

    @Test
    void localProviderIsPreferredAndCloudFillsMissingCapabilities() throws IOException {
        LocalMockAiProvider local = new LocalMockAiProvider("local", EnumSet.of(AiCapability.TEXT_GENERATION));
        AiProvider cloud = provider("http");
        AiProviderRegistry registry = new AiProviderRegistry(AiProjectPolicy.allowCloud("cloud-mock"));
        registry.register(cloud);
        registry.register(local);
        assertSame(local, registry.providersFor(AiCapability.TEXT_GENERATION).get(0));
        assertEquals("local", registry.generate(AiRequest.of(AiCapability.TEXT_GENERATION, "a")).providerId());
        assertEquals(0, serverRequests.get());
        assertEquals("cloud-mock",
                registry.generate(AiRequest.of(AiCapability.IMAGE_GENERATION, "b")).providerId());
        assertEquals(1, serverRequests.get());
        assertThrows(IllegalArgumentException.class, () -> registry.register(new LocalMockAiProvider("local")));
    }
}
